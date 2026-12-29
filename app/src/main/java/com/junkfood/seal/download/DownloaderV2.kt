package com.junkfood.seal.download

import android.app.PendingIntent
import android.content.Context
import android.util.Log
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.SnapshotStateMap
import com.junkfood.seal.App
import com.junkfood.seal.R
import com.junkfood.seal.download.Task.DownloadState
import com.junkfood.seal.download.Task.DownloadState.Canceled
import com.junkfood.seal.download.Task.DownloadState.Completed
import com.junkfood.seal.download.Task.DownloadState.Error
import com.junkfood.seal.download.Task.DownloadState.FetchingInfo
import com.junkfood.seal.download.Task.DownloadState.Idle
import com.junkfood.seal.download.Task.DownloadState.ReadyWithInfo
import com.junkfood.seal.download.Task.DownloadState.Running
import com.junkfood.seal.download.Task.RestartableAction.Download
import com.junkfood.seal.download.Task.RestartableAction.Execute
import com.junkfood.seal.download.Task.RestartableAction.FetchInfo
import com.junkfood.seal.download.Task.TypeInfo
import com.junkfood.seal.util.DownloadUtil
import com.junkfood.seal.util.FileUtil
import com.junkfood.seal.util.NotificationUtil
import com.junkfood.seal.util.PreferenceUtil
import com.junkfood.seal.util.VideoInfo
import com.yausername.youtubedl_android.YoutubeDL
import kotlin.collections.component1
import kotlin.collections.component2
import kotlin.collections.set
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent

private const val TAG = "DownloaderV2"

private const val MAX_CONCURRENCY = 4
private const val NOTIFICATION_THROTTLE_MS = 400L

internal fun Task.DownloadState.isActive(): Boolean =
    when (this) {
        Idle,
        is FetchingInfo,
        ReadyWithInfo,
        is Running -> true
        is Completed,
        is Canceled,
        is Error -> false
    }

internal fun deduplicateTasksById(tasks: Map<Task, Task.State>): Map<Task, Task.State> {
    if (tasks.size <= 1) return tasks
    val byId = LinkedHashMap<String, Pair<Task, Task.State>>(tasks.size)
    for ((task, state) in tasks) {
        val existing = byId[task.id]
        if (existing == null) {
            byId[task.id] = task to state
        } else {
            val (existingTask, existingState) = existing
            val candidateActive = state.downloadState.isActive()
            val existingActive = existingState.downloadState.isActive()
            val shouldReplace =
                when {
                    candidateActive != existingActive -> candidateActive
                    else -> task.timeCreated >= existingTask.timeCreated
                }
            if (shouldReplace) {
                byId[task.id] = task to state
            }
        }
    }
    return LinkedHashMap<Task, Task.State>(byId.size).apply {
        for ((task, state) in byId.values) {
            put(task, state)
        }
    }
}

internal fun enqueueTaskUnique(
    map: MutableMap<Task, Task.State>,
    task: Task,
    state: Task.State,
    onReplaceExisting: (Task) -> Unit = {},
): Boolean {
    val matchingKeys = map.keys.filter { it.id == task.id }
    if (matchingKeys.any { map[it]?.downloadState?.isActive() == true }) {
        return false
    }
    for (oldTask in matchingKeys) {
        map.remove(oldTask)
        onReplaceExisting(oldTask)
    }
    map[task] = state
    return true
}

interface DownloaderV2 {
    fun getTaskStateMap(): SnapshotStateMap<Task, Task.State>

    fun cancel(task: Task): Boolean

    fun cancel(taskId: String): Boolean {
        return getTaskStateMap().keys.find { it.id == taskId }?.let { cancel(it) } ?: false
    }

    fun restart(task: Task)

    /** Enqueue a [Task] with an empty [Task.State] */
    fun enqueue(task: Task)

    fun enqueue(task: Task, state: Task.State)

    fun enqueue(taskWithState: TaskFactory.TaskWithState) {
        val (task, state) = taskWithState
        enqueue(task, state)
    }

    fun remove(task: Task): Boolean
}

internal object FakeDownloaderV2 : DownloaderV2 {
    override fun getTaskStateMap(): SnapshotStateMap<Task, Task.State> {
        return mutableStateMapOf()
    }

    override fun cancel(task: Task): Boolean {
        return false
    }

    override fun restart(task: Task) {}

    override fun enqueue(task: Task) {}

    override fun enqueue(task: Task, state: Task.State) {}

    override fun remove(task: Task): Boolean {
        return true
    }
}

/**
 * TODO:
 *     - Notification
 *     - Custom commands
 *     - States for ViewModels
 */
@OptIn(FlowPreview::class)
class DownloaderV2Impl(private val appContext: Context) : DownloaderV2, KoinComponent {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val taskStateMap = mutableStateMapOf<Task, Task.State>()
    private val snapshotFlow = snapshotFlow { taskStateMap.toMap() }

    init {
        scope.launch(Dispatchers.Main) {
            snapshotFlow
                .onEach { doYourWork() }
                .map { it.countRunning() }
                .distinctUntilChanged()
                .collect { if (it > 0) App.startService() else App.stopService() }
        }

        scope.launch(Dispatchers.IO) {
            // don't write before we read
            enqueueFromBackup()

            snapshotFlow
                .map { map ->
                    map.filter { it.value.downloadState !is Completed }
                        .mapValues { (_, state) ->
                            val ds = state.downloadState
                            if (ds is Running) {
                                state.copy(downloadState = ds.copy(progress = 0f, progressText = ""))
                            } else {
                                state
                            }
                        }
                }
                .distinctUntilChanged()
                .debounce(500)
                .collect {
                    PreferenceUtil.encodeTaskListBackup(it)
                }
        }
    }

    private suspend fun enqueueFromBackup() {
        val taskList =
            PreferenceUtil.decodeTaskListBackup()
                .filter { it.value.downloadState !is Completed }
                .mapValues { (_, state) ->
                    val preState = state.downloadState
                    val downloadState =
                        when (preState) {
                            is FetchingInfo,
                            Idle -> {
                                Canceled(action = FetchInfo)
                            }
                            is Running -> {
                                Canceled(action = Download, progress = preState.progress)
                            }

                            ReadyWithInfo -> {
                                Canceled(action = Download, progress = null)
                            }
                            else -> {
                                preState
                            }
                        }
                    state.copy(downloadState = downloadState)
                }
        val dedupedTaskList = deduplicateTasksById(taskList)
        withContext(Dispatchers.Main) {
            dedupedTaskList.forEach { (task, state) ->
                val fixedState =
                    if (task.type is TypeInfo.CustomCommand && state.downloadState is Canceled) {
                        state.copy(
                            downloadState =
                                Canceled(
                                    action = Execute,
                                    progress = (state.downloadState as Canceled).progress,
                                )
                        )
                    } else {
                        state
                    }
                taskStateMap.keys.filter { it.id == task.id }.forEach { taskStateMap.remove(it) }
                taskStateMap[task] = fixedState
            }
        }
    }

    private fun Map<Task, Task.State>.countRunning(): Int = count { (_, state) ->
        state.downloadState is Running || state.downloadState is FetchingInfo
    }

    override fun getTaskStateMap(): SnapshotStateMap<Task, Task.State> {
        return taskStateMap
    }

    override fun enqueue(task: Task) {
        scope.launch(Dispatchers.Main.immediate) {
            enqueueTaskUnique(
                taskStateMap,
                task,
                Task.State(Idle, null, Task.ViewState(url = task.url, title = task.url)),
            ) { oldTask ->
                NotificationUtil.cancelNotification(oldTask.notificationId)
            }
        }
    }

    override fun enqueue(task: Task, state: Task.State) {
        scope.launch(Dispatchers.Main.immediate) {
            enqueueTaskUnique(taskStateMap, task, state) { oldTask ->
                NotificationUtil.cancelNotification(oldTask.notificationId)
            }
        }
    }

    /**
     * Cancels the [task] if active and removes it from the task map.
     *
     * @return true if the task was removed
     */
    override fun remove(task: Task): Boolean {
        if (taskStateMap.containsKey(task)) {
            task.cancelImpl()
            NotificationUtil.cancelNotification(task.notificationId)
            scope.launch(Dispatchers.Main.immediate) { taskStateMap.remove(task) }
            return true
        }
        return false
    }

    override fun cancel(task: Task): Boolean = task.cancelImpl()

    override fun restart(task: Task) {
        task.restartImpl()
    }

    private val Task.state: Task.State?
        get() = taskStateMap[this]

    private val Task.downloadState: DownloadState?
        get() = state?.downloadState

    private val Task.info: VideoInfo?
        get() = state?.videoInfo

    private val Task.viewState: Task.ViewState?
        get() = state?.viewState

    private fun Task.updateState(transform: (Task.State) -> Task.State) {
        scope.launch(Dispatchers.Main.immediate) {
            val current = taskStateMap[this@updateState] ?: return@launch
            taskStateMap[this@updateState] = transform(current)
        }
    }

    private fun Task.setStateSync(transform: (Task.State) -> Task.State) {
        val current = taskStateMap[this] ?: return
        taskStateMap[this] = transform(current)
    }

    private val Task.notificationId: Int
        get() = id.hashCode()

    /** Processes pending tasks, prioritizing downloads. */
    private fun doYourWork() {
        var runningCount = taskStateMap.countRunning()
        if (runningCount >= MAX_CONCURRENCY) return

        val pending =
            taskStateMap.entries
                .sortedBy { (_, state) -> state.downloadState }
                .filter { (_, state) ->
                    state.downloadState == ReadyWithInfo || state.downloadState == Idle
                }

        for ((task, state) in pending) {
            if (runningCount >= MAX_CONCURRENCY) break
            when (state.downloadState) {
                Idle -> {
                    task.prepare()
                    runningCount++
                }
                ReadyWithInfo -> {
                    task.download()
                    runningCount++
                }
                else -> Unit
            }
        }
    }

    private fun Task.prepare() {
        if (downloadState != Idle) return
        if (type is TypeInfo.CustomCommand) {
            execute()
        } else {
            fetchInfo()
        }
    }

    private fun Task.fetchInfo() {
        if (downloadState != Idle) return
        val task = this
        val taskInfo = task.type
        val playlistIndex = if (taskInfo is TypeInfo.Playlist) taskInfo.index else null
        val job =
            scope.launch(Dispatchers.IO, start = CoroutineStart.LAZY) {
                DownloadUtil.fetchVideoInfoFromUrl(
                        url = url,
                        playlistIndex = playlistIndex,
                        preferences = preferences,
                        taskKey = id,
                    )
                    .onSuccess { fetchedInfo ->
                        updateState { current ->
                            current.copy(
                                videoInfo = fetchedInfo,
                                viewState = Task.ViewState.fromVideoInfo(fetchedInfo),
                                downloadState = ReadyWithInfo,
                            )
                        }
                    }
                    .onFailure { throwable ->
                        if (throwable is YoutubeDL.CanceledException) {
                            return@onFailure
                        }
                        val title = task.viewState?.title ?: task.url
                        updateState { current ->
                            current.copy(
                                downloadState = Error(throwable = throwable, action = FetchInfo)
                            )
                        }
                        NotificationUtil.notifyError(
                            title = title,
                            textId = R.string.download_error_msg,
                            notificationId = notificationId,
                            report = throwable.stackTraceToString(),
                        )
                    }
            }
        setStateSync { it.copy(downloadState = FetchingInfo(job = job, taskId = id)) }
        job.start()
    }

    private fun Task.download() {
        val currentState = state ?: return
        val currentInfo = currentState.videoInfo
        if (type is TypeInfo.CustomCommand) {
            execute()
            return
        }
        if (currentState.downloadState != ReadyWithInfo || currentInfo == null) return
        val playlistUrl = if (type is TypeInfo.Playlist) url else ""
        val playlistItem = if (type is TypeInfo.Playlist) type.index else 0
        var lastNotifyTimeMs = 0L
        val job =
            scope.launch(Dispatchers.IO, start = CoroutineStart.LAZY) {
                DownloadUtil.downloadVideo(
                        videoInfo = currentInfo,
                        playlistUrl = playlistUrl,
                        playlistItem = playlistItem,
                        taskId = id,
                        downloadPreferences = preferences,
                        progressCallback = { progressPercentage, _, text ->
                            val progress = progressPercentage / 100f
                            val now = System.currentTimeMillis()
                            val shouldNotify =
                                progressPercentage >= 100f ||
                                    now - lastNotifyTimeMs >= NOTIFICATION_THROTTLE_MS
                            if (shouldNotify) {
                                lastNotifyTimeMs = now
                            }
                            updateState { current ->
                                when (val preState = current.downloadState) {
                                    is Running -> {
                                        if (shouldNotify) {
                                            NotificationUtil.notifyProgress(
                                                notificationId = notificationId,
                                                progress = progressPercentage.toInt(),
                                                text = text,
                                                title = current.viewState.title,
                                                taskId = id,
                                            )
                                        }
                                        current.copy(
                                            downloadState =
                                                preState.copy(
                                                    progress = progress,
                                                    progressText = text,
                                                )
                                        )
                                    }
                                    else -> current
                                }
                            }
                        },
                    )
                    .onSuccess { pathList ->
                        val title = viewState?.title ?: url
                        updateState { it.copy(downloadState = Completed(pathList.firstOrNull())) }

                        val text =
                            appContext.getString(
                                if (pathList.isEmpty()) R.string.status_completed
                                else R.string.download_finish_notification
                            )
                        FileUtil.createIntentForOpeningFile(pathList.firstOrNull()).run {
                            NotificationUtil.finishNotification(
                                notificationId,
                                title = title,
                                text = text,
                                intent =
                                    if (this != null)
                                        PendingIntent.getActivity(
                                            appContext,
                                            notificationId,
                                            this,
                                            PendingIntent.FLAG_UPDATE_CURRENT or
                                                PendingIntent.FLAG_IMMUTABLE,
                                        )
                                    else null,
                            )
                        }
                    }
                    .onFailure { throwable ->
                        if (throwable is YoutubeDL.CanceledException) {
                            return@onFailure
                        }
                        val title = viewState?.title ?: url
                        updateState {
                            it.copy(
                                downloadState = Error(throwable = throwable, action = Download)
                            )
                        }
                        NotificationUtil.notifyError(
                            title = title,
                            textId = R.string.fetch_info_error_msg,
                            notificationId = notificationId,
                            report = throwable.stackTraceToString(),
                        )
                    }
            }
        setStateSync { it.copy(downloadState = Running(job = job, taskId = id)) }
        job.start()
    }

    private fun Task.cancelImpl(): Boolean {
        val current = state ?: return false
        when (val preState = current.downloadState) {
            is DownloadState.Cancelable -> {
                YoutubeDL.destroyProcessById(preState.taskId)
                preState.job.cancel()
                val progress = if (preState is Running) preState.progress else null
                NotificationUtil.cancelNotification(notificationId)
                updateState {
                    it.copy(
                        downloadState = Canceled(action = preState.action, progress = progress)
                    )
                }
            }
            Idle -> {
                updateState { it.copy(downloadState = Canceled(action = FetchInfo)) }
            }
            ReadyWithInfo -> {
                updateState { it.copy(downloadState = Canceled(action = Download)) }
            }
            else -> return false
        }
        return true
    }

    private fun Task.restartImpl() {
        val current = state ?: return
        when (val preState = current.downloadState) {
            is DownloadState.Restartable -> {
                val nextState =
                    when {
                        type is TypeInfo.CustomCommand -> Idle
                        preState.action == Download -> ReadyWithInfo
                        else -> Idle
                    }
                updateState { it.copy(downloadState = nextState) }
            }
            else -> Unit
        }
    }

    /**
     * Execute a custom command task
     *
     * @see Task.TypeInfo.CustomCommand
     */
    private fun Task.execute() {
        if (downloadState != Idle) return
        val cmdType = type as? TypeInfo.CustomCommand ?: return
        val template = cmdType.template
        val job =
            scope.launch(Dispatchers.IO, start = CoroutineStart.LAZY) {
                DownloadUtil.executeCustomCommandTask(url, id, template, preferences) {
                        progressPercentage,
                        _,
                        text ->
                        val progress = progressPercentage / 100f
                        updateState { current ->
                            when (val preState = current.downloadState) {
                                is Running -> {
                                    NotificationUtil.makeNotificationForCustomCommand(
                                        notificationId = notificationId,
                                        taskId = id,
                                        progress = progressPercentage.toInt(),
                                        templateName = template.name,
                                        taskUrl = url,
                                        text = text,
                                    )
                                    current.copy(
                                        downloadState =
                                            preState.copy(
                                                progress = progress,
                                                progressText = text,
                                            )
                                    )
                                }
                                else -> current
                            }
                        }
                    }
                    .onFailure { throwable ->
                        if (throwable is YoutubeDL.CanceledException) {
                            return@onFailure
                        }
                        val title = viewState?.title ?: url
                        updateState {
                            it.copy(
                                downloadState = Error(throwable = throwable, action = Execute)
                            )
                        }
                        NotificationUtil.notifyError(
                            title = title,
                            textId = R.string.fetch_info_error_msg,
                            notificationId = notificationId,
                            report = throwable.stackTraceToString(),
                        )
                    }
                    .onSuccess {
                        val title = viewState?.title ?: url
                        updateState { it.copy(downloadState = Completed(null)) }

                        val text = appContext.getString(R.string.status_completed)

                        NotificationUtil.finishNotification(
                            notificationId = notificationId,
                            title = title,
                            text = text,
                            intent = null,
                        )
                    }
            }
        setStateSync { it.copy(downloadState = Running(job = job, taskId = id)) }
        job.start()
    }
}

package com.junkfood.seal

import com.junkfood.seal.download.Task
import com.junkfood.seal.download.Task.DownloadState.Canceled
import com.junkfood.seal.download.Task.DownloadState.Completed
import com.junkfood.seal.download.Task.DownloadState.Error
import com.junkfood.seal.download.Task.DownloadState.FetchingInfo
import com.junkfood.seal.download.Task.DownloadState.Idle
import com.junkfood.seal.download.Task.DownloadState.ReadyWithInfo
import com.junkfood.seal.download.Task.DownloadState.Running
import com.junkfood.seal.download.Task.RestartableAction.Download
import com.junkfood.seal.download.Task.RestartableAction.FetchInfo
import com.junkfood.seal.download.deduplicateTasksById
import com.junkfood.seal.download.enqueueTaskUnique
import com.junkfood.seal.util.DownloadUtil.DownloadPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloaderV2DeduplicationTest {

    private val defaultPrefs = DownloadPreferences.EMPTY

    @Test
    fun `deduplicateTasksById collapses duplicate ids and prefers active or newer`() {
        val url = "https://youtube.com/watch?v=_5JH1rpEJvs"
        val olderTask = Task(url = url, preferences = defaultPrefs, timeCreated = 1_000L)
        val newerTask = Task(url = url, preferences = defaultPrefs, timeCreated = 2_000L)

        assertEquals(olderTask.id, newerTask.id)
        assertNotEquals(olderTask, newerTask)

        // When both are terminal, keep the newer one
        val terminalMap =
            linkedMapOf(
                olderTask to Task.State(Completed(null), null, Task.ViewState(url = url)),
                newerTask to Task.State(Canceled(FetchInfo), null, Task.ViewState(url = url)),
            )
        val dedupedTerminal = deduplicateTasksById(terminalMap)
        assertEquals(1, dedupedTerminal.size)
        assertTrue(dedupedTerminal.containsKey(newerTask))

        // When older is active and newer is terminal, keep the active one
        val mixedMap =
            linkedMapOf(
                olderTask to Task.State(Running(taskId = olderTask.id), null, Task.ViewState(url = url)),
                newerTask to Task.State(Canceled(Download), null, Task.ViewState(url = url)),
            )
        val dedupedMixed = deduplicateTasksById(mixedMap)
        assertEquals(1, dedupedMixed.size)
        assertTrue(dedupedMixed.containsKey(olderTask))
    }

    @Test
    fun `enqueueTaskUnique keeps existing active task and ignores duplicate id`() {
        val url = "https://youtube.com/watch?v=_5JH1rpEJvs"
        val activeStates =
            listOf(
                Idle,
                FetchingInfo(taskId = "t"),
                ReadyWithInfo,
                Running(taskId = "t"),
            )

        for (activeState in activeStates) {
            val map = linkedMapOf<Task, Task.State>()
            val firstTask = Task(url = url, preferences = defaultPrefs, timeCreated = 1_000L)
            val secondTask = Task(url = url, preferences = defaultPrefs, timeCreated = 2_000L)
            map[firstTask] = Task.State(activeState, null, Task.ViewState(url = url))

            var replacedCount = 0
            val inserted =
                enqueueTaskUnique(
                    map,
                    secondTask,
                    Task.State(Idle, null, Task.ViewState(url = url)),
                ) {
                    replacedCount++
                }

            assertFalse(inserted)
            assertEquals(0, replacedCount)
            assertEquals(1, map.size)
            assertTrue(map.containsKey(firstTask))
        }
    }

    @Test
    fun `enqueueTaskUnique replaces existing terminal task and invokes callback`() {
        val url = "https://youtube.com/watch?v=_5JH1rpEJvs"
        val terminalStates =
            listOf(
                Completed("/tmp/video.mp4"),
                Canceled(Download),
                Error(action = FetchInfo),
            )

        for (terminalState in terminalStates) {
            val map = linkedMapOf<Task, Task.State>()
            val oldTask = Task(url = url, preferences = defaultPrefs, timeCreated = 1_000L)
            val newTask = Task(url = url, preferences = defaultPrefs, timeCreated = 2_000L)
            map[oldTask] = Task.State(terminalState, null, Task.ViewState(url = url))

            val replaced = mutableListOf<Task>()
            val inserted =
                enqueueTaskUnique(
                    map,
                    newTask,
                    Task.State(Idle, null, Task.ViewState(url = url)),
                ) {
                    replaced.add(it)
                }

            assertTrue(inserted)
            assertEquals(listOf(oldTask), replaced)
            assertEquals(1, map.size)
            assertTrue(map.containsKey(newTask))
        }
    }

    @Test
    fun `enqueueTaskUnique preserves distinct tasks`() {
        val map = linkedMapOf<Task, Task.State>()
        val taskA =
            Task(
                url = "https://youtube.com/watch?v=_5JH1rpEJvs",
                preferences = defaultPrefs,
                timeCreated = 1_000L,
            )
        val taskB =
            Task(
                url = "https://youtube.com/watch?v=dQw4w9WgXcQ",
                preferences = defaultPrefs,
                timeCreated = 2_000L,
            )
        val taskC =
            Task(
                url = "https://youtube.com/watch?v=_5JH1rpEJvs",
                preferences = defaultPrefs.copy(extractAudio = true),
                timeCreated = 3_000L,
            )

        assertTrue(enqueueTaskUnique(map, taskA, Task.State(Idle, null, Task.ViewState())))
        assertTrue(enqueueTaskUnique(map, taskB, Task.State(Idle, null, Task.ViewState())))
        assertTrue(enqueueTaskUnique(map, taskC, Task.State(Idle, null, Task.ViewState())))
        assertEquals(3, map.size)
    }
}

package com.junkfood.seal.player

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.media.AudioManager
import android.net.Uri
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.BrightnessHigh
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.ClosedCaptionDisabled
import androidx.compose.material.icons.outlined.Comment
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.Forward10
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.RepeatOne
import androidx.compose.material.icons.outlined.Replay10
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.junkfood.seal.R
import com.junkfood.seal.ui.common.AsyncImageImpl
import com.junkfood.seal.ui.common.HapticFeedback.slightHapticFeedback
import com.junkfood.seal.ui.common.motion.SealMotion
import com.junkfood.seal.util.AUDIO_REGEX
import com.junkfood.seal.util.FileUtil
import com.junkfood.seal.util.FileUtil.getFileSize
import com.junkfood.seal.util.ToastUtil
import com.junkfood.seal.util.toDurationText
import com.junkfood.seal.util.toFileSizeText
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class GestureHudType {
    NONE,
    BRIGHTNESS,
    VOLUME,
    SEEK,
}

private data class SubtitleTrackUi(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val selected: Boolean,
)

@androidx.annotation.OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MediaPlayerScreen(
    mediaPath: String,
    title: String,
    author: String,
    thumbnailUrl: String,
    isInPipMode: Boolean,
    supportsPip: Boolean = false,
    pipCommandFlow: SharedFlow<PipAction>? = null,
    onBack: () -> Unit,
    onEnterPip: () -> Unit = {},
    onPlaybackStateForPip: (Boolean) -> Unit = {},
    onVideoAspectRatioChanged: (Int, Int) -> Unit = { _, _ -> },
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onToggleFullscreen: (Boolean) -> Unit,
    onSetSystemBarsVisible: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val configuration = LocalConfiguration.current
    val scope = rememberCoroutineScope()
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isAudioOnly = remember(mediaPath) { Regex(AUDIO_REGEX, RegexOption.IGNORE_CASE).containsMatchIn(mediaPath) }

    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }

    var danmakuItems by remember { mutableStateOf<List<DanmakuItem>>(emptyList()) }
    var danmakuConfig by remember { mutableStateOf(DanmakuConfigStore.load()) }
    var extraSubtitleConfigs by remember { mutableStateOf<List<MediaItem.SubtitleConfiguration>>(emptyList()) }

    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var currentPositionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var isLongPress2x by remember { mutableStateOf(false) }
    var preHoldSpeed by remember { mutableFloatStateOf(1.0f) }

    var controlsVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var resizeMode by remember { mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    var isRepeatOne by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var isMirrored by remember { mutableStateOf(false) }
    var backgroundPlayEnabled by remember { mutableStateOf(false) }
    var sleepTimerRemainingSec by remember { mutableIntStateOf(-1) } // -1 off, -2 end of video
    var sleepAfterCurrentVideo by remember { mutableStateOf(false) }

    var showOverflowMenu by remember { mutableStateOf(false) }
    var showSpeedMenu by remember { mutableStateOf(false) }
    var showSleepTimerMenu by remember { mutableStateOf(false) }
    var showMediaStatsDialog by remember { mutableStateOf(false) }
    var showSubtitleSheet by remember { mutableStateOf(false) }
    var showDanmakuSheet by remember { mutableStateOf(false) }

    var subtitleTracks by remember { mutableStateOf<List<SubtitleTrackUi>>(emptyList()) }
    var subtitlesEnabled by remember { mutableStateOf(true) }

    var resumeBannerText by remember { mutableStateOf<String?>(null) }

    // Double-tap seek visual feedback
    var doubleTapSeekDeltaSec by remember { mutableIntStateOf(0) }
    var doubleTapSide by remember { mutableIntStateOf(0) } // -1 left, 1 right
    var lastDoubleTapDeltaSec by remember { mutableIntStateOf(0) }
    LaunchedEffect(doubleTapSeekDeltaSec) {
        if (doubleTapSeekDeltaSec != 0) lastDoubleTapDeltaSec = doubleTapSeekDeltaSec
    }

    // Drag gesture HUD state
    var hudType by remember { mutableStateOf(GestureHudType.NONE) }
    var lastHudType by remember { mutableStateOf(GestureHudType.BRIGHTNESS) }
    LaunchedEffect(hudType) {
        if (hudType != GestureHudType.NONE) lastHudType = hudType
    }
    var hudFraction by remember { mutableFloatStateOf(0f) }
    val animatedHudFraction by
        animateFloatAsState(
            targetValue = hudFraction,
            animationSpec = SealMotion.effectsFast(),
            label = "hudFraction",
        )
    var scrubTargetMs by remember { mutableLongStateOf(0L) }
    var isScrubbing by remember { mutableStateOf(false) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    val exoPlayer = remember(mediaPath) {
        ExoPlayer.Builder(context)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                true,
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
    }

    fun buildMediaItem(extraSubs: List<MediaItem.SubtitleConfiguration>): MediaItem {
        val sidecarSubs =
            FileUtil.findSidecarSubtitlePaths(mediaPath).map { sub ->
                MediaItem.SubtitleConfiguration.Builder(Uri.fromFile(File(sub.path)))
                    .setMimeType(sub.mimeType)
                    .setLanguage(sub.language)
                    .setLabel(sub.displayName)
                    .setSelectionFlags(0)
                    .build()
            }
        return MediaItem.Builder()
            .setUri(PlayerActivity.resolveMediaUri(mediaPath))
            .setSubtitleConfigurations(sidecarSubs + extraSubs)
            .build()
    }

    // Initial player preparation + resume position
    LaunchedEffect(mediaPath) {
        val resumeMs = withContext(Dispatchers.IO) { PlaybackProgressStore.getResumePositionMs(mediaPath) }
        exoPlayer.setMediaItem(buildMediaItem(emptyList()))
        if (resumeMs > 0L) {
            exoPlayer.seekTo(resumeMs)
            val formatted = (resumeMs / 1000L).toInt().toDurationText()
            resumeBannerText = context.resources.getString(R.string.resumed_from, formatted)
        }
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true

        val danmakuPath = withContext(Dispatchers.IO) { FileUtil.findSidecarDanmakuPath(mediaPath) }
        if (danmakuPath != null) {
            danmakuItems =
                withContext(Dispatchers.IO) {
                    runCatching { File(danmakuPath).inputStream().use { DanmakuParser.parseXml(it) } }
                        .getOrDefault(emptyList())
                }
        }
    }

    LaunchedEffect(resumeBannerText) {
        if (resumeBannerText != null) {
            delay(3_000)
            resumeBannerText = null
        }
    }

    // Player listener & position polling
    DisposableEffect(exoPlayer) {
        val listener =
            object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                    onToggleKeepScreenOn(playing)
                    onPlaybackStateForPip(playing)
                }

                override fun onVideoSizeChanged(videoSize: VideoSize) {
                    if (videoSize.width > 0 && videoSize.height > 0) {
                        onVideoAspectRatioChanged(videoSize.width, videoSize.height)
                    }
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    isBuffering = playbackState == Player.STATE_BUFFERING
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                    if (playbackState == Player.STATE_ENDED) {
                        PlaybackProgressStore.saveProgress(mediaPath, durationMs, durationMs)
                        if (sleepAfterCurrentVideo) {
                            sleepAfterCurrentVideo = false
                            exoPlayer.pause()
                        }
                        controlsVisible = true
                    }
                }

                override fun onTracksChanged(tracks: Tracks) {
                    val list = mutableListOf<SubtitleTrackUi>()
                    var anySelected = false
                    tracks.groups.forEachIndexed { groupIdx, group ->
                        if (group.type == C.TRACK_TYPE_TEXT) {
                            for (trackIdx in 0 until group.length) {
                                val format = group.getTrackFormat(trackIdx)
                                val label =
                                    listOfNotNull(
                                            format.label?.takeIf { it.isNotBlank() },
                                            format.language?.takeIf { it.isNotBlank() },
                                        )
                                        .joinToString(" · ")
                                        .ifBlank {
                                            context.resources.getString(R.string.subtitles) +
                                                " #${list.size + 1}"
                                        }
                                val selected = group.isTrackSelected(trackIdx)
                                if (selected) anySelected = true
                                list.add(
                                    SubtitleTrackUi(
                                        groupIndex = groupIdx,
                                        trackIndex = trackIdx,
                                        label = label,
                                        selected = selected,
                                    )
                                )
                            }
                        }
                    }
                    subtitleTracks = list
                    val textDisabled =
                        exoPlayer.trackSelectionParameters.disabledTrackTypes.contains(
                            C.TRACK_TYPE_TEXT
                        )
                    subtitlesEnabled = !textDisabled && (anySelected || list.isNotEmpty())
                }
            }
        exoPlayer.addListener(listener)

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    PlaybackProgressStore.saveProgress(
                        mediaPath,
                        exoPlayer.currentPosition,
                        exoPlayer.duration,
                    )
                    if (!isInPipMode && !backgroundPlayEnabled) {
                        exoPlayer.pause()
                    }
                }
                Lifecycle.Event.ON_STOP -> {
                    PlaybackProgressStore.saveProgress(
                        mediaPath,
                        exoPlayer.currentPosition,
                        exoPlayer.duration,
                    )
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

        onDispose {
            PlaybackProgressStore.saveProgress(
                mediaPath,
                exoPlayer.currentPosition,
                exoPlayer.duration,
            )
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            exoPlayer.removeListener(listener)
            onToggleKeepScreenOn(false)
            exoPlayer.release()
        }
    }

    // Periodic UI position & progress persistence
    LaunchedEffect(exoPlayer) {
        var tick = 0
        while (true) {
            if (!isScrubbing) {
                currentPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            }
            durationMs = exoPlayer.duration.coerceAtLeast(0L)
            if (isPlaying && tick % 6 == 0 && durationMs > 0L) {
                PlaybackProgressStore.saveProgress(mediaPath, currentPositionMs, durationMs)
            }
            tick++
            delay(500)
        }
    }

    // Auto-hide controls after 3.5s while playing
    LaunchedEffect(controlsVisible, isPlaying, showOverflowMenu, showSubtitleSheet, showDanmakuSheet, isScrubbing) {
        onSetSystemBarsVisible(controlsVisible && !isInPipMode)
        if (controlsVisible && isPlaying && !showOverflowMenu && !showSubtitleSheet && !showDanmakuSheet && !isScrubbing) {
            delay(3_500)
            controlsVisible = false
        }
    }

    // Handle PiP RemoteAction commands
    LaunchedEffect(pipCommandFlow, exoPlayer) {
        pipCommandFlow?.collect { action ->
            when (action) {
                PipAction.PLAY_PAUSE -> {
                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                }
                PipAction.REWIND -> {
                    val target = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                    exoPlayer.seekTo(target)
                    currentPositionMs = target
                }
                PipAction.FORWARD -> {
                    val dur = exoPlayer.duration.coerceAtLeast(0L)
                    val target =
                        if (dur > 0L) (exoPlayer.currentPosition + 10_000L).coerceAtMost(dur)
                        else exoPlayer.currentPosition + 10_000L
                    exoPlayer.seekTo(target)
                    currentPositionMs = target
                }
            }
        }
    }

    // Sleep timer countdown
    LaunchedEffect(sleepTimerRemainingSec) {
        if (sleepTimerRemainingSec > 0) {
            delay(1_000)
            if (sleepTimerRemainingSec == 1) {
                sleepTimerRemainingSec = -1
                exoPlayer.pause()
            } else {
                sleepTimerRemainingSec -= 1
            }
        }
    }

    // Clear double tap feedback
    LaunchedEffect(doubleTapSeekDeltaSec, doubleTapSide) {
        if (doubleTapSide != 0) {
            delay(850)
            doubleTapSide = 0
            doubleTapSeekDeltaSec = 0
        }
    }

    val danmakuPickerLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let {
                scope.launch(Dispatchers.IO) {
                    val parsed =
                        runCatching {
                                context.contentResolver.openInputStream(it)?.use { stream ->
                                    DanmakuParser.parseXml(stream)
                                }
                            }
                            .getOrNull()
                            .orEmpty()
                    withContext(Dispatchers.Main) {
                        if (parsed.isNotEmpty()) {
                            danmakuItems = parsed
                            danmakuConfig = danmakuConfig.copy(enabled = true)
                            DanmakuConfigStore.save(danmakuConfig)
                        } else {
                            ToastUtil.makeToast(R.string.no_danmaku_loaded)
                        }
                    }
                }
            }
        }

    val subtitlePickerLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let {
                val name = it.lastPathSegment?.substringAfterLast('/') ?: "Subtitle"
                val mimeType =
                    when {
                        name.endsWith(".vtt", true) -> "text/vtt"
                        name.endsWith(".ass", true) || name.endsWith(".ssa", true) -> "text/x-ssa"
                        name.endsWith(".ttml", true) -> "application/ttml+xml"
                        else -> "application/x-subrip"
                    }
                val newSub =
                    MediaItem.SubtitleConfiguration.Builder(it)
                        .setMimeType(mimeType)
                        .setLabel(name)
                        .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                        .build()
                val updatedSubs = extraSubtitleConfigs + newSub
                extraSubtitleConfigs = updatedSubs
                val pos = exoPlayer.currentPosition
                val wasPlaying = exoPlayer.isPlaying
                exoPlayer.setMediaItem(buildMediaItem(updatedSubs), pos)
                exoPlayer.prepare()
                exoPlayer.playWhenReady = wasPlaying
            }
        }

    Box(
        modifier =
            Modifier.fillMaxSize()
                .background(Color.Black)
                .onSizeChanged { containerSize = it }
    ) {
        // Video surface
        if (isAudioOnly) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                if (thumbnailUrl.isNotBlank()) {
                    AsyncImageImpl(
                        model = thumbnailUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(220.dp).clip(RoundedCornerShape(24.dp)),
                    )
                } else {
                    Surface(
                        modifier = Modifier.size(160.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.MusicNote,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }

        AndroidView(
            modifier =
                Modifier.fillMaxSize().graphicsLayer {
                    scaleX = if (isMirrored) -1f else 1f
                },
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    layoutParams =
                        ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                    player = exoPlayer
                }
            },
            update = { playerView ->
                playerView.resizeMode = resizeMode
                if (playerView.player !== exoPlayer) {
                    playerView.player = exoPlayer
                }
            },
        )

        // Danmaku overlay
        DanmakuOverlay(
            items = danmakuItems,
            positionProvider = { exoPlayer.currentPosition.coerceAtLeast(0L) },
            isPlaying = isPlaying,
            playbackSpeed = playbackSpeed,
            config = danmakuConfig,
            modifier = Modifier.fillMaxSize(),
        )

        // Gesture detection layer
        if (!isInPipMode) {
            Box(
                modifier =
                    Modifier.fillMaxSize()
                        .pointerInput(isLocked) {
                            detectTapGestures(
                                onTap = { controlsVisible = !controlsVisible },
                                onDoubleTap = { offset ->
                                    if (isLocked || containerSize.width <= 0) return@detectTapGestures
                                    view.slightHapticFeedback()
                                    val third = containerSize.width / 3f
                                    val prevSide = doubleTapSide
                                    when {
                                        offset.x < third -> {
                                            val newPos = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                                            exoPlayer.seekTo(newPos)
                                            currentPositionMs = newPos
                                            doubleTapSide = -1
                                            doubleTapSeekDeltaSec =
                                                if (prevSide == -1) doubleTapSeekDeltaSec - 10 else -10
                                        }
                                        offset.x > third * 2f -> {
                                            val dur = exoPlayer.duration.coerceAtLeast(0L)
                                            val newPos =
                                                if (dur > 0L) (exoPlayer.currentPosition + 10_000L).coerceAtMost(dur)
                                                else exoPlayer.currentPosition + 10_000L
                                            exoPlayer.seekTo(newPos)
                                            currentPositionMs = newPos
                                            doubleTapSide = 1
                                            doubleTapSeekDeltaSec =
                                                if (prevSide == 1) doubleTapSeekDeltaSec + 10 else 10
                                        }
                                        else -> {
                                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                        }
                                    }
                                },
                                onLongPress = {
                                    if (isLocked || !exoPlayer.isPlaying) return@detectTapGestures
                                    view.slightHapticFeedback()
                                    preHoldSpeed = playbackSpeed
                                    playbackSpeed = 2.0f
                                    exoPlayer.setPlaybackSpeed(2.0f)
                                    isLongPress2x = true
                                },
                                onPress = {
                                    tryAwaitRelease()
                                    if (isLongPress2x) {
                                        playbackSpeed = preHoldSpeed
                                        exoPlayer.setPlaybackSpeed(preHoldSpeed)
                                        isLongPress2x = false
                                    }
                                },
                            )
                        }
                        .pointerInput(isLocked, containerSize) {
                            if (isLocked) return@pointerInput
                            var mode = GestureHudType.NONE
                            var startBrightness = 0.5f
                            var startVolume = 0f
                            var startPosMs = 0L
                            var totalDragX = 0f
                            var totalDragY = 0f

                            detectDragGestures(
                                onDragStart = { startOffset ->
                                    mode = GestureHudType.NONE
                                    totalDragX = 0f
                                    totalDragY = 0f
                                    val activity = context as? Activity
                                    val currentBright =
                                        activity?.window?.attributes?.screenBrightness
                                            ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                                    startBrightness =
                                        if (currentBright < 0f) 0.5f else currentBright.coerceIn(0.01f, 1f)
                                    startVolume =
                                        audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() /
                                            maxVolume.toFloat()
                                    startPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                                    if (startOffset.x < containerSize.width * 0.5f) {
                                        // Candidate for brightness
                                    }
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    totalDragX += dragAmount.x
                                    totalDragY += dragAmount.y
                                    val w = containerSize.width.coerceAtLeast(1).toFloat()
                                    val h = containerSize.height.coerceAtLeast(1).toFloat()

                                    if (mode == GestureHudType.NONE && (abs(totalDragX) > 24f || abs(totalDragY) > 24f)) {
                                        mode =
                                            if (abs(totalDragX) > abs(totalDragY)) {
                                                GestureHudType.SEEK
                                            } else if (change.position.x < w * 0.5f) {
                                                GestureHudType.BRIGHTNESS
                                            } else {
                                                GestureHudType.VOLUME
                                            }
                                    }

                                    when (mode) {
                                        GestureHudType.BRIGHTNESS -> {
                                            val delta = -totalDragY / (h * 0.65f)
                                            val target = (startBrightness + delta).coerceIn(0.01f, 1.0f)
                                            (context as? Activity)?.window?.let { win ->
                                                val lp = win.attributes
                                                lp.screenBrightness = target
                                                win.attributes = lp
                                            }
                                            hudType = GestureHudType.BRIGHTNESS
                                            hudFraction = target
                                        }
                                        GestureHudType.VOLUME -> {
                                            val delta = -totalDragY / (h * 0.65f)
                                            val target = (startVolume + delta).coerceIn(0f, 1f)
                                            val volIndex = (target * maxVolume).roundToInt().coerceIn(0, maxVolume)
                                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, volIndex, 0)
                                            hudType = GestureHudType.VOLUME
                                            hudFraction = target
                                        }
                                        GestureHudType.SEEK -> {
                                            val dur = exoPlayer.duration.coerceAtLeast(0L)
                                            if (dur > 0L) {
                                                val deltaMs = ((totalDragX / w) * 90_000f).toLong()
                                                scrubTargetMs = (startPosMs + deltaMs).coerceIn(0L, dur)
                                                isScrubbing = true
                                                currentPositionMs = scrubTargetMs
                                                hudType = GestureHudType.SEEK
                                                hudFraction = (scrubTargetMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                                            }
                                        }
                                        GestureHudType.NONE -> {}
                                    }
                                },
                                onDragEnd = {
                                    if (mode == GestureHudType.SEEK && isScrubbing) {
                                        exoPlayer.seekTo(scrubTargetMs)
                                    }
                                    isScrubbing = false
                                    hudType = GestureHudType.NONE
                                    mode = GestureHudType.NONE
                                },
                                onDragCancel = {
                                    isScrubbing = false
                                    hudType = GestureHudType.NONE
                                    mode = GestureHudType.NONE
                                },
                            )
                        }
            )
        }

        // Double-tap visual indicators (left & right)
        AnimatedVisibility(
            visible = doubleTapSide < 0,
            enter =
                fadeIn(SealMotion.effectsFast()) +
                    scaleIn(SealMotion.spatialFast(), initialScale = 0.85f),
            exit =
                fadeOut(SealMotion.effectsFast()) +
                    scaleOut(SealMotion.spatialFast(), targetScale = 0.9f),
            modifier = Modifier.fillMaxHeight().fillMaxWidth(0.4f).align(Alignment.CenterStart),
        ) {
            Box(
                modifier =
                    Modifier.fillMaxSize()
                        .background(
                            Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(topEnd = 180.dp, bottomEnd = 180.dp),
                        ),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.Replay10,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(36.dp),
                    )
                    Text(
                        text = "${lastDoubleTapDeltaSec}s",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = doubleTapSide > 0,
            enter =
                fadeIn(SealMotion.effectsFast()) +
                    scaleIn(SealMotion.spatialFast(), initialScale = 0.85f),
            exit =
                fadeOut(SealMotion.effectsFast()) +
                    scaleOut(SealMotion.spatialFast(), targetScale = 0.9f),
            modifier = Modifier.fillMaxHeight().fillMaxWidth(0.4f).align(Alignment.CenterEnd),
        ) {
            Box(
                modifier =
                    Modifier.fillMaxSize()
                        .background(
                            Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(topStart = 180.dp, bottomStart = 180.dp),
                        ),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.Forward10,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(36.dp),
                    )
                    Text(
                        text = "+${lastDoubleTapDeltaSec}s",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        // 2x Hold Pill
        AnimatedVisibility(
            visible = isLongPress2x,
            enter =
                fadeIn(SealMotion.effectsFast()) +
                    scaleIn(SealMotion.spatialFast(), initialScale = 0.92f) +
                    slideInVertically(SealMotion.spatialFast()) { -it / 2 },
            exit =
                fadeOut(SealMotion.effectsFast()) +
                    scaleOut(SealMotion.spatialFast(), targetScale = 0.94f) +
                    slideOutVertically(SealMotion.spatialFast()) { -it / 2 },
            modifier = Modifier.align(Alignment.TopCenter).systemBarsPadding().padding(top = 16.dp),
        ) {
            Surface(color = Color.Black.copy(alpha = 0.72f), shape = CircleShape) {
                Text(
                    text = "2.0x »",
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        }

        // Resume banner pill
        AnimatedVisibility(
            visible = resumeBannerText != null && !isLongPress2x,
            enter =
                fadeIn(SealMotion.effectsDefault()) +
                    scaleIn(SealMotion.spatialFast(), initialScale = 0.92f) +
                    slideInVertically(SealMotion.spatialFast()) { it / 2 },
            exit =
                fadeOut(SealMotion.effectsFast()) +
                    scaleOut(SealMotion.spatialFast(), targetScale = 0.94f) +
                    slideOutVertically(SealMotion.spatialFast()) { it / 2 },
            modifier =
                Modifier.align(Alignment.BottomStart)
                    .systemBarsPadding()
                    .padding(start = 20.dp, bottom = 84.dp),
        ) {
            Surface(color = Color.Black.copy(alpha = 0.72f), shape = RoundedCornerShape(12.dp)) {
                Text(
                    text = resumeBannerText.orEmpty(),
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }

        // Gesture HUD (Brightness / Volume / Seek)
        AnimatedVisibility(
            visible = hudType != GestureHudType.NONE,
            enter = SealMotion.expressiveFadeScaleEnter(0.9f),
            exit = SealMotion.expressiveFadeScaleExit(0.92f),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.76f),
                shape = RoundedCornerShape(16.dp),
            ) {
                when (lastHudType) {
                    GestureHudType.BRIGHTNESS,
                    GestureHudType.VOLUME -> {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector =
                                    if (lastHudType == GestureHudType.BRIGHTNESS)
                                        Icons.Outlined.BrightnessHigh
                                    else Icons.AutoMirrored.Outlined.VolumeUp,
                                contentDescription = null,
                                tint = Color.White,
                            )
                            LinearProgressIndicator(
                                progress = { animatedHudFraction },
                                modifier = Modifier.width(120.dp),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = Color.White.copy(alpha = 0.25f),
                            )
                            Text(
                                text = "${(hudFraction * 100).roundToInt()}%",
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                    GestureHudType.SEEK -> {
                        Column(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            val targetText = (scrubTargetMs / 1000L).toInt().toDurationText()
                            val durText = (durationMs / 1000L).toInt().toDurationText()
                            Text(
                                text = "$targetText / $durText",
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { animatedHudFraction },
                                modifier = Modifier.width(160.dp),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = Color.White.copy(alpha = 0.25f),
                            )
                        }
                    }
                    GestureHudType.NONE -> {}
                }
            }
        }

        // Buffering indicator
        AnimatedVisibility(
            visible = isBuffering && hudType == GestureHudType.NONE,
            enter = SealMotion.expressiveFadeScaleEnter(0.85f),
            exit = SealMotion.expressiveFadeScaleExit(0.85f),
            modifier = Modifier.align(Alignment.Center),
        ) {
            ContainedLoadingIndicator()
        }

        // Controls overlay
        AnimatedVisibility(
            visible = controlsVisible && !isInPipMode,
            enter = fadeIn(SealMotion.effectsDefault()),
            exit = fadeOut(SealMotion.effectsFast()),
            modifier = Modifier.fillMaxSize(),
        ) {
            if (isLocked) {
                Box(modifier = Modifier.fillMaxSize().systemBarsPadding().padding(16.dp)) {
                    IconButton(
                        onClick = { isLocked = false },
                        modifier =
                            Modifier.align(Alignment.CenterStart)
                                .background(Color.Black.copy(alpha = 0.6f), CircleShape),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = stringResource(R.string.unlock_screen),
                            tint = Color.White,
                        )
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Top bar scrim + actions
                    Row(
                        modifier =
                            Modifier.fillMaxWidth()
                                .align(Alignment.TopCenter)
                                .animateEnterExit(
                                    enter =
                                        slideInVertically(SealMotion.spatialDefault()) { -it / 3 },
                                    exit =
                                        slideOutVertically(SealMotion.spatialFast()) { -it / 3 },
                                )
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent)
                                    )
                                )
                                .systemBarsPadding()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.back),
                                tint = Color.White,
                            )
                        }
                        Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                            Text(
                                text = title,
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (author.isNotBlank() && author != "null") {
                                Text(
                                    text = author,
                                    color = Color.White.copy(alpha = 0.78f),
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        // Danmaku quick toggle
                        IconButton(
                            onClick = {
                                if (danmakuItems.isEmpty()) {
                                    showDanmakuSheet = true
                                } else {
                                    danmakuConfig =
                                        danmakuConfig.copy(enabled = !danmakuConfig.enabled)
                                    DanmakuConfigStore.save(danmakuConfig)
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Comment,
                                contentDescription = stringResource(R.string.danmaku),
                                tint =
                                    if (danmakuItems.isNotEmpty() && danmakuConfig.enabled)
                                        MaterialTheme.colorScheme.primary
                                    else Color.White.copy(alpha = 0.7f),
                            )
                        }

                        // Subtitles picker
                        IconButton(onClick = { showSubtitleSheet = true }) {
                            Icon(
                                imageVector =
                                    if (subtitlesEnabled && subtitleTracks.isNotEmpty())
                                        Icons.Outlined.ClosedCaption
                                    else Icons.Outlined.ClosedCaptionDisabled,
                                contentDescription = stringResource(R.string.subtitles),
                                tint =
                                    if (subtitlesEnabled && subtitleTracks.isNotEmpty())
                                        MaterialTheme.colorScheme.primary
                                    else Color.White,
                            )
                        }

                        // Picture-in-Picture button
                        if (supportsPip) {
                            IconButton(onClick = onEnterPip) {
                                Icon(
                                    imageVector = Icons.Outlined.PictureInPictureAlt,
                                    contentDescription = stringResource(R.string.pip_mode),
                                    tint = Color.White,
                                )
                            }
                        }

                        // Three-dot overflow menu
                        Box {
                            IconButton(onClick = { showOverflowMenu = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreVert,
                                    contentDescription = stringResource(R.string.show_more_actions),
                                    tint = Color.White,
                                )
                            }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false },
                            ) {
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(Icons.AutoMirrored.Outlined.OpenInNew, null)
                                    },
                                    text = { Text(stringResource(R.string.open_in_external_player)) },
                                    onClick = {
                                        showOverflowMenu = false
                                        PlaybackProgressStore.saveProgress(
                                            mediaPath,
                                            exoPlayer.currentPosition,
                                            exoPlayer.duration,
                                        )
                                        exoPlayer.pause()
                                        FileUtil.openFile(mediaPath) {
                                            ToastUtil.makeToast(R.string.file_unavailable)
                                        }
                                    },
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Outlined.Speed, null) },
                                    text = {
                                        Text("${stringResource(R.string.playback_speed)} (${playbackSpeed}x)")
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        showSpeedMenu = true
                                    },
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Outlined.Tune, null) },
                                    text = { Text(stringResource(R.string.danmaku_settings)) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showDanmakuSheet = true
                                    },
                                )
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            if (isRepeatOne) Icons.Outlined.RepeatOne
                                            else Icons.Outlined.Repeat,
                                            null,
                                        )
                                    },
                                    text = {
                                        Text(
                                            stringResource(R.string.repeat_one) +
                                                if (isRepeatOne) " ✓" else ""
                                        )
                                    },
                                    onClick = {
                                        isRepeatOne = !isRepeatOne
                                        exoPlayer.repeatMode =
                                            if (isRepeatOne) Player.REPEAT_MODE_ONE
                                            else Player.REPEAT_MODE_OFF
                                        showOverflowMenu = false
                                    },
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Outlined.Timer, null) },
                                    text = {
                                        val timerSuffix =
                                            when {
                                                sleepAfterCurrentVideo ->
                                                    " (${stringResource(R.string.sleep_timer_end_of_video)})"
                                                sleepTimerRemainingSec > 0 ->
                                                    " (${sleepTimerRemainingSec.toDurationText()})"
                                                else -> ""
                                            }
                                        Text("${stringResource(R.string.sleep_timer)}$timerSuffix")
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        showSleepTimerMenu = true
                                    },
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Outlined.Headphones, null) },
                                    text = {
                                        Text(
                                            stringResource(R.string.background_play) +
                                                if (backgroundPlayEnabled) " ✓" else ""
                                        )
                                    },
                                    onClick = {
                                        backgroundPlayEnabled = !backgroundPlayEnabled
                                        showOverflowMenu = false
                                    },
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Outlined.Flip, null) },
                                    text = {
                                        Text(
                                            stringResource(R.string.mirror_video) +
                                                if (isMirrored) " ✓" else ""
                                        )
                                    },
                                    onClick = {
                                        isMirrored = !isMirrored
                                        showOverflowMenu = false
                                    },
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Outlined.Info, null) },
                                    text = { Text(stringResource(R.string.media_stats)) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showMediaStatsDialog = true
                                    },
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Outlined.AspectRatio, null) },
                                    text = {
                                        val modeLabel =
                                            when (resizeMode) {
                                                AspectRatioFrameLayout.RESIZE_MODE_ZOOM ->
                                                    stringResource(R.string.aspect_ratio_zoom)
                                                AspectRatioFrameLayout.RESIZE_MODE_FILL ->
                                                    stringResource(R.string.aspect_ratio_fill)
                                                else -> stringResource(R.string.aspect_ratio_fit)
                                            }
                                        Text(modeLabel)
                                    },
                                    onClick = {
                                        resizeMode =
                                            when (resizeMode) {
                                                AspectRatioFrameLayout.RESIZE_MODE_FIT ->
                                                    AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                                AspectRatioFrameLayout.RESIZE_MODE_ZOOM ->
                                                    AspectRatioFrameLayout.RESIZE_MODE_FILL
                                                else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                                            }
                                        showOverflowMenu = false
                                    },
                                )
                            }

                            DropdownMenu(
                                expanded = showSpeedMenu,
                                onDismissRequest = { showSpeedMenu = false },
                            ) {
                                listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "${speed}x",
                                                fontWeight =
                                                    if (playbackSpeed == speed) FontWeight.Bold
                                                    else FontWeight.Normal,
                                            )
                                        },
                                        onClick = {
                                            playbackSpeed = speed
                                            exoPlayer.setPlaybackSpeed(speed)
                                            showSpeedMenu = false
                                        },
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = showSleepTimerMenu,
                                onDismissRequest = { showSleepTimerMenu = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.sleep_timer_off)) },
                                    onClick = {
                                        sleepTimerRemainingSec = -1
                                        sleepAfterCurrentVideo = false
                                        showSleepTimerMenu = false
                                    },
                                )
                                listOf(15, 30, 45, 60).forEach { mins ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(stringResource(R.string.sleep_timer_minutes, mins))
                                        },
                                        onClick = {
                                            sleepAfterCurrentVideo = false
                                            sleepTimerRemainingSec = mins * 60
                                            showSleepTimerMenu = false
                                        },
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.sleep_timer_end_of_video)) },
                                    onClick = {
                                        sleepTimerRemainingSec = -1
                                        sleepAfterCurrentVideo = true
                                        showSleepTimerMenu = false
                                    },
                                )
                            }
                        }
                    }

                    // Center transport controls
                    Row(
                        modifier =
                            Modifier.align(Alignment.Center)
                                .animateEnterExit(
                                    enter =
                                        scaleIn(
                                            SealMotion.spatialDefault(),
                                            initialScale = 0.9f,
                                        ),
                                    exit =
                                        scaleOut(
                                            SealMotion.spatialFast(),
                                            targetScale = 0.92f,
                                        ),
                                ),
                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = {
                                val target = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                                exoPlayer.seekTo(target)
                                currentPositionMs = target
                            },
                            modifier =
                                Modifier.size(52.dp)
                                    .background(Color.Black.copy(alpha = 0.45f), CircleShape),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Replay10,
                                contentDescription = "-10s",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp),
                            )
                        }

                        IconButton(
                            onClick = {
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            },
                            modifier =
                                Modifier.size(68.dp)
                                    .background(Color.Black.copy(alpha = 0.55f), CircleShape),
                        ) {
                            AnimatedContent(
                                targetState = isPlaying,
                                transitionSpec = { SealMotion.expressiveIconTransform() },
                                label = "playPauseIcon",
                            ) { playing ->
                                Icon(
                                    imageVector =
                                        if (playing) Icons.Outlined.Pause
                                        else Icons.Outlined.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(40.dp),
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                val dur = exoPlayer.duration.coerceAtLeast(0L)
                                val target =
                                    if (dur > 0L) (exoPlayer.currentPosition + 10_000L).coerceAtMost(dur)
                                    else exoPlayer.currentPosition + 10_000L
                                exoPlayer.seekTo(target)
                                currentPositionMs = target
                            },
                            modifier =
                                Modifier.size(52.dp)
                                    .background(Color.Black.copy(alpha = 0.45f), CircleShape),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Forward10,
                                contentDescription = "+10s",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }

                    // Bottom scrub bar & controls
                    Column(
                        modifier =
                            Modifier.fillMaxWidth()
                                .align(Alignment.BottomCenter)
                                .animateEnterExit(
                                    enter =
                                        slideInVertically(SealMotion.spatialDefault()) { it / 3 },
                                    exit =
                                        slideOutVertically(SealMotion.spatialFast()) { it / 3 },
                                )
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
                                    )
                                )
                                .systemBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        val sliderMax = durationMs.coerceAtLeast(1L).toFloat()
                        Slider(
                            value = currentPositionMs.coerceIn(0L, durationMs.coerceAtLeast(1L)).toFloat(),
                            onValueChange = { value ->
                                isScrubbing = true
                                currentPositionMs = value.toLong()
                            },
                            onValueChangeFinished = {
                                exoPlayer.seekTo(currentPositionMs)
                                isScrubbing = false
                            },
                            valueRange = 0f..sliderMax,
                            colors =
                                SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.35f),
                                ),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val posText = (currentPositionMs / 1000L).toInt().toDurationText()
                            val durText = (durationMs / 1000L).toInt().toDurationText()
                            Text(
                                text = "$posText / $durText",
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                            )
                            Spacer(Modifier.width(8.dp))
                            TextButton(
                                onClick = {
                                    val dur = exoPlayer.duration.coerceAtLeast(0L)
                                    val target =
                                        if (dur > 0L) (exoPlayer.currentPosition + 85_000L).coerceAtMost(dur)
                                        else exoPlayer.currentPosition + 85_000L
                                    exoPlayer.seekTo(target)
                                    currentPositionMs = target
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.skip_intro),
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            IconButton(
                                onClick = {
                                    isMuted = !isMuted
                                    exoPlayer.volume = if (isMuted) 0f else 1f
                                }
                            ) {
                                Icon(
                                    imageVector =
                                        if (isMuted) Icons.AutoMirrored.Outlined.VolumeOff
                                        else Icons.AutoMirrored.Outlined.VolumeUp,
                                    contentDescription = null,
                                    tint = if (isMuted) MaterialTheme.colorScheme.primary else Color.White,
                                )
                            }
                            IconButton(onClick = { isLocked = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.LockOpen,
                                    contentDescription = stringResource(R.string.screen_locked),
                                    tint = Color.White,
                                )
                            }
                            IconButton(onClick = { onToggleFullscreen(!isLandscape) }) {
                                Icon(
                                    imageVector =
                                        if (isLandscape) Icons.Outlined.FullscreenExit
                                        else Icons.Outlined.Fullscreen,
                                    contentDescription = null,
                                    tint = Color.White,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Subtitle selection bottom sheet
    if (showSubtitleSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            sheetState = sheetState,
            onDismissRequest = { showSubtitleSheet = false },
        ) {
            Column(
                modifier =
                    Modifier.fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 24.dp)
                        .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = stringResource(R.string.subtitles),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = !subtitlesEnabled || subtitleTracks.none { it.selected },
                        onClick = {
                            exoPlayer.trackSelectionParameters =
                                exoPlayer.trackSelectionParameters
                                    .buildUpon()
                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                    .build()
                            subtitlesEnabled = false
                            showSubtitleSheet = false
                        },
                    )
                    Text(
                        text = stringResource(R.string.subtitles_off),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                subtitleTracks.forEach { track ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = subtitlesEnabled && track.selected,
                            onClick = {
                                val trackGroup =
                                    exoPlayer.currentTracks.groups
                                        .getOrNull(track.groupIndex)
                                        ?.mediaTrackGroup
                                if (trackGroup != null) {
                                    exoPlayer.trackSelectionParameters =
                                        exoPlayer.trackSelectionParameters
                                            .buildUpon()
                                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                            .setOverrideForType(
                                                TrackSelectionOverride(
                                                    trackGroup,
                                                    track.trackIndex,
                                                )
                                            )
                                            .build()
                                    subtitlesEnabled = true
                                }
                                showSubtitleSheet = false
                            },
                        )
                        Text(
                            text = track.label,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                FilledTonalButton(
                    onClick = {
                        showSubtitleSheet = false
                        subtitlePickerLauncher.launch(arrayOf("*/*"))
                    },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Icon(Icons.Outlined.Subtitles, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.load_subtitle_file))
                }
            }
        }
    }

    // Danmaku settings bottom sheet
    if (showDanmakuSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            sheetState = sheetState,
            onDismissRequest = { showDanmakuSheet = false },
        ) {
            Column(
                modifier =
                    Modifier.fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 24.dp)
                        .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.danmaku_settings),
                    style = MaterialTheme.typography.titleLarge,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${stringResource(R.string.danmaku)} (${danmakuItems.size})",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = danmakuConfig.enabled,
                        onCheckedChange = { enabled ->
                            danmakuConfig = danmakuConfig.copy(enabled = enabled)
                            DanmakuConfigStore.save(danmakuConfig)
                        },
                    )
                }

                Column {
                    Text(
                        text =
                            "${stringResource(R.string.danmaku_opacity)}: ${(danmakuConfig.opacity * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Slider(
                        value = danmakuConfig.opacity,
                        onValueChange = {
                            danmakuConfig = danmakuConfig.copy(opacity = it)
                            DanmakuConfigStore.save(danmakuConfig)
                        },
                        valueRange = 0.2f..1.0f,
                    )
                }

                Column {
                    Text(
                        text =
                            "${stringResource(R.string.danmaku_speed)}: ${"%.1f".format(danmakuConfig.speedMultiplier)}x",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Slider(
                        value = danmakuConfig.speedMultiplier,
                        onValueChange = {
                            danmakuConfig = danmakuConfig.copy(speedMultiplier = it)
                            DanmakuConfigStore.save(danmakuConfig)
                        },
                        valueRange = 0.5f..2.0f,
                    )
                }

                Column {
                    Text(
                        text =
                            "${stringResource(R.string.danmaku_size)}: ${(danmakuConfig.textScale * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Slider(
                        value = danmakuConfig.textScale,
                        onValueChange = {
                            danmakuConfig = danmakuConfig.copy(textScale = it)
                            DanmakuConfigStore.save(danmakuConfig)
                        },
                        valueRange = 0.6f..1.6f,
                    )
                }

                Column {
                    Text(
                        text =
                            "${stringResource(R.string.danmaku_area)}: ${(danmakuConfig.maxAreaFraction * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Slider(
                        value = danmakuConfig.maxAreaFraction,
                        onValueChange = {
                            danmakuConfig = danmakuConfig.copy(maxAreaFraction = it)
                            DanmakuConfigStore.save(danmakuConfig)
                        },
                        valueRange = 0.25f..1.0f,
                    )
                }

                FilledTonalButton(
                    onClick = {
                        danmakuPickerLauncher.launch(arrayOf("text/xml", "application/xml", "*/*"))
                    },
                    modifier = Modifier.widthIn(min = 180.dp),
                ) {
                    Icon(Icons.Outlined.FileOpen, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.load_danmaku_file))
                }
            }
        }
    }

    if (showMediaStatsDialog) {
        val videoFormat = exoPlayer.videoFormat
        val audioFormat = exoPlayer.audioFormat
        val fileSizeBytes = remember(mediaPath) { mediaPath.getFileSize() }
        val fileSize = fileSizeBytes.toFileSizeText()
        val resolution =
            if (videoFormat != null && videoFormat.width > 0 && videoFormat.height > 0) {
                "${videoFormat.width}x${videoFormat.height}"
            } else {
                "-"
            }
        val vCodec = videoFormat?.sampleMimeType ?: "-"
        val aCodec = audioFormat?.sampleMimeType ?: "-"
        val durText = (durationMs / 1000L).toInt().toDurationText()
        AlertDialog(
            onDismissRequest = { showMediaStatsDialog = false },
            icon = { Icon(Icons.Outlined.Info, null) },
            title = { Text(stringResource(R.string.media_stats)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(title, style = MaterialTheme.typography.titleSmall)
                    Text("${stringResource(R.string.video)}: $resolution · $vCodec")
                    Text("${stringResource(R.string.audio)}: $aCodec")
                    Text("${stringResource(R.string.media_info)}: $fileSize · $durText")
                    Text("${stringResource(R.string.danmaku)}: ${danmakuItems.size}")
                    Text("${stringResource(R.string.subtitles)}: ${subtitleTracks.size}")
                }
            },
            confirmButton = {
                TextButton(onClick = { showMediaStatsDialog = false }) {
                    Text(stringResource(R.string.got_it))
                }
            },
        )
    }
}

package com.junkfood.seal.player

import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.junkfood.seal.R
import com.junkfood.seal.ui.theme.SealTheme
import kotlinx.coroutines.flow.MutableSharedFlow

enum class PipAction {
    PLAY_PAUSE,
    REWIND,
    FORWARD,
}

class PlayerActivity : ComponentActivity() {

    private var isInPipMode by mutableStateOf(false)
    private var isPlayingForPip by mutableStateOf(false)
    private var videoAspectRatio: Rational = Rational(16, 9)
    private val pipCommandFlow = MutableSharedFlow<PipAction>(extraBufferCapacity = 8)

    private val pipReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                when (intent?.action) {
                    ACTION_PIP_PLAY_PAUSE -> pipCommandFlow.tryEmit(PipAction.PLAY_PAUSE)
                    ACTION_PIP_REWIND -> pipCommandFlow.tryEmit(PipAction.REWIND)
                    ACTION_PIP_FORWARD -> pipCommandFlow.tryEmit(PipAction.FORWARD)
                }
            }
        }

    private val supportsPip: Boolean
        get() =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val mediaPath = intent.getStringExtra(EXTRA_MEDIA_PATH).orEmpty()
        if (mediaPath.isBlank()) {
            finish()
            return
        }
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        val author = intent.getStringExtra(EXTRA_AUTHOR).orEmpty()
        val thumbnailUrl = intent.getStringExtra(EXTRA_THUMBNAIL_URL).orEmpty()

        if (supportsPip) {
            val filter =
                IntentFilter().apply {
                    addAction(ACTION_PIP_PLAY_PAUSE)
                    addAction(ACTION_PIP_REWIND)
                    addAction(ACTION_PIP_FORWARD)
                }
            ContextCompat.registerReceiver(
                this,
                pipReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        }

        setContent {
            SealTheme(darkTheme = true) {
                MediaPlayerScreen(
                    mediaPath = mediaPath,
                    title = title,
                    author = author,
                    thumbnailUrl = thumbnailUrl,
                    isInPipMode = isInPipMode,
                    supportsPip = supportsPip,
                    pipCommandFlow = pipCommandFlow,
                    onBack = { finish() },
                    onEnterPip = { enterPip() },
                    onPlaybackStateForPip = { playing ->
                        if (isPlayingForPip != playing) {
                            isPlayingForPip = playing
                            updatePipParams()
                        }
                    },
                    onVideoAspectRatioChanged = { width, height ->
                        if (width > 0 && height > 0) {
                            val clamped = (width.toFloat() / height.toFloat()).coerceIn(0.42f, 2.38f)
                            videoAspectRatio = Rational((clamped * 1000).toInt(), 1000)
                            updatePipParams()
                        }
                    },
                    onToggleKeepScreenOn = { keepOn ->
                        if (keepOn) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        }
                    },
                    onToggleFullscreen = { enterLandscape ->
                        requestedOrientation =
                            if (enterLandscape) {
                                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                            }
                    },
                    onSetSystemBarsVisible = { visible ->
                        val controller = WindowCompat.getInsetsController(window, window.decorView)
                        controller.systemBarsBehavior =
                            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                        if (visible) {
                            controller.show(WindowInsetsCompat.Type.systemBars())
                        } else {
                            controller.hide(WindowInsetsCompat.Type.systemBars())
                        }
                    },
                )
            }
        }
    }

    override fun onDestroy() {
        if (supportsPip) {
            runCatching { unregisterReceiver(pipReceiver) }
        }
        super.onDestroy()
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT in Build.VERSION_CODES.O until Build.VERSION_CODES.S) {
            if (isPlayingForPip && !isInPipMode) {
                enterPip()
            }
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipMode = isInPictureInPictureMode
    }

    private fun enterPip() {
        if (!supportsPip || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        runCatching { enterPictureInPictureMode(buildPipParams()) }
    }

    private fun updatePipParams() {
        if (!supportsPip || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        runCatching { setPictureInPictureParams(buildPipParams()) }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun buildPipParams(): PictureInPictureParams {
        val actions =
            listOf(
                RemoteAction(
                    Icon.createWithResource(this, android.R.drawable.ic_media_rew),
                    "-10s",
                    "-10s",
                    PendingIntent.getBroadcast(
                        this,
                        101,
                        Intent(ACTION_PIP_REWIND).setPackage(packageName),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    ),
                ),
                RemoteAction(
                    Icon.createWithResource(
                        this,
                        if (isPlayingForPip) android.R.drawable.ic_media_pause
                        else android.R.drawable.ic_media_play,
                    ),
                    getString(if (isPlayingForPip) R.string.pause else R.string.play_in_builtin_player),
                    getString(if (isPlayingForPip) R.string.pause else R.string.play_in_builtin_player),
                    PendingIntent.getBroadcast(
                        this,
                        102,
                        Intent(ACTION_PIP_PLAY_PAUSE).setPackage(packageName),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    ),
                ),
                RemoteAction(
                    Icon.createWithResource(this, android.R.drawable.ic_media_ff),
                    "+10s",
                    "+10s",
                    PendingIntent.getBroadcast(
                        this,
                        103,
                        Intent(ACTION_PIP_FORWARD).setPackage(packageName),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    ),
                ),
            )

        val builder =
            PictureInPictureParams.Builder()
                .setAspectRatio(videoAspectRatio)
                .setActions(actions)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setAutoEnterEnabled(isPlayingForPip)
            builder.setSeamlessResizeEnabled(true)
        }
        return builder.build()
    }

    companion object {
        private const val EXTRA_MEDIA_PATH = "extra_media_path"
        private const val EXTRA_TITLE = "extra_title"
        private const val EXTRA_AUTHOR = "extra_author"
        private const val EXTRA_THUMBNAIL_URL = "extra_thumbnail_url"

        private const val ACTION_PIP_PLAY_PAUSE = "com.junkfood.seal.player.PIP_PLAY_PAUSE"
        private const val ACTION_PIP_REWIND = "com.junkfood.seal.player.PIP_REWIND"
        private const val ACTION_PIP_FORWARD = "com.junkfood.seal.player.PIP_FORWARD"

        fun launch(
            context: Context,
            mediaPath: String,
            title: String,
            author: String = "",
            thumbnailUrl: String = "",
        ) {
            val intent =
                Intent(context, PlayerActivity::class.java).apply {
                    putExtra(EXTRA_MEDIA_PATH, mediaPath)
                    putExtra(EXTRA_TITLE, title)
                    putExtra(EXTRA_AUTHOR, author)
                    putExtra(EXTRA_THUMBNAIL_URL, thumbnailUrl)
                    if (context !is android.app.Activity) {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                }
            context.startActivity(intent)
        }

        fun resolveMediaUri(mediaPath: String): Uri {
            val file = java.io.File(mediaPath)
            return if (file.exists()) Uri.fromFile(file) else Uri.parse(mediaPath)
        }
    }
}

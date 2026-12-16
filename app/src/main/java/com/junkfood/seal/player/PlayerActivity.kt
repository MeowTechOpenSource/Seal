package com.junkfood.seal.player

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.junkfood.seal.ui.theme.SealTheme

class PlayerActivity : ComponentActivity() {

    private var isInPipMode by mutableStateOf(false)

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

        setContent {
            SealTheme(darkTheme = true) {
                MediaPlayerScreen(
                    mediaPath = mediaPath,
                    title = title,
                    author = author,
                    thumbnailUrl = thumbnailUrl,
                    isInPipMode = isInPipMode,
                    onBack = { finish() },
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

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: android.content.res.Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipMode = isInPictureInPictureMode
    }

    companion object {
        private const val EXTRA_MEDIA_PATH = "extra_media_path"
        private const val EXTRA_TITLE = "extra_title"
        private const val EXTRA_AUTHOR = "extra_author"
        private const val EXTRA_THUMBNAIL_URL = "extra_thumbnail_url"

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

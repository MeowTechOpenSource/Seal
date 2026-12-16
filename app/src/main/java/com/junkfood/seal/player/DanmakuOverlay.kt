package com.junkfood.seal.player

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.sp
import com.tencent.mmkv.MMKV
import kotlin.math.abs

data class DanmakuConfig(
    val enabled: Boolean = true,
    val opacity: Float = 0.85f,
    val speedMultiplier: Float = 1.0f,
    val textScale: Float = 1.0f,
    val maxAreaFraction: Float = 0.75f,
)

object DanmakuConfigStore {
    private const val MMKV_ID = "player_prefs"
    private const val KEY_ENABLED = "danmaku_enabled"
    private const val KEY_OPACITY = "danmaku_opacity"
    private const val KEY_SPEED = "danmaku_speed"
    private const val KEY_SCALE = "danmaku_scale"
    private const val KEY_AREA = "danmaku_area"

    private val kv: MMKV by lazy { MMKV.mmkvWithID(MMKV_ID) }

    fun load(): DanmakuConfig =
        DanmakuConfig(
            enabled = kv.decodeBool(KEY_ENABLED, true),
            opacity = kv.decodeFloat(KEY_OPACITY, 0.85f).coerceIn(0.2f, 1.0f),
            speedMultiplier = kv.decodeFloat(KEY_SPEED, 1.0f).coerceIn(0.5f, 2.0f),
            textScale = kv.decodeFloat(KEY_SCALE, 1.0f).coerceIn(0.6f, 1.6f),
            maxAreaFraction = kv.decodeFloat(KEY_AREA, 0.75f).coerceIn(0.25f, 1.0f),
        )

    fun save(config: DanmakuConfig) {
        kv.encode(KEY_ENABLED, config.enabled)
        kv.encode(KEY_OPACITY, config.opacity)
        kv.encode(KEY_SPEED, config.speedMultiplier)
        kv.encode(KEY_SCALE, config.textScale)
        kv.encode(KEY_AREA, config.maxAreaFraction)
    }
}

@Composable
fun DanmakuOverlay(
    items: List<DanmakuItem>,
    positionProvider: () -> Long,
    isPlaying: Boolean,
    playbackSpeed: Float,
    config: DanmakuConfig,
    modifier: Modifier = Modifier,
) {
    if (!config.enabled || items.isEmpty()) return

    val density = LocalDensity.current
    val baseFontPx = with(density) { (20.sp * config.textScale).toPx() }
    val scrollDurationMs =
        (7_500f / config.speedMultiplier.coerceIn(0.5f, 2.0f)).toLong().coerceIn(3_000L, 14_000L)
    val fixedDurationMs = 4_000L
    val maxWindowMs = maxOf(scrollDurationMs, fixedDurationMs)

    var renderTimeMs by remember { mutableLongStateOf(positionProvider()) }

    LaunchedEffect(isPlaying, playbackSpeed, items) {
        var lastNanos = 0L
        renderTimeMs = positionProvider()
        while (true) {
            withFrameNanos { frameNanos ->
                val playerPos = positionProvider()
                if (lastNanos == 0L || !isPlaying) {
                    renderTimeMs = playerPos
                } else {
                    val deltaMs = ((frameNanos - lastNanos) / 1_000_000.0 * playbackSpeed).toLong()
                    val predicted = renderTimeMs + deltaMs.coerceAtLeast(0L)
                    renderTimeMs =
                        if (abs(predicted - playerPos) > 250L) playerPos else predicted
                }
                lastNanos = frameNanos
            }
        }
    }

    val fillPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            style = Paint.Style.FILL
        }
    }
    val strokePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            style = Paint.Style.STROKE
            strokeJoin = Paint.Join.ROUND
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height
        if (width <= 0f || height <= 0f) return@Canvas

        val now = renderTimeMs
        val minTime = (now - maxWindowMs).coerceAtLeast(0L)
        val startIdx = lowerBound(items, minTime)
        val alphaInt = (config.opacity * 255f).toInt().coerceIn(0, 255)
        val lineHeight = baseFontPx * 1.32f
        val usableHeight = (height * config.maxAreaFraction).coerceAtLeast(lineHeight)
        val trackCount = (usableHeight / lineHeight).toInt().coerceAtLeast(1)

        val nativeCanvas = drawContext.canvas.nativeCanvas
        val activeLimit = 120
        var drawn = 0

        for (i in startIdx until items.size) {
            val item = items[i]
            if (item.timeMs > now) break
            val elapsed = now - item.timeMs

            val textPx = (baseFontPx * (item.fontSizeSp / 22f)).coerceIn(12f, baseFontPx * 1.45f)
            fillPaint.textSize = textPx
            strokePaint.textSize = textPx
            strokePaint.strokeWidth = (textPx * 0.12f).coerceIn(2f, 6f)

            val trackIndex = (i % trackCount)
            val baselineY =
                when (item.mode) {
                    DanmakuMode.BOTTOM_FIXED -> {
                        val bottomTrack = i % ((height / lineHeight).toInt().coerceAtLeast(1))
                        (height - bottomTrack * lineHeight - lineHeight * 0.35f)
                    }
                    else -> (trackIndex + 1) * lineHeight
                }

            val textWidth = fillPaint.measureText(item.text)
            val x: Float =
                when (item.mode) {
                    DanmakuMode.SCROLL_RTL -> {
                        if (elapsed > scrollDurationMs) continue
                        val progress = elapsed.toFloat() / scrollDurationMs.toFloat()
                        width - progress * (width + textWidth)
                    }
                    DanmakuMode.SCROLL_LTR -> {
                        if (elapsed > scrollDurationMs) continue
                        val progress = elapsed.toFloat() / scrollDurationMs.toFloat()
                        -textWidth + progress * (width + textWidth)
                    }
                    DanmakuMode.TOP_FIXED,
                    DanmakuMode.BOTTOM_FIXED -> {
                        if (elapsed > fixedDurationMs) continue
                        (width - textWidth) / 2f
                    }
                }

            strokePaint.color = android.graphics.Color.argb((alphaInt * 0.75f).toInt(), 0, 0, 0)
            fillPaint.color = (item.colorArgb and 0x00FFFFFF) or (alphaInt shl 24)

            nativeCanvas.drawText(item.text, x, baselineY, strokePaint)
            nativeCanvas.drawText(item.text, x, baselineY, fillPaint)

            drawn++
            if (drawn >= activeLimit) break
        }
    }
}

private fun lowerBound(items: List<DanmakuItem>, targetTimeMs: Long): Int {
    var low = 0
    var high = items.size
    while (low < high) {
        val mid = (low + high) ushr 1
        if (items[mid].timeMs < targetTimeMs) {
            low = mid + 1
        } else {
            high = mid
        }
    }
    return low
}

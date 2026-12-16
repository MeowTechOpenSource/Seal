package com.junkfood.seal.player

import com.tencent.mmkv.MMKV
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class PlaybackProgress(
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val progressFraction: Float
        get() =
            if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
            else 0f

    val isCompleted: Boolean
        get() = durationMs > 0L && positionMs >= (durationMs * COMPLETION_THRESHOLD).toLong()

    fun resumePositionMs(): Long =
        if (positionMs < MIN_RESUME_POSITION_MS || isCompleted) 0L else positionMs

    companion object {
        const val MIN_RESUME_POSITION_MS = 3_000L
        const val COMPLETION_THRESHOLD = 0.95
    }
}

object PlaybackProgressStore {
    private const val MMKV_ID = "playback_progress"
    private val json = Json { ignoreUnknownKeys = true }

    private val kv: MMKV by lazy { MMKV.mmkvWithID(MMKV_ID) }

    private val _progressMapFlow = MutableStateFlow<Map<String, PlaybackProgress>>(emptyMap())
    val progressMapFlow: StateFlow<Map<String, PlaybackProgress>> = _progressMapFlow.asStateFlow()

    @Volatile private var loaded = false

    private fun ensureLoaded() {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val keys = kv.allKeys().orEmpty()
            val map = LinkedHashMap<String, PlaybackProgress>(keys.size)
            for (key in keys) {
                val raw = kv.decodeString(key) ?: continue
                runCatching { json.decodeFromString<PlaybackProgress>(raw) }
                    .getOrNull()
                    ?.let { map[key] = it }
            }
            _progressMapFlow.value = map
            loaded = true
        }
    }

    fun getProgress(mediaKey: String): PlaybackProgress? {
        if (mediaKey.isBlank()) return null
        ensureLoaded()
        return _progressMapFlow.value[mediaKey]
    }

    fun getResumePositionMs(mediaKey: String): Long =
        getProgress(mediaKey)?.resumePositionMs() ?: 0L

    fun saveProgress(mediaKey: String, positionMs: Long, durationMs: Long) {
        if (mediaKey.isBlank() || durationMs <= 0L) return
        ensureLoaded()
        val clamped = positionMs.coerceIn(0L, durationMs)
        val record =
            PlaybackProgress(
                positionMs = clamped,
                durationMs = durationMs,
                updatedAt = System.currentTimeMillis(),
            )
        kv.encode(mediaKey, json.encodeToString(record))
        _progressMapFlow.update { current ->
            current.toMutableMap().apply { put(mediaKey, record) }
        }
    }

    fun clearProgress(mediaKey: String) {
        if (mediaKey.isBlank()) return
        ensureLoaded()
        kv.removeValueForKey(mediaKey)
        _progressMapFlow.update { current ->
            if (!current.containsKey(mediaKey)) current
            else current.toMutableMap().apply { remove(mediaKey) }
        }
    }
}

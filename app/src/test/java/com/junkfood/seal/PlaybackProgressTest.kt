package com.junkfood.seal

import com.junkfood.seal.player.PlaybackProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackProgressTest {

    @Test
    fun `resume position ignores first 3 seconds and near-completed videos`() {
        val tooEarly = PlaybackProgress(positionMs = 2_000L, durationMs = 120_000L)
        assertEquals(0L, tooEarly.resumePositionMs())
        assertFalse(tooEarly.isCompleted)

        val midPlayback = PlaybackProgress(positionMs = 45_000L, durationMs = 120_000L)
        assertEquals(45_000L, midPlayback.resumePositionMs())
        assertEquals(0.375f, midPlayback.progressFraction, 0.001f)
        assertFalse(midPlayback.isCompleted)

        val almostDone = PlaybackProgress(positionMs = 115_000L, durationMs = 120_000L)
        assertTrue(almostDone.isCompleted)
        assertEquals(0L, almostDone.resumePositionMs())
    }
}

package com.junkfood.seal

import com.junkfood.seal.util.Format
import com.junkfood.seal.util.UpdateUtil.Version
import com.junkfood.seal.util.toDurationText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreLogicRegressionTest {
    @Test
    fun versionComparison_ordersPreReleasesAndStableWithoutOverflow() {
        val alpha10 = Version.Alpha(2, 0, 0, 10)
        val alpha31 = Version.Alpha(2, 0, 0, 31)
        val beta0 = Version.Beta(2, 0, 0, 0)
        val rc1 = Version.ReleaseCandidate(2, 0, 0, 1)
        val stable = Version.Stable(2, 0, 0)

        assertTrue(alpha10 < beta0)
        assertTrue(alpha31 < beta0)
        assertTrue(beta0 < rc1)
        assertTrue(rc1 < stable)
        assertTrue(alpha31 < stable)
    }

    @Test
    fun formatClassification_doesNotTreatUnknownCodecsAsAudioOrVideoOnly() {
        val unknownFormat = Format(vcodec = null, acodec = null)
        assertFalse(unknownFormat.isAudioOnly())
        assertFalse(unknownFormat.isVideoOnly())

        val audioOnly = Format(vcodec = "none", acodec = "opus")
        assertTrue(audioOnly.isAudioOnly())
        assertFalse(audioOnly.isVideoOnly())

        val videoOnly = Format(vcodec = "avc1", acodec = "none")
        assertFalse(videoOnly.isAudioOnly())
        assertTrue(videoOnly.isVideoOnly())
    }

    @Test
    fun durationFormatting_formatsExactlyOneHourWithHours() {
        assertEquals("1:00:00", 3600.toDurationText())
        assertEquals("00:59", 59.toDurationText())
        assertEquals("01:05", 65.toDurationText())
    }
}

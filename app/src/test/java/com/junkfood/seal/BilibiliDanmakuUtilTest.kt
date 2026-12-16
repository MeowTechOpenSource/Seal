package com.junkfood.seal

import com.junkfood.seal.util.DownloadUtil
import com.junkfood.seal.util.FileUtil
import com.junkfood.seal.util.SUBTITLE_REGEX
import com.junkfood.seal.util.findURLsFromString
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BilibiliDanmakuUtilTest {

    @Test
    fun `detects bilibili urls and extractor keys`() {
        assertTrue(DownloadUtil.isBilibiliSource("https://www.bilibili.com/video/BV1xx411c7mD"))
        assertTrue(DownloadUtil.isBilibiliSource("https://b23.tv/abc123"))
        assertTrue(DownloadUtil.isBilibiliSource("https://example.com/v", extractorKey = "BiliBili"))
        assertFalse(DownloadUtil.isBilibiliSource("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
    }

    @Test
    fun `builds sub-langs cleanly for subtitle and danmaku combinations`() {
        assertNull(DownloadUtil.buildSubtitleLangs(false, "en.*", false))
        assertEquals("danmaku", DownloadUtil.buildSubtitleLangs(false, "en.*", true))
        assertEquals("en.*", DownloadUtil.buildSubtitleLangs(true, "en.*", false))
        assertEquals("en.*,danmaku", DownloadUtil.buildSubtitleLangs(true, "en.*", true))
        assertEquals("en.*,danmaku", DownloadUtil.buildSubtitleLangs(true, "en.*,danmaku", true))
    }

    @Test
    fun `subtitle regex excludes danmaku xml files`() {
        val regex = Regex(SUBTITLE_REGEX, RegexOption.IGNORE_CASE)
        assertTrue(regex.containsMatchIn("/storage/emulated/0/Download/Seal/video.danmaku.xml"))
        assertFalse(regex.containsMatchIn("/storage/emulated/0/Download/Seal/video.mp4"))
    }

    @Test
    fun `discovers sidecar danmaku and subtitle files next to media`() {
        val tempDir = Files.createTempDirectory("seal_sidecar_test").toFile()
        try {
            val video = File(tempDir, "sample [BV1xx].mp4").apply { createNewFile() }
            val danmaku = File(tempDir, "sample [BV1xx].danmaku.xml").apply { createNewFile() }
            val srt = File(tempDir, "sample [BV1xx].en.srt").apply { createNewFile() }
            val vtt = File(tempDir, "sample [BV1xx].zh-HK.vtt").apply { createNewFile() }

            assertEquals(danmaku.absolutePath, FileUtil.findSidecarDanmakuPath(video.absolutePath))

            val subs = FileUtil.findSidecarSubtitlePaths(video.absolutePath)
            assertEquals(2, subs.size)
            assertEquals("en", subs[0].language)
            assertEquals("application/x-subrip", subs[0].mimeType)
            assertEquals("zh-HK", subs[1].language)
            assertEquals("text/vtt", subs[1].mimeType)
            assertFalse(subs.any { it.path == danmaku.absolutePath })
            assertEquals(srt.absolutePath, subs[0].path)
            assertEquals(vtt.absolutePath, subs[1].path)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `extracts bilibili urls and bv ids from shared text`() {
        assertEquals(
            listOf("https://b23.tv/abc123"),
            findURLsFromString("【标题】 https://b23.tv/abc123】", firstMatchOnly = true),
        )
        assertEquals(
            listOf("https://b23.tv/abc123?share_source=copy_web"),
            findURLsFromString("【標題】https://b23.tv/abc123?share_source=copy_web，快來看看！", firstMatchOnly = true),
        )
        assertEquals(
            listOf("https://b23.tv/abc123"),
            findURLsFromString("Check this out: b23.tv/abc123", firstMatchOnly = true),
        )
        assertEquals(
            listOf("https://www.bilibili.com/video/BV1xx411c7mD"),
            findURLsFromString("www.bilibili.com/video/BV1xx411c7mD。", firstMatchOnly = true),
        )
        assertEquals(
            listOf("https://www.bilibili.com/video/BV1xx411c7mD"),
            findURLsFromString("BV1xx411c7mD", firstMatchOnly = true),
        )
    }
}

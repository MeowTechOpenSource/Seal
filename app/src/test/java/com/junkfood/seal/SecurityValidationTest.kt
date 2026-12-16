package com.junkfood.seal

import com.junkfood.seal.ui.page.settings.network.Cookie
import com.junkfood.seal.util.FileUtil
import com.junkfood.seal.util.findURLsFromString
import com.junkfood.seal.util.isValidHttpUrl
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityValidationTest {
    @Test
    fun isValidHttpUrl_acceptsValidHttpAndHttpsUrls() {
        assertTrue(isValidHttpUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertTrue(isValidHttpUrl("https://youtu.be/ZdpLn8xLr_o"))
        assertTrue(isValidHttpUrl("http://example.com/video_(1).mp4"))
        assertTrue(isValidHttpUrl("  https://youtu.be/abc123?t=10  "))
    }

    @Test
    fun isValidHttpUrl_rejectsOptionInjectionAndUnsafeSchemes() {
        assertFalse(isValidHttpUrl("--exec=sh"))
        assertFalse(isValidHttpUrl("-o"))
        assertFalse(isValidHttpUrl("file:///etc/passwd"))
        assertFalse(isValidHttpUrl("javascript:alert(1)"))
        assertFalse(isValidHttpUrl("https://example.com/a\n--exec=rm"))
        assertFalse(isValidHttpUrl("https://example.com/a --exec=rm"))
        assertFalse(isValidHttpUrl(""))
        assertFalse(isValidHttpUrl("   "))
    }

    @Test
    fun findURLsFromString_extractsOnlyValidHttpUrls() {
        val urls = findURLsFromString("Check https://example.com/v1 and --exec=sh and file:///x")
        assertEquals(listOf("https://example.com/v1"), urls)
    }

    @Test
    fun sanitizePathSegment_and_resolveSafely_preventPathTraversal() {
        val baseDir = Files.createTempDirectory("seal-test").toFile()
        try {
            val cleaned = FileUtil.sanitizePathSegment("../../etc/passwd")
            assertFalse(cleaned.contains(".."))
            assertFalse(cleaned.contains("/"))

            val resolved = FileUtil.resolveSafely(baseDir, "../../etc/passwd")
            assertTrue(
                resolved.canonicalFile.path.startsWith(baseDir.canonicalFile.path + File.separator)
            )
            assertEquals("item", FileUtil.sanitizePathSegment("...///"))
        } finally {
            baseDir.deleteRecursively()
        }
    }

    @Test
    fun cookieNetscapeFormatting_preservesAllSevenColumnsAndHostOnlyFlag() {
        val hostOnlyWithEmptyValue =
            Cookie(
                domain = "example.com",
                includeSubdomains = false,
                path = "/",
                secure = true,
                expiry = 1700000000L,
                name = "SID",
                value = "",
            )
        val columns = hostOnlyWithEmptyValue.toNetscapeCookieString().split("\t")
        assertEquals(7, columns.size)
        assertEquals("example.com", columns[0])
        assertEquals("FALSE", columns[1])
        assertEquals("/", columns[2])
        assertEquals("TRUE", columns[3])
        assertEquals("1700000000", columns[4])
        assertEquals("SID", columns[5])
        assertEquals("", columns[6])
    }
}

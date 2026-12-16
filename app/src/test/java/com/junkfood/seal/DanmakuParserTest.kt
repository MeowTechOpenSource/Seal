package com.junkfood.seal

import com.junkfood.seal.player.DanmakuMode
import com.junkfood.seal.player.DanmakuParser
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.Deflater
import java.util.zip.DeflaterOutputStream
import java.util.zip.GZIPOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DanmakuParserTest {

    @Test
    fun `parses valid bilibili danmaku xml and sorts by timestamp`() {
        val xml =
            """
            <?xml version="1.0" encoding="UTF-8"?>
            <i>
                <d p="12.5,5,25,16711680,1700000000,0,abc,1">Top red &amp; bold</d>
                <d p="3.25,1,22,16777215,1700000001,0,def,2">Scrolling white</d>
                <d p="8.0,4,18,65280,1700000002,0,ghi,3">Bottom green</d>
                <d p="9.0,6,20,255,1700000003,0,jkl,4">Reverse blue</d>
            </i>
            """.trimIndent()

        val items = DanmakuParser.parseXmlString(xml)
        assertEquals(4, items.size)

        assertEquals(3_250L, items[0].timeMs)
        assertEquals(DanmakuMode.SCROLL_RTL, items[0].mode)
        assertEquals(0xFFFFFFFF.toInt(), items[0].colorArgb)
        assertEquals("Scrolling white", items[0].text)

        assertEquals(8_000L, items[1].timeMs)
        assertEquals(DanmakuMode.BOTTOM_FIXED, items[1].mode)
        assertEquals(0xFF00FF00.toInt(), items[1].colorArgb)

        assertEquals(9_000L, items[2].timeMs)
        assertEquals(DanmakuMode.SCROLL_LTR, items[2].mode)
        assertEquals(0xFF0000FF.toInt(), items[2].colorArgb)

        assertEquals(12_500L, items[3].timeMs)
        assertEquals(DanmakuMode.TOP_FIXED, items[3].mode)
        assertEquals(0xFFFF0000.toInt(), items[3].colorArgb)
        assertEquals("Top red & bold", items[3].text)
    }

    @Test
    fun `skips malformed entries and blank text`() {
        val xml =
            """
            <i>
                <d p="bad,1,25,16777215">invalid time</d>
                <d p="-5.0,1,25,16777215">negative time</d>
                <d p="1.5,1,25,16777215">   </d>
                <d p="2.0,1,25,16777215">Valid entry</d>
            </i>
            """.trimIndent()

        val items = DanmakuParser.parseXmlString(xml)
        assertEquals(1, items.size)
        assertEquals("Valid entry", items[0].text)
        assertEquals(2_000L, items[0].timeMs)
    }

    @Test
    fun `rejects doctype and entity xxe and returns empty list`() {
        val xxeXml =
            """
            <?xml version="1.0"?>
            <!DOCTYPE foo [ <!ENTITY xxe SYSTEM "file:///etc/passwd"> ]>
            <i><d p="1.0,1,25,16777215">&xxe;</d></i>
            """.trimIndent()

        assertTrue(DanmakuParser.parseXmlString(xxeXml).isEmpty())

        val entityOnlyLower =
            """
            <?xml version="1.0"?>
            <!entity xxe "boom">
            <i><d p="1.0,1,25,16777215">hello</d></i>
            """.trimIndent()

        assertTrue(DanmakuParser.parseXmlString(entityOnlyLower).isEmpty())
    }

    @Test
    fun `parses bom bilibili header extra attributes and single quotes`() {
        val xml =
            "\uFEFF" +
                """
                <?xml version="1.0" encoding="UTF-8"?>
                <i>
                    <chatserver>chat.bilibili.com</chatserver>
                    <chatid>123456789</chatid>
                    <mission>0</mission>
                    <maxlimit>1000</maxlimit>
                    <state>0</state>
                    <d id="99" p='1.5,1,25,16777215'>Single quote attr</d>
                    <D p="4.0,5,25,16777215" user="test">Uppercase tag</D>
                </i>
                """.trimIndent()

        val items = DanmakuParser.parseXmlString(xml)
        assertEquals(2, items.size)
        assertEquals(1_500L, items[0].timeMs)
        assertEquals("Single quote attr", items[0].text)
        assertEquals(4_000L, items[1].timeMs)
        assertEquals(DanmakuMode.TOP_FIXED, items[1].mode)
        assertEquals("Uppercase tag", items[1].text)
    }

    @Test
    fun `handles illegal xml control chars and unescaped ampersands or brackets`() {
        val xml =
            "<i>" +
                "<d p=\"1.0,1,25,16777215\">Hello\u0001World\u000B!</d>" +
                "<d p=\"2.0,1,25,16777215\">Tom & Jerry <3\u001F</d>" +
                "</i>"

        val items = DanmakuParser.parseXmlString(xml)
        assertEquals(2, items.size)
        assertEquals("HelloWorld!", items[0].text)
        assertEquals("Tom & Jerry <3", items[1].text)
    }

    @Test
    fun `decodes numeric hex entities emoji and cdata`() {
        val xml =
            """
            <i>
                <d p="1.0,1,25,16777215">It&#39;s &#x2764; &#x1F600;</d>
                <d p="2.0,1,25,16777215"><![CDATA[Raw <tag> & text]]></d>
            </i>
            """.trimIndent()

        val items = DanmakuParser.parseXmlString(xml)
        assertEquals(2, items.size)
        assertEquals("It's ❤ 😀", items[0].text)
        assertEquals("Raw <tag> & text", items[1].text)
    }

    @Test
    fun `parses plain utf8 gzip and raw deflate input streams`() {
        val xml =
            """
            <?xml version="1.0" encoding="UTF-8"?>
            <i><d p="5.0,1,25,16777215">Stream danmaku</d></i>
            """.trimIndent()
        val utf8Bytes = xml.toByteArray(Charsets.UTF_8)

        val plainItems = DanmakuParser.parseXml(ByteArrayInputStream(utf8Bytes))
        assertEquals(1, plainItems.size)
        assertEquals("Stream danmaku", plainItems[0].text)

        val gzipOut = ByteArrayOutputStream()
        GZIPOutputStream(gzipOut).use { it.write(utf8Bytes) }
        val gzipItems = DanmakuParser.parseXml(ByteArrayInputStream(gzipOut.toByteArray()))
        assertEquals(1, gzipItems.size)
        assertEquals("Stream danmaku", gzipItems[0].text)

        val rawDeflateOut = ByteArrayOutputStream()
        val deflater = Deflater(Deflater.DEFAULT_COMPRESSION, true)
        DeflaterOutputStream(rawDeflateOut, deflater).use { it.write(utf8Bytes) }
        deflater.end()
        val deflateItems = DanmakuParser.parseXml(ByteArrayInputStream(rawDeflateOut.toByteArray()))
        assertEquals(1, deflateItems.size)
        assertEquals("Stream danmaku", deflateItems[0].text)
    }
}

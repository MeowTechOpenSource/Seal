package com.junkfood.seal.player

import java.io.InputStream
import java.io.StringReader
import javax.xml.XMLConstants
import javax.xml.parsers.SAXParserFactory
import org.xml.sax.Attributes
import org.xml.sax.InputSource
import org.xml.sax.helpers.DefaultHandler

enum class DanmakuMode {
    SCROLL_RTL,
    BOTTOM_FIXED,
    TOP_FIXED,
    SCROLL_LTR,
}

data class DanmakuItem(
    val timeMs: Long,
    val text: String,
    val mode: DanmakuMode,
    val colorArgb: Int,
    val fontSizeSp: Float,
)

object DanmakuParser {
    private const val MAX_TEXT_LENGTH = 120

    fun parseXml(inputStream: InputStream): List<DanmakuItem> =
        runCatching { parseInputSource(InputSource(inputStream)) }.getOrDefault(emptyList())

    fun parseXmlString(xml: String): List<DanmakuItem> {
        if (xml.isBlank()) return emptyList()
        return runCatching { parseInputSource(InputSource(StringReader(xml))) }
            .getOrDefault(emptyList())
    }

    private fun parseInputSource(source: InputSource): List<DanmakuItem> {
        val factory =
            SAXParserFactory.newInstance().apply {
                setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
                setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
                setFeature("http://xml.org/sax/features/external-general-entities", false)
                setFeature("http://xml.org/sax/features/external-parameter-entities", false)
                setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
                isXIncludeAware = false
            }

        val items = mutableListOf<DanmakuItem>()
        val handler =
            object : DefaultHandler() {
                private var currentP: String? = null
                private val textBuffer = StringBuilder()

                override fun startElement(
                    uri: String?,
                    localName: String?,
                    qName: String?,
                    attributes: Attributes?,
                ) {
                    val tag = localName?.takeIf { it.isNotEmpty() } ?: qName
                    if (tag == "d") {
                        currentP = attributes?.getValue("p")
                        textBuffer.setLength(0)
                    }
                }

                override fun characters(ch: CharArray, start: Int, length: Int) {
                    if (currentP != null) {
                        textBuffer.appendRange(ch, start, start + length)
                    }
                }

                override fun endElement(uri: String?, localName: String?, qName: String?) {
                    val tag = localName?.takeIf { it.isNotEmpty() } ?: qName
                    if (tag == "d") {
                        val pAttr = currentP
                        val rawText = textBuffer.toString().trim()
                        currentP = null
                        textBuffer.setLength(0)
                        if (pAttr != null && rawText.isNotEmpty()) {
                            parseEntry(pAttr, rawText)?.let { items.add(it) }
                        }
                    }
                }
            }

        factory.newSAXParser().parse(source, handler)
        items.sortBy { it.timeMs }
        return items
    }

    private fun parseEntry(pAttr: String, rawText: String): DanmakuItem? {
        val parts = pAttr.split(',')
        val timeSec = parts.getOrNull(0)?.trim()?.toDoubleOrNull() ?: return null
        if (!timeSec.isFinite() || timeSec < 0.0) return null
        val timeMs = (timeSec * 1000.0).toLong()

        val modeCode = parts.getOrNull(1)?.trim()?.toIntOrNull() ?: 1
        val mode =
            when (modeCode) {
                4 -> DanmakuMode.BOTTOM_FIXED
                5 -> DanmakuMode.TOP_FIXED
                6 -> DanmakuMode.SCROLL_LTR
                else -> DanmakuMode.SCROLL_RTL
            }

        val fontSizeSp =
            parts.getOrNull(2)?.trim()?.toFloatOrNull()?.coerceIn(12f, 36f) ?: 22f
        val decimalColor = parts.getOrNull(3)?.trim()?.toIntOrNull() ?: 0xFFFFFF
        val colorArgb = (0xFF000000.toInt()) or (decimalColor and 0x00FFFFFF)

        val cleanText =
            rawText.replace('\n', ' ').replace('\r', ' ').take(MAX_TEXT_LENGTH).trim()
        if (cleanText.isEmpty()) return null

        return DanmakuItem(
            timeMs = timeMs,
            text = cleanText,
            mode = mode,
            colorArgb = colorArgb,
            fontSizeSp = fontSizeSp,
        )
    }
}

package com.junkfood.seal.player

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.zip.GZIPInputStream
import java.util.zip.Inflater
import java.util.zip.InflaterInputStream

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
    private const val MAX_INPUT_BYTES = 32 * 1024 * 1024

    private val DOCTYPE_OR_ENTITY_REGEX =
        Regex("<!(?:DOCTYPE|ENTITY)\\b", RegexOption.IGNORE_CASE)
    private val P_ATTR_REGEX =
        Regex("""(?:^|\s)p\s*=\s*(?:"([^"]*)"|'([^']*)')""", RegexOption.IGNORE_CASE)

    fun parseXml(inputStream: InputStream): List<DanmakuItem> =
        runCatching {
                val rawBytes = readBounded(inputStream, MAX_INPUT_BYTES)
                if (rawBytes.isEmpty()) return@runCatching emptyList()

                val xmlText = decodeStreamBytes(rawBytes)
                parseXmlString(xmlText)
            }
            .getOrDefault(emptyList())

    fun parseXmlString(xml: String): List<DanmakuItem> {
        val stripped = xml.removePrefix("\uFEFF")
        if (stripped.isBlank()) return emptyList()
        if (DOCTYPE_OR_ENTITY_REGEX.containsMatchIn(stripped)) return emptyList()

        val items = mutableListOf<DanmakuItem>()
        val len = stripped.length
        var index = 0

        while (index < len) {
            val openStart = findDanmakuStartTag(stripped, index)
            if (openStart < 0) break

            val openEnd = findTagClose(stripped, openStart + 2)
            if (openEnd < 0) break

            // Skip self-closing <d .../>
            if (openEnd > openStart && stripped[openEnd - 1] == '/') {
                index = openEnd + 1
                continue
            }

            val closeStart = findDanmakuEndTag(stripped, openEnd + 1)
            if (closeStart < 0) {
                index = openEnd + 1
                continue
            }
            val closeEnd = stripped.indexOf('>', closeStart + 3)
            if (closeEnd < 0) break

            val attrSegment = stripped.substring(openStart + 2, openEnd)
            val pAttr = extractPAttribute(attrSegment)
            if (pAttr != null) {
                val rawInner = stripped.substring(openEnd + 1, closeStart)
                val decodedText = decodeDanmakuContent(rawInner)
                if (decodedText.isNotEmpty()) {
                    parseEntry(pAttr, decodedText)?.let { items.add(it) }
                }
            }

            index = closeEnd + 1
        }

        items.sortBy { it.timeMs }
        return items
    }

    private fun decodeStreamBytes(bytes: ByteArray): String {
        if (bytes.size >= 2 && bytes[0] == 0x1F.toByte() && bytes[1] == 0x8B.toByte()) {
            return GZIPInputStream(ByteArrayInputStream(bytes)).use { gz ->
                String(readBounded(gz, MAX_INPUT_BYTES), Charsets.UTF_8)
            }
        }

        if (
            bytes.size >= 2 &&
                bytes[0] == 0x78.toByte() &&
                (bytes[1] == 0x01.toByte() ||
                    bytes[1] == 0x5E.toByte() ||
                    bytes[1] == 0x9C.toByte() ||
                    bytes[1] == 0xDA.toByte())
        ) {
            val inflater = Inflater(false)
            return try {
                InflaterInputStream(ByteArrayInputStream(bytes), inflater).use { inf ->
                    String(readBounded(inf, MAX_INPUT_BYTES), Charsets.UTF_8)
                }
            } finally {
                inflater.end()
            }
        }

        val utf8Text = String(bytes, Charsets.UTF_8)
        if (looksLikeDanmakuXml(utf8Text)) {
            return utf8Text
        }

        // Bilibili comment.bilibili.com/{cid}.xml historically serves raw-deflate streams.
        val rawInflater = Inflater(true)
        return runCatching {
                InflaterInputStream(ByteArrayInputStream(bytes), rawInflater).use { inf ->
                    String(readBounded(inf, MAX_INPUT_BYTES), Charsets.UTF_8)
                }
            }
            .also { rawInflater.end() }
            .getOrDefault(utf8Text)
    }

    private fun looksLikeDanmakuXml(text: String): Boolean =
        text.contains("<d", ignoreCase = true) ||
            text.contains("<i>", ignoreCase = true) ||
            text.contains("<?xml", ignoreCase = true)

    private fun readBounded(input: InputStream, maxBytes: Int): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (total < maxBytes) {
            val toRead = minOf(buffer.size, maxBytes - total)
            val read = input.read(buffer, 0, toRead)
            if (read <= 0) break
            output.write(buffer, 0, read)
            total += read
        }
        return output.toByteArray()
    }

    private fun findDanmakuStartTag(xml: String, fromIndex: Int): Int {
        val len = xml.length
        var i = fromIndex
        while (i < len) {
            val lt = xml.indexOf('<', i)
            if (lt < 0 || lt + 2 >= len) return -1
            val next = xml[lt + 1]
            if (next == 'd' || next == 'D') {
                val after = xml[lt + 2]
                if (after == ' ' || after == '\t' || after == '\n' || after == '\r') {
                    return lt
                }
            }
            i = lt + 1
        }
        return -1
    }

    private fun findTagClose(xml: String, fromIndex: Int): Int {
        var inDoubleQuote = false
        var inSingleQuote = false
        for (i in fromIndex until xml.length) {
            val ch = xml[i]
            when {
                ch == '"' && !inSingleQuote -> inDoubleQuote = !inDoubleQuote
                ch == '\'' && !inDoubleQuote -> inSingleQuote = !inSingleQuote
                ch == '>' && !inDoubleQuote && !inSingleQuote -> return i
            }
        }
        return -1
    }

    private fun findDanmakuEndTag(xml: String, fromIndex: Int): Int {
        val len = xml.length
        var i = fromIndex
        while (i < len) {
            val lt = xml.indexOf("</", i)
            if (lt < 0 || lt + 3 >= len) return -1
            val dChar = xml[lt + 2]
            if (dChar == 'd' || dChar == 'D') {
                var j = lt + 3
                while (j < len && xml[j].isWhitespace()) j++
                if (j < len && xml[j] == '>') {
                    return lt
                }
            }
            i = lt + 2
        }
        return -1
    }

    private fun extractPAttribute(attrSegment: String): String? {
        val match = P_ATTR_REGEX.find(attrSegment) ?: return null
        return match.groups[1]?.value ?: match.groups[2]?.value
    }

    private fun decodeDanmakuContent(rawInner: String): String {
        val trimmed = rawInner.trim()
        if (trimmed.startsWith("<![CDATA[") && trimmed.endsWith("]]>")) {
            return trimmed.substring(9, trimmed.length - 3)
        }
        if (!trimmed.contains('&')) return trimmed

        val out = StringBuilder(trimmed.length)
        val len = trimmed.length
        var i = 0
        while (i < len) {
            val ch = trimmed[i]
            if (ch == '&') {
                val semi = trimmed.indexOf(';', i + 1)
                if (semi in (i + 2)..(i + 12)) {
                    val entity = trimmed.substring(i + 1, semi)
                    val decoded = decodeXmlEntity(entity)
                    if (decoded != null) {
                        out.append(decoded)
                        i = semi + 1
                        continue
                    }
                }
            }
            out.append(ch)
            i++
        }
        return out.toString()
    }

    private fun decodeXmlEntity(entity: String): String? =
        when (entity) {
            "amp" -> "&"
            "lt" -> "<"
            "gt" -> ">"
            "quot" -> "\""
            "apos" -> "'"
            else -> {
                if (entity.startsWith("#x", ignoreCase = true)) {
                    val codePoint = entity.substring(2).toIntOrNull(16)
                    if (codePoint != null && Character.isValidCodePoint(codePoint)) {
                        String(Character.toChars(codePoint))
                    } else {
                        null
                    }
                } else if (entity.startsWith("#")) {
                    val codePoint = entity.substring(1).toIntOrNull(10)
                    if (codePoint != null && Character.isValidCodePoint(codePoint)) {
                        String(Character.toChars(codePoint))
                    } else {
                        null
                    }
                } else {
                    null
                }
            }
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
        val decimalColor = parts.getOrNull(3)?.trim()?.toLongOrNull()?.toInt() ?: 0xFFFFFF
        val colorArgb = (0xFF000000.toInt()) or (decimalColor and 0x00FFFFFF)

        val sanitized = buildString(minOf(rawText.length, MAX_TEXT_LENGTH)) {
            for (ch in rawText) {
                if (length >= MAX_TEXT_LENGTH) break
                when {
                    ch == '\n' || ch == '\r' || ch == '\t' -> append(' ')
                    ch.code < 0x20 -> Unit // Drop illegal XML 1.0 control chars
                    else -> append(ch)
                }
            }
        }
        val cleanText = sanitized.trim()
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

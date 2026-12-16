package com.junkfood.seal

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

class ZhHkLocalizationTest {
    private fun findStringsXml(relativePath: String): File {
        val direct = File(relativePath)
        if (direct.exists()) return direct
        val fromApp = File("app/$relativePath")
        if (fromApp.exists()) return fromApp
        throw IllegalStateException("Cannot locate $relativePath from ${File(".").absolutePath}")
    }

    private fun parseStrings(file: File): Map<String, Pair<Boolean, String>> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = doc.getElementsByTagName("string")
        val result = linkedMapOf<String, Pair<Boolean, String>>()
        for (i in 0 until nodes.length) {
            val el = nodes.item(i) as Element
            val name = el.getAttribute("name")
            val translatable = el.getAttribute("translatable") != "false"
            result[name] = translatable to el.textContent
        }
        return result
    }

    private fun extractPlaceholders(text: String): List<String> =
        Regex("%(?:\\d+\\$)?[\\d.]*[sdif]").findAll(text).map { it.value }.sorted().toList()

    @Test
    fun zhHkStrings_coverAllTranslatableKeysWithMatchingPlaceholders() {
        val baseStrings = parseStrings(findStringsXml("src/main/res/values/strings.xml"))
        val hkStrings = parseStrings(findStringsXml("src/main/res/values-zh-rHK/strings.xml"))

        val translatableBase = baseStrings.filterValues { it.first }
        assertTrue(translatableBase.isNotEmpty())

        for ((key, value) in translatableBase) {
            val hkEntry = hkStrings[key]
            assertTrue("Missing zh-HK translation for key: $key", hkEntry != null)
            val hkText = hkEntry!!.second.trim()
            assertTrue("Empty zh-HK translation for key: $key", hkText.isNotEmpty())
            assertEquals(
                "Format placeholder mismatch for key: $key",
                extractPlaceholders(value.second),
                extractPlaceholders(hkText),
            )
        }
    }
}

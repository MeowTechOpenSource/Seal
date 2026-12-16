package com.junkfood.seal

import com.junkfood.seal.ui.component.InlineToken
import com.junkfood.seal.ui.component.MarkdownBlock
import com.junkfood.seal.ui.component.parseMarkdownBlocks
import com.junkfood.seal.ui.component.tokenizeInlineMarkdown
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownParserTest {

    @Test
    fun `parses headings, nested bullets, and paragraphs`() {
        val md =
            """
            ### Seal v2.1.0
            - **Bug Fix**: Fixed `--no-cache-dir`
              - Nested detail
            Regular summary line
            """.trimIndent()

        val blocks = parseMarkdownBlocks(md)
        assertEquals(4, blocks.size)
        assertEquals(MarkdownBlock.Heading(3, "Seal v2.1.0"), blocks[0])
        assertEquals(MarkdownBlock.Bullet(0, "**Bug Fix**: Fixed `--no-cache-dir`"), blocks[1])
        assertEquals(MarkdownBlock.Bullet(1, "Nested detail"), blocks[2])
        assertEquals(MarkdownBlock.Paragraph("Regular summary line"), blocks[3])
    }

    @Test
    fun `tokenizes bold, italic, code, and safe http links`() {
        val tokens =
            tokenizeInlineMarkdown(
                "See **Bold** *Italic* `code` [Release](https://github.com/MeowTechOpenSource/Seal) and [Bad](javascript:alert(1))"
            )

        assertTrue(tokens.contains(InlineToken.Bold("Bold")))
        assertTrue(tokens.contains(InlineToken.Italic("Italic")))
        assertTrue(tokens.contains(InlineToken.Code("code")))
        assertTrue(
            tokens.contains(
                InlineToken.Link("Release", "https://github.com/MeowTechOpenSource/Seal")
            )
        )
        assertTrue(tokens.contains(InlineToken.Text("Bad")))
    }
}

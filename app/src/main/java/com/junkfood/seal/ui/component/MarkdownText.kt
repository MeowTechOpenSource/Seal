package com.junkfood.seal.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.junkfood.seal.util.isValidHttpUrl

sealed interface MarkdownBlock {
    data class Heading(val level: Int, val text: String) : MarkdownBlock

    data class Bullet(val indentLevel: Int, val text: String) : MarkdownBlock

    data class Paragraph(val text: String) : MarkdownBlock
}

sealed interface InlineToken {
    data class Text(val text: String) : InlineToken

    data class Bold(val text: String) : InlineToken

    data class Italic(val text: String) : InlineToken

    data class Code(val text: String) : InlineToken

    data class Link(val label: String, val url: String) : InlineToken
}

fun parseMarkdownBlocks(markdown: String): List<MarkdownBlock> {
    if (markdown.isBlank()) return emptyList()
    val blocks = mutableListOf<MarkdownBlock>()
    val lines = markdown.replace("\r\n", "\n").split('\n')
    val headingRegex = Regex("^(#{1,4})\\s+(.*)$")
    val bulletRegex = Regex("^(\\s*)[-*+]\\s+(.*)$")

    for (rawLine in lines) {
        val trimmed = rawLine.trim()
        if (trimmed.isEmpty()) continue
        if (trimmed == "---" || trimmed == "***") continue

        val headingMatch = headingRegex.matchEntire(trimmed)
        if (headingMatch != null) {
            blocks.add(
                MarkdownBlock.Heading(
                    level = headingMatch.groupValues[1].length,
                    text = headingMatch.groupValues[2].trim(),
                )
            )
            continue
        }

        val bulletMatch = bulletRegex.matchEntire(rawLine)
        if (bulletMatch != null) {
            val spaces = bulletMatch.groupValues[1].length
            val indentLevel = (spaces / 2).coerceIn(0, 3)
            blocks.add(
                MarkdownBlock.Bullet(
                    indentLevel = indentLevel,
                    text = bulletMatch.groupValues[2].trim(),
                )
            )
            continue
        }

        blocks.add(MarkdownBlock.Paragraph(trimmed))
    }
    return blocks
}

fun tokenizeInlineMarkdown(input: String): List<InlineToken> {
    val tokens = mutableListOf<InlineToken>()
    val pattern =
        Regex("""\[([^\]]+)\]\(([^)]+)\)|\*\*([^*]+)\*\*|`([^`]+)`|\*([^*]+)\*""")
    var cursor = 0
    for (match in pattern.findAll(input)) {
        if (match.range.first > cursor) {
            tokens.add(InlineToken.Text(input.substring(cursor, match.range.first)))
        }
        val linkLabel = match.groupValues[1]
        val linkUrl = match.groupValues[2]
        val boldText = match.groupValues[3]
        val codeText = match.groupValues[4]
        val italicText = match.groupValues[5]
        when {
            linkLabel.isNotEmpty() && linkUrl.isNotEmpty() -> {
                if (isValidHttpUrl(linkUrl)) {
                    tokens.add(InlineToken.Link(linkLabel, linkUrl.trim()))
                } else {
                    tokens.add(InlineToken.Text(linkLabel))
                }
            }
            boldText.isNotEmpty() -> tokens.add(InlineToken.Bold(boldText))
            codeText.isNotEmpty() -> tokens.add(InlineToken.Code(codeText))
            italicText.isNotEmpty() -> tokens.add(InlineToken.Italic(italicText))
        }
        cursor = match.range.last + 1
    }
    if (cursor < input.length) {
        tokens.add(InlineToken.Text(input.substring(cursor)))
    }
    return tokens
}

fun buildInlineMarkdownAnnotatedString(
    input: String,
    linkColor: Color,
    codeBackground: Color,
): AnnotatedString = buildAnnotatedString {
    for (token in tokenizeInlineMarkdown(input)) {
        when (token) {
            is InlineToken.Text -> append(token.text)
            is InlineToken.Bold ->
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(token.text) }
            is InlineToken.Italic ->
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(token.text) }
            is InlineToken.Code ->
                withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        background = codeBackground,
                    )
                ) {
                    append(" ${token.text} ")
                }
            is InlineToken.Link ->
                withLink(
                    LinkAnnotation.Url(
                        url = token.url,
                        styles =
                            TextLinkStyles(
                                style =
                                    SpanStyle(
                                        color = linkColor,
                                        textDecoration = TextDecoration.Underline,
                                    )
                            ),
                    )
                ) {
                    append(token.label)
                }
        }
    }
}

@Composable
fun MarkdownText(markdown: String, modifier: Modifier = Modifier) {
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }
    val linkColor = MaterialTheme.colorScheme.primary
    val codeBackground = MaterialTheme.colorScheme.surfaceContainerHighest

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        blocks.forEachIndexed { index, block ->
            when (block) {
                is MarkdownBlock.Heading -> {
                    if (index > 0) Spacer(Modifier.height(4.dp))
                    Text(
                        text =
                            buildInlineMarkdownAnnotatedString(
                                block.text,
                                linkColor,
                                codeBackground,
                            ),
                        style =
                            if (block.level <= 2) MaterialTheme.typography.titleMedium
                            else MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                is MarkdownBlock.Bullet -> {
                    Row(
                        modifier =
                            Modifier.fillMaxWidth()
                                .padding(start = (block.indentLevel * 14).dp)
                    ) {
                        Text(
                            text = if (block.indentLevel == 0) "•" else "◦",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.width(16.dp),
                        )
                        Text(
                            text =
                                buildInlineMarkdownAnnotatedString(
                                    block.text,
                                    linkColor,
                                    codeBackground,
                                ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                is MarkdownBlock.Paragraph -> {
                    Text(
                        text =
                            buildInlineMarkdownAnnotatedString(
                                block.text,
                                linkColor,
                                codeBackground,
                            ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

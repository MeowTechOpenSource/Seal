package com.junkfood.seal.util

import android.content.Context
import android.content.Intent
import android.widget.Toast
import java.net.URI
import androidx.annotation.MainThread
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.core.text.isDigitsOnly
import com.junkfood.seal.App
import com.junkfood.seal.App.Companion.applicationScope
import com.junkfood.seal.App.Companion.context
import com.junkfood.seal.R
import java.util.regex.Pattern
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Deprecated("Use extension functions of Context to show a toast")
object ToastUtil {
    fun makeToast(text: String) {
        Toast.makeText(context.applicationContext, text, Toast.LENGTH_SHORT).show()
    }

    fun makeToastSuspend(text: String) {
        applicationScope.launch(Dispatchers.Main) { makeToast(text) }
    }

    fun makeToast(stringId: Int) {
        Toast.makeText(context.applicationContext, context.getString(stringId), Toast.LENGTH_SHORT)
            .show()
    }
}

@MainThread
fun Context.makeToast(stringId: Int) {
    Toast.makeText(applicationContext, getString(stringId), Toast.LENGTH_SHORT).show()
}

@MainThread
fun Context.makeToast(message: String) {
    Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show()
}

private const val GIGA_BYTES = 1024f * 1024f * 1024f
private const val MEGA_BYTES = 1024f * 1024f

@Composable
fun Number?.toFileSizeText(): String {
    if (this == null) return stringResource(id = R.string.unknown)

    return this.toFloat().run {
        if (this > GIGA_BYTES) stringResource(R.string.filesize_gb).format(this / GIGA_BYTES)
        else stringResource(R.string.filesize_mb).format(this / MEGA_BYTES)
    }
}

/** Convert time in **seconds** to `hh:mm:ss` or `mm:ss` */
fun Int.toDurationText(): String =
    this.run {
        if (this >= 3600) "%d:%02d:%02d".format(this / 3600, (this % 3600) / 60, this % 60)
        else "%02d:%02d".format(this / 60, this % 60)
    }

fun String.isNumberInRange(start: Int, end: Int): Boolean {
    return this.isNotEmpty() &&
        this.isDigitsOnly() &&
        this.length < 10 &&
        this.toInt() >= start &&
        this.toInt() <= end
}

private const val URL_REGEX_PATTERN =
    "https?://[\\w\\-._~:/?#\\[\\]@!$&'()*+,;=%]+"
private const val SCHEMELESS_VIDEO_URL_PATTERN =
    "(?i)(?:(?:www\\.|m\\.)?bilibili\\.(?:com|tv)/[\\w\\-._~:/?#\\[\\]@!$&'()*+,;=%]+|b23\\.tv/[A-Za-z0-9_-]+|(?:(?:www\\.|m\\.|music\\.)?youtube\\.com/[\\w\\-._~:/?#\\[\\]@!$&'()*+,;=%]+|youtu\\.be/[A-Za-z0-9_-]+))"
private const val BILIBILI_BV_PATTERN = "\\bBV1[0-9A-Za-z]{9}\\b"
private val TRAILING_URL_PUNCTUATION = charArrayOf('.', ',', ';', ')', ']', '>', '】', '。', '，', '！')

fun isValidHttpUrl(url: String): Boolean {
    val trimmed = url.trim()
    if (trimmed.isEmpty() || trimmed.startsWith("-")) return false
    if (trimmed.any { it.isWhitespace() || it.isISOControl() }) return false
    val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
    val scheme = uri.scheme?.lowercase()
    return (scheme == "http" || scheme == "https") && !uri.host.isNullOrBlank()
}

fun String.isNumberInRange(range: IntRange): Boolean = this.isNumberInRange(range.first, range.last)

fun ClosedFloatingPointRange<Float>.toIntRange() =
    IntRange(start.roundToInt(), endInclusive.roundToInt())

fun String?.toHttpsUrl(): String =
    this?.run { if (matches(Regex("^(http:).*"))) replaceFirst("http", "https") else this } ?: ""

fun matchUrlFromClipboard(string: String, isMatchingMultiLink: Boolean = false): String {
    findURLsFromString(string, !isMatchingMultiLink).joinToString(separator = "\n").run {
        if (isEmpty()) ToastUtil.makeToast(R.string.paste_fail_msg)
        else ToastUtil.makeToast(R.string.paste_msg)
        return this
    }
}

fun matchUrlFromSharedText(s: String): String {
    findURLsFromString(s, true).joinToString(separator = "\n").run {
        if (isEmpty()) ToastUtil.makeToast(R.string.share_fail_msg)
        //            else makeToast(R.string.share_success_msg)
        return this
    }
}

fun Number?.toBitrateText(): String {
    val br = this?.toFloat() ?: return ""
    return when {
        br <= 0f -> "" // i don't care
        br < 1024f -> "%.1f Kbps".format(br)

        else -> "%.2f Mbps".format(br / 1024f)
    }
}

fun getErrorReport(th: Throwable, url: String): String =
    App.getVersionReport() + "\nURL: ${url}\n${th.message}"

@Deprecated(
    "Use findURLsFromString instead",
    ReplaceWith("findURLsFromString(s, !isMatchingMultiLink).joinToString(separator = \"\\n\")"),
)
fun matchUrlFromString(s: String, isMatchingMultiLink: Boolean = false): String =
    findURLsFromString(s, !isMatchingMultiLink).joinToString(separator = "\n")

fun findURLsFromString(input: String, firstMatchOnly: Boolean = false): List<String> {
    val result = mutableListOf<String>()
    val pattern = Pattern.compile(URL_REGEX_PATTERN)

    with(pattern.matcher(input)) {
        while (find()) {
            val candidate = group().trimEnd(*TRAILING_URL_PUNCTUATION)
            if (isValidHttpUrl(candidate)) {
                result += candidate
                if (firstMatchOnly) return result
            }
        }
    }

    if (result.isEmpty()) {
        val schemelessMatcher = Pattern.compile(SCHEMELESS_VIDEO_URL_PATTERN).matcher(input)
        while (schemelessMatcher.find()) {
            val candidate = "https://" + schemelessMatcher.group().trimEnd(*TRAILING_URL_PUNCTUATION)
            if (isValidHttpUrl(candidate)) {
                result += candidate
                if (firstMatchOnly) return result
            }
        }
    }

    if (result.isEmpty()) {
        val bvMatcher = Pattern.compile(BILIBILI_BV_PATTERN).matcher(input)
        while (bvMatcher.find()) {
            val candidate = "https://www.bilibili.com/video/${bvMatcher.group()}"
            result += candidate
            if (firstMatchOnly) return result
        }
    }
    return result
}

fun Intent.extractSharedUrl(context: Context): String? {
    return when (action) {
        Intent.ACTION_VIEW -> {
            dataString?.trim()?.takeIf { isValidHttpUrl(it) }
        }

        Intent.ACTION_SEND -> {
            val candidates = buildList {
                getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()?.takeIf { it.isNotBlank() }?.let {
                    add(it)
                }
                getCharSequenceExtra(Intent.EXTRA_SUBJECT)?.toString()?.takeIf { it.isNotBlank() }?.let {
                    add(it)
                }
                clipData?.let { data ->
                    for (i in 0 until data.itemCount) {
                        data.getItemAt(i).coerceToText(context)?.toString()?.takeIf { it.isNotBlank() }?.let {
                            add(it)
                        }
                    }
                }
            }
            removeExtra(Intent.EXTRA_TEXT)
            val combined = candidates.joinToString("\n")
            if (combined.isBlank()) return null
            val matched = findURLsFromString(combined, firstMatchOnly = true).firstOrNull()
            if (matched == null) {
                ToastUtil.makeToast(R.string.share_fail_msg)
            }
            matched
        }

        else -> null
    }
}

fun connectWithDelimiter(vararg strings: String?, delimiter: String): String =
    strings
        .toList()
        .filter { !it.isNullOrBlank() }
        .joinToString(separator = delimiter) { it.toString() }

fun connectWithBlank(s1: String, s2: String): String {
    val blank = if (s1.isEmpty() || s2.isEmpty()) "" else " "
    return s1 + blank + s2
}

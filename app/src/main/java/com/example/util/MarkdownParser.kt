package com.example.util

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp

object MarkdownParser {
    fun render(
        markdown: String,
        codeBackground: Color,
        accentColor: Color,
        monoFamily: FontFamily = FontFamily.Monospace,
    ): AnnotatedString {
        if (markdown.isBlank()) return AnnotatedString("")
        return buildAnnotatedString {
            val lines = markdown.lines()
            lines.forEachIndexed { idx, rawLine ->
                val trimmed = rawLine.trimStart()
                when {
                    trimmed.startsWith("### ") -> {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = 16.sp, color = accentColor)) {
                            appendInline(trimmed.removePrefix("### "), codeBackground, monoFamily)
                        }
                    }
                    trimmed.startsWith("## ") -> {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = 18.sp, color = accentColor)) {
                            appendInline(trimmed.removePrefix("## "), codeBackground, monoFamily)
                        }
                    }
                    trimmed.startsWith("# ") -> {
                        withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = accentColor)) {
                            appendInline(trimmed.removePrefix("# "), codeBackground, monoFamily)
                        }
                    }
                    trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = accentColor)) {
                            append("•  ")
                        }
                        appendInline(trimmed.drop(2), codeBackground, monoFamily)
                    }
                    else -> {
                        appendInline(rawLine, codeBackground, monoFamily)
                    }
                }
                if (idx < lines.lastIndex) append("\n")
            }
        }
    }

    private fun AnnotatedString.Builder.appendInline(
        text: String,
        codeBackground: Color,
        monoFamily: FontFamily,
    ) {
        var i = 0
        while (i < text.length) {
            when {
                text.startsWith("**", i) -> {
                    val end = text.indexOf("**", i + 2)
                    if (end != -1) {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(text.substring(i + 2, end))
                        }
                        i = end + 2
                    } else {
                        append("**")
                        i += 2
                    }
                }
                text[i] == '`' -> {
                    val end = text.indexOf('`', i + 1)
                    if (end != -1) {
                        withStyle(
                            SpanStyle(
                                fontFamily = monoFamily,
                                background = codeBackground,
                                fontSize = 13.sp,
                            ),
                        ) {
                            append(" ${text.substring(i + 1, end)} ")
                        }
                        i = end + 1
                    } else {
                        append('`')
                        i++
                    }
                }
                text[i] == '*' -> {
                    val end = text.indexOf('*', i + 1)
                    if (end != -1) {
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                            append(text.substring(i + 1, end))
                        }
                        i = end + 1
                    } else {
                        append('*')
                        i++
                    }
                }
                else -> {
                    append(text[i])
                    i++
                }
            }
        }
    }

    fun applyFormattingSnippet(current: String, token: MarkdownToken): String {
        val separator = if (current.isEmpty() || current.endsWith("\n") || current.endsWith(" ")) "" else " "
        val linePrefix = if (current.isEmpty() || current.endsWith("\n")) "" else "\n"
        return when (token) {
            MarkdownToken.BOLD -> "$current$separator**bold**"
            MarkdownToken.ITALIC -> "$current$separator*italic*"
            MarkdownToken.LIST -> "$current$linePrefix- "
            MarkdownToken.HEADING -> "$current$linePrefix## "
            MarkdownToken.CODE -> "$current$separator`code`"
        }
    }
}

enum class MarkdownToken(val label: String) {
    BOLD("B"),
    ITALIC("I"),
    HEADING("H"),
    LIST("•"),
    CODE("</>"),
}

package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun MarkdownReportText(
    markdown: String,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val lines = markdown.replace("\r\n", "\n").split("\n")
    SelectionContainer {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            var inCodeBlock = false
            val codeBuffer = StringBuilder()

            lines.forEach { rawLine ->
                val trimmed = rawLine.trim()
                if (trimmed.startsWith("```")) {
                    if (!inCodeBlock) {
                        inCodeBlock = true
                        codeBuffer.clear()
                    } else {
                        inCodeBlock = false
                        val blockContent = codeBuffer.toString().trimEnd()
                        if (blockContent.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.surfaceVariant,
                                border = BorderStroke(1.dp, colors.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = blockContent,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily
                                    ),
                                    color = colors.onPrimaryContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                    return@forEach
                }

                if (inCodeBlock) {
                    codeBuffer.appendLine(rawLine)
                    return@forEach
                }

                when {
                    trimmed.isEmpty() -> Spacer(modifier = Modifier.height(2.dp))
                    trimmed.startsWith("### ") -> {
                        Text(
                            text = formatInlineMarkdown(trimmed.removePrefix("### ").trim(), colors),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.secondary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    trimmed.startsWith("## ") || trimmed.startsWith("# ") -> {
                        val headerText = trimmed.trimStart('#', ' ')
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(18.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(colors.primary)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = formatInlineMarkdown(headerText, colors),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.primary
                            )
                        }
                    }
                    trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("• ") -> {
                        val bulletBody = trimmed.drop(2).trim()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 8.dp, start = 4.dp, end = 10.dp)
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(colors.primary)
                            )
                            Text(
                                text = formatInlineMarkdown(bulletBody, colors),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    trimmed.matches(Regex("^\\d+\\.\\s+.*")) -> {
                        val dotIndex = trimmed.indexOf('.')
                        val numberPrefix = trimmed.substring(0, dotIndex + 1)
                        val body = trimmed.substring(dotIndex + 1).trim()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = numberPrefix,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.primary,
                                modifier = Modifier.padding(top = 3.dp, end = 8.dp)
                            )
                            Text(
                                text = formatInlineMarkdown(body, colors),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    trimmed.startsWith("|") && trimmed.endsWith("|") -> {
                        if (!trimmed.replace("|", "").replace("-", "").replace(":", "").isBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.surfaceVariant)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = trimmed.trim('|').replace("|", "  •  "),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily
                                    ),
                                    color = colors.onSurface
                                )
                            }
                        }
                    }
                    else -> {
                        Text(
                            text = formatInlineMarkdown(trimmed, colors),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

private fun formatInlineMarkdown(input: String, colors: ColorScheme): AnnotatedString {
    return buildAnnotatedString {
        var idx = 0
        while (idx < input.length) {
            when {
                input.startsWith("**", idx) -> {
                    val end = input.indexOf("**", idx + 2)
                    if (end != -1) {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = colors.onSurface)) {
                            append(input.substring(idx + 2, end))
                        }
                        idx = end + 2
                    } else {
                        append("**")
                        idx += 2
                    }
                }
                input[idx] == '`' -> {
                    val end = input.indexOf('`', idx + 1)
                    if (end != -1) {
                        withStyle(
                            SpanStyle(
                                fontFamily = JetBrainsMonoFontFamily,
                                color = colors.onPrimaryContainer,
                                background = colors.primaryContainer
                            )
                        ) {
                            append(" ${input.substring(idx + 1, end)} ")
                        }
                        idx = end + 1
                    } else {
                        append('`')
                        idx += 1
                    }
                }
                else -> {
                    append(input[idx])
                    idx += 1
                }
            }
        }
    }
}

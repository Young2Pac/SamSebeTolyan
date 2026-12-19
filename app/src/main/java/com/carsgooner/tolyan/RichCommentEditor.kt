package com.carsgooner.tolyan

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.*
import kotlinx.serialization.*
import kotlinx.serialization.json.Json

@Serializable
data class CommentSpan(
    val start: Int,
    val end: Int,
    val type: String
)

fun parseSpans(json: String): List<CommentSpan> =
    runCatching {
        Json.decodeFromString<List<CommentSpan>>(json)
    }.getOrDefault(emptyList())

fun formatComment(
    text: String,
    spansJson: String,
    dark: Boolean,
    auto: Boolean = true
): AnnotatedString = buildAnnotatedString {
    append(text)

    val green = Color(if (dark) 0xFF69EBA5 else 0xFF007849)
    val red = Color(if (dark) 0xFFFF8080 else 0xFFC62828)
    val yellow = Color(if (dark) 0xFFFFD966 else 0xFF946000)
    val blue = Color(if (dark) 0xFF82C4FF else 0xFF1565C0)

    if (auto) {
        val words = mapOf(
            "сладк|сладост|карамел|шоколад|медов" to yellow,
            "кисл|цитрус|лимон|свеж|мятн" to green,
            "горьк|гореч|приторн|химическ|ужасн" to red,
            "солен|солён|сливоч|молоч|ваниль|фруктов" to blue
        )

        words.forEach { (pattern, color) ->
            Regex(
                "(?<!\\p{L})(?:$pattern)\\p{L}*",
                RegexOption.IGNORE_CASE
            ).findAll(text).forEach {
                addStyle(
                    SpanStyle(
                        color = color,
                        fontWeight = FontWeight.Bold
                    ),
                    it.range.first,
                    it.range.last + 1
                )
            }
        }
    }

    parseSpans(spansJson).forEach { span ->
        val start = span.start.coerceIn(0, text.length)
        val end = span.end.coerceIn(0, text.length)

        if (end > start) {
            val style = when (span.type) {
                "bold" -> SpanStyle(fontWeight = FontWeight.Bold)
                "italic" -> SpanStyle(fontStyle = FontStyle.Italic)
                "underline" -> SpanStyle(
                    textDecoration = TextDecoration.Underline
                )
                "green" -> SpanStyle(color = green)
                "red" -> SpanStyle(color = red)
                "yellow" -> SpanStyle(color = yellow)
                "blue" -> SpanStyle(color = blue)
                else -> SpanStyle()
            }
            addStyle(style, start, end)
        }
    }
}

@Composable
fun RichCommentEditor(
    text: String,
    spansJson: String,
    onChange: (String, String) -> Unit
) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    var value by rememberSaveable(
        stateSaver = TextFieldValue.Saver
    ) {
        mutableStateOf(TextFieldValue(text))
    }

    var hint by remember { mutableStateOf(false) }

    fun apply(type: String) {
        val start = value.selection.min
        val end = value.selection.max

        if (start == end) {
            hint = true
            return
        }

        hint = false

        val colors = setOf("green", "red", "yellow", "blue")
        val result = mutableListOf<CommentSpan>()

        parseSpans(spansJson).forEach { s ->
            val replace = type == "clear" ||
                s.type == type ||
                (type in colors && s.type in colors)

            if (!replace || s.end <= start || s.start >= end) {
                result.add(s)
            } else {
                if (s.start < start)
                    result.add(s.copy(end = start))
                if (s.end > end)
                    result.add(s.copy(start = end))
            }
        }

        if (type != "clear")
            result.add(CommentSpan(start, end, type))

        onChange(value.text, Json.encodeToString(result))
    }

    val tools = listOf(
        "B" to "bold",
        "I" to "italic",
        "U" to "underline",
        "🟢" to "green",
        "🔴" to "red",
        "🟡" to "yellow",
        "🔵" to "blue",
        "Очистить" to "clear"
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            Modifier.fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tools.forEach { (label, type) ->
                FilledTonalButton(
                    onClick = { apply(type) },
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier.defaultMinSize(minWidth = 42.dp)
                ) {
                    Text(
                        label,
                        fontSize = 16.sp,
                        fontWeight = if (type == "bold")
                            FontWeight.Bold else FontWeight.Normal,
                        fontStyle = if (type == "italic")
                            FontStyle.Italic else FontStyle.Normal,
                        textDecoration = if (type == "underline")
                            TextDecoration.Underline else null
                    )
                }
            }
        }

        OutlinedTextField(
            value = value,
            onValueChange = { next ->
                hint = false

                if (next.text != value.text) {
                    val old = value.text
                    val new = next.text
                    val prefix = old.commonPrefixWith(new).length

                    val suffix = old.substring(prefix)
                        .commonSuffixWith(new.substring(prefix)).length

                    val oldEnd = old.length - suffix
                    val delta = new.length - old.length

                    val updated = parseSpans(spansJson).mapNotNull { s ->
                        val start = when {
                            s.start < prefix -> s.start
                            s.start >= oldEnd -> s.start + delta
                            else -> prefix
                        }

                        val end = when {
                            s.end <= prefix -> s.end
                            s.end >= oldEnd -> s.end + delta
                            else -> prefix
                        }

                        if (end > start && start >= 0 && end <= new.length)
                            s.copy(start = start, end = end)
                        else null
                    }

                    onChange(new, Json.encodeToString(updated))
                }
                value = next
            },
            visualTransformation = VisualTransformation { input ->
                TransformedText(
                    formatComment(input.text, spansJson, dark, false),
                    OffsetMapping.Identity
                )
            },
            modifier = Modifier.fillMaxWidth(),
            minLines = 4,
            maxLines = 12,
            shape = RoundedCornerShape(18.dp),
            placeholder = {
                Text("Опиши вкус, запах и свои впечатления…")
            }
        )

        Text(
            if (hint) "Сначала выдели текст"
            else "Выдели слово или его часть и выбери оформление",
            fontSize = 12.sp,
            color = if (hint) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

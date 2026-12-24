package com.example.starborn.ui.exploration

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import com.example.starborn.feature.exploration.presentation.InlineActionSegment

/** Only change spaces in the display copy. Action offsets and authored text stay intact. */
@Composable
fun rememberRoomProse(
    source: AnnotatedString,
    style: TextStyle,
    width: Int,
    actions: List<InlineActionSegment> = emptyList()
): AnnotatedString {
    val measurer = rememberTextMeasurer()
    // The objective glow animates the span colors. It mustn't rerun paragraph layout.
    val display = remember(measurer, width, style, source.text, actions) {
        measurer.wrapRoomProse(source, style, width, actions)
    }
    return remember(source, display) {
        if (display == source.text) source
        else AnnotatedString(display, source.spanStyles, source.paragraphStyles)
    }
}

private const val JOIN = '\u00a0'

fun TextMeasurer.wrapRoomProse(
    source: AnnotatedString,
    style: TextStyle,
    width: Int,
    actions: List<InlineActionSegment>
): String {
    if (width <= 0 || width == Constraints.Infinity || source.isBlank()) return source.text
    val bounds = Constraints(maxWidth = width)
    fun layout(text: String) = measure(
        AnnotatedString(text, source.spanStyles, source.paragraphStyles), style, constraints = bounds
    )

    var text = source.text
    var lines = layout(text)
    if (lines.lineCount <= 1) return text

    // Work left to right. Moving one label may change where the next one falls.
    for (action in actions) {
        val start = action.start
        val end = action.end
        if (end <= start || lines.getLineForOffset(start) == lines.getLineForOffset(end - 1)) continue
        val label = text.substring(start, end)
        if (' ' !in label || '\n' in label) continue
        val candidate = text.replaceRange(start, end, label.replace(' ', JOIN))
        val wrapped = layout(candidate)
        // At large font scales or in a narrow column, allow normal breaks between words.
        if (!wrapped.didOverflowWidth && wrapped.getLineForOffset(start) == wrapped.getLineForOffset(end - 1)) {
            text = candidate
            lines = wrapped
        }
    }

    // Bring a word down to a lone final word, but never add a line or cross a hard break.
    val last = lines.getLineStart(lines.lineCount - 1)
    val tail = text.substring(last).trim()
    if (last < 2 || text[last - 1] != ' ' || text[last - 2].isWhitespace() ||
        tail.isEmpty() || tail.any { it.isWhitespace() }) return text
    val candidate = text.replaceRange(last - 1, last, JOIN.toString())
    val wrapped = layout(candidate)
    val newStart = wrapped.getLineStart(wrapped.lineCount - 1)
    return if (!wrapped.didOverflowWidth && wrapped.lineCount == lines.lineCount &&
        newStart < last && (newStart == 0 || text[newStart - 1] == ' ')) candidate else text
}

package com.example.starborn.desktop

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
import com.example.starborn.feature.exploration.presentation.InlineActionSegment
import com.example.starborn.feature.exploration.presentation.InlineActionTarget
import com.example.starborn.ui.exploration.wrapRoomProse
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class RoomProseTest {
    @get:Rule val compose = createComposeRule()

    @Test fun wrappingUsesActualWidthsAndPreservesOffsetsAndParagraphs() {
        lateinit var measurer: TextMeasurer
        compose.setContent { measurer = rememberTextMeasurer() }
        compose.runOnIdle {
            for (size in listOf(16, 24, 32)) {
                val style = TextStyle(fontSize = size.sp)
                fun width(text: String) = measurer.measure(text, style, softWrap = false).size.width
                val before = "A violet star projector rests here."
                val label = "star projector"
                val start = before.indexOf(label)
                val end = start + label.length
                val action = InlineActionSegment("tin", InlineActionTarget.Npc(label), start, end, false)
                fun wrap(text: String, limit: Int) = measurer.wrapRoomProse(
                    AnnotatedString(text), style, limit, if (text == before) listOf(action) else emptyList()
                )
                val limit = maxOf(width("A violet star"), width(label)) + 2
                val display = wrap(before, limit)
                val lines = measurer.measure(display, style, constraints = Constraints(maxWidth = limit))
                assertEquals(before, display.replace('\u00a0', ' '))
                assertEquals(lines.getLineForOffset(start), lines.getLineForOffset(end - 1))
                assertEquals(before, wrap(before, width(before) + 2))
                assertEquals(label, wrap(before, width("projector") + 1).substring(start, end))
                val shaft = "The lamp hangs on the west jamb."
                val wrapped = wrap(shaft, width(shaft.substringBefore(" jamb")) + 1)
                assertTrue(wrapped.endsWith("west\u00a0jamb."))
                assertEquals("The lamp hangs here.\nWest.", wrap("The lamp hangs here.\nWest.", limit))
            }
        }
    }
}

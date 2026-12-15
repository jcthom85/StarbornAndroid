package com.example.starborn.ui.exploration

import com.example.starborn.domain.model.GenericAction
import com.example.starborn.feature.exploration.presentation.InlineActionPlan
import com.example.starborn.feature.exploration.presentation.InlineActionSegment
import com.example.starborn.feature.exploration.presentation.InlineActionTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomChromeRulesTest {

    @Test
    fun `exit pill avoids internal hub jargon and uses disembark on Astra`() {
        assertEquals("Exit", roomExitPillLabel(isDisembarking = false))
        assertEquals("Disembark", roomExitPillLabel(isDisembarking = true))
        assertEquals("Exit to Homestead Quarter", roomExitAccessibilityLabel("Homestead Quarter", isDisembarking = false))
        assertEquals("Disembark from the Astra", roomExitAccessibilityLabel("Cargo ramp", isDisembarking = true))
    }

    @Test
    fun `prose auto-collapses only on unchanged revisited lit rooms`() {
        val prose = "Ore belts clatter overhead."
        assertFalse(shouldAutoCollapseRoomProse("mine_conveyor", prose, isDark = false, previousSeenDescriptionForRoom = null))
        assertTrue(shouldAutoCollapseRoomProse("mine_conveyor", prose, isDark = false, previousSeenDescriptionForRoom = prose))
        assertFalse(shouldAutoCollapseRoomProse("mine_conveyor", "The ore belt is now silent.", isDark = false, previousSeenDescriptionForRoom = prose))
        assertFalse(shouldAutoCollapseRoomProse("mine_conveyor", prose, isDark = true, previousSeenDescriptionForRoom = prose))
    }

    @Test
    fun `pending room inspections count only unlocked uninspected room actions`() {
        val plan = InlineActionPlan(
            description = "Inspect relay, locked hatch, done crate, talk to Jed.",
            segments = listOf(
                InlineActionSegment("a1", InlineActionTarget.Room(GenericAction("relay", "inspect")), 8, 13, locked = false, inspected = false),
                InlineActionSegment("a2", InlineActionTarget.Room(GenericAction("hatch", "inspect")), 15, 27, locked = true, inspected = false),
                InlineActionSegment("a3", InlineActionTarget.Room(GenericAction("crate", "inspect")), 29, 39, locked = false, inspected = true),
                InlineActionSegment("n1", InlineActionTarget.Npc("Jed"), 49, 52, locked = false, inspected = false)
            )
        )
        assertEquals(1, countPendingRoomInspections(plan))
        assertEquals(0, countPendingRoomInspections(null))
    }
}

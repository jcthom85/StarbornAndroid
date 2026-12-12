package com.example.starborn.domain.narrative

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.domain.model.GameEvent
import com.example.starborn.domain.model.Room
import com.example.starborn.feature.exploration.presentation.resolveRoomDescription
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** D01: Cross-world optional observation of Jed's metal carving (W1 bunk -> W6 echo bench). */
class JedCarvingDiscoveryTest {
    private val reader = AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance)
    private val rooms = reader.readList<Room>("rooms.json")
    private val events = reader.readList<GameEvent>("events.json")

    @Test
    fun bunkNettingEstablishesUnevenNotchAndWorkbenchCallbackGatesOnExistingMilestone() {
        val nettingEvent = events.single { it.id == "w1_mq01_check_netting" }
        assertTrue(nettingEvent.repeatable)
        assertTrue(nettingEvent.actions.any { it.type == "set_milestone" && it.milestone == "ms_w1_mq01_netting_checked" })
        val narration = nettingEvent.actions.single { it.type == "narrate" }.message.orEmpty()
        assertTrue("W1 netting narration should establish the uneven notch detail", narration.contains("uneven notch"))

        val workbench = rooms.single { it.id == "source_echo_workbench" }
        // Missed / old save fallback stays complete and standalone
        assertFalse(workbench.description.contains("uneven notch"))
        assertTrue(workbench.description.contains("Jed echo"))

        // Observed variant reflects the too-perfect carving without altering actions
        val callback = workbench.descriptionVariants.single {
            it.requiresMilestones == listOf("ms_w1_mq01_netting_checked")
        }
        assertTrue(callback.description.orEmpty().contains("mirror symmetry"))
        assertTrue(callback.description.orEmpty().contains("uneven notch"))
        assertTrue(callback.description.orEmpty().contains("Jed echo"))
        assertTrue(callback.description.orEmpty().contains("crystalline arcade console"))
        assertEquals(2, workbench.actions.size)
        assertEquals(workbench.description, resolveRoomDescription(workbench, emptyMap(), emptySet(), false))
        val seen = setOf("ms_w1_mq01_netting_checked")
        assertEquals(callback.description, resolveRoomDescription(workbench, emptyMap(), seen, false))
    }
}

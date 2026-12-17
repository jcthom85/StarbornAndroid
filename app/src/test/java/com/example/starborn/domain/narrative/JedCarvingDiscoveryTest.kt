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

        val novaBunk = rooms.single { it.id == "pit_nova_bunk" }
        for (state in listOf(mapOf("light_on" to true), mapOf("light_on" to true, "conduit_isolated" to true))) {
            val litProse = resolveRoomDescription(novaBunk, state, emptySet(), false).orEmpty()
            assertTrue("Lit bunk state $state must keep cargo netting inline link", litProse.contains("cargo netting"))
            assertTrue("Lit bunk state $state must visibly hook Jed's metal bird", litProse.contains("metal bird"))
        }

        val workbench = rooms.single { it.id == "source_echo_workbench" }
        // Missed / old save fallback stays complete and standalone
        assertFalse(workbench.description.contains("uneven notch"))
        assertTrue(workbench.description.contains("Jed echo"))

        // Let the player check the underside before revealing what is missing.
        val callback = workbench.descriptionVariants.single {
            it.requiresMilestones == listOf("ms_w1_mq01_netting_checked")
        }
        assertTrue(callback.description.orEmpty().contains("mirror symmetry"))
        assertFalse(callback.description.orEmpty().contains("uneven notch"))
        assertTrue(callback.description.orEmpty().contains("[action:Turn it over|Turn it over]"))
        val bird = workbench.actions.single { it["name"] == "Turn it over" }
        assertEquals("ms_w1_mq01_netting_checked", bird["show_when_milestone"])
        assertTrue(bird["inspect_message"].toString().contains("uneven notch"))
        assertFalse(bird.containsKey("action_event"))
        assertTrue(callback.description.orEmpty().contains("Jed echo"))
        assertFalse(workbench.description.contains("crystalline arcade console"))
        assertFalse(callback.description.orEmpty().contains("crystalline arcade console"))
        assertEquals(2, workbench.actions.size)
        val amphitheater = rooms.single { it.id == "source_spire_thought_node_scale_02" }
        assertTrue(amphitheater.actions.any { it["discovery_cabinet_id"] == "harmonic_pulse" })
        assertEquals(workbench.description, resolveRoomDescription(workbench, emptyMap(), emptySet(), false))
        val seen = setOf("ms_w1_mq01_netting_checked")
        assertEquals(callback.description, resolveRoomDescription(workbench, emptyMap(), seen, false))
    }

    @Test
    fun worldSixCampfireAndMemoryStairReflectEarnedArcadeAndRylosCallbacksWithoutSpoiling() {
        val campfire = rooms.single { it.id == "source_campfire" }
        val reunitedOnly = resolveRoomDescription(campfire, emptyMap(), setOf("ms_w6_mq26_complete"), false).orEmpty()
        assertFalse(reunitedOnly.contains("arcade chairs"))
        val reunitedWithArcade = resolveRoomDescription(
            campfire, emptyMap(), setOf("ms_w6_mq26_complete", "ms_all_arcade_cabinets_restored"), false
        ).orEmpty()
        assertTrue(reunitedWithArcade.contains("arcade chairs"))
        assertTrue(reunitedWithArcade.contains("[action:crew supply cache|crew supply pack]"))

        val stair = rooms.single { it.id == "source_memory_stair" }
        val preOfferDefault = resolveRoomDescription(stair, emptyMap(), emptySet(), false).orEmpty()
        assertFalse(preOfferDefault.contains("Rylos"))
        val preOfferRylos = resolveRoomDescription(stair, emptyMap(), setOf("ms_w4_rylos_confronted"), false).orEmpty()
        assertTrue(preOfferRylos.contains("Rylos"))
        assertTrue("Pre-offer callback must stay neutral before refusal", preOfferRylos.contains("East is shut."))
        // Refused and ascent_open states still take precedence over the pre-offer Rylos variant
        val ascentOpen = resolveRoomDescription(
            stair, mapOf("ascent_open" to true), setOf("ms_w4_rylos_confronted"), false
        ).orEmpty()
        assertTrue(ascentOpen.contains("opens east"))
    }
}

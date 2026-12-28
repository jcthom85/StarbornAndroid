package com.example.starborn.domain.playtest

import com.example.starborn.core.MoshiProvider
import com.example.starborn.data.local.EnvironmentalEffectsQuality
import com.example.starborn.data.local.UserSettings
import com.example.starborn.domain.environment.*
import com.example.starborn.domain.model.*
import com.example.starborn.feature.exploration.presentation.*
import com.squareup.moshi.Types
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class World2PlateTest {
    private val assets = File("src/main/assets").takeIf { it.isDirectory } ?: File("app/src/main/assets")
    private val rooms = MoshiProvider.instance.adapter<List<Room>>(
        Types.newParameterizedType(List::class.java, Room::class.java)
    ).fromJson(assets.resolve("rooms.json").readText())!!.filter { it.id.startsWith("sector9_") || it.id == "astra_bridge" }

    @Test fun bothCompositionsUseOnlyExistingTextActions() {
        val ids = mutableSetOf<String>()
        for (room in rooms) {
            val hotspots = RoomTouchHotspots.forRoom(room.id, room.backgroundImage, false)
            val prose = listOf(room.description) + room.descriptionVariants.map { it.description }
            for (target in hotspots) {
                assertTrue(ids.add(target.id))
                assertTrue(target.label.isNotBlank())
                val spec = room.actions.single { it["name"] == target.actionName }
                val action = when (spec["type"]) {
                    "rest_stop" -> RestStopAction(target.actionName)
                    "shop" -> ShopAction(target.actionName, spec["shop_id"] as? String)
                    else -> GenericAction(target.actionName, spec["type"].toString(), spec["action_event"] as? String)
                }
                assertSame(action, RoomTouchHotspots.resolveAction(target, listOf(action)))
                assertNull(RoomTouchHotspots.resolveAction(target, emptyList()))
                assertTrue(target.id, prose.any { text ->
                    buildInlineActionPlan(text, listOf(action), emptyMap(), room)?.segments.orEmpty().any {
                        (it.target as? InlineActionTarget.Room)?.action === action
                    }
                })
                for (box in listOf(target.bounds, requireNotNull(target.wideBounds))) {
                    assertTrue(box.left in 0f..box.right && box.right <= 1 && box.top in 0f..box.bottom && box.bottom <= 1)
                }
            }
        }
        assertEquals(50, ids.size)
    }

    @Test fun allRoomsRespectEffectsPreferencesAndPowerState() {
        val resolver = EnvironmentalEffectResolver(MoshiProvider.instance.adapter(EnvironmentalEffectCatalog::class.java)
            .fromJson(assets.resolve("environmental_effects.json").readText())!!) { fail(it) }
        assertEquals(94, rooms.size)
        for (room in rooms) {
            assertEquals(emptyList<String>(), resolver.validateRoom(room))
            for (wide in listOf(false, true)) {
                fun effects(settings: UserSettings, vararg flags: String) =
                    resolver.resolve(room, emptyMap(), flags.toSet(), settings, widescreen = wide)
                assertTrue(effects(UserSettings(environmentalEffectsQuality = EnvironmentalEffectsQuality.OFF)).isEmpty())
                assertTrue(effects(UserSettings(environmentalEffectsQuality = EnvironmentalEffectsQuality.REDUCED))
                    .all { !it.flashes && !it.fieldMotion && it.speedScale < 1f })
                val safe = UserSettings(disableFlashes = true)
                assertFalse(effects(safe).any { it.flashes || it.id == "deck_lights" })
                assertFalse(effects(safe, "ms_w2_stasis_awake").any { it.id == "ice_crystals" })
                assertEquals(room.id in setOf("sector9_hangar_bay", "astra_bridge"),
                    effects(safe, "ms_w2_bridge_installed").any { it.id == "deck_lights" && !it.flashes })
            }
        }
    }

    @Test fun consequencesReplaceTheArrivalDescription() {
        fun after(id: String, flag: String, detail: String, state: Map<String, Boolean> = emptyMap()) {
            val room = rooms.single { it.id == "sector9_$id" }
            val text = resolveRoomDescription(room, state, setOf(flag), false)!!
            assertNotEquals(room.description, text)
            assertTrue(text, text.contains(detail, true))
        }
        after("stream_falls", "ms_penny_wrestle_completed", "pawprints")
        after("coastal_research_station", "ms_megan_wetland_favor_completed", "clear water")
        after("beach_cove", "ms_kaelen_patrol_acknowledged", "call signs")
        after("canopy", "ms_w2_flora_ferns_scanned", "sample tag")
        after("stream_sunken_passage", "", "exposed stairs", mapOf("sluice_drained" to true))
        after("hangar_bay", "ms_w2_bridge_installed", "amber lights")
    }
}

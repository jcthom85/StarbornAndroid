package com.example.starborn.feature.exploration

import com.example.starborn.domain.model.GenericAction
import com.example.starborn.domain.model.ToggleAction
import com.example.starborn.feature.exploration.presentation.HotspotInteractionKind
import com.example.starborn.feature.exploration.presentation.NormalizedRect
import com.example.starborn.feature.exploration.presentation.RoomTouchHotspots
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomTouchHotspotsTest {
    @Test fun mineArtTargetsHaveActionsOnBothPlatesAndStayOnScreen() {
        val reader = com.example.starborn.data.assets.AssetJsonReader(
            com.example.starborn.core.platform.DesktopAssetProvider(), com.example.starborn.core.MoshiProvider.instance)
        val rooms = reader.readList<com.example.starborn.domain.model.Room>("rooms.json")
        val ids = mutableSetOf<String>()
        for (room in rooms.filter { it.backgroundImage.contains("world_1/") }) {
            val targets = RoomTouchHotspots.forRoom(room.id, room.backgroundImage, false)
            for (target in targets) {
                assertTrue(target.id, ids.add(target.id))
                assertTrue(target.id, room.actions.any { it["name"] == target.actionName &&
                    (target.actionEvent == null || it["action_event"] == target.actionEvent) })
                assertTrue(target.id, target.label.isNotBlank())
                val wide = requireNotNull(target.wideBounds)
                assertTrue(target.id, wide.left >= 0 && wide.top >= 0 && wide.right <= 1 && wide.bottom <= 1 &&
                    wide.right > wide.left && wide.bottom > wide.top)
                for (width in listOf(360f, 412f)) {
                    val hit = requireNotNull(RoomTouchHotspots.projectToView(target.bounds,
                        target.artWidth, target.artHeight, width, 800f, 48f,
                        RoomTouchHotspots.horizontalBias(room.backgroundImage))) { target.id }
                    assertTrue(target.id, hit.left >= 0 && hit.right <= width && hit.width >= 47.99f && hit.height >= 47.99f)
                }
            }
        }
        assertTrue(ids.containsAll(listOf("pit_nova_bunk_projector", "mine_shunt_datapad",
            "launch_checkpoint_rack", "echo_heart_fork", "workshop_yard_diagnostic")))
    }


    @Test
    fun centeredCropProjectionMatchesReferenceNarrowAndTallViewports() {
        val bounds = NormalizedRect(left = 0.40f, top = 0.30f, right = 0.60f, bottom = 0.50f)

        // Reference portrait 720x1600 (1088x1920 art -> scale = 1600/1920 = 0.83333)
        val ref = RoomTouchHotspots.projectToView(bounds, 1088, 1920, 720f, 1600f)!!
        assertEquals(360f, ref.centerX, 0.5f)
        assertEquals(640f, ref.centerY, 0.5f)
        assertTrue(ref.contains(360f, 640f))

        // Narrow 360x800
        val narrow = RoomTouchHotspots.projectToView(bounds, 1088, 1920, 360f, 800f)!!
        assertEquals(180f, narrow.centerX, 0.5f)
        assertEquals(320f, narrow.centerY, 0.5f)

        // Tall 1080x2400
        val tall = RoomTouchHotspots.projectToView(bounds, 1088, 1920, 1080f, 2400f)!!
        assertEquals(540f, tall.centerX, 0.5f)
        assertEquals(960f, tall.centerY, 0.5f)
    }

    @Test
    fun minimumTouchTargetExpandsSmallHotspotToAccessibleSize() {
        val tiny = NormalizedRect(left = 0.49f, top = 0.49f, right = 0.51f, bottom = 0.51f)
        val projected = RoomTouchHotspots.projectToView(tiny, 1088, 1920, 720f, 1600f, minTouchSizePx = 96f)!!
        assertTrue("Width should expand to >= 96px, was ${projected.width}", projected.width >= 95.5f)
        assertTrue("Height should expand to >= 96px, was ${projected.height}", projected.height >= 95.5f)
    }

    @Test
    fun workshopCutoffLeverIsOnlyActiveDuringSetpieceWithMatchingArt() {
        val noSetpiece = RoomTouchHotspots.forRoom(
            roomId = "workshop_floor",
            resolvedArtPath = "images/cinematics/w1_cutter_surge_arc_v1_workshop.webp",
            hasActiveSetpiece = false
        )
        assertTrue(noSetpiece.isEmpty())

        val wrongArt = RoomTouchHotspots.forRoom(
            roomId = "workshop_floor",
            resolvedArtPath = "images/rooms/world_1/pilot/workshop_floor.webp",
            hasActiveSetpiece = true
        )
        assertTrue(wrongArt.isEmpty())

        val active = RoomTouchHotspots.forRoom(
            roomId = "workshop_floor",
            resolvedArtPath = "images/cinematics/w1_cutter_surge_arc_v1_workshop.webp",
            hasActiveSetpiece = true
        )
        assertEquals(1, active.size)
        assertEquals(HotspotInteractionKind.PULL_DOWN, active.single().interactionKind)
    }

    @Test
    fun hotspotResolutionSharesCurrentRoomActionAvailability() {
        val bunkHotspots = RoomTouchHotspots.forRoom(
            roomId = "pit_nova_bunk",
            resolvedArtPath = "images/rooms/world_1/upgraded/pit_nova_bunk.webp",
            hasActiveSetpiece = false
        )
        val light = bunkHotspots.single { it.actionName == "bunk light" }
        val netting = bunkHotspots.single { it.actionName == "cargo netting" }
        val toggle = ToggleAction(
            name = "bunk light",
            stateKey = "light_on",
            popupTitle = null,
            labelOn = "Turn on",
            labelOff = "Turn off",
            actionEventOn = "w1_mq01_turn_on_bunk_light",
            actionEventOff = "w1_mq01_turn_off_bunk_light"
        )
        assertEquals(toggle, RoomTouchHotspots.resolveAction(light, listOf(toggle)))
        assertNull(RoomTouchHotspots.resolveAction(netting, listOf(toggle)))
        val inspect = GenericAction(type = "generic", name = "cargo netting", actionEvent = "w1_mq01_check_netting")
        assertEquals(inspect, RoomTouchHotspots.resolveAction(netting, listOf(toggle, inspect)))
        assertNull("Unavailable action must not be resurrected by hotspot", RoomTouchHotspots.resolveAction(light, emptyList()))

        val ringHotspots = RoomTouchHotspots.forRoom(
            roomId = "sector9_stasis_ring_array",
            resolvedArtPath = "images/rooms/world_2/upgraded/stasis_ring_array.webp",
            hasActiveSetpiece = false
        )
        val ringAction = GenericAction(type = "generic", name = "ring console", actionEvent = "w2_mq03_align_complete")
        assertNotNull(RoomTouchHotspots.resolveAction(ringHotspots.single(), listOf(ringAction)))
    }
}

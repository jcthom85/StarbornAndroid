package com.example.starborn.feature.exploration.presentation

import com.example.starborn.domain.model.GenericAction
import com.example.starborn.domain.model.RoomAction
import kotlin.math.max
import kotlin.math.min

enum class HotspotInteractionKind {
    TAP,
    PULL_DOWN
}

data class NormalizedRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

data class ProjectedRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = (right - left).coerceAtLeast(0f)
    val height: Float get() = (bottom - top).coerceAtLeast(0f)
    val centerX: Float get() = (left + right) * 0.5f
    val centerY: Float get() = (top + bottom) * 0.5f

    fun contains(x: Float, y: Float): Boolean =
        x >= left && x <= right && y >= top && y <= bottom
}

data class RoomTouchHotspot(
    val id: String,
    val roomId: String,
    val artPathSuffix: String,
    val artWidth: Int = 1088,
    val artHeight: Int = 1920,
    val actionName: String,
    val actionEvent: String? = null,
    val bounds: NormalizedRect,
    val interactionKind: HotspotInteractionKind = HotspotInteractionKind.TAP,
    val label: String,
    val hint: String? = null,
    val requireRoomSetpiece: Boolean = false,
    val wideBounds: NormalizedRect? = null
)

object RoomTouchHotspots {

    // A centered crop on a tall phone cuts the projector off the right side of the bunk.
    fun horizontalBias(path: String?): Float =
        if (path?.endsWith("/pit_nova_bunk.webp") == true) .75f else 0f

    // The widescreen plates recompose the scene. Register the objects independently.
    private fun mineObject(
        room: String, key: String, action: String, label: String,
        portrait: NormalizedRect, wide: NormalizedRect, event: String? = null
    ): RoomTouchHotspot {
        val folder = if (room == "workshop_yard" || room == "workshop_floor") "pilot" else "upgraded"
        return RoomTouchHotspot(
            id = "${room}_$key", roomId = room, artPathSuffix = "world_1/$folder/$room.webp",
            actionName = action, label = label, actionEvent = event, bounds = portrait, wideBounds = wide
        )
    }

    private val hotspots = listOf(
        mineObject("pit_nova_bunk", "light", "bunk light", "Toggle bunk light",
            NormalizedRect(.66f, .36f, .80f, .45f), NormalizedRect(.55f, .36f, .60f, .44f)),
        mineObject("pit_nova_bunk", "netting", "cargo netting", "Inspect cargo netting",
            NormalizedRect(.29f, .27f, .76f, .36f), NormalizedRect(.41f, .27f, .59f, .36f), "w1_mq01_check_netting"),
        mineObject("pit_nova_bunk", "panel", "door control panel", "Inspect door control panel",
            NormalizedRect(.82f, .33f, .93f, .43f), NormalizedRect(.60f, .33f, .64f, .43f), "w1_mq01_inspect_safety_fault"),
        mineObject("pit_nova_bunk", "projector", "star projector", "Try the star projector",
            NormalizedRect(.83f, .46f, .97f, .54f), NormalizedRect(.61f, .46f, .66f, .54f), "w1_bunk_projector"),
        mineObject("pit_jed_bunk", "manuals", "manuals", "Read Jed’s repair notes",
            NormalizedRect(.44f, .30f, .62f, .36f), NormalizedRect(.47f, .30f, .52f, .36f)),
        mineObject("pit_jed_bunk", "case", "tool case", "Inspect Jed’s tool case",
            NormalizedRect(.61f, .21f, .79f, .29f), NormalizedRect(.53f, .21f, .59f, .29f), "w1_loot_jed_bunk_tools"),
        mineObject("pit_L2_corridor", "pods_left", "sleeping pods", "Inspect sleeping pods on the left",
            NormalizedRect(.05f, .34f, .23f, .72f), NormalizedRect(.19f, .32f, .37f, .71f)),
        mineObject("pit_L2_corridor", "pods_right", "sleeping pods", "Inspect sleeping pods on the right",
            NormalizedRect(.77f, .34f, .95f, .72f), NormalizedRect(.63f, .32f, .81f, .71f)),
        mineObject("workshop_yard", "diagnostic", "loader diagnostic strip", "Read the loader diagnostic strip",
            NormalizedRect(.39f, .42f, .54f, .49f), NormalizedRect(.46f, .41f, .52f, .50f), "w1_mq01_inspect_loader_relay"),
        mineObject("workshop_floor", "bench", "repair bench", "Use the repair bench",
            NormalizedRect(.26f, .35f, .63f, .45f), NormalizedRect(.42f, .35f, .54f, .45f)),
        mineObject("workshop_floor", "dial", "mining cutter", "Inspect the cutter governor",
            NormalizedRect(.28f, .35f, .58f, .43f), NormalizedRect(.43f, .35f, .53f, .43f), "w1_mq01_cutter_governor_choice"),
        mineObject("workshop_floor", "test", "live cutter test", "Run the live cutter test",
            NormalizedRect(.86f, .28f, .97f, .38f), NormalizedRect(.65f, .30f, .72f, .43f), "w1_mq01_cutter_surge"),
        mineObject("checkpoint_bay", "reader", "badge reader", "Read the badge scanner",
            NormalizedRect(.49f, .43f, .60f, .52f), NormalizedRect(.49f, .43f, .54f, .52f)),
        mineObject("checkpoint_booth", "slip", "printed order", "Read the printed order",
            NormalizedRect(.61f, .46f, .80f, .52f), NormalizedRect(.53f, .46f, .60f, .52f)),
        mineObject("admin_security", "clamp", "lift clamp", "Check the lift clamp",
            NormalizedRect(.30f, .44f, .68f, .54f), NormalizedRect(.43f, .43f, .56f, .54f)),
        mineObject("mine_junction", "power", "junction breaker box", "Check junction power",
            NormalizedRect(.42f, .34f, .57f, .43f), NormalizedRect(.47f, .34f, .53f, .43f)),
        mineObject("mine_junction", "diverter", "track diverter lever", "Operate the track diverter",
            NormalizedRect(.37f, .57f, .63f, .66f), NormalizedRect(.45f, .57f, .55f, .66f)),
        mineObject("mine_shunt", "datapad", "crew datapad", "Read the crew datapad",
            NormalizedRect(.79f, .75f, .97f, .85f), NormalizedRect(.58f, .74f, .68f, .86f), "read_datapad_sq05"),
        mineObject("mine_shunt", "roll", "Restore the roll", "Restore the shift roll",
            NormalizedRect(.38f, .19f, .62f, .26f), NormalizedRect(.45f, .18f, .55f, .27f), "w1_restore_roll"),
        mineObject("echo_heart", "fork", "tuning fork", "Inspect the tuning fork",
            NormalizedRect(.39f, .28f, .60f, .52f), NormalizedRect(.46f, .28f, .54f, .52f)),
        mineObject("launch_lift", "brake", "override panel", "Inspect the manual brake",
            NormalizedRect(.83f, .51f, .98f, .62f), NormalizedRect(.60f, .50f, .66f, .61f)),
        mineObject("launch_checkpoint", "rack", "checkpoint", "Check the ordnance rack",
            NormalizedRect(.35f, .37f, .65f, .56f), NormalizedRect(.45f, .37f, .55f, .56f), "w1_sq04_checkpoint_override"),
        mineObject("launch_bay", "hatch", "escape pod", "Inspect the escape pod",
            NormalizedRect(.37f, .47f, .63f, .58f), NormalizedRect(.45f, .47f, .55f, .58f)),
        mineObject("launch_pod", "socket", "Chime socket", "Inspect the Chime socket",
            NormalizedRect(.39f, .47f, .61f, .60f), NormalizedRect(.45f, .47f, .55f, .60f)),
        // T01: Sector 9 Stasis Ring Array physical console
        RoomTouchHotspot(
            id = "sector9_stasis_ring_console",
            roomId = "sector9_stasis_ring_array",
            artPathSuffix = "world_2/upgraded/stasis_ring_array.webp",
            actionName = "ring console",
            actionEvent = "w2_mq03_align_complete",
            bounds = NormalizedRect(left = 0.24f, top = 0.50f, right = 0.76f, bottom = 0.64f),
            interactionKind = HotspotInteractionKind.TAP,
            label = "Use ring console",
            hint = "Tap to align stasis rings"
        ),
        // T01 / W02: Workshop cutoff lever under load
        RoomTouchHotspot(
            id = "workshop_floor_cutoff_lever",
            roomId = "workshop_floor",
            artPathSuffix = "cinematics/w1_cutter_surge_arc_v1_workshop.webp",
            actionName = "Cut bench power",
            actionEvent = "w1_mq01_cut_test_power",
            bounds = NormalizedRect(left = 0.42f, top = 0.25f, right = 0.64f, bottom = 0.45f),
            interactionKind = HotspotInteractionKind.PULL_DOWN,
            label = "Red lever. Cut bench power",
            requireRoomSetpiece = true
        )
    )

    fun forRoom(
        roomId: String?,
        resolvedArtPath: String?,
        hasActiveSetpiece: Boolean
    ): List<RoomTouchHotspot> {
        if (roomId.isNullOrBlank() || resolvedArtPath.isNullOrBlank()) return emptyList()
        return hotspots.filter { hotspot ->
            hotspot.roomId.equals(roomId, ignoreCase = true) &&
                resolvedArtPath.endsWith(hotspot.artPathSuffix, ignoreCase = true) &&
                (hotspot.requireRoomSetpiece == hasActiveSetpiece)
        }
    }

    fun resolveAction(
        hotspot: RoomTouchHotspot,
        availableActions: List<RoomAction>
    ): RoomAction? {
        if (availableActions.isEmpty()) return null
        hotspot.actionEvent?.let { eventId ->
            availableActions.firstOrNull { action ->
                (action as? GenericAction)?.actionEvent.equals(eventId, ignoreCase = true)
            }?.let { return it }
        }
        return availableActions.firstOrNull { action ->
            action.name.equals(hotspot.actionName, ignoreCase = true)
        }
    }

    /**
     * Projects normalized artwork coordinates onto the view using ContentScale.Crop math:
     * s = max(viewWidth / artWidth, viewHeight / artHeight)
     * x = (viewWidth - artWidth * s) * (1 + horizontalBias) / 2 + u * artWidth * s
     * y = (viewHeight - artHeight * s) / 2 + v * artHeight * s
     */
    fun projectToView(
        bounds: NormalizedRect,
        artWidth: Int,
        artHeight: Int,
        viewWidth: Float,
        viewHeight: Float,
        minTouchSizePx: Float = 0f,
        horizontalBias: Float = 0f
    ): ProjectedRect? {
        if (artWidth <= 0 || artHeight <= 0 || viewWidth <= 0f || viewHeight <= 0f) return null
        val aw = artWidth.toFloat()
        val ah = artHeight.toFloat()
        val scale = max(viewWidth / aw, viewHeight / ah)
        val offsetX = (viewWidth - aw * scale) * 0.5f * (1f + horizontalBias)
        val offsetY = (viewHeight - ah * scale) * 0.5f

        var left = offsetX + bounds.left * aw * scale
        var top = offsetY + bounds.top * ah * scale
        var right = offsetX + bounds.right * aw * scale
        var bottom = offsetY + bounds.bottom * ah * scale

        // Reject if completely outside the visible viewport
        if (right <= 0f || left >= viewWidth || bottom <= 0f || top >= viewHeight) return null

        // Clip to viewport
        left = max(0f, left)
        top = max(0f, top)
        right = min(viewWidth, right)
        bottom = min(viewHeight, bottom)

        // Expand centered around target to meet accessible minimum touch area when requested
        if (minTouchSizePx > 0f) {
            val w = right - left
            if (w < minTouchSizePx) {
                val target = min(minTouchSizePx, viewWidth)
                left = (left + (w - target) / 2f).coerceIn(0f, viewWidth - target)
                right = left + target
            }
            val h = bottom - top
            if (h < minTouchSizePx) {
                val target = min(minTouchSizePx, viewHeight)
                top = (top + (h - target) / 2f).coerceIn(0f, viewHeight - target)
                bottom = top + target
            }
        }
        return ProjectedRect(left, top, right, bottom)
    }
}

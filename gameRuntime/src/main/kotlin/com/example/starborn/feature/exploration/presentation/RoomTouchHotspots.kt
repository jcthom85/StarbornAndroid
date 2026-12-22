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
    val requireRoomSetpiece: Boolean = false
)

object RoomTouchHotspots {

    private val trialHotspots: List<RoomTouchHotspot> = listOf(
        // T01: Nova's bunk bedside light switch
        RoomTouchHotspot(
            id = "pit_nova_bunk_light",
            roomId = "pit_nova_bunk",
            artPathSuffix = "world_1/upgraded/pit_nova_bunk.webp",
            actionName = "bunk light",
            bounds = NormalizedRect(left = 0.66f, top = 0.36f, right = 0.80f, bottom = 0.45f),
            interactionKind = HotspotInteractionKind.TAP,
            label = "Toggle bunk light",
            hint = "Tap to toggle bunk light"
        ),
        RoomTouchHotspot(
            id = "pit_nova_bunk_netting",
            roomId = "pit_nova_bunk",
            artPathSuffix = "world_1/upgraded/pit_nova_bunk.webp",
            actionName = "cargo netting",
            actionEvent = "w1_mq01_check_netting",
            bounds = NormalizedRect(left = 0.065f, top = 0.60f, right = 0.20f, bottom = 0.77f),
            label = "Inspect cargo netting"
        ),
        RoomTouchHotspot(
            id = "pit_nova_bunk_panel",
            roomId = "pit_nova_bunk",
            artPathSuffix = "world_1/upgraded/pit_nova_bunk.webp",
            actionName = "door control panel",
            actionEvent = "w1_mq01_inspect_safety_fault",
            bounds = NormalizedRect(left = 0.824f, top = 0.332f, right = 0.931f, bottom = 0.436f),
            label = "Inspect door control panel"
        ),
        // T01: Pod Row sleeping pods (left and right stacks resolve to one action)
        RoomTouchHotspot(
            id = "pit_L2_corridor_pods_left",
            roomId = "pit_L2_corridor",
            artPathSuffix = "world_1/upgraded/pit_L2_corridor.webp",
            actionName = "sleeping pods",
            bounds = NormalizedRect(left = 0.05f, top = 0.34f, right = 0.23f, bottom = 0.72f),
            interactionKind = HotspotInteractionKind.TAP,
            label = "Inspect sleeping pods",
            hint = "Tap to inspect sleeping pods"
        ),
        RoomTouchHotspot(
            id = "pit_L2_corridor_pods_right",
            roomId = "pit_L2_corridor",
            artPathSuffix = "world_1/upgraded/pit_L2_corridor.webp",
            actionName = "sleeping pods",
            bounds = NormalizedRect(left = 0.77f, top = 0.34f, right = 0.95f, bottom = 0.72f),
            interactionKind = HotspotInteractionKind.TAP,
            label = "Inspect sleeping pods",
            hint = "Tap to inspect sleeping pods"
        ),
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
        return trialHotspots.filter { hotspot ->
            hotspot.roomId.equals(roomId, ignoreCase = true) &&
                resolvedArtPath.endsWith(hotspot.artPathSuffix, ignoreCase = true) &&
                (!hotspot.requireRoomSetpiece || hasActiveSetpiece)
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
     * Projects normalized artwork coordinates onto the view using centered ContentScale.Crop math:
     * s = max(viewWidth / artWidth, viewHeight / artHeight)
     * x = (viewWidth - artWidth * s) / 2 + u * artWidth * s
     * y = (viewHeight - artHeight * s) / 2 + v * artHeight * s
     */
    fun projectToView(
        bounds: NormalizedRect,
        artWidth: Int,
        artHeight: Int,
        viewWidth: Float,
        viewHeight: Float,
        minTouchSizePx: Float = 0f
    ): ProjectedRect? {
        if (artWidth <= 0 || artHeight <= 0 || viewWidth <= 0f || viewHeight <= 0f) return null
        val aw = artWidth.toFloat()
        val ah = artHeight.toFloat()
        val scale = max(viewWidth / aw, viewHeight / ah)
        val offsetX = (viewWidth - aw * scale) * 0.5f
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
                val pad = (minTouchSizePx - w) * 0.5f
                left = (left - pad).coerceAtLeast(0f)
                right = (right + pad).coerceAtMost(viewWidth)
            }
            val h = bottom - top
            if (h < minTouchSizePx) {
                val pad = (minTouchSizePx - h) * 0.5f
                top = (top - pad).coerceAtLeast(0f)
                bottom = (bottom + pad).coerceAtMost(viewHeight)
            }
        }
        return ProjectedRect(left, top, right, bottom)
    }
}

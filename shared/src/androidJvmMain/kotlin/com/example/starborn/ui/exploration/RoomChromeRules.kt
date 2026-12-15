package com.example.starborn.ui.exploration

import com.example.starborn.feature.exploration.presentation.InlineActionPlan
import com.example.starborn.feature.exploration.presentation.InlineActionTarget

/**
 * Pure presentation rules for the Exploration Room Chrome (header exit label,
 * revisited room prose auto-collapse, and collapsed inline-inspect indicator count).
 */
fun roomExitPillLabel(isDisembarking: Boolean): String =
    if (isDisembarking) "Disembark" else "Exit"

fun roomExitAccessibilityLabel(sectorTitle: String?, isDisembarking: Boolean): String = when {
    isDisembarking -> "Disembark from the Astra"
    !sectorTitle.isNullOrBlank() -> "Exit to $sectorTitle"
    else -> "Exit to sector map"
}

fun shouldAutoCollapseRoomProse(
    roomId: String?,
    description: String?,
    isDark: Boolean,
    previousSeenDescriptionForRoom: String?
): Boolean {
    if (isDark || roomId.isNullOrBlank() || description.isNullOrBlank()) return false
    if (previousSeenDescriptionForRoom.isNullOrBlank()) return false
    return previousSeenDescriptionForRoom == description
}

fun countPendingRoomInspections(plan: InlineActionPlan?): Int {
    if (plan == null) return 0
    return plan.segments.count { segment ->
        segment.target is InlineActionTarget.Room && !segment.locked && !segment.inspected
    }
}

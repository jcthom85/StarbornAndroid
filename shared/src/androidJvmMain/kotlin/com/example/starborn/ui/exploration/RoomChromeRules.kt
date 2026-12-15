package com.example.starborn.ui.exploration

import com.example.starborn.feature.exploration.presentation.InlineActionPlan
import com.example.starborn.feature.exploration.presentation.InlineActionTarget

/**
 * Presentation rules for room exit labels and the collapsed inline-inspect indicator.
 */
fun roomExitPillLabel(isDisembarking: Boolean): String =
    if (isDisembarking) "Disembark" else "Exit"

fun roomExitAccessibilityLabel(sectorTitle: String?, isDisembarking: Boolean): String = when {
    isDisembarking -> "Disembark from the Astra"
    !sectorTitle.isNullOrBlank() -> "Exit to $sectorTitle"
    else -> "Exit to sector map"
}

fun countPendingRoomInspections(plan: InlineActionPlan?): Int {
    if (plan == null) return 0
    return plan.segments.count { segment ->
        segment.target is InlineActionTarget.Room && !segment.locked && !segment.inspected
    }
}

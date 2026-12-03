package com.example.starborn.domain.fishing

fun FishingRod.handlingSummary(): String {
    val speed = (((fishingPower - 1.0) / 2.05).coerceIn(0.0, 1.0) * 18).toInt()
    val resistance = (((stability - 1.0) / 1.8).coerceIn(0.0, 1.0) * 30).toInt()
    return if (speed == 0 && resistance == 0) "Starter handling - release before surges"
    else "$speed% faster reeling - $resistance% more tension resistance; still release before surges"
}

fun FishingLure.catchSummary(
    zone: FishingZone?,
    journal: List<FishingJournalEntry>,
    displayName: (String) -> String
): String = buildString {
    val knownFish = journal.flatMap { it.species }.filter { it.caught }.map { it.itemId }.toSet()
    val localMatches = zone?.catches.orEmpty().filter { it.itemId in attracts }
    val targets = when {
        id == "six_water_lure" -> "All native fish"
        localMatches.isEmpty() -> "General catch"
        else -> localMatches.map {
            if (it.isNativeFish() && it.itemId !in knownFish) "Undiscovered fish" else displayName(it.itemId)
        }.distinct().joinToString()
    }
    append("Favors: $targets")
    if (localMatches.isNotEmpty() && (zoneBonuses[zone?.id] ?: 0) > 0) append(" · Local match")
    if (rarityBonus > 0) append(" · +${(rarityBonus * 100).toInt()}% rare catch weight")
}

fun FishBehaviorDefinition?.motionDescription(): String = when (this?.fightStyle) {
    "dart", "glass" -> "Quick Darts"
    "steady", "heavy" -> "Heavy Pull"
    "drift", "bottom" -> "Deep Drift"
    "wave", "sweep" -> "Wide Sweeps"
    "ether" -> "Phase Shift"
    "surface" -> "Surface Bursts"
    else -> "Gentle Ripples"
}

fun FishingZone.localSalvage(displayName: (String) -> String): String? =
    catches.filterNot { it.isNativeFish() }.joinToString { displayName(it.itemId) }.takeIf { it.isNotBlank() }

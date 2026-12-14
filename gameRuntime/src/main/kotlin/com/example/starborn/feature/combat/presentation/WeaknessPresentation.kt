package com.example.starborn.feature.combat.presentation

import com.example.starborn.domain.combat.AffinityTier
import com.example.starborn.domain.combat.CombatElements

fun weaknessLabel(element: String): String = CombatElements.normalize(element)?.let(CombatElements::label) ?: element

fun affinityLabel(tier: AffinityTier): String = when (tier) {
    AffinityTier.WEAKNESS -> "Weakness"
    AffinityTier.VANTAGE -> "Vantage"
    AffinityTier.NEUTRAL -> "Neutral"
    AffinityTier.RESIST -> "Resisted"
    AffinityTier.IMMUNE -> "Immune"
}

data class KnownAffinityUi(val element: String, val tier: AffinityTier) {
    val label: String get() = "${weaknessLabel(element)} ${affinityLabel(tier)}"
}

fun knownAffinities(discoveredElements: Set<String>, tierFor: (String) -> AffinityTier): List<KnownAffinityUi> =
    discoveredElements.mapNotNull(CombatElements::normalize).distinct().sorted()
        .map { element -> KnownAffinityUi(element, tierFor(element)) }

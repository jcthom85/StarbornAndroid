package com.example.starborn.domain.combat

import com.example.starborn.domain.leveling.CrewBuildPrototype
import com.example.starborn.domain.model.Enemy

/** Room-specific enemy tempo. Opening ATB is separate from refill speed. */
data class CrewEncounterTempo(
    val orbitalFighter: Int = 8,
    val sourceShadow: Int = 8,
    val distortedSentinel: Int = 8,
    val glitchHound: Int = 10,
    val lateEncounterPacingEnabled: Boolean = true
) {
    init { require(listOf(orbitalFighter, sourceShadow, distortedSentinel, glitchHound).all { it >= 0 }) }

    /** A single lead gets a head start in a normal opening. Follow-up turns use ordinary Speed. */
    fun openingAtbFloor(roomId: String?, enemyId: String): Float = if (!lateEncounterPacingEnabled) 0f else when (roomId to enemyId) {
        "orbital_executive_dock" to "orbital_fighter" -> 0.78f
        "orbital_grand_concourse" to "customs_screener" -> 0.88f
        "orbital_security_hub" to "compliance_officer" -> 0.86f
        "deep_tear" to "compliance_avatar" -> 0.86f
        "source_zeke_review_loop" to "manager_projection" -> 0.82f
        "source_memory_fragments" to "glitch_hound" -> 0.88f
        "source_center" to "ascended_vale" -> 0.86f
        else -> 0f
    }

    fun preparationAtb(roomId: String?, enemyId: String): Float = if (!lateEncounterPacingEnabled) 0f else when (roomId to enemyId) {
        "deep_tear" to "compliance_avatar",
        "source_center" to "ascended_vale" -> 0.35f
        else -> 0f
    }

    fun apply(enemy: Enemy, roomId: String?, prototypeVersion: Int): Enemy {
        val paced = if (lateEncounterPacingEnabled) openingPattern(enemy, roomId) else enemy
        if (prototypeVersion != CrewBuildPrototype.VERSION) return paced
        val speed = when (roomId) {
            "orbital_executive_dock" -> orbitalFighter.takeIf { enemy.id == "orbital_fighter" }
            "source_memory_fragments" -> when (enemy.id) {
                "source_shadow" -> sourceShadow
                "distorted_sentinel" -> distortedSentinel
                "glitch_hound" -> glitchHound
                else -> null
            }
            else -> null
        } ?: return paced
        return paced.copy(speed = speed)
    }

    private fun openingPattern(enemy: Enemy, roomId: String?): Enemy {
        val pattern = enemy.authored ?: return enemy
        return when (roomId to enemy.id) {
            "orbital_grand_concourse" to "customs_screener" -> enemy.copy(
                abilities = enemy.abilities + "ring_detain",
                authored = pattern.copy(
                    cycle = listOf("ring_designate", "ring_detain", "ring_recover"),
                    windups = mapOf("ring_detain" to "Scanner paddles lining up a detention sweep"),
                    preferredTargetStatus = "ring_detention_mark",
                    interruptOnDamage = setOf("ring_detain")
                )
            )
            "source_memory_fragments" to "glitch_hound" -> enemy.copy(
                abilities = enemy.abilities + "source_glitch_snap",
                authored = pattern.copy(cycle = listOf("source_glitch_snap") + pattern.cycle)
            )
            else -> enemy
        }
    }
}

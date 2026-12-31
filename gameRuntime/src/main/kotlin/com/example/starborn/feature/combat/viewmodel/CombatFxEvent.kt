package com.example.starborn.feature.combat.viewmodel

sealed interface CombatFxEvent {
    companion object {
        const val ATTACK_IMPACT_DURATION_MS = 500L
    }

    data class Impact(
        val sourceId: String,
        val targetId: String,
        val amount: Int,
        val element: String? = null,
        val critical: Boolean = false,
        val isWeakness: Boolean = false,
        val isBrokenBonus: Boolean = false,
        val isGuardBreak: Boolean = false,
        val showAttackFx: Boolean = false,
        val targetDefeated: Boolean = false,
        val usedCrewOpening: Boolean = false,
        val isVantage: Boolean = false,
        val isResisted: Boolean = false,
        val isImmune: Boolean = false,
        val braceDamagePrevented: Int = 0,
        val guardDamagePrevented: Int = 0,
        val linkDamagePrevented: Int = 0,
        val isTripleBurst: Boolean = false,
        val skillId: String? = null
    ) : CombatFxEvent

    data class Heal(
        val sourceId: String,
        val targetId: String,
        val amount: Int
    ) : CombatFxEvent

    data class StatusApplied(
        val targetId: String,
        val statusId: String,
        val stacks: Int,
        val displayLabel: String? = null,
        val smokeGuard: Boolean = false
    ) : CombatFxEvent



    data class Knockout(
        val targetId: String,
        val tier: String = "standard",
        val enemyId: String? = null,
        val element: String = "none",
        val tags: List<String> = emptyList(),
        val durationMs: Long = 520L
    ) : CombatFxEvent

    data class TurnQueued(
        val actorId: String
    ) : CombatFxEvent

    data class CombatOutcomeFx(
        val outcome: OutcomeType
    ) : CombatFxEvent {
        enum class OutcomeType {
            VICTORY,
            DEFEAT,
            RETREAT
        }
    }

    data class SupportCue(
        val actorId: String,
        val skillName: String,
        val targetIds: List<String>
    ) : CombatFxEvent

    data class Telegraph(
        val actorId: String,
        val skillName: String,
        val targetIds: List<String>,
        val hasTactileWarning: Boolean = false
    ) : CombatFxEvent

    data class Audio(
        val commands: List<com.example.starborn.domain.audio.AudioCommand>
    ) : CombatFxEvent

    data class ShieldBreak(
        val targetId: String,
        val isStabilityBreak: Boolean = true
    ) : CombatFxEvent
}

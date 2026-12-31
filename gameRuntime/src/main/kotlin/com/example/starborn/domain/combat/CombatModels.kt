package com.example.starborn.domain.combat

import com.example.starborn.domain.model.BuffEffect

data class Combatant(
    val id: String,
    val name: String,
    val side: CombatSide,
    val stats: StatBlock,
    val resistances: ResistanceProfile = ResistanceProfile(),
    val skills: List<String> = emptyList(),
    val initiativeModifier: Int = 0,
    val weapon: CombatWeapon? = null,
    val brokenTurns: Int = 1,
    val talents: Set<String> = emptySet(),
    val accessoryPassiveId: String? = null,
    val accessoryName: String? = null,
    val ccRecoveryGrace: Boolean = false,
    val modPassives: Map<String, String> = emptyMap()
)

enum class CombatSide {
    PLAYER,
    ALLY,
    ENEMY
}

data class StatBlock(
    val maxHp: Int,
    val strength: Int,
    val vitality: Int,
    val agility: Int,
    val focus: Int,
    val luck: Int,
    val speed: Int,
    val stability: Int = 100,
    val accuracyBonus: Double = 0.0,
    val evasionBonus: Double = 0.0,
    val critBonus: Double = 0.0,
    val flatDamageReduction: Int = 0,
    val statusResistance: Int = 0
)

data class ResistanceProfile(
    val burn: Int = 0,
    val freeze: Int = 0,
    val shock: Int = 0,
    val acid: Int = 0,
    val source: Int = 0,
    val physical: Int = 0
)

data class CombatantState(
    val combatant: Combatant,
    val hp: Int,
    val stability: Int,
    val breakTurns: Int = 0,
    val breakCount: Int = 0,
    val buffs: List<ActiveBuff> = emptyList(),
    val statusEffects: List<StatusEffect> = emptyList(),
    val weaponCharge: WeaponChargeState? = null,
    val activeCooldowns: Map<String, Int> = emptyMap(),
    val snackCooldown: Int = 0,
    val momentum: Int = 0,
    val talentTriggers: Map<String, Int> = emptyMap(),
    val ccGraceTurns: Int = 0,
    val plasmaRecharge: Int = 0,
    // The Lens gets one attempt per enemy instance, including reinforcements.
    val scannedByLens: Boolean = false,
    // Encounter-only, independent for each recipient. Not a Shield or a cleanseable status.
    val linkProtected: Boolean = false
) {
    val isAlive: Boolean get() = hp > 0

    internal fun knockedOut(): CombatantState = copy(
        hp = 0,
        linkProtected = false,
        breakTurns = 0,
        buffs = emptyList(),
        statusEffects = emptyList(),
        ccGraceTurns = 0
    )
}

data class ActiveBuff(
    val effect: BuffEffect,
    val remainingTurns: Int
)

data class StatusEffect(
    val id: String,
    val remainingTurns: Int,
    val stacks: Int = 1,
    val sourceId: String? = null,
    val potency: Int? = null
)

data class TurnSlot(
    val combatantId: String,
    val initiative: Int
)

data class CombatState(
    val turnOrder: List<TurnSlot>,
    val activeTurnIndex: Int,
    val combatants: Map<String, CombatantState>,
    val round: Int = 1,
    val log: List<CombatLogEntry> = emptyList(),
    val outcome: CombatOutcome? = null,
    val authored: AuthoredEncounterState = AuthoredEncounterState()
) {
    val activeCombatant: CombatantState?
        get() = turnOrder.getOrNull(activeTurnIndex)?.combatantId?.let(combatants::get)
}

sealed interface CombatOutcome {
    data class Victory(val rewards: CombatReward) : CombatOutcome
    data class Defeat(val cause: String? = null) : CombatOutcome
    data object Retreat : CombatOutcome
}

data class CombatReward(
    val xp: Int = 0,
    val ap: Int = 0,
    val credits: Int = 0,
    val drops: List<LootDrop> = emptyList()
)

data class LootDrop(
    val itemId: String,
    val quantity: Int
)

sealed interface CombatAction {
    val actorId: String

    data class BasicAttack(
        override val actorId: String,
        val targetId: String
    ) : CombatAction

    data class SkillUse(
        override val actorId: String,
        val skillId: String,
        val targetIds: List<String>,
        val braced: Boolean = false
    ) : CombatAction

    data class ItemUse(
        override val actorId: String,
        val itemId: String,
        val targetId: String? = null
    ) : CombatAction

    data class SnackUse(
        override val actorId: String,
        val snackItemId: String,
        val targetId: String? = null
    ) : CombatAction

    data class Defend(override val actorId: String) : CombatAction
    data class Flee(override val actorId: String) : CombatAction
}

sealed interface CombatLogEntry {
    val turn: Int

    data class Damage(
        override val turn: Int,
        val sourceId: String,
        val targetId: String,
        val amount: Int,
        val element: String? = null,
        val critical: Boolean = false,
        val isWeakness: Boolean = false,
        val isBrokenBonus: Boolean = false,
        val momentumSpent: Int = 0,
        val isVantage: Boolean = false,
        val isResisted: Boolean = false,
        val isReflected: Boolean = false,
        val isImmune: Boolean = false,
        val braceDamagePrevented: Int = 0,
        val guardDamagePrevented: Int = 0,
        val targetDefeated: Boolean = false,
        val linkDamagePrevented: Int = 0
    ) : CombatLogEntry

    data class Heal(
        override val turn: Int,
        val sourceId: String,
        val targetId: String,
        val amount: Int,
        val momentumSpent: Int = 0
    ) : CombatLogEntry

    data class StatusApplied(
        override val turn: Int,
        val targetId: String,
        val statusId: String,
        val stacks: Int,
        val remainingTurns: Int? = null
    ) : CombatLogEntry

    data class StatusExpired(
        override val turn: Int,
        val targetId: String,
        val statusId: String,
        val cleansed: Boolean = false
    ) : CombatLogEntry

    data class ActionQueued(
        override val turn: Int,
        val actorId: String,
        val action: CombatAction
    ) : CombatLogEntry

    data class Outcome(
        override val turn: Int,
        val result: CombatOutcome
    ) : CombatLogEntry

    data class TurnSkipped(
        override val turn: Int,
        val actorId: String,
        val reason: String
    ) : CombatLogEntry

    data class WeaknessReward(
        override val turn: Int,
        val actorId: String,
        val cooldownReductions: List<CooldownReduction> = emptyList(),
        val snackCooldownFrom: Int? = null,
        val snackCooldownTo: Int? = null
    ) : CombatLogEntry

    data class PassiveTriggered(
        override val turn: Int,
        val actorId: String,
        val label: String,
        val detail: String,
        val turnGaugeGain: TurnGaugeGain? = null,
        val openingFollowUpTargetId: String? = null,
        val scanResults: Map<String, Set<String>> = emptyMap(),
        val linkGranted: Boolean = false
    ) : CombatLogEntry
}

data class TurnGaugeGain(val targetId: String, val fraction: Float)

data class CooldownReduction(
    val skillId: String,
    val fromTurns: Int,
    val toTurns: Int
)

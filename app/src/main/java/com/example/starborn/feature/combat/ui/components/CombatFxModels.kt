package com.example.starborn.feature.combat.ui.components

import androidx.compose.ui.geometry.Offset

data class DamageFxUi(
    val id: String,
    val targetId: String,
    val amount: Int,
    val element: String?,
    val critical: Boolean,
    val isWeakness: Boolean = false,
    val isBrokenBonus: Boolean = false,
    val isGuardBreak: Boolean = false,
    val usedCrewOpening: Boolean = false,
    val isVantage: Boolean = false,
    val isResisted: Boolean = false,
    val isImmune: Boolean = false,
    val braceDamagePrevented: Int = 0,
    val guardDamagePrevented: Int = 0,
    val linkDamagePrevented: Int = 0,
    val isTripleBurst: Boolean = false
)

data class HealFxUi(
    val id: String,
    val targetId: String,
    val amount: Int
)

data class StatusFxUi(
    val id: String,
    val targetId: String,
    val statusId: String,
    val stacks: Int,
    val displayLabel: String? = null,
    val smokeGuard: Boolean = false
)

data class KnockoutFxUi(
    val id: String,
    val targetId: String,
    val tier: String = "standard",
    val theme: com.example.starborn.shared.combat.BossDeathTheme =
        com.example.starborn.shared.combat.BossDeathTheme.INDUSTRIAL,
    val durationMs: Long = 520L
)

data class SupportFxUi(
    val id: String,
    val actorId: String,
    val skillName: String,
    val targetIds: List<String>
)

data class TelegraphFxUi(
    val id: String,
    val actorId: String,
    val skillName: String,
    val targetIds: List<String>
)

data class AttackHitFxUi(
    val id: String,
    val targetId: String,
    val style: AttackFxStyle,
    val critical: Boolean
)

data class StageProjectileFxUi(
    val id: String,
    val from: Offset,
    val to: Offset,
    val style: AttackFxStyle,
    val critical: Boolean
)

data class ShieldBreakFxUi(
    val id: String,
    val targetId: String,
    val isStabilityBreak: Boolean = true
)

enum class AttackFxStyle {
    // Character basic-attack signatures
    NOVA_LASER,
    ZEKE_PUNCH,
    ORION_JEWEL,
    GHOST_SLASH,
    // Skill archetype overrides
    KINETIC_IMPACT,
    SHOCK_ARC,
    CRYO_SHATTER,
    THERMAL_BLAST,
    SOLAR_BEAM,
    ACID_CORROSION,
    PRECISION_SHOT,
    BLADE_FLURRY,
    SOURCE_RESONANCE
}

enum class TargetFilter {
    ENEMY,
    ALLY,
    ANY
}

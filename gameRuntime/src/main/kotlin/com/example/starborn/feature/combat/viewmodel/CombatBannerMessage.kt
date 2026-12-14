package com.example.starborn.feature.combat.viewmodel

enum class CombatBannerAccent {
    DEFAULT,
    MISS,
    HEAL,
    BURN,
    FREEZE,
    SHOCK,
    ACID,
    SOURCE,
    PHYSICAL,
    NOVA,
    ZEKE,
    ORION,
    GHOST,
    OLLIE,
    ENEMY
}

enum class CombatBannerIcon {
    ATTACK,
    SKILL,
    ITEM,
    SNACK,
    GUARD,
    RETREAT,
    HEAL,
    STATUS,
    BURST,
    OUTCOME,
    MISS
}

enum class CombatBannerImportance {
    NORMAL,
    IMPORTANT
}

enum class CombatTextVerbosity {
    MINIMAL,
    STANDARD,
    VERBOSE
}

data class CombatBannerMessage(
    val id: String,
    val primary: String,
    val secondary: String? = null,
    val accent: CombatBannerAccent = CombatBannerAccent.DEFAULT,
    val icon: CombatBannerIcon? = null,
    val tags: List<String> = emptyList(),
    val importance: CombatBannerImportance = CombatBannerImportance.NORMAL,
    val actorLabel: String? = null,
    val isPlayerActor: Boolean = false,
    val isResolution: Boolean = false
)


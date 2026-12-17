package com.example.starborn.feature.combat.viewmodel

const val COMBAT_LOADER_TUTORIAL_ID = "combat_basics_loader"
const val COMBAT_BASICS_TUTORIAL_ID = "combat_basics_guard_break"
const val COMBAT_TUTORIAL_SKILL_ID = "nova_hydraulic_kick"
const val COMBAT_LOADER_SKILL_ID = "nova_arc_tether"

enum class CombatTutorialType {
    LOADER_WEAKNESS,
    BULWARK_GUARD_BREAK
}

enum class CombatTutorialStep {
    BRIEF,
    SELECT_JED_SKILL,
    CHOOSE_JED_SKILLS,
    CHOOSE_PRYBAR_PIN,
    TARGET_PRYBAR_PIN,
    AWAIT_JED_PIN,
    SELECT_NOVA_ATTACK,
    CHOOSE_ATTACK,
    TARGET_BASIC_ATTACK,
    AWAIT_BASIC_RESULT,
    BLOCKED_EXPLANATION,
    SELECT_NOVA_SKILL,
    CHOOSE_SKILLS,
    CHOOSE_HYDRAULIC_KICK,
    TARGET_HYDRAULIC_KICK,
    AWAIT_SHIELD_BREAK,
    SUCCESS
}

data class CombatTutorialState(
    val step: CombatTutorialStep,
    val targetId: String,
    val paused: Boolean = true,
    val tutorialType: CombatTutorialType = CombatTutorialType.LOADER_WEAKNESS,
    val loaderInspected: Boolean = false,
    val hasGuestJed: Boolean = false,
    val isAdminLockdown: Boolean = false
) {
    val showsModal: Boolean
        get() = step == CombatTutorialStep.BRIEF ||
            step == CombatTutorialStep.BLOCKED_EXPLANATION ||
            step == CombatTutorialStep.SUCCESS

    val canSkip: Boolean
        get() = false

    val isSelectActorStep: Boolean
        get() = step == CombatTutorialStep.SELECT_JED_SKILL ||
            step == CombatTutorialStep.SELECT_NOVA_ATTACK ||
            step == CombatTutorialStep.SELECT_NOVA_SKILL

    val isSkillSelectionStep: Boolean
        get() = step == CombatTutorialStep.CHOOSE_PRYBAR_PIN ||
            step == CombatTutorialStep.CHOOSE_HYDRAULIC_KICK

    val isTargetStep: Boolean
        get() = step == CombatTutorialStep.TARGET_PRYBAR_PIN ||
            step == CombatTutorialStep.TARGET_BASIC_ATTACK ||
            step == CombatTutorialStep.TARGET_HYDRAULIC_KICK

    val expectedActorId: String
        get() = when (step) {
            CombatTutorialStep.SELECT_JED_SKILL,
            CombatTutorialStep.CHOOSE_JED_SKILLS,
            CombatTutorialStep.CHOOSE_PRYBAR_PIN,
            CombatTutorialStep.TARGET_PRYBAR_PIN,
            CombatTutorialStep.AWAIT_JED_PIN -> com.example.starborn.domain.combat.GuestCombatants.JED_ID
            else -> "nova"
        }

    val expectedSkillId: String
        get() = when {
            step == CombatTutorialStep.CHOOSE_JED_SKILLS || step == CombatTutorialStep.CHOOSE_PRYBAR_PIN ||
                step == CombatTutorialStep.TARGET_PRYBAR_PIN ||
                step == CombatTutorialStep.AWAIT_JED_PIN -> com.example.starborn.domain.combat.GuestCombatants.PRYBAR_PIN_SKILL
            tutorialType == CombatTutorialType.LOADER_WEAKNESS -> COMBAT_LOADER_SKILL_ID
            else -> COMBAT_TUTORIAL_SKILL_ID
        }
}

package com.example.starborn.feature.combat.viewmodel.helpers

import com.example.starborn.domain.session.GameSessionStore
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.domain.combat.CombatState
import com.example.starborn.domain.combat.CombatantState
import com.example.starborn.domain.combat.CombatSide
import com.example.starborn.domain.combat.StatusEffect
import com.example.starborn.feature.combat.viewmodel.CombatTutorialState
import com.example.starborn.feature.combat.viewmodel.CombatTutorialStep
import com.example.starborn.feature.combat.viewmodel.CombatTutorialType
import com.example.starborn.feature.combat.viewmodel.COMBAT_LOADER_TUTORIAL_ID
import com.example.starborn.feature.combat.viewmodel.COMBAT_BASICS_TUTORIAL_ID
import com.example.starborn.feature.combat.viewmodel.COMBAT_TUTORIAL_SKILL_ID
import com.example.starborn.feature.combat.viewmodel.COMBAT_LOADER_SKILL_ID

const val COMBAT_TUTORIAL_PLAYER_ID = "nova"
const val COMBAT_TUTORIAL_ENEMY_ID = "acoustic_bulwark"
const val COMBAT_TUTORIAL_ROOM_ID = "workshop_dock"
const val COMBAT_TUTORIAL_QUEST_ID = "w1_sq03"
const val COMBAT_TUTORIAL_QUEST_STAGE = "guard_break_training"

class CombatTutorialTracker(
    private val tutorialsEnabled: Boolean,
    private val sessionStore: GameSessionStore,
    private val getCombatTutorial: () -> CombatTutorialState?,
    private val setCombatTutorial: (CombatTutorialState?) -> Unit,
    private val tryProcessEnemyTurns: () -> Unit,
    private val isAtbPaused: () -> Boolean,
    private val primeTutorialTurn: (String) -> Unit,
    private val hasGuestJed: () -> Boolean = { false }
) {
    fun onCombatTutorialContinue() {
        val current = getCombatTutorial() ?: return
        when (current.step) {
            CombatTutorialStep.BRIEF -> {
                when {
                    current.tutorialType == CombatTutorialType.LOADER_WEAKNESS && current.hasGuestJed -> {
                        primeTutorialTurn(com.example.starborn.domain.combat.GuestCombatants.JED_ID)
                        setCombatTutorialStep(CombatTutorialStep.SELECT_JED_SKILL)
                    }
                    (current.tutorialType == CombatTutorialType.LOADER_WEAKNESS && current.loaderInspected) ||
                        current.isAdminLockdown -> {
                        completeCombatTutorial()
                    }
                    else -> {
                        primeTutorialTurn(COMBAT_TUTORIAL_PLAYER_ID)
                        setCombatTutorialStep(CombatTutorialStep.SELECT_NOVA_ATTACK)
                    }
                }
            }
            CombatTutorialStep.BLOCKED_EXPLANATION -> {
                primeTutorialTurn(COMBAT_TUTORIAL_PLAYER_ID)
                setCombatTutorialStep(CombatTutorialStep.SELECT_NOVA_SKILL)
            }
            CombatTutorialStep.SUCCESS -> completeCombatTutorial()
            else -> Unit
        }
    }

    fun isCombatTutorialEligible(
        encounterEnemyIdList: List<String>,
        session: GameSessionState,
        currentRoomId: String?
    ): Boolean {
        if (!tutorialsEnabled) return false
        val isLoaderEligible = currentRoomId.equals("workshop_yard", ignoreCase = true) &&
            encounterEnemyIdList.size == 1 &&
            encounterEnemyIdList.first().equals("faulted_loader", ignoreCase = true) &&
            session.tutorialCompleted.none { it.equals(COMBAT_LOADER_TUTORIAL_ID, ignoreCase = true) }
        if (isLoaderEligible) return true

        val isBulwarkInAdmin = currentRoomId.equals("admin_security", ignoreCase = true)
        val isBulwarkInDockQuest = currentRoomId.equals(COMBAT_TUTORIAL_ROOM_ID, ignoreCase = true) &&
            (session.questStageById[COMBAT_TUTORIAL_QUEST_ID] == COMBAT_TUTORIAL_QUEST_STAGE || session.activeQuests.contains(COMBAT_TUTORIAL_QUEST_ID))
        val isBulwarkEligible = (isBulwarkInAdmin || isBulwarkInDockQuest) &&
            encounterEnemyIdList.size == 1 &&
            encounterEnemyIdList.first().equals(COMBAT_TUTORIAL_ENEMY_ID, ignoreCase = true) &&
            session.tutorialCompleted.none { it.equals(COMBAT_BASICS_TUTORIAL_ID, ignoreCase = true) }
        return isBulwarkEligible
    }

    fun seedCombatTutorial(state: CombatState, enemyIdList: List<String>, currentRoomId: String? = null): CombatState {
        val targetId = enemyIdList.singleOrNull() ?: return state
        val target = state.combatants[targetId] ?: return state
        val isLoader = currentRoomId.equals("workshop_yard", ignoreCase = true)

        if (isLoader) {
            val inspected = "ms_w1_mq01_loader_inspected" in sessionStore.state.value.completedMilestones
            setCombatTutorial(
                CombatTutorialState(
                    step = CombatTutorialStep.BRIEF,
                    targetId = targetId,
                    tutorialType = CombatTutorialType.LOADER_WEAKNESS,
                    loaderInspected = inspected,
                    hasGuestJed = hasGuestJed()
                )
            )
            sessionStore.markTutorialSeen(COMBAT_LOADER_TUTORIAL_ID)
            return state
        } else if (currentRoomId.equals("admin_security", ignoreCase = true)) {
            setCombatTutorial(
                CombatTutorialState(
                    step = CombatTutorialStep.BRIEF,
                    targetId = targetId,
                    tutorialType = CombatTutorialType.BULWARK_GUARD_BREAK,
                    isAdminLockdown = true
                )
            )
            sessionStore.markTutorialSeen(COMBAT_BASICS_TUTORIAL_ID)
            return state
        } else {
            if (COMBAT_TUTORIAL_SKILL_ID !in sessionStore.state.value.unlockedSkills) {
                sessionStore.unlockSkill(COMBAT_TUTORIAL_SKILL_ID)
            }
            // This drill must survive Hydraulic Kick so a follow-up attack demonstrates the opening.
            val trainingHp = maxOf(target.combatant.stats.maxHp, 240)
            val shieldedTarget = target.copy(
                combatant = target.combatant.copy(stats = target.combatant.stats.copy(maxHp = trainingHp)),
                hp = trainingHp,
                statusEffects = target.statusEffects
                    .filterNot { it.id.equals("invulnerable", ignoreCase = true) } +
                    StatusEffect(id = "invulnerable", remainingTurns = 99)
            )
            setCombatTutorial(
                CombatTutorialState(
                    step = CombatTutorialStep.BRIEF,
                    targetId = targetId,
                    tutorialType = CombatTutorialType.BULWARK_GUARD_BREAK
                )
            )
            sessionStore.markTutorialSeen(COMBAT_BASICS_TUTORIAL_ID)
            return state.copy(combatants = state.combatants + (targetId to shieldedTarget))
        }
    }

    fun setCombatTutorialStep(step: CombatTutorialStep) {
        val current = getCombatTutorial() ?: return
        setCombatTutorial(current.copy(step = step))
    }

    fun completeCombatTutorial() {
        val current = getCombatTutorial()
        val tutorialId = if (current?.tutorialType == CombatTutorialType.LOADER_WEAKNESS) {
            COMBAT_LOADER_TUTORIAL_ID
        } else {
            COMBAT_BASICS_TUTORIAL_ID
        }
        sessionStore.markTutorialCompleted(tutorialId)
        setCombatTutorial(null)
        if (!isAtbPaused()) {
            tryProcessEnemyTurns()
        }
    }

    fun skipCombatTutorial() {
        val current = getCombatTutorial() ?: return
        if (!current.canSkip) return
        completeCombatTutorial()
    }

    fun onCombatTutorialCommand(command: String): Boolean {
        val tutorial = getCombatTutorial() ?: return true
        return when {
            command.equals("Attack", ignoreCase = true) &&
                tutorial.step == CombatTutorialStep.CHOOSE_ATTACK -> {
                setCombatTutorialStep(CombatTutorialStep.TARGET_BASIC_ATTACK)
                true
            }
            (command.equals("Skills", ignoreCase = true) || command.equals("Abilities", ignoreCase = true)) &&
                tutorial.step == CombatTutorialStep.CHOOSE_JED_SKILLS -> {
                setCombatTutorialStep(CombatTutorialStep.CHOOSE_PRYBAR_PIN)
                true
            }
            (command.equals("Skills", ignoreCase = true) || command.equals("Abilities", ignoreCase = true)) &&
                tutorial.step == CombatTutorialStep.CHOOSE_SKILLS -> {
                setCombatTutorialStep(CombatTutorialStep.CHOOSE_HYDRAULIC_KICK)
                true
            }
            else -> false
        }
    }

    fun onCombatTutorialSkillSelected(skillId: String): Boolean {
        val tutorial = getCombatTutorial() ?: return true
        if (!tutorial.isSkillSelectionStep) return false
        if (skillId != tutorial.expectedSkillId) return false
        val nextStep = if (tutorial.step == CombatTutorialStep.CHOOSE_PRYBAR_PIN) {
            CombatTutorialStep.TARGET_PRYBAR_PIN
        } else {
            CombatTutorialStep.TARGET_HYDRAULIC_KICK
        }
        setCombatTutorialStep(nextStep)
        return true
    }

    fun onCombatTutorialSkillDialogDismissed() {
        when (getCombatTutorial()?.step) {
            CombatTutorialStep.CHOOSE_PRYBAR_PIN ->
                setCombatTutorialStep(CombatTutorialStep.CHOOSE_JED_SKILLS)
            CombatTutorialStep.CHOOSE_HYDRAULIC_KICK ->
                setCombatTutorialStep(CombatTutorialStep.CHOOSE_SKILLS)
            else -> Unit
        }
    }

    fun onCombatTutorialTargetCancelled() {
        when (getCombatTutorial()?.step) {
            CombatTutorialStep.TARGET_PRYBAR_PIN ->
                setCombatTutorialStep(CombatTutorialStep.CHOOSE_JED_SKILLS)
            CombatTutorialStep.TARGET_BASIC_ATTACK ->
                setCombatTutorialStep(CombatTutorialStep.CHOOSE_ATTACK)
            CombatTutorialStep.TARGET_HYDRAULIC_KICK ->
                setCombatTutorialStep(CombatTutorialStep.CHOOSE_SKILLS)
            else -> Unit
        }
    }

    fun isCombatTutorialCommandEnabled(command: String): Boolean {
        val step = getCombatTutorial()?.step ?: return true
        return when (step) {
            CombatTutorialStep.CHOOSE_ATTACK -> command.equals("Attack", ignoreCase = true)
            CombatTutorialStep.CHOOSE_JED_SKILLS,
            CombatTutorialStep.CHOOSE_SKILLS -> command.equals("Skills", ignoreCase = true) || command.equals("Abilities", ignoreCase = true)
            else -> false
        }
    }

    fun isCombatTutorialTargetEnabled(targetId: String): Boolean {
        val tutorial = getCombatTutorial() ?: return true
        return targetId == tutorial.targetId && tutorial.isTargetStep
    }
}

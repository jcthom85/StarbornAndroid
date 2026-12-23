package com.example.starborn.feature.combat.presentation

import com.example.starborn.feature.combat.viewmodel.*

/** Original Android tutorial writing, shared by platform renderers. */
object CombatTutorialCopy {
    fun title(tutorial: CombatTutorialState): String {
        val isLoader = tutorial.tutorialType == CombatTutorialType.LOADER_WEAKNESS
        return when (tutorial.step) {
            CombatTutorialStep.BRIEF -> if (isLoader) "Break Stability" else "Break the Guard"
            CombatTutorialStep.BLOCKED_EXPLANATION -> when {
                isLoader && tutorial.hasGuestJed -> "Hit the weakness"
                isLoader -> "Momentum Built"
                else -> "Direct Hit: Blocked"
            }
            CombatTutorialStep.SUCCESS -> if (isLoader) "Stability broken" else "Guard Broken"
            else -> "Training"
        }
    }
    fun message(tutorial: CombatTutorialState): String {
        val isLoader = tutorial.tutorialType == CombatTutorialType.LOADER_WEAKNESS
        return when (tutorial.step) {
            CombatTutorialStep.BRIEF -> when {
                isLoader && tutorial.loaderInspected && tutorial.hasGuestJed ->
                    "The diagnostic strip revealed a Shock weakness. Shock deals double Stability damage here. Empty the bar to delay the Loader’s turn."
                isLoader && tutorial.hasGuestJed ->
                    "Empty the Loader’s Stability bar to delay its turn. Hitting a weakness deals double Stability damage. Inspect the Loader to see its weakness."
                isLoader && tutorial.loaderInspected ->
                    "The diagnostic strip showed a weakness to Shock. All commands are open."
                isLoader ->
                    "Attack builds Momentum. Watch the arm for an opening."
                tutorial.isAdminLockdown ->
                    "The Lockdown Bulwark braces behind an acoustic shield that blocks direct hits. Use Nova’s Hydraulic Kick to strip its Guard and open it up for Zeke and Nova."
                else ->
                    "That trainer eats direct hits. First, test the shield, then break its guard with Hydraulic Kick."
            }
            CombatTutorialStep.SELECT_JED_SKILL -> "Tap Jed to act first."
            CombatTutorialStep.CHOOSE_JED_SKILLS -> "Open Jed’s Abilities."
            CombatTutorialStep.CHOOSE_PRYBAR_PIN -> "Choose Prybar Pin to boost Nova’s next hit."
            CombatTutorialStep.TARGET_PRYBAR_PIN -> "Target the Faulted Loader."
            CombatTutorialStep.AWAIT_JED_PIN -> "Prybar Pin boosts Nova’s next hit."
            CombatTutorialStep.SELECT_NOVA_ATTACK -> "Tap Nova when her action is ready."
            CombatTutorialStep.CHOOSE_ATTACK -> if (isLoader) "Choose Attack to strike and build Momentum." else "Choose Attack. First, test the shield."
            CombatTutorialStep.TARGET_BASIC_ATTACK -> if (isLoader) "Choose the Faulted Loader." else "Choose the Shield Trainer."
            CombatTutorialStep.AWAIT_BASIC_RESULT -> if (isLoader) "Watch the standard Attack connect." else "Watch how the shield handles a direct hit."
            CombatTutorialStep.BLOCKED_EXPLANATION -> when {
                isLoader && tutorial.hasGuestJed ->
                    "The Loader is weak to Shock. Arc Tether deals double Stability damage."
                isLoader ->
                    "That strike built Momentum. Inspect the relay before you spend it on an ability."
                else ->
                    "The shield reduced the attack to zero. Your Attack still built Momentum! Guard Break strips protection before you commit damage."
            }
            CombatTutorialStep.SELECT_NOVA_SKILL -> when {
                isLoader && tutorial.hasGuestJed -> "Weak to Shock. Tap Nova."
                isLoader -> "Nova is ready. Tap Nova to choose an action."
                else -> "Nova is ready again. Tap Nova to break the guard."
            }
            CombatTutorialStep.CHOOSE_SKILLS ->
                if (isLoader) "Open Abilities to find a Shock attack." else "Open Abilities to find a guard-breaking move."
            CombatTutorialStep.CHOOSE_HYDRAULIC_KICK ->
                if (isLoader) "Choose Arc Tether for Shock damage." else "Use Hydraulic Kick."
            CombatTutorialStep.TARGET_HYDRAULIC_KICK ->
                if (isLoader) "Hit the Loader. Watch its Stability bar." else "Choose an enemy for Hydraulic Kick."
            CombatTutorialStep.AWAIT_SHIELD_BREAK ->
                if (isLoader) "Watch the Stability bar."
                else "Watch the guard break."
            CombatTutorialStep.SUCCESS -> when {
                isLoader ->
                    "The Loader staggers, delaying its next turn. Direct hits deal 25% more damage while it’s Broken. Choose your next attack."
                else ->
                    "Hydraulic Kick stripped the shield. Guard Break removes protection. A Stability Break delays the target’s turn. Now attack the exposed trainer."
            }
        }
    }
    fun continueLabel(tutorial: CombatTutorialState): String {
        val isLoader = tutorial.tutorialType == CombatTutorialType.LOADER_WEAKNESS
        return when (tutorial.step) {
            CombatTutorialStep.BRIEF -> if (isLoader || tutorial.isAdminLockdown) "Engage" else "Start Training"
            CombatTutorialStep.BLOCKED_EXPLANATION -> when {
                isLoader && tutorial.hasGuestJed -> "Exploit Opening"
                isLoader -> "Exploit Weakness"
                else -> "Break The Guard"
            }
            CombatTutorialStep.SUCCESS -> if (isLoader) "Take your shot" else "Finish The Fight"
            else -> "Continue"
        }
    }
}

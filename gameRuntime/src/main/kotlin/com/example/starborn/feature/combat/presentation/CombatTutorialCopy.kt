package com.example.starborn.feature.combat.presentation

import com.example.starborn.feature.combat.viewmodel.*

/** Original Android tutorial writing, shared by platform renderers. */
object CombatTutorialCopy {
    fun title(tutorial: CombatTutorialState): String {
        val isLoader = tutorial.tutorialType == CombatTutorialType.LOADER_WEAKNESS
        return when (tutorial.step) {
            CombatTutorialStep.BRIEF -> if (isLoader) "Momentum & Weaknesses" else "Break the Guard"
            CombatTutorialStep.BLOCKED_EXPLANATION -> if (isLoader) "Momentum Built" else "Direct Hit: Blocked"
            CombatTutorialStep.SUCCESS -> if (isLoader) "Stability Broken!" else "Guard Broken"
            else -> "Training"
        }
    }
    fun message(tutorial: CombatTutorialState): String {
        val isLoader = tutorial.tutorialType == CombatTutorialType.LOADER_WEAKNESS
        return when (tutorial.step) {
            CombatTutorialStep.BRIEF ->
            if (isLoader && tutorial.loaderInspected)
                "Diagnostic strip logged: the loader’s exposed relay is vulnerable to Shock. Attack builds Momentum; spend it on an ability to hit harder. All commands are open."
            else if (isLoader)
                "Attack builds Momentum. Spend it on an ability to hit harder. Try Attack first, then Arc Tether against the loader’s exposed Shock relay."
            else
                "That trainer eats direct hits. First, test the shield, then break its guard with Hydraulic Kick."
            CombatTutorialStep.SELECT_NOVA_ATTACK -> "Tap Nova when her action is ready."
            CombatTutorialStep.CHOOSE_ATTACK -> if (isLoader) "Choose Attack to strike and build Momentum." else "Choose Attack. First, test the shield."
            CombatTutorialStep.TARGET_BASIC_ATTACK -> if (isLoader) "Choose the Faulted Loader." else "Choose the Shield Trainer."
            CombatTutorialStep.AWAIT_BASIC_RESULT -> if (isLoader) "Watch the standard Attack connect." else "Watch how the shield handles a direct hit."
            CombatTutorialStep.BLOCKED_EXPLANATION ->
            if (isLoader)
                "Standard Attacks build Momentum (the pips beneath your HP bar). Use Arc Tether to Overcharge it for boosted damage and exploit the loader's Shock weakness!"
            else
                "The shield reduced the attack to zero. Your Attack still built Momentum! Guard Break strips protection before you commit damage."
            CombatTutorialStep.SELECT_NOVA_SKILL ->
            if (isLoader) "Nova is ready. Tap Nova to choose an action." else "Nova is ready again. Tap Nova to break the guard."
            CombatTutorialStep.CHOOSE_SKILLS ->
            if (isLoader) "Select Abilities." else "Open Abilities to find a guard-breaking move."
            CombatTutorialStep.CHOOSE_HYDRAULIC_KICK ->
            if (isLoader) "Select Arc Tether." else "Use Hydraulic Kick."
            CombatTutorialStep.TARGET_HYDRAULIC_KICK ->
            if (isLoader) "Target the Faulted Loader." else "Choose an enemy for Hydraulic Kick."
            CombatTutorialStep.AWAIT_SHIELD_BREAK ->
            if (isLoader) "Watch the Shock pulse break its stability." else "Watch the guard break."
            CombatTutorialStep.SUCCESS ->
            if (isLoader)
                "Weakness hits deal double Stability damage and shorten your active cooldowns by one turn. A Stability Break delays the enemy’s turn. Hit while it’s Broken for 25% more direct damage."
            else
                "Hydraulic Kick stripped the shield. Guard Break removes protection. A Stability Break delays the target’s turn. Now attack the exposed trainer."
        }
    }
    fun continueLabel(tutorial: CombatTutorialState): String {
        val isLoader = tutorial.tutorialType == CombatTutorialType.LOADER_WEAKNESS
        return when (tutorial.step) {
                CombatTutorialStep.BRIEF -> if (isLoader) "Engage" else "Start Training"
                CombatTutorialStep.BLOCKED_EXPLANATION -> if (isLoader) "Exploit Weakness" else "Break The Guard"
                CombatTutorialStep.SUCCESS -> if (isLoader) "Finish Combat" else "Finish The Fight"
            else -> "Continue"
        }
    }
}

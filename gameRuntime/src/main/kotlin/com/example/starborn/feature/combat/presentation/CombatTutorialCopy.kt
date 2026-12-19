package com.example.starborn.feature.combat.presentation

import com.example.starborn.feature.combat.viewmodel.*

/** Original Android tutorial writing, shared by platform renderers. */
object CombatTutorialCopy {
    fun title(tutorial: CombatTutorialState): String {
        val isLoader = tutorial.tutorialType == CombatTutorialType.LOADER_WEAKNESS
        return when (tutorial.step) {
            CombatTutorialStep.BRIEF -> if (isLoader && tutorial.hasGuestJed) "The loader’s arm" else if (isLoader) "Momentum & Weaknesses" else "Break the Guard"
            CombatTutorialStep.BLOCKED_EXPLANATION -> when {
                isLoader && tutorial.hasGuestJed -> "Crew Opening!"
                isLoader -> "Momentum Built"
                else -> "Direct Hit: Blocked"
            }
            CombatTutorialStep.SUCCESS -> if (isLoader && tutorial.hasGuestJed) "Opening Exploited!" else if (isLoader) "Stability Broken!" else "Guard Broken"
            else -> "Training"
        }
    }
    fun message(tutorial: CombatTutorialState): String {
        val isLoader = tutorial.tutorialType == CombatTutorialType.LOADER_WEAKNESS
        return when (tutorial.step) {
            CombatTutorialStep.BRIEF -> when {
                isLoader && tutorial.loaderInspected && tutorial.hasGuestJed ->
                    "The diagnostic strip showed a weakness to Shock. Jed can hold the arm still while Nova hits the relay."
                isLoader && tutorial.hasGuestJed ->
                    "Jed can hold the arm still for Nova. Inspect the loader to find a weak point."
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
            CombatTutorialStep.CHOOSE_JED_SKILLS -> "Open Abilities to pin the loader’s arm."
            CombatTutorialStep.CHOOSE_PRYBAR_PIN -> "Select Prybar Pin to jam the loader and create a Crew Opening."
            CombatTutorialStep.TARGET_PRYBAR_PIN -> "Target the Faulted Loader."
            CombatTutorialStep.AWAIT_JED_PIN -> "Jed wedges his bar under the arm."
            CombatTutorialStep.SELECT_NOVA_ATTACK -> "Tap Nova when her action is ready."
            CombatTutorialStep.CHOOSE_ATTACK -> if (isLoader) "Choose Attack to strike and build Momentum." else "Choose Attack. First, test the shield."
            CombatTutorialStep.TARGET_BASIC_ATTACK -> if (isLoader) "Choose the Faulted Loader." else "Choose the Shield Trainer."
            CombatTutorialStep.AWAIT_BASIC_RESULT -> if (isLoader) "Watch the standard Attack connect." else "Watch how the shield handles a direct hit."
            CombatTutorialStep.BLOCKED_EXPLANATION -> when {
                isLoader && tutorial.hasGuestJed ->
                    "Jed jammed the loader and created a Crew Opening! Now use Nova’s Arc Tether to hit its Shock weakness while it’s exposed."
                isLoader ->
                    "That strike built Momentum. Inspect the relay before you spend it on an ability."
                else ->
                    "The shield reduced the attack to zero. Your Attack still built Momentum! Guard Break strips protection before you commit damage."
            }
            CombatTutorialStep.SELECT_NOVA_SKILL -> when {
                isLoader && tutorial.hasGuestJed -> "Jed pinned the arm. Tap Nova to use the Crew Opening."
                isLoader -> "Nova is ready. Tap Nova to choose an action."
                else -> "Nova is ready again. Tap Nova to break the guard."
            }
            CombatTutorialStep.CHOOSE_SKILLS ->
                if (isLoader) "The relay is exposed. Open Abilities." else "Open Abilities to find a guard-breaking move."
            CombatTutorialStep.CHOOSE_HYDRAULIC_KICK ->
                if (isLoader) "Select Arc Tether." else "Use Hydraulic Kick."
            CombatTutorialStep.TARGET_HYDRAULIC_KICK ->
                if (isLoader) "Target the Faulted Loader." else "Choose an enemy for Hydraulic Kick."
            CombatTutorialStep.AWAIT_SHIELD_BREAK ->
                if (isLoader && tutorial.hasGuestJed) "Nova hits the exposed relay."
                else if (isLoader) "Watch the Shock pulse break its stability."
                else "Watch the guard break."
            CombatTutorialStep.SUCCESS -> when {
                isLoader && tutorial.hasGuestJed ->
                    "Jed made the opening. Nova’s Shock hit doubled Stability damage and shortened her cooldowns."
                isLoader ->
                    "Weakness hits deal double Stability damage and shorten your active cooldowns by one turn. A Stability Break delays the enemy’s turn. Hit while it’s Broken for 25% more direct damage."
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
            CombatTutorialStep.SUCCESS -> if (isLoader) "Finish Combat" else "Finish The Fight"
            else -> "Continue"
        }
    }
}

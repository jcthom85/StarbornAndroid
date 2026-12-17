package com.example.starborn.feature.combat.presentation

import com.example.starborn.feature.combat.viewmodel.*

/** Original Android tutorial writing, shared by platform renderers. */
object CombatTutorialCopy {
    fun title(tutorial: CombatTutorialState): String {
        val isLoader = tutorial.tutorialType == CombatTutorialType.LOADER_WEAKNESS
        return when (tutorial.step) {
            CombatTutorialStep.BRIEF -> if (isLoader && tutorial.hasGuestJed) "Crew Openings & Weaknesses" else if (isLoader) "Momentum & Weaknesses" else "Break the Guard"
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
                    "Diagnostic strip logged: the loader’s exposed relay is vulnerable to Shock. Let’s pair Jed’s Prybar Pin with Nova’s Arc Tether to trigger a Crew Opening."
                isLoader && tutorial.hasGuestJed ->
                    "Jed’s fighting beside you. Start with Jed’s Prybar Pin to jam the loader and open a Crew Opening, then follow up with Nova’s Shock attack."
                isLoader && tutorial.loaderInspected ->
                    "Diagnostic strip logged: the loader’s exposed relay is vulnerable to Shock. Standard Attacks build Momentum to power up Abilities like Arc Tether."
                isLoader ->
                    "Standard Attacks build Momentum to power up Abilities—Nova’s Arc Tether exploits the loader’s exposed Shock relay."
                tutorial.isAdminLockdown ->
                    "The Lockdown Bulwark braces behind an acoustic shield that blocks direct hits. Use Nova’s Hydraulic Kick to strip its Guard and open it up for Zeke and Nova."
                else ->
                    "That trainer eats direct hits. First, test the shield, then break its guard with Hydraulic Kick."
            }
            CombatTutorialStep.SELECT_JED_SKILL -> "Jed is ready. Tap Jed to open his actions."
            CombatTutorialStep.CHOOSE_JED_SKILLS -> "Use Prybar Pin on the loader or open Abilities."
            CombatTutorialStep.CHOOSE_PRYBAR_PIN -> "Select Prybar Pin to jam the loader and create a Crew Opening."
            CombatTutorialStep.TARGET_PRYBAR_PIN -> "Target the Faulted Loader."
            CombatTutorialStep.AWAIT_JED_PIN -> "Watch Jed’s Prybar Pin create a Crew Opening!"
            CombatTutorialStep.SELECT_NOVA_ATTACK -> "Tap Nova when her action is ready."
            CombatTutorialStep.CHOOSE_ATTACK -> if (isLoader) "Choose Attack to strike and build Momentum." else "Choose Attack. First, test the shield."
            CombatTutorialStep.TARGET_BASIC_ATTACK -> if (isLoader) "Choose the Faulted Loader." else "Choose the Shield Trainer."
            CombatTutorialStep.AWAIT_BASIC_RESULT -> if (isLoader) "Watch the standard Attack connect." else "Watch how the shield handles a direct hit."
            CombatTutorialStep.BLOCKED_EXPLANATION -> when {
                isLoader && tutorial.hasGuestJed ->
                    "Jed jammed the loader and created a Crew Opening! Now use Nova’s Arc Tether to hit its Shock weakness while it’s exposed."
                isLoader ->
                    "Standard Attacks build Momentum (the pips on your party card). Use Arc Tether to Overcharge it for boosted damage and exploit the loader's Shock weakness!"
                else ->
                    "The shield reduced the attack to zero. Your Attack still built Momentum! Guard Break strips protection before you commit damage."
            }
            CombatTutorialStep.SELECT_NOVA_SKILL -> when {
                isLoader && tutorial.hasGuestJed -> "Jed pinned the arm. Tap Nova for Arc Tether · Crew Opening."
                isLoader -> "Nova is ready. Tap Nova to choose an action."
                else -> "Nova is ready again. Tap Nova to break the guard."
            }
            CombatTutorialStep.CHOOSE_SKILLS ->
                if (isLoader) "Use Arc Tether on the relay or open Abilities." else "Open Abilities to find a guard-breaking move."
            CombatTutorialStep.CHOOSE_HYDRAULIC_KICK ->
                if (isLoader) "Select Arc Tether." else "Use Hydraulic Kick."
            CombatTutorialStep.TARGET_HYDRAULIC_KICK ->
                if (isLoader) "Target the Faulted Loader." else "Choose an enemy for Hydraulic Kick."
            CombatTutorialStep.AWAIT_SHIELD_BREAK ->
                if (isLoader && tutorial.hasGuestJed) "Watch Arc Tether hit the Shock weakness and Crew Opening!"
                else if (isLoader) "Watch the Shock pulse break its stability."
                else "Watch the guard break."
            CombatTutorialStep.SUCCESS -> when {
                isLoader && tutorial.hasGuestJed ->
                    "Weakness hits deal double Stability damage and shorten cooldowns, and Standard Attacks build Momentum to Overcharge Abilities even harder. All commands are open—finish the loader!"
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

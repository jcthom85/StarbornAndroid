package com.example.starborn.domain.combat

import com.example.starborn.domain.model.Player
import com.example.starborn.domain.model.Skill

/**
 * Combat-only guest allies who join for a single scripted encounter without ever entering
 * persistent party rosters, equipment menus, skill trees, or save-file vitals.
 */
object GuestCombatants {
    const val JED_ID = "jed"
    const val PRYBAR_PIN_SKILL = "jed_prybar_pin"
    const val STEADY_HAND_SKILL = "jed_steady_hand"

    val jed: Player = Player(
        id = JED_ID,
        name = "Jed",
        level = 2,
        xp = 0,
        hp = 115,
        strength = 10,
        vitality = 9,
        agility = 7,
        focus = 6,
        luck = 6,
        skills = listOf(PRYBAR_PIN_SKILL, STEADY_HAND_SKILL),
        miniIconPath = "images/npcs/jed_portrait_v2.webp",
        combatIconPath = "images/npcs/jed_portrait_v2.webp"
    )

    val skills: List<Skill> = listOf(
        Skill(
            id = PRYBAR_PIN_SKILL,
            name = "Prybar Pin",
            character = JED_ID,
            type = "active",
            basePower = 75,
            cooldown = 2,
            description = "Wedges a heavy prybar into the machine's actuator for solid physical damage and Stability pressure, setting up Nova's Shock break.",
            combatTags = listOf("physical"),
            statusApplications = emptyList(),
            targeting = "single_enemy"
        ),
        Skill(
            id = STEADY_HAND_SKILL,
            name = "Steady Hand",
            character = JED_ID,
            type = "support",
            basePower = 0,
            cooldown = 3,
            description = "Calls Nova's footing and shields her stance, granting Shield for 1 turn and restoring +15 Stability.",
            combatTags = listOf("support"),
            statusApplications = emptyList(),
            targeting = "single_ally"
        )
    )

    fun guestForEncounter(
        roomId: String?,
        enemyIds: List<String>,
        partyIds: List<String>,
        completedMilestones: Set<String> = emptySet()
    ): Player? {
        if (roomId == "workshop_yard" &&
            "faulted_loader" in enemyIds &&
            partyIds.size == 1 &&
            JED_ID !in partyIds &&
            "ms_w1_mq01_jed_talked" in completedMilestones
        ) {
            return jed
        }
        return null
    }
}

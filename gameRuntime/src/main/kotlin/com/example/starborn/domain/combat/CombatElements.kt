package com.example.starborn.domain.combat

import com.example.starborn.domain.model.Skill

object CombatElements {
    const val PHYSICAL = "physical"

    fun normalize(raw: String?): String? = when (raw?.trim()?.lowercase()) {
        "burn", "fire" -> "burn"
        "freeze", "ice", "cryo" -> "freeze"
        "shock", "lightning", "electric" -> "shock"
        "acid", "poison", "corrosion" -> "acid"
        "source", "harmonic", "psychic", "psionic" -> "source"
        PHYSICAL -> PHYSICAL
        else -> null
    }

    fun label(element: String): String = element.replaceFirstChar { it.uppercase() }

    fun forSkill(skill: Skill?, weaponElement: String?, preservePhysical: Boolean = false): String {
        val authored = skill?.combatTags?.firstNotNullOfOrNull(::normalize)
        return authored?.takeUnless { it == PHYSICAL } ?: normalize(weaponElement).takeUnless { preservePhysical } ?: PHYSICAL
    }

    fun isHealing(skill: Skill): Boolean {
        val tags = skill.combatTags.orEmpty()
        return skill.type.equals("heal", true) || tags.any { it.equals("heal", true) } ||
            (skill.basePower <= 0 && (skill.type.equals("support", true) || tags.any { it.equals("support", true) }))
    }

    fun inheritsWeaponElement(skill: Skill, weaponElement: String?): Boolean =
        skill.basePower > 0 && !isHealing(skill) && forSkill(skill, weaponElement) != forSkill(skill, null)

    /** A short preview for damaging skills, including when a weapon converts an untyped hit. */
    fun skillLabel(skill: Skill, weaponElement: String?): String? {
        if (skill.basePower <= 0 || isHealing(skill)) return null
        val element = forSkill(skill, weaponElement)
        return label(element) + if (inheritsWeaponElement(skill, weaponElement)) " damage · Weapon element" else " damage"
    }

    fun skillDescription(skill: Skill, weaponElement: String?): String {
        if (!inheritsWeaponElement(skill, weaponElement)) return skill.description
        return skill.description.replace("Physical damage", "${label(forSkill(skill, weaponElement))} damage", ignoreCase = true)
    }

    fun brittleHint(
        skill: Skill,
        weaponElement: String?,
        brittleEnemy: Boolean,
        cryoBypass: Boolean = false
    ): String? = when {
        skill.statusApplications.orEmpty().any { it.equals("brittle", true) } ->
            "Brittle · Target takes +50% Physical damage"
        cryoBypass && inheritsWeaponElement(skill, weaponElement) -> "Cryo Bypass · Physical vs. Brittle (+50% damage)"
        !brittleEnemy || skillLabel(skill, weaponElement) == null -> null
        forSkill(skill, weaponElement) == PHYSICAL -> "+50% damage against Brittle targets"
        else -> "Brittle rewards Physical hits"
    }
}

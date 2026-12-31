package com.example.starborn.feature.combat.presentation

import com.example.starborn.domain.combat.SkillEconomy
import com.example.starborn.domain.model.Skill

fun isHealingSkill(skill: Skill): Boolean =
    skill.type.equals("heal", true) || skill.combatTags.orEmpty().any { it.equals("heal", true) }

fun isPureSupportSkill(skill: Skill): Boolean {
    val healing = isHealingSkill(skill)
    val support = skill.type.equals("support", true) || skill.combatTags.orEmpty().any {
        it.equals("support", true) || it.equals("buff", true) || it.equals("defend", true)
    }
    return support && !healing
}

/** Damage power is a percentage multiplier; healing power is a base HP amount. */
fun abilityPowerLabel(skill: Skill, momentum: Int = 0): String {
    if (skill.basePower <= 0 || isPureSupportSkill(skill)) return "Utility"
    val base = skill.basePower
    val payment = SkillEconomy.resolve(skill, momentum)
    val boosted = (skill.basePower * payment.multiplier).toInt()
    return if (isHealingSkill(skill)) {
        if (payment.powerTier > 0) "$base HP base healing ($boosted overcharged)" else "$base HP base healing"
    } else {
        if (payment.powerTier > 0) "$base% attack scaling ($boosted% overcharged)" else "$base% attack scaling"
    }
}

fun abilityCompactPowerLabel(skill: Skill, momentum: Int = 0): String? {
    if (skill.basePower <= 0 || isPureSupportSkill(skill)) return null
    val payment = SkillEconomy.resolve(skill, momentum)
    val boosted = (skill.basePower * payment.multiplier).toInt()
    return when {
        isHealingSkill(skill) && payment.powerTier > 0 -> "⚡ Heal $boosted HP"
        isHealingSkill(skill) -> "Heal $boosted HP"
        payment.criticalOnHit -> "⚡ $boosted% · Crit"
        payment.powerTier > 0 -> "⚡ $boosted% Power"
        else -> "$boosted% Power"
    }
}

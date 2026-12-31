package com.example.starborn.domain.combat

import com.example.starborn.domain.model.Skill

/** Costs refer to the acting hero's bank before the command. Rewards arrive after the spend. */
object SkillEconomy {
    const val CAP = 3
    const val CONSTRUCT = "source_art_construct"
    enum class Spend { ATTACK, KEEP, FIXED, HEAL }
    data class Rule(val minimum: Int, val spend: Spend)
    private val rules = buildMap {
        fun group(cost: Int, spend: Spend, vararg ids: String) {
            ids.forEach { check(put(it, Rule(cost, spend)) == null) }
        }
        group(0, Spend.ATTACK, "zeke_shatter_blow",
            "orion_prism_lance", "gh0st_headshot", "scrap_shot", "slide_kick", GuestCombatants.PRYBAR_PIN_SKILL)
        group(1, Spend.ATTACK, "nova_arc_tether", "nova_hydraulic_kick", "nova_cryo_vent", "nova_breaker_bolt", "nova_scatter_charge",
            "nova_pulse_grenade", "zeke_overload_fists",
            "zeke_signal_jammer", "orion_sunbeam", "gh0st_venom_edge", "gh0st_disarm", "gh0st_phase_counter")
        group(2, Spend.ATTACK, "nova_blast_wave", "source_art_stasis", "zeke_quake_slam",
            "orion_stasis_field", "gh0st_system_crash", "gh0st_shadow_flurry")
        group(3, Spend.ATTACK, "source_art_tune_world")
        group(0, Spend.KEEP, "nova_cheap_shot",
            "zeke_cover", "zeke_bulwark_stance", "zeke_guardian_covenant", "zeke_synergy_pitch",
            "orion_stasis_stitch", "orion_field_treatment", "orion_nano_repair",
            "gh0st_intercept", "gh0st_harden", "gh0st_target_lock", GuestCombatants.STEADY_HAND_SKILL)
        group(1, Spend.FIXED, "orion_disruption_pulse", CONSTRUCT)
    }

    fun minimumLabel(skill: Skill): String? = rules[skill.id]?.minimum
        ?.takeIf { it > 0 }?.let { "$it Momentum min" }

    fun targetSpend(skill: Skill, bank: Int, bypass: Boolean = false): String? =
        resolve(skill, bank, bypass).spent.takeIf { it > 0 }?.let { "Spend $it Momentum" }

    fun classified(id: String) = id in rules

    data class Decision(
        val rule: Rule, val bank: Int, val spent: Int, val cooldown: Int, val missing: Int, val cooldownReduced: Boolean
    ) {
        val remaining get() = bank - spent
        val unavailable get() = if (missing > 0) "Need $missing more Momentum" else null
        val powerTier get() = if (rule.spend == Spend.ATTACK || rule.spend == Spend.HEAL) spent else 0
        val multiplier get() = when (powerTier) { 1 -> 1.25; 2 -> 1.50; 3 -> 1.80; else -> 1.0 }
        val criticalOnHit get() = rule.spend == Spend.ATTACK && powerTier == CAP
        val bonusLabel get() = buildList {
            when (powerTier) {
                1 -> add("+25% power")
                2 -> add("+50% power")
                3 -> add("+80% power")
            }
            if (powerTier >= 2 && cooldownReduced) add("−1 turn cooldown")
            if (criticalOnHit) add("Crit on hit")
        }.joinToString(" · ")
        val preview get() = unavailable ?: when (rule.spend) {
            Spend.KEEP -> "Keeps Momentum"
            Spend.FIXED -> "Spend $spent · Keep $remaining"
            else -> if (spent == 0) "Usable at 0" else "${rule.minimum} min · Spend $spent"
        }
    }

    fun resolve(skill: Skill, momentum: Int, bypass: Boolean = false): Decision {
        val bank = momentum.coerceIn(0, CAP)
        // Uncatalogued fixture and legacy records have no new minimum.
        val rule = rules[skill.id] ?: Rule(0, when {
            skill.basePower > 0 && CombatElements.isHealing(skill) -> Spend.HEAL
            skill.type == "support" || skill.type == "passive" || skill.basePower == 0 -> Spend.KEEP
            else -> Spend.ATTACK
        })
        val missing = if (bypass) 0 else (rule.minimum - bank).coerceAtLeast(0)
        val spent = if (missing > 0) 0 else when (rule.spend) {
            Spend.KEEP -> 0
            Spend.FIXED -> minOf(bank, rule.minimum)
            else -> bank
        }
        val refund = if (spent >= 2 && rule.spend != Spend.FIXED) 1 else 0
        return Decision(rule, bank, spent, (skill.cooldown - refund).coerceAtLeast(0), missing, refund > 0 && skill.cooldown > 0)
    }

    fun basicGain(actor: CombatantState): Int = when (val style = actor.combatant.weapon?.attack) {
        is WeaponAttack.ChargedSplash -> when {
            style.chargeTurns <= 0 -> 1
            actor.weaponCharge?.remainingTurns == 1 -> 2
            else -> 0
        }
        else -> 1
    }

    fun openingBonusPossible(actor: CombatantState, state: CombatState): Boolean {
        val gain = basicGain(actor)
        return gain > 0 && actor.momentum + gain < CAP && state.combatants.values.any {
            it.isAlive && TalentEffects.activeOpeningSourceId(actor, it) != null
        }
    }

    fun attackLabel(actor: CombatantState): String {
        val gain = basicGain(actor)
        val name = when {
            gain == 0 -> return "Charge"
            gain == 2 -> "Fire"
            actor.combatant.weapon?.attack is WeaponAttack.AllEnemies -> "Attack All"
            else -> "Attack"
        }
        val actual = minOf(gain, CAP - actor.momentum)
        return if (actual > 0) "$name +$actual" else name
    }
}

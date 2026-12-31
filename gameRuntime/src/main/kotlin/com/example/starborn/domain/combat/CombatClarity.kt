package com.example.starborn.domain.combat

import com.example.starborn.domain.crafting.MealRules
import com.example.starborn.domain.model.Item

/** Player-facing wording shared by touch and desktop combat. */
object CombatClarity {
    fun ringStatusLabel(id: String): String? = when (id) {
        "ring_guard" -> "Mirror Guard"
        "ring_frequency_shock" -> "Weak to Burn"
        "ring_frequency_burn" -> "Weak to Shock"
        else -> null
    }

    fun statusName(id: String): String = when {
        id.startsWith("buff_") -> bonus(id.removePrefix("buff_"), 0).substringBefore(" +0")
        id == "weak" -> "Discord"
        id == "bleed" -> "Bleeding"
        id == "dazzled" -> "Optics Static"
        id == "confuse" -> "Confused"
        id == "target_lock" -> "Marked"
        id == "crew_aftercare" -> "Aftercare"
        id == "crew_opening" -> "Opening"
        id == "ring_capture_drag" -> "Capture Cable Drag"
        id == "ring_gravity_tether" -> "Gravity Tether"
        id == "ring_detention_mark" -> "Detention Mark"
        id == "ring_alignment" -> "Volley Alignment"
        id == "ring_command_ward" -> "Command Ward"
        id == "ring_link_exposed" -> "Command Link Exposed"
        id == "source_review_mark" -> "Performance Mark"
        id == "source_echo_shelter" -> "Memory Shelter"
        id == "source_exposed" -> "Exposed Memory"
        id == "foundry_magnetic_mark" -> "Magnetic Mark"
        id == "foundry_opening" -> "Exposed Recovery"
        id == "foundry_titan_barrier" -> "Chassis Barrier"
        id == "sector9_carapace" -> "Sheltered"
        id == "sector9_exposed" -> "Overextended"
        id == "spire_shelter" -> "Shield Order"
        id == "spire_exposed" -> "Exposed Vents"
        else -> id.replace('_', ' ').trim().replaceFirstChar { it.uppercaseChar() }
    }

    fun statusAppliedLabel(entry: CombatLogEntry.StatusApplied, name: String = statusName(entry.statusId)): String {
        if (entry.statusId.startsWith("buff_")) {
            val amount = bonus(entry.statusId.removePrefix("buff_"), entry.stacks)
            return entry.remainingTurns?.let { "$amount (${turns(it)})" } ?: amount
        }
        return name + if (entry.stacks > 1) " (${entry.stacks} stacks)" else ""
    }

    const val SKILL_GUIDANCE = "Using an ability spends one action. Cooldowns count this character's turns. Attack skills spend all stored Momentum, even at a minimum of zero."
    fun turns(count: Int): String = "${count.coerceAtLeast(0)} ${if (count == 1) "turn" else "turns"} for this character"

    fun skillCooldownLabel(baseCooldown: Int, remaining: Int, momentum: Int): String {
        fun countLabel(count: Int) = "$count turn${if (count == 1) "" else "s"}"
        if (remaining > 0) return "Ready in ${countLabel(remaining)}"
        val effective = (baseCooldown - if (momentum >= 2) 1 else 0).coerceAtLeast(0)
        val label = if (effective == 0) "No cooldown" else "${countLabel(effective)} after use"
        return if (baseCooldown > 0 && momentum >= 2) "$label (Overcharge)" else label
    }

    fun buffLabel(buff: ActiveBuff): String = "${buffAmount(buff)} · ${turns(buff.remainingTurns)} left"

    fun buffAmount(buff: ActiveBuff): String = bonus(buff.effect.stat, buff.effect.value)

    fun compactBuffLabel(buff: ActiveBuff): String =
        "${compactBuffAmount(buff)} (${buff.remainingTurns.coerceAtLeast(0)}t)"

    fun compactBuffAmount(buff: ActiveBuff): String = buffAmount(buff).replace("Weapon crit chance", "Crit")

    private fun bonus(stat: String, value: Int): String = if (stat.lowercase() in setOf("crit_rate", "crit", "crit_chance"))
        "Weapon crit chance ${if (value >= 0) "+" else ""}$value%" else MealRules.bonusLabel(stat, value)

    fun snackPreview(item: Item?, remainingCooldown: Int): String {
        if (item == null) return "Equip a snack in the party menu to use its ability."
        val effect = item.effect ?: return "This snack has no combat ability."
        val effects = buildList {
            effect.restoreHp?.takeIf { it > 0 }?.let { add("Restores $it HP") }
            effect.damage?.takeIf { it > 0 }?.let { add("Deals $it damage") }
            (effect.buffs.orEmpty() + listOfNotNull(effect.singleBuff)).forEach {
                add("${bonus(it.stat, it.value)} (${turns((it.duration ?: 2).coerceAtLeast(1))})")
            }
        }
        return listOfNotNull(
            effects.joinToString("; ").ifBlank { "No active effect" } + ".",
            "Target: ${if (effect.target?.lowercase() in setOf("party", "all_allies")) "all living allies" else "self"}. Spends one action; the snack is not consumed.",
            if (remainingCooldown > 0) "Ready in ${turns(remainingCooldown)}." else "Ready. Cooldown: ${turns(effect.cooldown ?: 5)}.",
            when (item.id) {
                "comet_gummies" -> "Best before basic weapon attacks; skills use their own crit rules."
                "pulse_citrus" -> "Best early in a longer fight, when faster turns can repay the setup action."
                "mineral_trail_mix" -> "Use before heavy incoming damage. Equipped HP applies without activation."
                "rattle_pepper" -> "Best on physical strikers to boost Strength while topping off self HP."
                "mindfruit_slice" -> "Boosts Focus for skills along with accuracy and weapon crit; skills use their own crit rules."
                else -> null
            }
        ).joinToString("\n")
    }
}

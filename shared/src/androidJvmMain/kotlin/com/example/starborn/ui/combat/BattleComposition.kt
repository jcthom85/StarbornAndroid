package com.example.starborn.ui.combat

import com.example.starborn.domain.model.Enemy
import com.example.starborn.feature.enemy.EnemyPresentationTier
import com.example.starborn.feature.enemy.enemyPresentationTier

// Positions on a 900-unit square. Art can overlap freely. Touch regions never follow
// the breathing/lunge transforms, or change depth when the selection changes.
internal data class TouchRegion(val x: Int, val y: Int, val width: Int, val height: Int)

internal data class BattlePose(
    val x: Int, val top: Int, val width: Int, val height: Int = width,
    val meterX: Int = x, val meterY: Int = 855, val depth: Int = 0,
    val hit: TouchRegion = TouchRegion(450, 435, 880, 830),
    val label: String? = null
)

internal fun battlePose(enemy: Enemy, slot: Int, capacity: Int, boss: String?): BattlePose {
    val part = enemy.composite
    if (part?.group == "titan_walker") {
        val w = (525 * part.widthScale).toInt()
        val h = (525 * part.heightScale).toInt()
        val body = BattlePose((450 + 525 * part.offsetX).toInt(), (387 + 525 * part.offsetY).toInt() - h / 2,
            w, h, depth = part.z.toInt(), hit = TouchRegion(450, 488, 280, 330))
        return when (enemy.id) {
            "titan_missile_battery" -> body.copy(meterX = 213, meterY = 54, label = "Missile Battery", hit = TouchRegion(240, 207, 285, 208))
            "titan_shield_projector" -> body.copy(meterX = 683, meterY = 54, label = "Shield Projector", hit = TouchRegion(655, 207, 285, 208))
            "titan_cutting_arm" -> body.copy(meterX = 164, meterY = 690, label = "Cutting Arm", hit = TouchRegion(153, 447, 290, 250))
            "titan_anchor_cannon" -> body.copy(meterX = 733, meterY = 690, label = "Anchor Cannon", hit = TouchRegion(747, 447, 290, 250))
            else -> body.copy(meterX = 450)
        }
    }
    when (enemy.id) {
        "administrator_boss" -> return BattlePose(458, 0, 785, hit = TouchRegion(453, 404, 298, 760))
        "compliance_avatar" -> return BattlePose(345, -7, 818, hit = TouchRegion(302, 424, 490, 760))
        "directive_conductor" -> if (boss == "compliance_avatar") return BattlePose(715, 116, 355,
            meterX = 733, meterY = 493, depth = 1, hit = TouchRegion(717, 282, 324, 310), label = "Conductor")
        "ascended_god" -> return BattlePose(450, -5, 810, hit = TouchRegion(450, 420, 342, 770))
        "silence_voice_anchor" -> return BattlePose(125, 151, 337, meterX = 137, meterY = 509,
            depth = 1, hit = TouchRegion(138, 300, 267, 321), label = "Voice Anchor")
        "silence_memory_anchor" -> return BattlePose(767, 155, 253, meterX = 757, meterY = 423,
            depth = 1, hit = TouchRegion(762, 261, 255, 229), label = "Memory Anchor")
        "ascended_vale" -> return BattlePose(493, -9, 818, meterX = 450)
        "crucible_champion" -> return BattlePose(441, -30, 873, meterX = 450)
        "the_iron_warden" -> return BattlePose(450, -11, 832)
        "aethel_first_choir" -> return BattlePose(450, 0, 799)
    }
    if (boss == "administrator_boss") {
        val left = slot == 1
        val x = if (left) 160 else 750
        return BattlePose(x, if (left) 308 else 339, 303, meterY = if (left) 633 else 655, depth = 1,
            hit = TouchRegion(x, 460, 279, 290), label = enemy.name.removePrefix("Administrator "))
    }
    val tier = enemyPresentationTier(enemy.tier)
    val elite = tier == EnemyPresentationTier.ELITE
    if (capacity == 1) return when (tier) {
        EnemyPresentationTier.BOSS -> BattlePose(450, 0, 822)
        EnemyPresentationTier.ELITE -> BattlePose(450, 150, 670)
        else -> BattlePose(450, 275, 537)
    }
    if (capacity == 2) {
        val size = if (elite) 604 else 518
        return if (slot == 0) BattlePose(590, 829 - size, size, depth = 1,
            hit = TouchRegion(636, 541, 419, 515))
        else BattlePose(311, 72, size, meterX = 276, meterY = 38,
            hit = TouchRegion(230, 315, 383, 480))
    }
    if (capacity == 3) {
        val size = if (elite) 568 else 478
        if (slot == 1) return BattlePose(450, 54, size, meterY = 33, hit = TouchRegion(450, 226, 448, 289))
        val x = if (slot == 0) 256 else 651
        return BattlePose(x, 835 - size, size, depth = 1, meterX = if (slot == 0) 238 else 662,
            hit = TouchRegion(if (slot == 0) 228 else 672, 594, 433, 432))
    }
    if (capacity == 4) {
        val front = slot % 2 == 0
        val right = slot >= 2
        val size = when {
            elite -> 552
            enemy.id == "shard_hound" -> 491
            else -> 456
        }
        val x = if (right) 636 else 268
        return BattlePose(x, if (front) (if (right) 855 else 818) - size else 56, size,
            meterX = x, meterY = if (front) (if (right) 862 else 843) else 34, depth = if (front) 1 else 0,
            hit = TouchRegion(if (right) 673 else 227, if (front) 595 else 210, 437, if (front) 440 else 315))
    }
    // Larger summoned groups use two staggered ranks with stable reserved slots.
    val rear = (capacity + 1) / 2
    val front = slot >= rear
    val lane = 900 / if (front) capacity - rear else rear
    val x = lane / 2 + lane * (if (front) slot - rear else slot)
    val size = minOf(if (elite) 478 else 405, lane * 3 / 2)
    return BattlePose(x, if (front) 826 - size else 62, size, meterY = if (front) 855 else 34,
        depth = if (front) 1 else 0, hit = TouchRegion(x, if (front) 625 else 248, lane - 6, 355))
}

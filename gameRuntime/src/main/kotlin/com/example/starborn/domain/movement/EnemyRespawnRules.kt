package com.example.starborn.domain.movement

import com.example.starborn.domain.model.Enemy
import com.example.starborn.domain.model.GameEvent
import com.example.starborn.domain.model.Room
import com.example.starborn.domain.session.AstraTravel
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Policy for which defeated encounters respawn on rest or world travel, plus
 * the soft world-level XP taper that keeps repeat farming rewarding without
 * letting players over-level and trivialize later chapters.
 */
object EnemyRespawnRules {
    const val ENCOUNTER_CLEARED_PREFIX: String = "encounter_cleared:"
    const val ENCOUNTER_EVER_CLEARED_PREFIX: String = "encounter_ever_cleared:"
    const val PARTY_EVER_DEFEATED_PREFIX: String = "party_ever_defeated:"

    private val NON_RESPAWN_TIERS: Set<String> = setOf("boss", "miniboss")

    private val NON_RESPAWN_ROOMS: Set<String> = setOf(
        "astra_simulation_deck",
        "foundry_crucible_arena"
    ) + AstraTravel.destinations.map { it.roomId }

    /**
     * Target party level per world on the 1..12 campaign curve (`leveling_data.json`).
     * Respawned fights give 100% XP up to the world target so players stuck on a boss
     * can catch up freely, then gently taper once over-leveled for that world.
     */
    val WORLD_TARGET_LEVELS: Map<String, Int> = mapOf(
        "world_1" to 5,
        "world_2" to 6,
        "world_3" to 8,
        "world_4" to 9,
        "world_5" to 11,
        "world_6" to 12
    )

    fun canonicalEncounterIds(enemyIds: List<String>): List<String> =
        enemyIds.map { it.trim() }.filter { it.isNotBlank() }.sorted()

    fun encounterClearedStateKey(enemyIds: List<String>): String =
        ENCOUNTER_CLEARED_PREFIX + canonicalEncounterIds(enemyIds).joinToString("|")

    fun encounterEverClearedStateKey(enemyIds: List<String>): String =
        ENCOUNTER_EVER_CLEARED_PREFIX + canonicalEncounterIds(enemyIds).joinToString("|")

    fun partyEverDefeatedStateKey(partyId: String): String =
        PARTY_EVER_DEFEATED_PREFIX + partyId.trim()

    fun isEncounterClearedStateKey(key: String): Boolean =
        key.startsWith(ENCOUNTER_CLEARED_PREFIX)

    fun defeatedEnemyIdsFromStateKey(key: String): List<String>? {
        if (!isEncounterClearedStateKey(key)) return null
        val ids = key
            .removePrefix(ENCOUNTER_CLEARED_PREFIX)
            .split('|')
            .map { it.trim() }
            .filter { it.isNotBlank() }
        return ids.takeIf { it.isNotEmpty() }
    }

    fun isStaticEncounterRespawnable(
        room: Room,
        enemyIds: List<String>,
        enemiesById: Map<String, Enemy>,
        events: Collection<GameEvent>
    ): Boolean {
        room.respawn?.let { return it }
        if (enemyIds.isEmpty()) return false
        if (room.id.startsWith("debug", ignoreCase = true)) return false
        if (room.id in NON_RESPAWN_ROOMS) return false
        if (containsProtectedEnemy(enemyIds, enemiesById)) return false
        if (blocksDirection(room, enemyIds)) return false
        if (matchesRoomScopedVictoryEvent(room.id, enemyIds, events)) return false
        return true
    }

    fun isMovementPartyRespawnable(
        party: EnemyMovementParty,
        enemiesById: Map<String, Enemy>,
        events: Collection<GameEvent>
    ): Boolean {
        party.respawn?.let { return it }
        if (party.enemies.isEmpty()) return false
        if (party.zoneId.startsWith("debug", ignoreCase = true)) return false
        if (party.id.startsWith("debug", ignoreCase = true)) return false
        if (!party.requiresActiveQuest.isNullOrBlank()) return false
        if (containsProtectedEnemy(party.enemies, enemiesById)) return false
        if (matchesRoomScopedVictoryEvent(party.startRoom, party.enemies, events)) return false
        return true
    }

    fun respawnXpMultiplier(worldId: String?, partyAverageLevel: Int): Double {
        val target = worldId?.let { WORLD_TARGET_LEVELS[it] } ?: return 1.0
        val levelsOverTarget = partyAverageLevel - target
        return when {
            levelsOverTarget <= 0 -> 1.0
            levelsOverTarget == 1 -> 0.5
            else -> 0.25
        }
    }

    fun scaleRespawnXp(
        baseXp: Int,
        worldId: String?,
        partyAverageLevel: Int,
        isRespawned: Boolean
    ): Int {
        if (!isRespawned || baseXp <= 0) return baseXp
        val multiplier = respawnXpMultiplier(worldId, partyAverageLevel)
        if (multiplier >= 1.0) return baseXp
        return (baseXp * multiplier).roundToInt().coerceAtLeast(1)
    }

    private fun containsProtectedEnemy(
        enemyIds: List<String>,
        enemiesById: Map<String, Enemy>
    ): Boolean = enemyIds.any { rawId ->
        val enemy = enemiesById[rawId.trim()] ?: return@any false
        val normalizedTier = enemy.tier.trim().lowercase(Locale.US)
        normalizedTier in NON_RESPAWN_TIERS ||
            enemy.composite != null ||
            enemy.authored?.linkedTo != null
    }

    private fun blocksDirection(room: Room, enemyIds: List<String>): Boolean {
        val blockedEnemyIds = room.blockedDirections
            ?.values
            ?.mapNotNull { it.enemyId?.trim()?.takeIf(String::isNotBlank) }
            ?.toSet()
            .orEmpty()
        if (blockedEnemyIds.isEmpty()) return false
        return enemyIds.any { id -> blockedEnemyIds.any { it.equals(id, ignoreCase = true) } }
    }

    private fun matchesRoomScopedVictoryEvent(
        roomId: String,
        enemyIds: List<String>,
        events: Collection<GameEvent>
    ): Boolean {
        val normalizedRoomId = roomId.trim()
        val normalizedEnemies = enemyIds.map { it.trim().lowercase(Locale.US) }.toSet()
        return events.any { event ->
            val trigger = event.trigger
            if (!trigger.type.equals("encounter_victory", ignoreCase = true)) return@any false
            val triggerRoom = (trigger.room ?: trigger.roomId)?.trim()?.takeIf(String::isNotBlank)
                ?: return@any false
            if (!triggerRoom.equals(normalizedRoomId, ignoreCase = true)) return@any false
            val triggerEnemies = trigger.enemies.orEmpty()
                .map { it.trim().lowercase(Locale.US) }
                .filter { it.isNotBlank() }
            triggerEnemies.isEmpty() || triggerEnemies.any { it in normalizedEnemies }
        }
    }
}

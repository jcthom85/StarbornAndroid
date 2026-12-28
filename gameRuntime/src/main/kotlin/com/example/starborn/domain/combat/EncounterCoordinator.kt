package com.example.starborn.domain.combat

import com.example.starborn.domain.model.Drop
import com.example.starborn.domain.model.Room
import com.example.starborn.domain.model.RoomEnemyInstance
import com.example.starborn.domain.movement.EnemyMovementParty
import com.example.starborn.domain.movement.EnemyRespawnRules
import com.example.starborn.domain.session.GameSessionState
import java.util.concurrent.atomic.AtomicReference

class EncounterCoordinator {
    private val pendingDescriptor = AtomicReference<EncounterDescriptor?>(null)
    private val activeSourcePartyId = AtomicReference<String?>(null)

    fun setPendingEncounter(descriptor: EncounterDescriptor) {
        pendingDescriptor.set(descriptor)
    }

    fun consumePendingEncounter(): EncounterDescriptor? {
        val descriptor = pendingDescriptor.getAndSet(null)
        activeSourcePartyId.set(descriptor?.sourcePartyId)
        return descriptor
    }

    fun currentSourcePartyId(): String? = activeSourcePartyId.get()

    fun clear() {
        pendingDescriptor.set(null)
        activeSourcePartyId.set(null)
    }
}

data class EncounterDescriptor(
    val enemies: List<EncounterEnemyInstance>,
    val sourcePartyId: String? = null,
    val isAmbush: Boolean = false,
    val isPreemptive: Boolean = false,
    val isRespawned: Boolean = false
)

data class EncounterEnemyInstance(
    val enemyId: String,
    val xpReward: Int? = null,
    val creditReward: Int? = null,
    val apReward: Int? = null,
    val hp: Int? = null,
    val vitality: Int? = null,
    val stability: Int? = null,
    val overrideDrops: List<Drop>? = null,
    val extraDrops: List<Drop> = emptyList()
)

/** Resolve the same slots for live encounters and seeded campaign replays. */
fun Room.encounterDescriptor(
    encounterIds: List<String>,
    session: GameSessionState,
    sourcePartyId: String? = null,
    patrol: EnemyMovementParty? = null,
    isAmbush: Boolean = false,
    isPreemptive: Boolean = false
): EncounterDescriptor {
    val sessionRoomStates = session.roomStates
    if (patrol != null) {
        val isRespawned = sessionRoomStates[patrol.startRoom]
            ?.get(EnemyRespawnRules.partyEverDefeatedStateKey(patrol.id)) == true
        return EncounterDescriptor(
            enemies = encounterIds.mapIndexed { index, enemyId ->
                EncounterEnemyInstance(enemyId = enemyId, extraDrops = if (index == 0) patrol.extraDrops else emptyList())
            },
            sourcePartyId = sourcePartyId,
            isAmbush = isAmbush,
            isPreemptive = isPreemptive,
            isRespawned = isRespawned
        )
    }
    val isStaticRespawned = sessionRoomStates[id]
        ?.get(EnemyRespawnRules.encounterEverClearedStateKey(encounterIds)) == true
    val overridesByEnemy = enemyInstances.orEmpty().groupBy { it.enemyId }
    if (overridesByEnemy.isEmpty()) {
        return EncounterDescriptor(
            enemies = encounterIds.map { enemyId ->
                EncounterEnemyInstance(enemyId = enemyId)
            },
            sourcePartyId = sourcePartyId,
            isAmbush = isAmbush,
            isPreemptive = isPreemptive,
            isRespawned = isStaticRespawned
        )
    }
    val usedOverrides = mutableSetOf<RoomEnemyInstance>()
    val occurrenceCounters = mutableMapOf<String, Int>()
    val slots = encounterIds.map { enemyId ->
        val occurrence = (occurrenceCounters[enemyId] ?: 0) + 1
        occurrenceCounters[enemyId] = occurrence
        val candidates = overridesByEnemy[enemyId].orEmpty()
        val match = candidates.firstOrNull { it.occurrence == occurrence && it !in usedOverrides }
            ?: candidates.firstOrNull { it.occurrence == null && it !in usedOverrides }
        if (match != null) {
            usedOverrides += match
        }
        EncounterEnemyInstance(
            enemyId = enemyId,
            xpReward = match?.xpReward,
            creditReward = match?.creditReward,
            apReward = match?.apReward,
            hp = match?.hp,
            vitality = match?.vitality,
            stability = match?.stability,
            overrideDrops = match?.overrideDrops,
            extraDrops = match?.extraDrops.orEmpty()
        )
    }
    return EncounterDescriptor(
        enemies = slots,
        sourcePartyId = sourcePartyId,
        isAmbush = isAmbush,
        isPreemptive = isPreemptive,
        isRespawned = isStaticRespawned
    )
}

package com.example.starborn.domain.session

import com.example.starborn.domain.movement.EnemyPartyRuntimeState
import java.util.Locale
import com.example.starborn.domain.inventory.*
import com.example.starborn.domain.model.Item
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class GameSessionStore {

    private val _state = MutableStateFlow(GameSessionState())
    val state: StateFlow<GameSessionState> = _state.asStateFlow()

    fun discoverEnemyWeakness(enemyId: String, element: String) {
        val normalized = element.trim().lowercase(java.util.Locale.ROOT)
        if (enemyId.isBlank() || normalized !in setOf("physical", "burn", "freeze", "shock", "acid", "source")) return
        _state.update { state ->
            val knowledge = state.knownEnemyWeaknesses +
                (enemyId to (state.knownEnemyWeaknesses[enemyId].orEmpty() + normalized))
            state.copy(knownEnemyWeaknesses = knowledge,
                battleCheckpoint = state.battleCheckpoint?.copy(knownEnemyWeaknesses = knowledge))
        }
    }

    fun armBattle(descriptorJson: String) {
        _state.update { it.copy(pendingBattleJson = descriptorJson) }
    }

    fun checkpointBattle() {
        _state.update { if (it.pendingBattleJson.isBlank() || it.battleCheckpoint != null) it
            else it.copy(battleCheckpoint = it) }
    }

    fun finishBattle(expectedDescriptorJson: String) {
        if (expectedDescriptorJson.isBlank()) return
        _state.update { it.copy(battleCheckpoint = null,
            pendingBattleJson = if (it.pendingBattleJson == expectedDescriptorJson) "" else it.pendingBattleJson) }
    }

    private var astraBoardingFromMap = false

    fun queueAstraBoardingFromMap() {
        astraBoardingFromMap = true
    }

    fun takeAstraBoardingFromMap(): Boolean =
        astraBoardingFromMap.also { astraBoardingFromMap = false }

    var equipmentRestoreNotice: String? = null
        private set
    private var restoredHpCeilings: ((GameSessionState) -> Map<String, Int>)? = null

    fun configureRestoredHpCeilings(provider: (GameSessionState) -> Map<String, Int>) {
        restoredHpCeilings = provider
    }

    fun takeEquipmentRestoreNotice(): String? = equipmentRestoreNotice.also { equipmentRestoreNotice = null }

    private val restorationCounter = java.util.concurrent.atomic.AtomicLong(0)
    val restorationVersion: Long get() = restorationCounter.get()

    fun restore(state: GameSessionState) {
        astraBoardingFromMap = false
        val base = com.example.starborn.domain.leveling.CrewBuildPrototype.grantCore(normalizeEquipment(normalizeArmors(normalizeWeapons(state.withoutRetiredCompanion()))))
        val ownedGear = BaseEquipmentRules.restore(base)
        val equipment = ModEquipmentRules.reconcile(ownedGear, state)
        val ceilings = if (equipment.partyMemberHp.isEmpty()) emptyMap() else restoredHpCeilings?.invoke(equipment).orEmpty()
        val normalized = equipment.copy(fishingCleanCatchProgress = equipment.fishingCleanCatchProgress.coerceIn(0, 2), partyMemberHp = equipment.partyMemberHp.mapValues { (owner, hp) ->
            ceilings[owner]?.let { hp.coerceIn(0, it.coerceAtLeast(1)) } ?: hp
        })
        equipmentRestoreNotice = if (ownedGear.equippedWeapons != base.equippedWeapons || ownedGear.equippedArmors != base.equippedArmors ||
            normalized.equippedItems != ownedGear.equippedItems)
            "Equipment assignments adjusted to match owned copies and available slots."
            else if (normalized.partyMemberHp != equipment.partyMemberHp)
                "Loaded health was capped at the current maximum after equipment changes." else null
        lastExpiredMealName = null
        restorationCounter.incrementAndGet()
        if (_state.value == normalized) return
        _state.value = normalized
    }

    fun setWorld(worldId: String?) {
        _state.update { it.copy(worldId = worldId) }
    }

    fun setHub(hubId: String?) {
        _state.update { it.copy(hubId = hubId) }
    }

    fun setRoom(roomId: String?) {
        _state.update { it.copy(roomId = roomId) }
    }

    fun setLocation(worldId: String?, hubId: String?, roomId: String?) {
        _state.update { it.copy(worldId = worldId, hubId = hubId, roomId = roomId) }
    }

    fun setPlayer(playerId: String?) {
        if (playerId?.trim()?.equals("ollie", ignoreCase = true) == true) return
        _state.update {
            val sanitizedId = playerId
            val updatedLevels = if (sanitizedId != null) {
                it.partyMemberLevels + (sanitizedId to it.playerLevel)
            } else it.partyMemberLevels
            val updatedXp = if (sanitizedId != null) {
                it.partyMemberXp + (sanitizedId to it.playerXp)
            } else it.partyMemberXp
            it.copy(
                playerId = sanitizedId,
                partyMemberLevels = updatedLevels,
                partyMemberXp = updatedXp
            )
        }
    }

    fun setPlayerLevel(level: Int) {
        if (level <= 0) return
        _state.update { state ->
            val playerId = state.playerId
            val updatedLevels = if (playerId != null) {
                state.partyMemberLevels + (playerId to level)
            } else state.partyMemberLevels
            state.copy(
                playerLevel = level,
                partyMemberLevels = updatedLevels
            )
        }
    }

    fun startQuest(questId: String, track: Boolean = false) {
        if (questId.isBlank()) return
        _state.update {
            it.copy(
                activeQuests = it.activeQuests + questId,
                completedQuests = it.completedQuests - questId,
                failedQuests = it.failedQuests - questId,
                trackedQuestId = if (track || it.trackedQuestId.isNullOrBlank()) questId else it.trackedQuestId
            )
        }
    }

    fun completeQuest(questId: String) {
        if (questId.isBlank()) return
        _state.update {
            com.example.starborn.domain.leveling.NovaBuildPrototype.awardCompletedQuest(it.copy(
                activeQuests = it.activeQuests - questId,
                completedQuests = it.completedQuests + questId,
                failedQuests = it.failedQuests - questId,
                trackedQuestId = it.trackedQuestId?.takeUnless { tracked -> tracked.equals(questId, ignoreCase = true) }
            ), questId)
        }
    }

    /** Atomic AP charge and purchase receipt; free skill grants never enter this ledger. */
    fun purchasePrototypeNode(nodeId: String): Boolean {
        val catalog = com.example.starborn.domain.leveling.CrewBuildPrototype
        val node = catalog.nodes[nodeId] ?: return false
        while (true) {
            val before = _state.value
            if (!catalog.isEnabled(before) || nodeId in before.purchasedSkillNodes) return false
            val owner = catalog.owners.getValue(nodeId)
            if (owner !in before.partyMembers && !(owner == "nova" && before.partyMembers.isEmpty())) return false
            val tree = catalog.trees.single { it.character == owner }
            val status = com.example.starborn.feature.exploration.skilltree.evaluateNodeStatus(node, tree,
                before.purchasedSkillNodes.keys, before.completedMilestones, before.playerAp,
                before.purchasedSkillNodes.values.sum())
            if (!status.canPurchase) return false
            val after = before.copy(playerAp = before.playerAp - node.costAp,
                purchasedSkillNodes = before.purchasedSkillNodes + (nodeId to node.costAp))
            if (_state.compareAndSet(before, after)) return true
        }
    }

    /** Free crew respec refunds only recorded purchases and never changes earned skill grants. */
    fun resetPrototypeBuild(owner: String? = null): Boolean {
        val catalog = com.example.starborn.domain.leveling.CrewBuildPrototype
        while (true) {
            val before = _state.value
            if (!catalog.isEnabled(before) || before.pendingBattleJson.isNotBlank()) return false
            val removed = before.purchasedSkillNodes.filter { (id, _) -> id in catalog.nodes && (owner == null || catalog.owners[id] == owner) }
            if (removed.isEmpty()) return false
            val refund = removed.values.sumOf { it.coerceAtLeast(0).toLong() }
            val refunded = before.copy(playerAp = (before.playerAp.toLong() + refund).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                purchasedSkillNodes = before.purchasedSkillNodes - removed.keys)
            val ceilings = restoredHpCeilings?.invoke(refunded).orEmpty()
            val after = refunded.copy(partyMemberHp = refunded.partyMemberHp.mapValues { (id, hp) -> ceilings[id]?.let { hp.coerceIn(0, it) } ?: hp })
            if (_state.compareAndSet(before, after)) return true
        }
    }

    fun setMilestone(milestoneId: String) {
        if (milestoneId.isBlank()) return
        _state.update {
            if (milestoneId in it.completedMilestones) {
                it
            } else {
                val history = (it.milestoneHistory + milestoneId).takeLast(20)
                it.copy(
                    completedMilestones = it.completedMilestones + milestoneId,
                    milestoneHistory = history
                )
            }
        }
    }

    fun clearMilestone(milestoneId: String) {
        _state.update { it.copy(completedMilestones = it.completedMilestones - milestoneId) }
    }

    fun addXp(amount: Int) {
        if (amount <= 0) return
        _state.update { state ->
            val playerId = state.playerId
            val newXp = state.playerXp + amount
            val updatedXp = if (playerId != null) {
                state.partyMemberXp + (playerId to newXp)
            } else state.partyMemberXp
            state.copy(
                playerXp = newXp,
                partyMemberXp = updatedXp
            )
        }
    }

    fun setPlayerXp(amount: Int) {
        if (amount < 0) return
        _state.update { state ->
            val playerId = state.playerId
            val updatedXp = if (playerId != null) {
                state.partyMemberXp + (playerId to amount)
            } else state.partyMemberXp
            state.copy(
                playerXp = amount,
                partyMemberXp = updatedXp
            )
        }
    }

    fun addAp(amount: Int) {
        if (amount <= 0) return
        _state.update { it.copy(playerAp = (it.playerAp.toLong() + amount).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()) }
    }

    fun spendAp(amount: Int): Boolean {
        if (amount <= 0) return true
        var success = false
        _state.update { state ->
            if (state.playerAp >= amount) {
                success = true
                state.copy(playerAp = state.playerAp - amount)
            } else {
                state
            }
        }
        return success
    }

    fun addCredits(amount: Int) {
        if (amount <= 0) return
        _state.update { it.copy(playerCredits = it.playerCredits + amount) }
    }

    fun spendCredits(amount: Int): Boolean {
        if (amount <= 0) return true
        var success = false
        _state.update { state ->
            if (state.playerCredits >= amount) {
                success = true
                state.copy(playerCredits = state.playerCredits - amount)
            } else {
                state
            }
        }
        return success
    }

    fun learnSchematic(schematicId: String) {
        if (schematicId.isBlank()) return
        _state.update { current ->
            if (schematicId in current.learnedSchematics) current
            else current.copy(learnedSchematics = current.learnedSchematics + schematicId)
        }
    }

    fun unlockArea(areaId: String) {
        if (areaId.isBlank()) return
        _state.update { it.copy(unlockedAreas = it.unlockedAreas + areaId) }
    }

    fun revealNode(nodeId: String) {
        val id = nodeId.trim().takeIf { it.isNotEmpty() } ?: return
        _state.update { it.copy(revealedNodes = it.revealedNodes + id) }
    }

    fun unlockNode(nodeId: String) {
        val id = nodeId.trim().takeIf { it.isNotEmpty() } ?: return
        _state.update {
            it.copy(
                revealedNodes = it.revealedNodes + id,
                unlockedNodes = it.unlockedNodes + id
            )
        }
    }

    fun visitNode(nodeId: String) {
        val id = nodeId.trim().takeIf { it.isNotEmpty() } ?: return
        _state.update {
            it.copy(
                revealedNodes = it.revealedNodes + id,
                unlockedNodes = it.unlockedNodes + id,
                visitedNodes = it.visitedNodes + id
            )
        }
    }

    fun completeNode(nodeId: String) {
        val id = nodeId.trim().takeIf { it.isNotEmpty() } ?: return
        _state.update {
            it.copy(
                revealedNodes = it.revealedNodes + id,
                unlockedNodes = it.unlockedNodes + id,
                visitedNodes = it.visitedNodes + id,
                completedNodes = it.completedNodes + id
            )
        }
    }

    fun setAstraReturnLocation(worldId: String?, hubId: String?, roomId: String?) {
        _state.update {
            it.copy(
                astraReturnWorldId = worldId?.takeIf(String::isNotBlank),
                astraReturnHubId = hubId?.takeIf(String::isNotBlank),
                astraReturnRoomId = roomId?.takeIf(String::isNotBlank)
            )
        }
    }

    fun clearAstraReturnLocation() {
        _state.update {
            it.copy(astraReturnWorldId = null, astraReturnHubId = null, astraReturnRoomId = null)
        }
    }

    fun updateArcadeProgress(cabinetId: String, transform: (ArcadeCabinetProgress) -> ArcadeCabinetProgress) {
        val id = cabinetId.trim().lowercase(Locale.US).takeIf { it.isNotBlank() } ?: return
        _state.update { state ->
            val current = state.arcadeProgress[id] ?: ArcadeCabinetProgress()
            state.copy(arcadeProgress = state.arcadeProgress + (id to transform(current)))
        }
    }

    fun unlockExit(roomId: String?, direction: String?) {
        val key = buildExitKey(roomId, direction) ?: return
        _state.update { it.copy(unlockedExits = it.unlockedExits + key) }
    }

    fun setTrackedQuest(questId: String?) {
        _state.update { it.copy(trackedQuestId = questId?.takeIf { id -> id.isNotBlank() }) }
    }

    fun failQuest(questId: String) {
        if (questId.isBlank()) return
        _state.update {
            val newTracked = it.trackedQuestId?.takeUnless { tracked -> tracked.equals(questId, ignoreCase = true) }
            it.copy(
                activeQuests = it.activeQuests - questId,
                failedQuests = it.failedQuests + questId,
                trackedQuestId = newTracked
            )
        }
    }

    fun clearFailedQuest(questId: String) {
        if (questId.isBlank()) return
        _state.update { it.copy(failedQuests = it.failedQuests - questId) }
    }

    fun forgetSchematic(schematicId: String) {
        if (schematicId.isBlank()) return
        _state.update { it.copy(learnedSchematics = it.learnedSchematics - schematicId) }
    }

    fun tryEquipMod(target: ModLocation, item: Item?, source: ModLocation? = null): ModEquipResult {
        while (true) {
            val previous = _state.value
            val (next, result) = ModEquipmentRules.equip(previous, target, item, source)
            if (next == previous || _state.compareAndSet(previous, next)) return result
        }
    }

    fun setEquippedItem(slotId: String, itemId: String?, characterId: String? = null) {
        if (slotId.isBlank()) return
        val normalizedSlot = slotId.trim().lowercase(Locale.getDefault())
        if (normalizedSlot == "weapon" || normalizedSlot == "armor" || normalizedSlot == "mod") return
        val ownerId = characterId?.trim()?.lowercase(Locale.getDefault())
        _state.update { state ->
            val updated = state.equippedItems.toMutableMap()

            val normalizedItem = itemId?.trim()
            if (!normalizedItem.isNullOrBlank()) {
                // Ensure uniqueness: if another slot (or character) is holding this item, clear it.
                val targetKey = ownerId?.let { "$it:$normalizedSlot" } ?: normalizedSlot
                val duplicateKeys = updated.filterValues { it.equals(normalizedItem, ignoreCase = true) }
                    .keys
                    .filterNot { key -> key.equals(targetKey, ignoreCase = true) }
                    .filter { key -> normalizedSlot !in ModEquipmentRules.slots || key.substringBefore(':').equals(ownerId, true) }
                duplicateKeys.forEach { updated.remove(it) }
            }

            if (ownerId != null) {
                val scopedKey = "$ownerId:$normalizedSlot"
                // Clear any lingering party-wide entry for this slot.
                updated.remove(normalizedSlot)
                if (normalizedItem.isNullOrBlank()) {
                    updated.remove(scopedKey)
                } else {
                    updated[scopedKey] = normalizedItem
                }
            } else {
                if (normalizedItem.isNullOrBlank()) updated.remove(normalizedSlot) else updated[normalizedSlot] = normalizedItem
            }
            state.copy(equippedItems = updated)
        }
    }

    fun unlockSkill(skillId: String) {
        if (skillId.isBlank()) return
        _state.update { it.copy(unlockedSkills = it.unlockedSkills + skillId) }
    }

    fun unlockWeapon(weaponId: String) {
        if (weaponId.isBlank()) return
        _state.update { it.copy(unlockedWeapons = it.unlockedWeapons + weaponId) }
    }

    fun unlockArmor(armorId: String) {
        if (armorId.isBlank()) return
        _state.update { it.copy(unlockedArmors = it.unlockedArmors + armorId) }
    }

    fun setEquippedWeapon(characterId: String, weaponId: String?): Boolean =
        setBaseEquipment(characterId, weaponId, "weapon")

    fun setEquippedArmor(characterId: String, armorId: String?): Boolean =
        setBaseEquipment(characterId, armorId, "armor")

    private fun setBaseEquipment(characterId: String, itemId: String?, slot: String): Boolean {
        val owner = characterId.trim().lowercase(Locale.ROOT)
        if (owner.isBlank() || owner == "ollie") return false
        val item = itemId?.trim()?.takeIf(String::isNotBlank)
        while (true) {
            val previous = _state.value
            val assignments = BaseEquipmentRules.assignments(previous, slot)
            if (item != null && !BaseEquipmentRules.canEquip(previous.inventory[item] ?: 0, assignments, owner, item)) {
                return false
            }
            val updated = if (item == null) assignments - owner else assignments + (owner to item)
            val next = if (slot == "weapon") previous.copy(
                equippedWeapons = updated, unlockedWeapons = previous.unlockedWeapons + listOfNotNull(item)
            ) else previous.copy(
                equippedArmors = updated, unlockedArmors = previous.unlockedArmors + listOfNotNull(item)
            )
            if (_state.compareAndSet(previous, next)) return true
        }
    }

    fun setPartyMembers(ids: List<String>) {
        _state.update { state ->
            val distinct = ids.filterNot { it.trim().equals("ollie", ignoreCase = true) }.distinct()
            val filteredXp = state.partyMemberXp.filterKeys { it in distinct }
            val filteredLevels = state.partyMemberLevels.filterKeys { it in distinct }
            val seededXp = distinct.fold(filteredXp) { acc, id ->
                if (acc.containsKey(id)) acc else acc + (id to state.playerXp)
            }
            val seededLevels = distinct.fold(filteredLevels) { acc, id ->
                if (acc.containsKey(id)) acc else acc + (id to state.playerLevel)
            }
            val filteredHp = state.partyMemberHp.filterKeys { it in distinct }
            normalizeArmors(
                normalizeWeapons(
                    normalizeEquipment(
                        state.copy(
                            partyMembers = distinct,
                            partyMemberXp = seededXp,
                            partyMemberLevels = seededLevels,
                            partyMemberHp = filteredHp
                        )
                    )
                )
            )
        }
    }

    fun setInventory(entries: Map<String, Int>) {
        val normalized = entries.filterValues { it > 0 }
        _state.update { BaseEquipmentRules.withInventory(it, normalized) }
    }

    /** Empty room entries are intentional receipts: no authored loot remains there. */
    fun setRoomGroundItems(roomId: String, items: Map<String, Int>) {
        if (roomId.isBlank()) return
        val remaining = items.filter { (id, quantity) -> id.isNotBlank() && quantity > 0 }
        _state.update { current -> current.copy(roomGroundItems = current.roomGroundItems + (roomId to remaining)) }
    }

    fun setRoomState(roomId: String, stateKey: String, value: Boolean) {
        val normalizedRoomId = roomId.trim()
        val normalizedKey = stateKey.trim()
        if (normalizedRoomId.isBlank() || normalizedKey.isBlank()) return
        _state.update { state ->
            val existing = state.roomStates[normalizedRoomId].orEmpty()
            if (existing[normalizedKey] == value) {
                state
            } else {
                val updatedRoom = existing + (normalizedKey to value)
                state.copy(roomStates = state.roomStates + (normalizedRoomId to updatedRoom))
            }
        }
    }

    fun removeRoomStateKeys(roomId: String, keys: Set<String>) {
        val normalizedRoomId = roomId.trim()
        val normalizedKeys = keys.map { it.trim() }.filter { it.isNotBlank() }.toSet()
        if (normalizedRoomId.isBlank() || normalizedKeys.isEmpty()) return
        _state.update { state ->
            val existing = state.roomStates[normalizedRoomId] ?: return@update state
            val remaining = existing - normalizedKeys
            if (remaining.size == existing.size) {
                state
            } else if (remaining.isEmpty()) {
                state.copy(roomStates = state.roomStates - normalizedRoomId)
            } else {
                state.copy(roomStates = state.roomStates + (normalizedRoomId to remaining))
            }
        }
    }

    fun setEnemyPartyStates(states: Map<String, EnemyPartyRuntimeState>) {
        _state.update { current ->
            if (current.enemyPartyStates == states) current else current.copy(enemyPartyStates = states)
        }
    }

    fun markSchematicViewed(id: String) {
        if (id.isNotBlank()) _state.update { it.copy(viewedSchematics = it.viewedSchematics + id) }
    }

    fun markEventCompleted(eventId: String) {
        if (eventId.isBlank()) return
        _state.update { it.copy(completedEvents = it.completedEvents + eventId) }
    }

    fun setEventCinematicPending(sceneId: String, pending: Boolean) {
        _state.update { it.copy(pendingEventCinematics = if (pending)
            it.pendingEventCinematics + sceneId else it.pendingEventCinematics - sceneId) }
    }

    fun clearEventCompletion(eventId: String) {
        if (eventId.isBlank()) return
        _state.update { it.copy(completedEvents = it.completedEvents - eventId) }
    }

    fun setQuestStage(questId: String, stageId: String?) {
        if (questId.isBlank()) return
        _state.update { state ->
            val updated = if (stageId.isNullOrBlank()) {
                state.questStageById - questId
            } else {
                state.questStageById + (questId to stageId)
            }
            state.copy(questStageById = updated)
        }
    }

    fun setQuestTasksCompleted(questId: String, taskIds: Set<String>) {
        if (questId.isBlank()) return
        val filtered = taskIds.filter { it.isNotBlank() }.toSet()
        _state.update { state ->
            val updated = if (filtered.isEmpty()) {
                state.questTasksCompleted - questId
            } else {
                state.questTasksCompleted + (questId to filtered)
            }
            state.copy(questTasksCompleted = updated)
        }
    }

    fun setQuestTaskCompleted(questId: String, taskId: String, completed: Boolean) {
        if (questId.isBlank() || taskId.isBlank()) return
        _state.update { state ->
            val current = state.questTasksCompleted[questId].orEmpty().toMutableSet()
            val changed = if (completed) current.add(taskId) else current.remove(taskId)
            if (!changed) {
                state
            } else {
                val updated = if (current.isEmpty()) {
                    state.questTasksCompleted - questId
                } else {
                    state.questTasksCompleted + (questId to current.toSet())
                }
                state.copy(questTasksCompleted = updated)
            }
        }
    }

    fun clearQuestTasks(questId: String) {
        if (questId.isBlank()) return
        _state.update { it.copy(questTasksCompleted = it.questTasksCompleted - questId) }
    }

    fun resetQuestProgress() {
        _state.update {
            it.copy(
                questStageById = emptyMap(),
                questTasksCompleted = emptyMap()
            )
        }
    }

    fun takeRestBanter(roomId: String, message: String?): String {
        var text = ""
        _state.update { state ->
            val choice = com.example.starborn.domain.narrative.RestBanter.select(state, roomId, message)
            text = choice.text
            state.copy(heardRestBanter = choice.heardIds, lastRestBanterId = choice.id)
        }
        return text
    }

    fun markTutorialSeen(id: String) {
        if (id.isBlank()) return
        _state.update { it.copy(tutorialSeen = it.tutorialSeen + id) }
    }

    fun markTutorialCompleted(id: String) {
        if (id.isBlank()) return
        _state.update {
            it.copy(
                tutorialSeen = it.tutorialSeen + id,
                tutorialCompleted = it.tutorialCompleted + id
            )
        }
    }

    fun markTutorialRoomVisited(roomId: String) {
        if (roomId.isBlank()) return
        _state.update { it.copy(tutorialRoomsSeen = it.tutorialRoomsSeen + roomId) }
    }

    fun resetTutorialProgress() {
        _state.update {
            it.copy(
                tutorialSeen = emptySet(),
                tutorialCompleted = emptySet(),
                tutorialRoomsSeen = emptySet()
            )
        }
    }

    fun addPartyMember(id: String) {
        if (id.isBlank()) return
        _state.update { it.withPartyMember(id) }
    }

    fun removePartyMember(id: String) {
        if (id.isBlank()) return
        _state.update { state ->
            state.copy(
                partyMembers = state.partyMembers.filterNot { member -> member == id },
                partyMemberXp = state.partyMemberXp - id,
                partyMemberLevels = state.partyMemberLevels - id,
                partyMemberHp = state.partyMemberHp - id
            )
        }
    }

    fun setPartyMemberXp(id: String, amount: Int) {
        if (id.isBlank() || amount < 0) return
        _state.update { state ->
            val updatedMap = state.partyMemberXp + (id to amount)
            val updatedPlayerXp = if (id == state.playerId) amount else state.playerXp
            state.copy(
                partyMemberXp = updatedMap,
                playerXp = updatedPlayerXp
            )
        }
    }

    fun addPartyMemberXp(id: String, amount: Int) {
        if (id.isBlank() || amount <= 0) return
        _state.update { state ->
            val current = state.partyMemberXp[id] ?: state.playerXp
            val newAmount = (current + amount).coerceAtLeast(0)
            val updatedMap = state.partyMemberXp + (id to newAmount)
            val updatedPlayerXp = if (id == state.playerId) newAmount else state.playerXp
            state.copy(
                partyMemberXp = updatedMap,
                playerXp = updatedPlayerXp
            )
        }
    }

    fun setPartyMemberLevel(id: String, level: Int) {
        if (id.isBlank() || level <= 0) return
        _state.update { state ->
            val updatedLevels = state.partyMemberLevels + (id to level)
            val updatedPlayerLevel = if (id == state.playerId) level else state.playerLevel
            state.copy(
                partyMemberLevels = updatedLevels,
                playerLevel = updatedPlayerLevel
            )
        }
    }

    fun setPartyMemberHp(id: String, hp: Int) {
        if (id.isBlank()) return
        _state.update { state ->
            val clamped = hp.coerceAtLeast(0)
            val updated = state.partyMemberHp + (id to clamped)
            state.copy(partyMemberHp = updated)
        }
    }

    fun updatePartyVitals(snapshot: Map<String, Int>) {
        if (snapshot.isEmpty()) return
        _state.update { state ->
            var hpMap = state.partyMemberHp
            snapshot.forEach { (id, hp) ->
                hpMap = hpMap + (id to hp.coerceAtLeast(0))
            }
            state.copy(partyMemberHp = hpMap)
        }
    }

    @Volatile
    private var lastExpiredMealName: String? = null

    fun consumeExpiredMealNotice(): String? {
        val expired = lastExpiredMealName
        lastExpiredMealName = null
        return expired
    }

    fun applyMealBuff(buff: ActiveMealBuff) {
        lastExpiredMealName = null
        _state.update { it.copy(activeMealBuff = buff) }
    }

    fun selectMealChef(chefId: String) {
        if (chefId in _state.value.partyMembers.ifEmpty { listOf(_state.value.playerId ?: "nova") }) {
            _state.update { it.copy(mealChefId = chefId) }
        }
    }

    /** One point per clean native catch; ordinary catches never reset progress. */
    fun advanceCleanCatchProgress(threshold: Int = 3): Boolean {
        val cycle = threshold.coerceIn(2, 3)
        while (true) {
            val previous = _state.value
            val progress = previous.fishingCleanCatchProgress.coerceIn(0, cycle - 1) + 1
            if (_state.compareAndSet(previous, previous.copy(fishingCleanCatchProgress = progress % cycle))) return progress >= cycle
        }
    }

    fun clearMealBuff() {
        lastExpiredMealName = null
        _state.update { it.copy(activeMealBuff = null) }
    }

    fun decrementMealBuffEncounter(): ActiveMealBuff? {
        var currentBuff: ActiveMealBuff? = null
        _state.update { state ->
            val buff = state.activeMealBuff
            if (buff == null) {
                state
            } else {
                val nextCount = buff.remainingEncounters - 1
                if (nextCount <= 0) {
                    lastExpiredMealName = buff.recipeName.ifBlank { buff.recipeId }
                    currentBuff = null
                    state.copy(activeMealBuff = null)
                } else {
                    val updated = buff.copy(remainingEncounters = nextCount)
                    currentBuff = updated
                    state.copy(activeMealBuff = updated)
                }
            }
        }
        return currentBuff
    }

    private fun normalizeEquipment(state: GameSessionState): GameSessionState {
        val normalized = normalizeScopedEquipment(state)
        return if (normalized == state.equippedItems) state else state.copy(equippedItems = normalized)
    }

    private fun normalizeWeapons(state: GameSessionState): GameSessionState {
        val (assignments, legacyItems) = normalizeBaseEquipment(state, "weapon")
        return state.copy(equippedWeapons = assignments, unlockedWeapons = state.unlockedWeapons + legacyItems + assignments.values)
    }

    private fun normalizeArmors(state: GameSessionState): GameSessionState {
        val (assignments, legacyItems) = normalizeBaseEquipment(state, "armor")
        return state.copy(equippedArmors = assignments, unlockedArmors = state.unlockedArmors + legacyItems + assignments.values)
    }

    private fun normalizeBaseEquipment(state: GameSessionState, slot: String): Pair<Map<String, String>, Set<String>> {
        val assignments = mutableMapOf<String, String>()
        BaseEquipmentRules.assignments(state, slot).forEach { (rawOwner, rawItem) ->
            val owner = rawOwner.trim().lowercase(Locale.ROOT)
            val item = rawItem.trim()
            if (owner.isNotEmpty() && item.isNotEmpty()) assignments[owner] = item
        }
        val legacyItems = mutableSetOf<String>()
        if (!state.physicalGearInventory) {
            state.equippedItems.forEach { (rawKey, rawItem) ->
                val key = rawKey.trim().lowercase(Locale.ROOT)
                val item = rawItem.trim()
                if (key.substringAfter(':') != slot || item.isEmpty()) return@forEach
                legacyItems += item
                if (':' in key) {
                    val owner = key.substringBefore(':')
                    if (owner.isNotEmpty() && owner != "ollie") assignments.putIfAbsent(owner, item)
                }
            }
        }
        return assignments to legacyItems
    }

    private fun normalizeScopedEquipment(state: GameSessionState): Map<String, String> {
        val scoped = mutableMapOf<String, String>()
        val base = mutableMapOf<String, String>()

        state.equippedItems.forEach { (rawKey, rawValue) ->
            val value = rawValue.trim()
            val key = rawKey.trim()
            if (key.isBlank() || value.isBlank()) return@forEach
            if (key.contains(':')) {
                val owner = key.substringBefore(':').lowercase(Locale.getDefault())
                val slot = key.substringAfter(':').lowercase(Locale.getDefault())
                if (slot == "weapon" || slot == "armor") return@forEach
                if (owner.isNotBlank() && slot.isNotBlank()) {
                    scoped["$owner:$slot"] = value
                }
            } else {
                val slot = key.lowercase(Locale.getDefault())
                if (slot == "weapon" || slot == "armor") return@forEach
                base[slot] = value
            }
        }

        if (base.isEmpty()) {
            return scoped
        }

        val targets = state.partyMembers.ifEmpty { listOfNotNull(state.playerId) }
            .mapNotNull { it?.trim()?.lowercase(Locale.getDefault()) }
        if (targets.isEmpty() && scoped.isEmpty()) {
            return base
        }
        targets.forEach { id ->
            base.forEach { (slot, itemId) ->
                val scopedKey = "$id:$slot"
                scoped.putIfAbsent(scopedKey, itemId)
            }
        }
        return scoped
    }

    private fun buildExitKey(roomId: String?, direction: String?): String? {
        val normalizedRoom = roomId?.takeIf { it.isNotBlank() }?.lowercase(Locale.getDefault()) ?: return null
        val normalizedDirection = direction?.takeIf { it.isNotBlank() }?.lowercase(Locale.getDefault()) ?: return null
        return "$normalizedRoom$EXIT_KEY_SEPARATOR$normalizedDirection"
    }

    companion object {
        private const val EXIT_KEY_SEPARATOR = "::"
    }
}

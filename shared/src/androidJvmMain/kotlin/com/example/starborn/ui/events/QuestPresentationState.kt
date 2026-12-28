package com.example.starborn.ui.events

import androidx.compose.runtime.*

/** Survives exploration leaving composition (combat, hubs and side activities). */
class QuestPresentationState(private val showCompactCompletions: Boolean = false) {
    sealed interface Important {
        data class Detail(val event: UiEvent.ShowQuestDetail) : Important
        data class Summary(val event: UiEvent.ShowQuestSummary) : Important
    }
    val important = mutableStateListOf<Important>()
    val updates = mutableStateListOf<UiEvent.ShowQuestBanner>()
    val toasts = mutableStateListOf<UiEvent.ShowToast>()
    private val recentUpdates = mutableMapOf<String, Long>()
    private val started = mutableSetOf<Important>()
    private val acceptedDetails = mutableSetOf<Pair<String, QuestBannerType>>()
    private val finishedQuests = mutableSetOf<String>()
    private val unreadQuestIds = mutableStateMapOf<String, Boolean>()
    val unreadQuestCount: Int get() = unreadQuestIds.size
    private val acknowledgedObjectives = mutableSetOf<Pair<String, String>>()
    private val shownUpdateMillis = mutableMapOf<UiEvent.ShowQuestBanner, Long>()
    var journalBadge by mutableIntStateOf(0)
        private set

    fun accept(event: UiEvent, now: Long = System.nanoTime() / 1_000_000) {
        when (event) {
            is UiEvent.ShowQuestDetail -> {
                if (event.type == QuestBannerType.NEW && finishedQuests.remove(event.questId)) {
                    acknowledgedObjectives.removeAll { it.first == event.questId }
                    acceptedDetails.removeAll { it.first == event.questId }
                    updates.removeAll { it.questId == event.questId && it.type == QuestBannerType.COMPLETED }
                    pruneShownUpdates()
                }
                if (!acceptedDetails.add(event.questId to event.type)) return
                unreadQuestIds[event.questId] = true
                if (event.type == QuestBannerType.COMPLETED || event.type == QuestBannerType.FAILED) {
                    finishedQuests.add(event.questId)
                    updates.removeAll { it.questId == event.questId }
                    pruneShownUpdates()
                }
                if (!event.showPopup) {
                    if (showCompactCompletions && event.type == QuestBannerType.COMPLETED) {
                        val firstProgress = updates.indexOfFirst { it.type == QuestBannerType.PROGRESS }
                        updates.add(
                            if (firstProgress < 0) updates.size else firstProgress,
                            UiEvent.ShowQuestBanner(event.type, event.questId, event.questTitle)
                        )
                    }
                    return
                }
                if (important.none {
                    it is Important.Detail && it.event.questId == event.questId && it.event.type == event.type
                }) important.add(Important.Detail(event))
            }
            is UiEvent.ShowQuestSummary -> if (event.entries.isNotEmpty() && important.none { it is Important.Summary && it.event == event }) {
                important.add(Important.Summary(event))
                event.entries.forEach { unreadQuestIds[it.questId] = true }
            }
            is UiEvent.ShowQuestBanner -> if (event.type == QuestBannerType.PROGRESS && event.questId !in finishedQuests) {
                if (event.questId == "w1_mq01" && event.objectives.any { it.role != QuestObjectiveRole.STANDARD }) {
                    // The lamp, door, conversation and live breaker have their own feedback.
                    // Keep journal credit for every step, but show one instruction at a handoff.
                    unreadQuestIds[event.questId] = true
                    updates.removeAll { it.questId == event.questId }
                    pruneShownUpdates()
                    val next = event.objectives.firstOrNull { it.role == QuestObjectiveRole.NEXT } ?: return
                    val completed = event.checkedObjectives().firstOrNull()?.id
                    if (completed == "inspect_safety_fault" || completed == "equip_starter_gear" ||
                        completed == "reach_workshop" || completed == "patch_flux_liner") {
                        updates.add(event.copy(objectives = listOf(next), remainingObjectiveCount = 0))
                    }
                    return
                }
                val key = "${event.type}:${event.questId}"
                val pending = updates.indexOfFirst { it.questId == event.questId }
                val checked = event.checkedObjectives()
                if (pending >= 0) {
                    // Stage advancement often arrives beside task credit. Keep any checkmarks
                    // that have yet to be shown alongside the latest next objective.
                    val previous = updates[pending]
                    val unshown = previous.checkedObjectives()
                        .filter { checked.isEmpty() || (event.questId to it.id) !in acknowledgedObjectives }
                    val merged = (unshown + checked).distinctBy { it.id }
                    updates[pending] = if (merged.isEmpty()) event else event.copy(
                        objectives = merged + event.objectives.filter { objective ->
                            objective.role != QuestObjectiveRole.JUST_COMPLETED && merged.none { it.id == objective.id }
                        }
                    )
                    if (previous != updates[pending]) {
                        shownUpdateMillis.remove(previous)
                        unreadQuestIds[event.questId] = true
                    }
                    recentUpdates[key] = now
                } else if (checked.any { (event.questId to it.id) !in acknowledgedObjectives } ||
                    recentUpdates[key]?.let { now - it <= 400L } != true) {
                    recentUpdates[key] = now
                    updates.add(event)
                    unreadQuestIds[event.questId] = true
                }
                recentUpdates.entries.removeAll { now - it.value > 2000L }
            }
            is UiEvent.ShowToast -> if (toasts.none { it.id == event.id && it.text == event.text }) toasts.add(event)
            is UiEvent.JournalBadgeDelta -> journalBadge = (journalBadge + event.delta).coerceAtLeast(0)
        }
    }
    fun markObjectivesShown(update: UiEvent.ShowQuestBanner): Boolean {
        var newlyShown = false
        for (objective in update.checkedObjectives()) {
            if (acknowledgedObjectives.add(update.questId to objective.id)) newlyShown = true
        }
        return newlyShown
    }

    fun markStarted(entry: Important) = started.add(entry)
    fun dismissImportant() { important.firstOrNull()?.let(::dismissImportant) }
    fun dismissImportant(expected: Important) {
        if (important.firstOrNull() != expected) return
        started.remove(expected)
        important.removeAt(0)
    }
    fun discardStaleToasts() {
        toasts.clear()
    }

    fun updateShownMillis(update: UiEvent.ShowQuestBanner): Long = shownUpdateMillis[update] ?: 0L

    fun recordUpdateShown(update: UiEvent.ShowQuestBanner, elapsedMillis: Long): Long {
        if (elapsedMillis <= 0L) return updateShownMillis(update)
        val total = (shownUpdateMillis[update] ?: 0L) + elapsedMillis
        shownUpdateMillis[update] = total
        return total
    }

    fun dismissUpdate(update: UiEvent.ShowQuestBanner): Boolean {
        shownUpdateMillis.remove(update)
        if (updates.firstOrNull() != update) return false
        updates.removeAt(0)
        return true
    }

    fun dismissUpdateIfSeen(update: UiEvent.ShowQuestBanner, minSeenMillis: Long = 600L): Boolean {
        if (updateShownMillis(update) < minSeenMillis) return false
        return dismissUpdate(update)
    }

    private fun pruneShownUpdates() {
        shownUpdateMillis.keys.retainAll(updates.toSet())
    }

    fun readQuest(questId: String) { unreadQuestIds.remove(questId) }

    fun readJournal() { journalBadge = 0; unreadQuestIds.clear() }
    fun clear() {
        important.clear(); updates.clear(); toasts.clear(); recentUpdates.clear(); shownUpdateMillis.clear()
        started.clear(); acceptedDetails.clear(); finishedQuests.clear(); acknowledgedObjectives.clear(); unreadQuestIds.clear(); journalBadge = 0
    }
}

internal fun UiEvent.ShowQuestBanner.checkedObjectives() =
    objectives.filter { it.completed && it.role == QuestObjectiveRole.JUST_COMPLETED }

package com.example.starborn.ui.events

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestPresentationStateTest {

    @Test
    fun seenCompletionBannerIsRetiredWhenInterruptedByTransition() {
        val state = QuestPresentationState(showCompactCompletions = true)
        state.accept(
            UiEvent.ShowQuestDetail(
                questId = "w1_mq03",
                type = QuestBannerType.COMPLETED,
                questTitle = "The Echo",
                summary = "Completed",
                objectives = emptyList(),
                showPopup = false
            ),
            now = 1_000L
        )
        val banner = state.updates.single()

        // Brief 1-frame flicker before dialogue should not drop the notice.
        state.recordUpdateShown(banner, 200L)
        assertFalse(state.dismissUpdateIfSeen(banner))
        assertEquals(1, state.updates.size)

        // Once the player has seen it (>= 600ms total), leaving the room retires it.
        state.recordUpdateShown(banner, 500L)
        assertEquals(700L, state.updateShownMillis(banner))
        assertTrue(state.dismissUpdateIfSeen(banner))
        assertTrue(state.updates.isEmpty())
        assertEquals(0L, state.updateShownMillis(banner))
    }

    @Test
    fun objectiveBannerRetiresOnceSeenAndDoesNotReplayAcrossRooms() {
        val state = QuestPresentationState(showCompactCompletions = true)
        state.accept(
            UiEvent.ShowQuestBanner(
                type = QuestBannerType.PROGRESS,
                questId = "w1_mq03",
                questTitle = "The Echo",
                objectives = listOf(
                    QuestObjectiveStatus(
                        id = "restore_deep_mine_power",
                        text = "Restore power at the Cavern Junction breaker box.",
                        completed = true,
                        role = QuestObjectiveRole.JUST_COMPLETED
                    )
                )
            ),
            now = 2_000L
        )
        val banner = state.updates.single()

        state.recordUpdateShown(banner, 600L)
        assertTrue(state.dismissUpdateIfSeen(banner))
        assertTrue(state.updates.isEmpty())
    }

    @Test
    fun clearResetsTrackedDisplayTime() {
        val state = QuestPresentationState(showCompactCompletions = true)
        state.accept(
            UiEvent.ShowQuestDetail(
                questId = "w1_mq01",
                type = QuestBannerType.COMPLETED,
                questTitle = "Wake Up Call",
                summary = "Completed",
                objectives = emptyList(),
                showPopup = false
            ),
            now = 3_000L
        )
        val banner = state.updates.single()
        state.recordUpdateShown(banner, 400L)
        state.clear()

        assertTrue(state.updates.isEmpty())
        assertEquals(0L, state.updateShownMillis(banner))
    }
}

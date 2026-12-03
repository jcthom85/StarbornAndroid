package com.example.starborn.domain.cinematic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock

class CinematicCoordinatorTest {

    @Test
    fun skipCompletesActiveSceneOnceAndPromotesQueuedScene() {
        val first = scene("first")
        val second = scene("second")
        val service = mock<CinematicService> {
            on { scene("first") } doReturn first
            on { scene("second") } doReturn second
        }
        val coordinator = CinematicCoordinator(service)
        var firstCompletions = 0
        var secondCompletions = 0

        assertTrue(coordinator.play("first") { firstCompletions++ })
        assertTrue(coordinator.play("second") { secondCompletions++ })

        coordinator.skip()
        assertEquals(1, firstCompletions)
        assertEquals("second", coordinator.state.value?.scene?.id)

        coordinator.skip()
        coordinator.skip()
        assertEquals(1, secondCompletions)
        assertNull(coordinator.state.value)
    }

    @Test
    fun cancellationDoesNotCompleteOrPromoteAbandonedScenes() {
        val service = mock<CinematicService> { on { scene("first") } doReturn scene("first") }
        val coordinator = CinematicCoordinator(service)
        var completions = 0
        coordinator.play("first") { completions++ }
        coordinator.play("first") { completions++ }
        coordinator.cancelAll()
        coordinator.advance()
        coordinator.skip()
        assertNull(coordinator.state.value)
        assertEquals(0, completions)
        assertTrue(coordinator.play("first") { completions++ })
        coordinator.skip()
        assertEquals(1, completions)
    }

    @Test
    fun completionSpawnedScenePlaysBeforeQueuedSceneAndPreservesAllCallbacks() {
        val finale = scene("finale")
        val epilogue = scene("epilogue")
        val queued = scene("queued")
        val service = mock<CinematicService> {
            on { scene("finale") } doReturn finale
            on { scene("epilogue") } doReturn epilogue
            on { scene("queued") } doReturn queued
        }

        for (useSkip in listOf(false, true)) {
            val coordinator = CinematicCoordinator(service)
            val completedOrder = mutableListOf<String>()

            assertTrue(coordinator.play("finale") {
                completedOrder += "finale"
                coordinator.play("epilogue") {
                    completedOrder += "epilogue"
                }
            })
            assertTrue(coordinator.play("queued") {
                completedOrder += "queued"
            })

            fun stepOrSkip() = if (useSkip) coordinator.skip() else coordinator.advance()

            assertEquals("finale", coordinator.state.value?.scene?.id)
            stepOrSkip()
            assertEquals("epilogue", coordinator.state.value?.scene?.id)
            stepOrSkip()
            assertEquals("queued", coordinator.state.value?.scene?.id)
            stepOrSkip()

            assertNull(coordinator.state.value)
            assertEquals(listOf("finale", "epilogue", "queued"), completedOrder)
        }
    }

    private fun scene(id: String) = CinematicScene(
        id = id,
        steps = listOf(CinematicStep(CinematicStepType.NARRATION, text = id))
    )
}

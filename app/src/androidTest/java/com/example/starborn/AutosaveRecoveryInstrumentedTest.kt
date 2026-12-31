package com.example.starborn

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import com.example.starborn.di.AppServices
import com.example.starborn.domain.session.GameSessionPersistence
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.domain.session.SessionSaveRepository
import com.example.starborn.feature.mainmenu.MainMenuViewModel
import java.io.File
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class AutosaveRecoveryInstrumentedTest {
    @get:Rule val compose = createComposeRule()
    private val context = IsolatedProgressionContext(ApplicationProvider.getApplicationContext<Context>())
    private val disk = GameSessionPersistence(File(context.filesDir, "datastore"))
    private val source = GameSessionPersistence(File(context.filesDir, "archive"))
    private val old = GameSessionState(worldId = "world_1", roomId = "nova_bunk", playerXp = 42)
    private val wreck = GameSessionState(
        worldId = "world_2", roomId = "sector9_crash_site", activeQuests = setOf("w2_mq01"),
        partyMembers = listOf("nova", "zeke"), playerXp = 777, inventory = mapOf("medkit" to 3),
        unlockedAreas = setOf("sector9_camp"), completedMilestones = setOf("ms_w1_complete")
    )

    private fun atTitle(check: suspend (AppServices, MainMenuViewModel) -> Unit) {
        val services = compose.runOnUiThread { AppServices(context) }
        val menu = compose.runOnUiThread { MainMenuViewModel(services) }
        try {
            compose.waitUntil(10_000) { menu.slots.value.isNotEmpty() }
            runBlocking { check(services, menu) }
        } finally {
            compose.runOnUiThread { menu.viewModelScope.cancel(); services.release() }
        }
    }

    @Test fun importedAutosaveSurvivesTwoTitleStartsBeforeContinue() {
        runBlocking {
            disk.persist(old)
            disk.writeAutosave(old)
            disk.writeQuickSave(old)
            disk.writeSlot(1, old)
            source.writeAutosave(wreck)
        }
        atTitle { services, _ ->
            withTimeout(5_000) { services.sessionStore.state.first { it.roomId == old.roomId } }
            delay(500)
            assertEquals(1, services.importBackupArchive(source.exportBackupArchive()))
            assertEquals(old.roomId, services.sessionStore.state.value.roomId)
            assertEquals(wreck.roomId, disk.readAutosave()?.roomId)
        }
        repeat(2) { restart ->
            atTitle { services, menu ->
                delay(750)
                assertEquals("cold start ${restart + 1}", wreck.roomId, disk.readAutosave()?.roomId)
                assertEquals(old.roomId, disk.readQuickSave()?.roomId)
                assertEquals(old.roomId, disk.readSlot(1)?.roomId)
                if (restart == 1) {
                    assertTrue(menu.loadSlot(SessionSaveRepository.AUTOSAVE_SLOT))
                    val loaded = services.sessionStore.state.value
                    assertEquals(wreck.roomId, loaded.roomId)
                    assertEquals(wreck.partyMembers, loaded.partyMembers)
                    assertEquals(wreck.inventory, loaded.inventory)
                    assertEquals(wreck.activeQuests, loaded.activeQuests)
                    assertEquals(wreck.unlockedAreas, loaded.unlockedAreas)
                    assertTrue(loaded.completedMilestones.containsAll(wreck.completedMilestones))
                }
            }
        }
    }

    private suspend fun awaitCheckpoint(room: String, autosave: Boolean = false) {
        suspend fun readRoom() = if (autosave) disk.readAutosave()?.roomId else disk.sessionFlow.first().roomId
        val saved = withTimeoutOrNull(10_000) {
            while (readRoom() != room) delay(50)
            true
        }
        if (saved == null) fail("Expected $room on disk (autosave=$autosave), found ${readRoom()}")
    }

    @Test fun pendingSaveYieldsToImportThenNormalProgressAndRecoveryResume() {
        runBlocking {
            disk.persist(old)
            source.writeAutosave(wreck)
            source.writeQuickSave(wreck)
        }
        atTitle { services, _ ->
            withTimeout(10_000) { services.sessionStore.state.first { it.roomId == old.roomId } }
            assertTrue(services.persistAutosaveNow())
            // The live file advances immediately while the next automatic save is throttled.
            services.sessionStore.setRoom("workshop_yard")
            awaitCheckpoint("workshop_yard")
            assertEquals(old.roomId, disk.readAutosave()?.roomId)
            assertEquals(2, services.importBackupArchive(source.exportBackupArchive()))
            assertEquals("workshop_yard", services.sessionStore.state.value.roomId)
            assertFalse(services.persistAutosaveNow())
            assertEquals(source.autosaveInfo(), disk.autosaveInfo())
            assertNull(disk.sessionFlow.first().roomId)

            // Continuing the open game must re-enable automatic saves without a reload.
            services.sessionStore.setRoom("pit_workshop")
            awaitCheckpoint("pit_workshop", autosave = true)
            services.sessionStore.setRoom("workshop_yard")
            awaitCheckpoint("workshop_yard")
            assertEquals("pit_workshop", disk.readAutosave()?.roomId)
        }
        atTitle { services, _ ->
            awaitCheckpoint("workshop_yard", autosave = true)
            assertEquals("workshop_yard", services.sessionStore.state.value.roomId)
            assertEquals(source.quickSaveInfo(), disk.quickSaveInfo())
        }
    }

    @Test fun continueOpensTheRecoveredRoomWithoutOpeningLoadGame() {
        runBlocking {
            disk.writeAutosave(wreck)
            delay(20)
            disk.writeQuickSave(old)
            disk.persist(wreck)
        }
        repeat(2) {
            atTitle { services, menu ->
                val displayed = requireNotNull(menu.continueSave.value)
                assertTrue(displayed.isAutosave)
                assertEquals(wreck.roomId, displayed.state?.roomId)
                assertEquals(disk.autosaveInfo()?.savedAtMillis, displayed.savedAtMillis)
                assertTrue(menu.continueFrom(displayed))
                assertEquals(wreck.roomId, services.sessionStore.state.value.roomId)
                assertEquals(wreck.roomId, disk.sessionFlow.first().roomId)
                assertEquals(old.roomId, disk.readQuickSave()?.roomId)
            }
        }
    }

    @Test fun changedChoiceRequiresAnotherTapAndLeavesLiveSessionAlone() {
        runBlocking { disk.writeQuickSave(old) }
        atTitle { services, menu ->
            val previous = requireNotNull(menu.continueSave.value)
            assertTrue(previous.isQuickSave)
            val before = services.sessionStore.state.value
            delay(20)
            disk.writeAutosave(wreck)
            assertFalse(menu.continueFrom(previous))
            assertEquals(before, services.sessionStore.state.value)
            assertTrue(menu.continueFrom(requireNotNull(menu.continueSave.value)))
            assertEquals(wreck.roomId, services.sessionStore.state.value.roomId)
        }
    }
}

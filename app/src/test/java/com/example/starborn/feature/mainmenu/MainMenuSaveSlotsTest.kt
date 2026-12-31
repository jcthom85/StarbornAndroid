package com.example.starborn.feature.mainmenu

import com.example.starborn.data.assets.WorldAssetDataSource
import com.example.starborn.data.repository.ThemeRepository
import com.example.starborn.di.AppServices
import com.example.starborn.domain.session.GameSessionSlotInfo
import com.example.starborn.domain.session.GameSessionState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.*

@OptIn(ExperimentalCoroutinesApi::class)
class MainMenuSaveSlotsTest {
    private val dispatcher = StandardTestDispatcher()
    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    private fun titleServices(): AppServices {
        val assets = mock<WorldAssetDataSource> {
            on { loadWorlds() } doReturn emptyList()
            on { loadRooms() } doReturn emptyList()
            on { loadHubs() } doReturn emptyList()
            on { loadCharacters() } doReturn emptyList()
        }
        val themes = mock<ThemeRepository>()
        return mock<AppServices> {
            on { worldDataSource } doReturn assets
            on { themeRepository } doReturn themes
        }
    }

    @Test fun titleLoadGameListsAndLoadsTheTwentiethNumberedSave() = runTest(dispatcher) {
        val services = titleServices()
        whenever(services.awaitStartupRecovery()).thenReturn(true)
        val saved = GameSessionState(worldId = "world_2", roomId = "sector9_stream_falls", playerId = "nova")
        whenever(services.slotInfo(30)).thenReturn(GameSessionSlotInfo(saved, 1234L))
        whenever(services.loadSlot(30)).thenReturn(true)
        val vm = MainMenuViewModel(services)
        runCurrent()
        assertEquals((1..30).toList(), vm.slots.value.filter { it.slot > 0 }.map { it.slot })
        assertEquals(32, vm.slots.value.size)
        assertEquals(saved, vm.slots.value.single { it.slot == 30 }.state)
        assertTrue(vm.loadSlot(30))
        verify(services).loadSlot(30)
    }

    private val bunk = GameSessionState(worldId = "world_1", roomId = "pit_nova_bunk")
    private val diner = GameSessionState(worldId = "world_6", roomId = "source_new_world")

    @Test fun initialChoiceWaitsForRecoveryEvenIfQuickSaveWasNewest() = runTest(dispatcher) {
        val services = titleServices()
        val write = CompletableDeferred<Boolean>()
        whenever(services.awaitStartupRecovery()) doSuspendableAnswer { write.await() }
        whenever(services.quickSaveInfo()).thenReturn(GameSessionSlotInfo(bunk, 20))
        whenever(services.autosaveInfo()).thenReturn(GameSessionSlotInfo(diner, 10))
        val vm = MainMenuViewModel(services)
        runCurrent()
        assertNull(vm.continueSave.value)
        verify(services, never()).autosaveInfo()
        whenever(services.autosaveInfo()).thenReturn(GameSessionSlotInfo(diner, 30))
        write.complete(true)
        runCurrent()
        assertEquals(diner, vm.continueSave.value?.state)
    }

    @Test fun failedRecoveryKeepsExplicitSlotsAvailableWithoutGuessing() = runTest(dispatcher) {
        val services = titleServices()
        whenever(services.awaitStartupRecovery()).thenReturn(false)
        whenever(services.quickSaveInfo()).thenReturn(GameSessionSlotInfo(bunk, 20))
        whenever(services.loadQuickSave()).thenReturn(true)
        val vm = MainMenuViewModel(services)
        runCurrent()
        assertNull(vm.continueSave.value)
        assertEquals(bunk, vm.slots.value.single { it.isQuickSave }.state)
        assertTrue(vm.loadSlot(-1))
    }

    @Test fun staleTapRefreshesWithoutLoadingUntilPlayerConfirms() = runTest(dispatcher) {
        val services = titleServices()
        whenever(services.awaitStartupRecovery()).thenReturn(true)
        whenever(services.quickSaveInfo()).thenReturn(GameSessionSlotInfo(bunk, 20))
        whenever(services.autosaveInfo()).thenReturn(GameSessionSlotInfo(diner, 10))
        val vm = MainMenuViewModel(services)
        runCurrent()
        val stale = requireNotNull(vm.continueSave.value)
        assertTrue(stale.isQuickSave)
        whenever(services.autosaveInfo()).thenReturn(GameSessionSlotInfo(diner, 30))
        assertFalse(vm.continueFrom(stale))
        verify(services, never()).restoreSave(any(), any())
        val updated = requireNotNull(vm.continueSave.value)
        assertTrue(updated.isAutosave)
        whenever(services.restoreSave(0, diner)).thenReturn(true)
        assertTrue(vm.continueFrom(updated))
        verify(services).restoreSave(0, diner)
    }

    @Test fun emptyTitleTiesManualAndSameSlotReplacement() = runTest(dispatcher) {
        val services = titleServices()
        whenever(services.awaitStartupRecovery()).thenReturn(true)
        val vm = MainMenuViewModel(services)
        runCurrent()
        assertNull(vm.continueSave.value)
        whenever(services.quickSaveInfo()).thenReturn(GameSessionSlotInfo(bunk, 20))
        whenever(services.autosaveInfo()).thenReturn(GameSessionSlotInfo(diner, 20))
        vm.refreshSlots()
        runCurrent()
        assertTrue(requireNotNull(vm.continueSave.value).isQuickSave)
        whenever(services.slotInfo(3)).thenReturn(GameSessionSlotInfo(diner, 40))
        vm.refreshSlots()
        runCurrent()
        val manual = requireNotNull(vm.continueSave.value)
        assertEquals(3, manual.slot)
        whenever(services.slotInfo(3)).thenReturn(GameSessionSlotInfo(diner, 41))
        assertFalse(vm.continueFrom(manual))
        assertEquals(41L, vm.continueSave.value?.savedAtMillis)
        whenever(services.slotInfo(3)).thenReturn(GameSessionSlotInfo(bunk, 41))
        assertFalse(vm.continueFrom(requireNotNull(vm.continueSave.value)))
        verify(services, never()).restoreSave(any(), any())
    }
}

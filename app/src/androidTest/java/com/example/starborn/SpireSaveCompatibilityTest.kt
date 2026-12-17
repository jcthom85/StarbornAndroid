package com.example.starborn

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.example.starborn.di.AppServices
import com.example.starborn.domain.model.GenericAction
import com.example.starborn.domain.session.GameSessionPersistence
import com.example.starborn.feature.exploration.viewmodel.ExplorationViewModel
import com.example.starborn.feature.exploration.viewmodel.ExplorationViewModelFactory
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SpireSaveCompatibilityTest {
    @get:Rule val compose = createComposeRule()

    // Fixed pre-choice campaign saves. Reload the first after departure to catch leaked progress.
    @Test fun earnedHeistSavesKeepTheirTaskHistoryAndRewards() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = IsolatedProgressionContext(ApplicationProvider.getApplicationContext<Context>())
        val directory = File(context.filesDir, "datastore").apply { mkdirs() }
        val disk = GameSessionPersistence(directory)
        val prep = setOf("talk_jax", "map_patrols", "interrogate_guard", "copy_badges")
        val planned = prep + setOf("source_disguises", "hack_blueprints")
        val tasks = listOf(prep, planned, planned + "assemble_table")
        val rooms = listOf("spire_safehouse_roof", "spire_zekes_apartment", "spire_laundry_service")
        val actions = listOf("w3_mq12_source_disguises", "w3_mq12_review_plan", "w3_mq13_disable_sensors")
        lateinit var services: AppServices
        instrumentation.runOnMainSync { services = AppServices(context) }
        try {
            for (slot in listOf(1, 2, 3, 1)) {
                val name = "game_session_slot$slot.pb"
                instrumentation.context.assets.open("spire198/$name").use { source ->
                    File(directory, name).outputStream().use { source.copyTo(it) }
                }
                val old = requireNotNull(runBlocking { disk.readSlot(slot) })
                runBlocking(Dispatchers.Main) { assertTrue(services.loadSlot(slot)) }
                lateinit var vm: ExplorationViewModel
                instrumentation.runOnMainSync {
                    vm = ExplorationViewModelFactory(services).create(ExplorationViewModel::class.java)
                }
                try {
                    compose.waitUntil(12_000) {
                        val ui = vm.uiState.value
                        !ui.isLoading && ui.currentRoom?.id == rooms[slot - 1]
                    }
                    val state = services.sessionStore.state.value
                    assertEquals(tasks[slot - 1], state.questTasksCompleted["w3_mq12"])
                    assertEquals(slot == 3, "w3_mq12" in state.completedQuests)
                    assertEquals(slot == 3, "ms_w3_mq12_complete" in state.completedMilestones)
                    assertEquals(slot == 3, "w3_mq13" in state.activeQuests)
                    assertTrue(state.completedMilestones.none { it.startsWith("ms_w3_registry_") })
                    assertEquals(old.playerXp, state.playerXp)
                    assertEquals(old.inventory, state.inventory)
                    assertTrue("Expected ${actions[slot - 1]}", vm.uiState.value.actions
                        .filterIsInstance<GenericAction>().any { it.actionEvent == actions[slot - 1] })
                } finally {
                    instrumentation.runOnMainSync { vm.runtime.close(); vm.viewModelScope.cancel() }
                }
            }
        } finally {
            instrumentation.runOnMainSync { services.release() }
        }
    }
}

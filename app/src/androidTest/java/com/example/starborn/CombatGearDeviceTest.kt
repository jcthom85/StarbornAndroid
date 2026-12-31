package com.example.starborn

import android.content.Context
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.viewModelScope
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.example.starborn.di.AppServices
import com.example.starborn.domain.combat.CombatAction
import com.example.starborn.domain.combat.CombatLogEntry
import com.example.starborn.domain.combat.NovaWeaponUpgrades
import com.example.starborn.feature.combat.ui.CombatScreen
import com.example.starborn.feature.combat.viewmodel.CombatViewModel
import com.example.starborn.feature.combat.viewmodel.CombatViewModelFactory
import com.example.starborn.ui.theme.StarbornTheme
import kotlinx.coroutines.cancel
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class CombatGearDeviceTest {
    @get:Rule val compose = createComposeRule()

    @Test fun valeCompletesHisOpeningAttackInTheFinale() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = IsolatedProgressionContext(ApplicationProvider.getApplicationContext<Context>())
        lateinit var services: AppServices
        lateinit var battle: CombatViewModel
        val current = mutableStateOf<CombatViewModel?>(null)
        instrumentation.runOnMainSync { services = AppServices(context, isTestSession = true) }
        try {
            compose.setContent {
                StarbornTheme {
                    current.value?.let {
                        CombatScreen(rememberNavController(), it, services.audioCuePlayer,
                            suppressFlashes = true, suppressScreenshake = true, highContrastMode = false,
                            largeTouchTargets = false, showCombatActionText = true, demoMode = true)
                    }
                }
            }
            instrumentation.runOnMainSync {
                assertTrue(services.startDebugScenario("crew_build_late"))
                val save = services.sessionStore.state.value
                services.sessionStore.restore(save.copy(roomId = "source_center", partyMemberHp = emptyMap()))
                battle = CombatViewModelFactory(services, listOf("ascended_vale"), tutorialsEnabled = false)
                    .create(CombatViewModel::class.java)
                current.value = battle
            }
            compose.waitUntil(timeoutMillis = 8_000) {
                battle.state.value?.log.orEmpty().any { it is CombatLogEntry.ActionQueued }
            }
            val log = battle.state.value!!.log
            val opening = log.filterIsInstance<CombatLogEntry.ActionQueued>().first().action
            assertEquals("ascended_vale", opening.actorId)
            assertEquals("source_accuse", (opening as? CombatAction.SkillUse)?.skillId)
            val party = battle.playerParty.map { it.id }.toSet()
            assertTrue(log.filterIsInstance<CombatLogEntry.Damage>().any {
                it.sourceId == "ascended_vale" && it.targetId in party
            })
        } finally {
            instrumentation.runOnMainSync {
                current.value?.viewModelScope?.cancel()
                current.value = null
                services.release()
            }
        }
    }

    @Test fun fullScreenBasicsFireFromOneTapInBothLateWorlds() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = IsolatedProgressionContext(ApplicationProvider.getApplicationContext<Context>())
        lateinit var services: AppServices
        val current = mutableStateOf<CombatViewModel?>(null)
        val overlayPaused = mutableStateOf(false)
        instrumentation.runOnMainSync { services = AppServices(context, isTestSession = true) }
        compose.setContent {
            StarbornTheme {
                current.value?.let { battle ->
                    key(battle) {
                        CombatScreen(rememberNavController(), battle, services.audioCuePlayer,
                            suppressFlashes = true, suppressScreenshake = true, highContrastMode = false,
                            largeTouchTargets = true, showCombatActionText = true, demoMode = true,
                            overlayPaused = overlayPaused.value)
                    }
                }
            }
        }
        val encounters = listOf(
            Triple("middle", "orbital_security_hub", listOf("compliance_officer", "null_g_drone")),
            Triple("late", "source_memory_fragments", listOf("source_shadow", "distorted_sentinel", "glitch_hound"))
        )
        try {
            for ((checkpoint, room, enemies) in encounters) {
                lateinit var battle: CombatViewModel
                instrumentation.runOnMainSync {
                    current.value?.viewModelScope?.cancel()
                    assertTrue(services.startDebugScenario("crew_build_$checkpoint"))
                    val save = services.sessionStore.state.value
                    services.sessionStore.restore(save.copy(
                        roomId = room,
                        unlockedSkills = save.unlockedSkills + NovaWeaponUpgrades.LINK,
                        partyMembers = listOf("nova"),
                        partyMemberHp = emptyMap(),
                        inventory = save.inventory + ("nova_plasma_shotgun" to 1),
                        equippedWeapons = mapOf("nova" to "nova_plasma_shotgun")
                    ))
                    battle = CombatViewModelFactory(services, enemies, tutorialsEnabled = false)
                        .create(CombatViewModel::class.java)
                    current.value = battle
                    overlayPaused.value = false
                }
                compose.waitUntil(timeoutMillis = 15_000) { battle.atbMeters.value.getOrDefault("nova", 0f) >= .999f }
                instrumentation.runOnMainSync {
                    battle.selectReadyPlayer("nova")
                    overlayPaused.value = true
                }
                val nova = requireNotNull(battle.state.value).combatants.getValue("nova")
                assertTrue(NovaWeaponUpgrades.PLASMA in nova.combatant.talents)
                assertFalse(NovaWeaponUpgrades.REND in nova.combatant.talents)
                assertTrue(NovaWeaponUpgrades.LINK in nova.combatant.talents)
                assertTrue(battle.skillsForPlayer("nova").none { it.id in NovaWeaponUpgrades.combatPassives })
                val targets = battle.enemyCombatantIds.toSet()
                assertEquals(enemies.size, targets.size)
                compose.onNodeWithText("Attack All", substring = true).assertIsDisplayed().performClick()
                compose.waitUntil(timeoutMillis = 4_000) {
                    battle.state.value?.log.orEmpty().any {
                        it is CombatLogEntry.ActionQueued && it.action is CombatAction.BasicAttack && it.actorId == "nova"
                    }
                }
                val struck = battle.state.value!!.log.filterIsInstance<CombatLogEntry.Damage>()
                    .filter { it.sourceId == "nova" }.map { it.targetId }.toSet()
                assertEquals(targets, struck)
                assertTrue(NovaWeaponUpgrades.SCAN in nova.combatant.talents)
                val log = battle.state.value!!.log
                val damaged = log.filterIsInstance<CombatLogEntry.Damage>()
                    .filter { it.sourceId == "nova" && it.amount > 0 }.map { it.targetId }.toSet()
                val scans = log.filterIsInstance<CombatLogEntry.PassiveTriggered>().filter { it.scanResults.isNotEmpty() }
                assertEquals(damaged, scans.flatMap { it.scanResults.keys }.toSet())
                assertTrue(scans.size <= 1)
                scans.singleOrNull()?.scanResults?.forEach { (id, elements) ->
                    val type = requireNotNull(battle.runtime.enemyTypeId(id))
                    assertTrue(battle.runtime.weaknessKnowledge.value.knownEnemyWeaknesses[type].orEmpty().containsAll(elements))
                }
                compose.onNodeWithContentDescription("Cancel targeting").assertDoesNotExist()
            }
        } finally {
            instrumentation.runOnMainSync {
                current.value?.viewModelScope?.cancel()
                current.value = null
                services.release()
            }
        }
    }
}

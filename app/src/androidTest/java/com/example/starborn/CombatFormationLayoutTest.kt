package com.example.starborn

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.KeyEvent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.viewModelScope
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.example.starborn.di.AppServices
import com.example.starborn.domain.combat.CombatLogEntry
import com.example.starborn.domain.combat.CombatOutcome
import com.example.starborn.domain.combat.CombatReward
import com.example.starborn.domain.combat.CombatState
import com.example.starborn.domain.combat.EnemyPreparation
import com.example.starborn.domain.combat.StatusEffect
import com.example.starborn.domain.leveling.LevelUpSummary
import com.example.starborn.feature.combat.ui.CombatScreen
import com.example.starborn.feature.combat.ui.components.KnockoutFxUi
import com.example.starborn.feature.combat.ui.components.enemyKnockoutVisual
import com.example.starborn.shared.combat.BossDeathTheme
import com.example.starborn.feature.combat.viewmodel.CombatController
import com.example.starborn.feature.combat.viewmodel.CombatViewModel
import com.example.starborn.feature.combat.viewmodel.CombatViewModelFactory
import com.example.starborn.feature.mainmenu.BurgQuestDemo
import com.example.starborn.ui.theme.StarbornTheme
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

class CombatFormationLayoutTest {
    @get:Rule val compose = createComposeRule()

    @Test fun samplerWarningRevealsInterruptHintWithoutMovingTheBattlefield() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val base = ApplicationProvider.getApplicationContext<Context>()
        lateinit var services: AppServices
        lateinit var vm: CombatViewModel
        var oneHanded by mutableStateOf(false)
        instrumentation.runOnMainSync {
            services = AppServices(IsolatedProgressionContext(base), isBurgQuestSession = true)
            assertTrue(services.startDebugScenario("burgfest_combat"))
            vm = CombatViewModelFactory(services, BurgQuestDemo.enemies("burgfest_combat"), tutorialsEnabled = false)
                .create(CombatViewModel::class.java)
        }
        try {
            compose.waitUntil(15_000) { vm.combatState != null }
            val field = CombatController::class.java.getDeclaredField("_state").apply { isAccessible = true }
            @Suppress("UNCHECKED_CAST")
            val runtimeState = field.get(vm.runtime) as MutableStateFlow<CombatState?>
            val preparation = EnemyPreparation(
                "spore_spitter", "spore_spitter", "sector9_spore", listOf("zeke"), "Spore bulb swelling"
            )
            fun prepare(pending: Boolean) {
                val state = requireNotNull(runtimeState.value)
                runtimeState.value = state.copy(authored = state.authored.copy(
                    preparations = if (pending) mapOf(preparation.actorId to preparation) else emptyMap()
                ))
            }
            instrumentation.runOnMainSync {
                vm.runtime.setBackgroundPaused(true)
                prepare(false)
                val queue = CombatController::class.java.getDeclaredField("readyQueue").apply { isAccessible = true }
                @Suppress("UNCHECKED_CAST")
                val ready = queue.get(vm.runtime) as MutableList<String>
                if ("nova" !in ready) ready.add("nova")
                vm.selectReadyPlayer("nova")
            }
            compose.setContent {
                StarbornTheme {
                    CombatScreen(
                        rememberNavController(), vm, services.audioCuePlayer,
                        suppressFlashes = true, suppressScreenshake = true,
                        highContrastMode = false, largeTouchTargets = false,
                        showCombatActionText = true, overlayPaused = true, demoMode = true,
                        oneHandedTargeting = oneHanded
                    )
                }
            }
            val stage = compose.onNodeWithTag("combat-enemies")
            val stageBounds = stage.fetchSemanticsNode().boundsInRoot
            val warning = compose.onNodeWithTag("combat-preparation-spore_spitter")
            val hint = compose.onNodeWithText("Break or disable Spore-Spitter", ignoreCase = true, useUnmergedTree = true)
            fun capture(name: String) {
                val screenshot = compose.onRoot().captureToImage().asAndroidBitmap()
                File(base.getExternalFilesDir(null), "sampler-warning-$name.png").outputStream().use {
                    screenshot.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
                screenshot.recycle()
            }
            compose.runOnIdle { prepare(true) }
            val warningBounds = warning.assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            compose.onNodeWithTag("combat-threat-source-spore_spitter", useUnmergedTree = true).assertIsDisplayed()
            compose.onNodeWithTag("combat-threat-target-zeke", useUnmergedTree = true).assertIsDisplayed()
            hint.assertIsDisplayed()
            val hintLayout = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
            hint.performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult) {
                it(hintLayout)
            }
            capture("first")
            val measuredHint = hintLayout.single()
            assertFalse("The interrupt hint fits on one line", measuredHint.isLineEllipsized(0))
            assertTrue("The hint is fully inside the warning slot",
                hint.fetchSemanticsNode().boundsInRoot.height >= measuredHint.getLineBottom(0) - 1f)
            compose.runOnIdle { prepare(false) }
            warning.assertDoesNotExist()
            compose.runOnIdle { prepare(true) }
            warning.assertIsDisplayed()
            hint.assertDoesNotExist()
            capture("repeat")
            warning.performClick()
            hint.assertIsDisplayed()
            assertEquals(warningBounds, warning.fetchSemanticsNode().boundsInRoot)
            assertEquals(stageBounds, stage.fetchSemanticsNode().boundsInRoot)
            compose.runOnIdle {
                assertEquals(setOf("spore_spitter"), vm.selectedEnemies.value)
                assertNull(vm.inspectedEnemyId.value)
            }
            capture("tapped")
            compose.runOnIdle { oneHanded = true }
            compose.onNodeWithTag("combat-command-attack").performClick()
            val targetPanel = compose.onNodeWithTag("combat-enemy-target-bar").assertIsDisplayed()
            compose.onNodeWithContentDescription("Cancel targeting").assertDoesNotExist()
            compose.onNodeWithTag("combat-confirm-enemy-target").assertIsDisplayed()
            compose.onNodeWithContentDescription("Next enemy").performClick()
            compose.onNode(
                hasText("Siren Skimmer") and hasAnyAncestor(hasTestTag("combat-enemy-target-bar")),
                useUnmergedTree = true
            ).assertIsDisplayed()
            assertEquals(stageBounds, stage.fetchSemanticsNode().boundsInRoot)
            capture("one-handed-target")
            compose.onNodeWithContentDescription("Cancel target selection").performClick()
            targetPanel.assertDoesNotExist()
        } finally {
            instrumentation.runOnMainSync { vm.viewModelScope.cancel(); services.release() }
        }
    }

    @Test fun completedKnockoutKeepsSpriteHiddenWhileTheImpactHoldEnds() {
        var alive by mutableStateOf(true)
        var held by mutableStateOf(false)
        var knockout by mutableStateOf<KnockoutFxUi?>(null)
        compose.setContent {
            Box(Modifier.size(80.dp).testTag("stage").background(Color.Black)) {
                Box(
                    Modifier.fillMaxSize()
                        .enemyKnockoutVisual("enemy", alive, alive || held || knockout != null, knockout)
                        .background(Color.Red)
                )
            }
        }
        fun centerPixel(): Int {
            val bitmap = compose.onNodeWithTag("stage").captureToImage().asAndroidBitmap()
            return bitmap.getPixel(bitmap.width / 2, bitmap.height / 2)
        }
        assertEquals(android.graphics.Color.RED, centerPixel())
        compose.runOnIdle { alive = false; held = true }
        assertEquals(android.graphics.Color.RED, centerPixel())

        compose.mainClock.autoAdvance = false
        compose.runOnIdle {
            knockout = KnockoutFxUi("lethal-hit", "enemy", "standard", BossDeathTheme.INDUSTRIAL, 520L)
        }
        compose.mainClock.advanceTimeBy(600L)
        assertEquals(android.graphics.Color.BLACK, centerPixel())
        compose.runOnIdle { knockout = null }
        compose.mainClock.advanceTimeByFrame()
        assertEquals(android.graphics.Color.BLACK, centerPixel())
        compose.runOnIdle { held = false }
        compose.mainClock.advanceTimeByFrame()
        assertEquals(android.graphics.Color.BLACK, centerPixel())
    }

    @Test fun phoneHudKeepsTheOriginalCommandsAndShowsKnownWeakness() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val base = ApplicationProvider.getApplicationContext<Context>()
        lateinit var services: AppServices
        lateinit var vm: CombatViewModel
        lateinit var runtimeState: MutableStateFlow<CombatState?>
        var fontScale by mutableFloatStateOf(1f)
        var suppressFlashes by mutableStateOf(true)
        instrumentation.runOnMainSync {
            services = AppServices(IsolatedProgressionContext(base), true)
            assertTrue(services.startDebugScenario("boss_titan_walker"))
            services.sessionStore.setPartyMembers(BurgQuestDemo.party)
            services.sessionStore.discoverEnemyWeakness("spore_spitter", "burn")
            vm = CombatViewModelFactory(services, listOf("siren_skimmer", "spore_spitter"), tutorialsEnabled = false)
                .create(CombatViewModel::class.java)
        }
        try {
            compose.waitUntil(15_000) { vm.combatState != null }
            instrumentation.runOnMainSync {
                vm.runtime.setBackgroundPaused(true)
                services.inventoryService.restore(linkedMapOf("medkit" to 1, "medkit_plus" to 1))
                val field = CombatController::class.java.getDeclaredField("_state").apply { isAccessible = true }
                @Suppress("UNCHECKED_CAST")
                val flow = field.get(vm.runtime) as MutableStateFlow<CombatState?>
                runtimeState = flow
                val state = requireNotNull(runtimeState.value)
                val intent = EnemyPreparation("spore_spitter", "spore_spitter", "sector9_spore",
                    listOf("zeke"), "Spore bulb swelling")
                flow.value = state.copy(authored = state.authored.copy(preparations = mapOf(intent.actorId to intent)))

                val queue = CombatController::class.java.getDeclaredField("readyQueue").apply { isAccessible = true }
                @Suppress("UNCHECKED_CAST")
                val ready = queue.get(vm.runtime) as MutableList<String>
                if ("nova" !in ready) ready.add("nova")
                vm.selectReadyPlayer("nova")
                if ("zeke" !in ready) ready.add("zeke")
                val metersField = CombatController::class.java.getDeclaredField("_atbMeters").apply { isAccessible = true }
                @Suppress("UNCHECKED_CAST")
                val meters = metersField.get(vm.runtime) as MutableStateFlow<Map<String, Float>>
                meters.value = mapOf(
                    "nova" to 1f, "zeke" to 1f, "orion" to 0.52f, "gh0st" to 0.83f,
                    "siren_skimmer" to 0.63f, "spore_spitter" to 0.84f
                )
            }

            compose.setContent {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                    StarbornTheme {
                        Box(Modifier.fillMaxSize()) {
                            CombatScreen(
                                rememberNavController(), vm, services.audioCuePlayer,
                                suppressFlashes = suppressFlashes, suppressScreenshake = true,
                                highContrastMode = false, largeTouchTargets = false,
                                showCombatActionText = true, overlayPaused = true
                            )
                        }
                    }
                }
            }

            fun crewBounds() = vm.playerParty.map { member ->
                compose.onNode(hasTestTag("combat-party-${member.id}") or hasTestTag("combat-ready-${member.id}"))
                    .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            }
            assertEquals("Compact crew stays on one row", 1, crewBounds().map { it.top }.distinct().size)
            compose.onNodeWithTag("combat-command-attack").assertIsDisplayed()
            compose.onNodeWithTag("combat-command-abilities").assertIsDisplayed()
            compose.runOnIdle { vm.focusEnemyTarget("spore_spitter") }
            compose.onNodeWithText("Burn Weakness", useUnmergedTree = true).assertIsDisplayed()
            compose.onNodeWithText("Freeze Weakness").assertDoesNotExist()
            compose.onNodeWithTag("combat-preparation-spore_spitter").assertIsDisplayed()

            val stage = compose.onNodeWithTag("combat-enemies")
            val crew = compose.onNodeWithTag("combat-party")
            val actionPanel = compose.onNodeWithTag("combat-action-panel")
            val stageBounds = stage.fetchSemanticsNode().boundsInRoot
            val partyBounds = crew.fetchSemanticsNode().boundsInRoot
            val actionBounds = actionPanel.fetchSemanticsNode().boundsInRoot
            assertTrue("The stage is above the command dock", stageBounds.bottom <= actionBounds.top)
            assertTrue("The crew stays below the command dock", actionBounds.bottom <= partyBounds.top)
            val nova = compose.onNodeWithTag("combat-ready-nova")
            nova.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Ready to act"))
            compose.onNodeWithTag("combat-ready-zeke").assert(
                SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Ready to act")
            )
            compose.onNodeWithTag("combat-party-orion").assert(
                SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription)
            )
            compose.onNodeWithText("READY", useUnmergedTree = true).assertDoesNotExist()
            nova.performClick()
            compose.onNodeWithTag("combat-command-attack").assertDoesNotExist()
            assertEquals(stageBounds, stage.fetchSemanticsNode().boundsInRoot)
            assertEquals(partyBounds, crew.fetchSemanticsNode().boundsInRoot)
            assertEquals(actionBounds, actionPanel.fetchSemanticsNode().boundsInRoot)
            nova.performClick()
            compose.onNodeWithTag("combat-command-attack").assertIsDisplayed()
            assertEquals(stageBounds, stage.fetchSemanticsNode().boundsInRoot)
            assertEquals(partyBounds, crew.fetchSemanticsNode().boundsInRoot)
            vm.enemies.forEach { definition ->
                val enemy = definition.name
                compose.runOnIdle { vm.focusEnemyTarget(definition.id) }
                val spriteBounds = compose.onNodeWithContentDescription(enemy, useUnmergedTree = true)
                    .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                val readoutBounds = compose.onNodeWithTag("enemy-label-name-$enemy", useUnmergedTree = true)
                    .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                assertTrue("$enemy sprite is above its readout", spriteBounds.bottom <= readoutBounds.top)
                assertTrue("$enemy readout is above the dock", readoutBounds.bottom <= actionBounds.top)
            }

            compose.onNodeWithTag("combat-command-abilities").performClick()
            val closeAbilities = compose.onNodeWithTag("combat-abilities-close").assertIsDisplayed()
            assertEquals("Abilities must leave the crew in place", partyBounds, crew.fetchSemanticsNode().boundsInRoot)
            assertEquals("Abilities must leave the battlefield in place", stageBounds, stage.fetchSemanticsNode().boundsInRoot)
            assertEquals(actionBounds, actionPanel.fetchSemanticsNode().boundsInRoot)
            closeAbilities.performClick()
            compose.onNodeWithTag("combat-command-attack").assertIsDisplayed()
            compose.onNodeWithTag("combat-command-items").performClick()
            compose.onNodeWithTag("combat-items-close").assertIsDisplayed()
            compose.onNodeWithTag("combat-item-medkit").assertIsDisplayed()
            compose.onNodeWithTag("combat-item-medkit_plus").assertIsDisplayed()
            assertEquals("Items must leave the crew in place", partyBounds, crew.fetchSemanticsNode().boundsInRoot)
            assertEquals("Items must leave the battlefield in place", stageBounds, stage.fetchSemanticsNode().boundsInRoot)
            assertEquals(actionBounds, actionPanel.fetchSemanticsNode().boundsInRoot)
            compose.onNodeWithTag("combat-items-close").performClick()

            val evidence = File(base.getExternalFilesDir(null), "mobile-combat-dock-above-party.png")
            val screenshot = compose.onRoot().captureToImage().asAndroidBitmap()
            evidence.outputStream().use { screenshot.compress(Bitmap.CompressFormat.PNG, 100, it) }
            screenshot.recycle()

            val beforeEffects = runtimeState.value!!
            val conditions = mapOf(
                "nova" to listOf(StatusEffect("guard", 2), StatusEffect("burn", 3)),
                "zeke" to listOf(StatusEffect("regen", 3), StatusEffect("marked", 1))
            )
            compose.mainClock.autoAdvance = false
            try {
                compose.runOnIdle {
                    suppressFlashes = false
                    runtimeState.value = beforeEffects.copy(
                        combatants = beforeEffects.combatants.mapValues { (id, actor) ->
                            conditions[id]?.let { actor.copy(statusEffects = it) } ?: actor
                        }
                    )
                }
                compose.mainClock.advanceTimeBy(1_900L)
                listOf("nova-guard", "nova-meltdown", "zeke-regen", "zeke-marked").forEach { effect ->
                    compose.onNodeWithTag("condition-art-$effect", useUnmergedTree = true).assertIsDisplayed()
                }
                nova.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Ready to act"))
                listOf("1t", "2t").forEach { turns -> compose.onNodeWithText(turns).assertIsDisplayed() }
                val readyPortraits = File(base.getExternalFilesDir(null), "portrait-readiness-with-effects.png")
                val readyScreenshot = compose.onRoot().captureToImage().asAndroidBitmap()
                readyPortraits.outputStream().use { readyScreenshot.compress(Bitmap.CompressFormat.PNG, 100, it) }
                readyScreenshot.recycle()
            } finally {
                compose.mainClock.autoAdvance = true
                compose.runOnIdle {
                    suppressFlashes = true
                    runtimeState.value = beforeEffects
                }
            }

            compose.onNodeWithTag("combat-command-inspect").performClick()
            compose.runOnIdle {
                assertNotNull(vm.inspectedEnemyId.value)
                vm.dismissEnemyInspection()
            }
            compose.onNodeWithTag("combat-command-attack").performClick()
            assertEquals("Targeting must leave the crew in place", partyBounds, crew.fetchSemanticsNode().boundsInRoot)
            assertEquals("Targeting must leave the battlefield in place", stageBounds, stage.fetchSemanticsNode().boundsInRoot)
            assertEquals(actionBounds, actionPanel.fetchSemanticsNode().boundsInRoot)
            compose.onNodeWithContentDescription("Cancel targeting").assertIsDisplayed().performClick()
            compose.onNodeWithTag("combat-command-attack").assertIsDisplayed()

            compose.runOnIdle { fontScale = 1.3f }
            assertEquals("Enlarged text keeps the crew on one row", 1, crewBounds().map { it.top }.distinct().size)
            compose.onNodeWithTag("combat-command-attack").assertIsDisplayed()
            compose.onNodeWithTag("combat-command-items").assertIsDisplayed()

            compose.runOnIdle {
                val levelUps = CombatController::class.java.getDeclaredField("pendingLevelUps").apply { isAccessible = true }
                @Suppress("UNCHECKED_CAST")
                val summaries = levelUps.get(vm.runtime) as MutableList<LevelUpSummary>
                summaries += LevelUpSummary("nova", "Nova", levelsGained = 1, newLevel = 3, unlockedSkills = emptyList())
                runtimeState.value = requireNotNull(runtimeState.value).copy(
                    outcome = CombatOutcome.Victory(CombatReward(xp = 100))
                )
            }
            compose.waitUntil(10_000) {
                compose.onAllNodesWithTag("combat-spoils-continue").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("Victory!").assertIsDisplayed()
            compose.onNodeWithText("Hostile contact resolved", useUnmergedTree = true).assertDoesNotExist()
            compose.onNodeWithTag("combat-spoils-continue").performClick()
            compose.onNodeWithText("Level Up!").assertIsDisplayed()
            compose.onNodeWithText("Victory!").assertDoesNotExist()
        } finally {
            instrumentation.runOnMainSync { vm.viewModelScope.cancel(); services.release() }
        }
    }

    @Test fun oneHandedAndKeyboardControlsChooseTheAllyForAMedkit() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val base = ApplicationProvider.getApplicationContext<Context>()
        lateinit var services: AppServices
        lateinit var vm: CombatViewModel
        instrumentation.runOnMainSync {
            services = AppServices(IsolatedProgressionContext(base), true)
            assertTrue(services.startDebugScenario("boss_titan_walker"))
            services.sessionStore.setPartyMembers(listOf("nova", "zeke"))
            services.inventoryService.addItem("medkit", 2)
            vm = CombatViewModelFactory(services, listOf("the_iron_warden"), tutorialsEnabled = false)
                .create(CombatViewModel::class.java)
        }
        try {
            compose.waitUntil(30_000) {
                instrumentation.runOnMainSync { vm.selectReadyPlayer("nova") }
                vm.awaitingAction.value == "nova"
            }
            instrumentation.runOnMainSync {
                val field = CombatController::class.java.getDeclaredField("_state").apply { isAccessible = true }
                @Suppress("UNCHECKED_CAST")
                val flow = field.get(vm.runtime) as MutableStateFlow<CombatState?>
                val state = requireNotNull(flow.value)
                flow.value = state.copy(combatants = state.combatants.mapValues { (id, actor) ->
                    if (id in listOf("nova", "zeke")) actor.copy(hp = actor.combatant.stats.maxHp / 2) else actor
                })
            }
            compose.setContent {
                StarbornTheme {
                    Box(Modifier.height(560.dp)) {
                        CombatScreen(
                            rememberNavController(), vm, services.audioCuePlayer,
                            suppressFlashes = true, suppressScreenshake = true,
                            highContrastMode = false, largeTouchTargets = false,
                            showCombatActionText = true, overlayPaused = true, oneHandedTargeting = true
                        )
                    }
                }
            }
            fun beginTargeting() {
                compose.onNode(hasText("Items") and hasClickAction()).performClick()
                compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("combat-item-medkit"))
                compose.onNodeWithTag("combat-item-medkit").performClick()
                compose.onNodeWithTag("combat-ally-target-bar").assertIsDisplayed()
            }
            fun assertTarget(name: String) {
                compose.onNode(hasText(name) and hasAnyAncestor(hasTestTag("combat-ally-target-bar")),
                    useUnmergedTree = true).assertIsDisplayed()
            }
            val before = requireNotNull(vm.combatState).log.size
            beginTargeting()
            assertTarget("Nova")
            compose.onNodeWithContentDescription("Next ally").performClick()
            assertTarget("Zeke")
            compose.onNodeWithContentDescription("Cancel target selection").performClick()
            compose.onNodeWithTag("combat-ally-target-bar").assertDoesNotExist()
            assertEquals(before, vm.combatState!!.log.size)

            beginTargeting()
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BUTTON_L1)
            assertTarget("Zeke")
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BUTTON_R1)
            assertTarget("Nova")
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_TAB)
            assertTarget("Zeke")
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_ENTER)
            compose.waitUntil(5_000) {
                vm.combatState?.log?.drop(before)?.any { it is CombatLogEntry.Heal && it.targetId == "zeke" } == true
            }
            assertFalse(vm.combatState!!.log.drop(before).any { it is CombatLogEntry.Heal && it.targetId == "nova" })
        } finally {
            instrumentation.runOnMainSync { vm.viewModelScope.cancel(); services.release() }
        }
    }

    @Test fun abilitiesDrawerKeepsWardenSpriteSize() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val base = ApplicationProvider.getApplicationContext<Context>()
        lateinit var services: AppServices
        lateinit var vm: CombatViewModel
        instrumentation.runOnMainSync {
            services = AppServices(IsolatedProgressionContext(base), true)
            assertTrue(services.startDebugScenario("boss_titan_walker"))
            services.sessionStore.setPartyMembers(BurgQuestDemo.party.take(1))
            vm = CombatViewModelFactory(services, listOf("the_iron_warden"), tutorialsEnabled = false)
                .create(CombatViewModel::class.java)
        }
        try {
            val actor = vm.playerParty.single()
            compose.waitUntil(30_000) {
                instrumentation.runOnMainSync { vm.selectReadyPlayer(actor.id) }
                vm.awaitingAction.value == actor.id
            }
            compose.setContent {
                StarbornTheme {
                    Box(Modifier.height(560.dp)) {
                        CombatScreen(
                            rememberNavController(), vm, services.audioCuePlayer,
                            suppressFlashes = true, suppressScreenshake = true,
                            highContrastMode = false, largeTouchTargets = false,
                            showCombatActionText = true, overlayPaused = true
                        )
                    }
                }
            }
            val enemy = compose.onNodeWithContentDescription(vm.enemies.single().name, useUnmergedTree = true)
                .assertIsDisplayed()
            val startingBounds = enemy.fetchSemanticsNode().boundsInRoot
            val stage = compose.onNodeWithTag("combat-enemies").fetchSemanticsNode().boundsInRoot
            val name = compose.onNodeWithTag("enemy-label-name-${vm.enemies.single().name}", useUnmergedTree = true)
            assertTrue("The solo boss sprite starts just below the combat HUD",
                startingBounds.top - stage.top <= with(compose.density) { 12.dp.toPx() })
            val readoutBounds = name.assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            assertTrue("The solo boss readout $readoutBounds is below its sprite $startingBounds",
                startingBounds.bottom <= readoutBounds.top)
            assertTrue(startingBounds.width > 100f && startingBounds.height > 100f)
            compose.onNode(hasText("Abilities") and hasClickAction()).performClick()
            val closeDrawer = compose.onNodeWithTag("combat-abilities-close").assertIsDisplayed()
            val drawerBounds = enemy.fetchSemanticsNode().boundsInRoot

            assertEquals("Sprite width with Abilities open", startingBounds.width, drawerBounds.width, 3f)
            assertEquals("Sprite height with Abilities open", startingBounds.height, drawerBounds.height, 3f)
            assertEquals("The raised stage stays in place with Abilities open", startingBounds.top, drawerBounds.top, 6f)
            closeDrawer.performClick()
            closeDrawer.assertDoesNotExist()
            val closedBounds = enemy.fetchSemanticsNode().boundsInRoot
            assertEquals("Sprite width after closing Abilities", startingBounds.width, closedBounds.width, 3f)
            assertEquals("Sprite height after closing Abilities", startingBounds.height, closedBounds.height, 3f)
        } finally {
            instrumentation.runOnMainSync {
                vm.viewModelScope.cancel()
                services.release()
            }
        }
    }

    @Test fun catalogBossesAndMixedFormationsFitOnPhone() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val base = ApplicationProvider.getApplicationContext<Context>()
        val evidence = File(base.getExternalFilesDir(null), "boss-layout").apply { mkdirs() }
        lateinit var services: AppServices
        var current by mutableStateOf<CombatViewModel?>(null)
        var height by mutableStateOf(720)
        instrumentation.runOnMainSync { services = AppServices(IsolatedProgressionContext(base), true) }
        compose.setContent {
            StarbornTheme {
                current?.let { vm ->
                    key(vm) {
                        Box(Modifier.height(height.dp)) {
                            CombatScreen(rememberNavController(), vm, services.audioCuePlayer,
                                suppressFlashes = true, suppressScreenshake = true,
                                highContrastMode = false, largeTouchTargets = false,
                                showCombatActionText = true, overlayPaused = true)
                        }
                    }
                }
            }
        }
        val encounterGroups = listOf(
            listOf("pressure_hauler", "shard_hound", "razor_vine"),
            listOf("sentinel_orb", "riot_guard", "sentinel_mki"),
            listOf("corporate_assassin", "slag_golem", "flame_trooper"),
            listOf("phantom_prototype", "conveyor_crusher", "void_turret"),
            listOf("hk_droid", "elite_guard", "mist_glider"),
            listOf("concierge_relay", "boardroom_bailiff", "tether_rigger"),
            listOf("threshold_remnant", "review_clerk", "war_order_fragment"),
            listOf("tide_murmur", "quench_mite", "magnet_sifter"),
            listOf("the_iron_warden"),
            listOf("the_beast"),
            listOf("administrator_boss", "aero_drone", "heavy_mech"),
            listOf("titan_walker_boss"),
            listOf("compliance_avatar"),
            listOf("ascended_vale"),
            listOf("ascended_god"),
            listOf("crucible_champion"),
            listOf("aethel_first_choir"),
            listOf("siren_skimmer", "spore_spitter", "heavy_mech"),
            listOf("siren_skimmer", "spore_spitter", "aero_drone", "heavy_mech", "ruin_guardian")
        )
        try {
            for (encounter in encounterGroups) for (screenHeight in listOf(560, 720)) {
                instrumentation.runOnMainSync {
                    current?.viewModelScope?.cancel()
                    assertTrue(services.startDebugScenario("boss_titan_walker"))
                    services.sessionStore.setPartyMembers(BurgQuestDemo.party)
                    height = screenHeight
                    current = CombatViewModelFactory(services, encounter, tutorialsEnabled = false)
                        .create(CombatViewModel::class.java)
                }
                compose.waitForIdle()
                val stage = compose.onNodeWithTag("combat-enemies").fetchSemanticsNode().boundsInRoot
                val party = compose.onNodeWithTag("combat-party").fetchSemanticsNode().boundsInRoot
                val label = "${encounter.first()}-${encounter.size}enemies-$screenHeight"
                fun capture(suffix: String = "") {
                    val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
                    File(evidence, "$label$suffix.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    bitmap.recycle()
                }
                capture()
                val boss = encounter.first()
                if (boss == "crucible_champion" || boss == "aethel_first_choir") {
                    // Stage just the phase artwork. This is a layout check, not a combat transition.
                    compose.runOnIdle {
                        val vm = requireNotNull(current)
                        val phase = requireNotNull(vm.enemies.first { it.id == boss }.authored?.phase)
                        val field = CombatController::class.java.getDeclaredField("_state").apply { isAccessible = true }
                        @Suppress("UNCHECKED_CAST")
                        val runtime = field.get(vm.runtime) as MutableStateFlow<CombatState?>
                        val state = requireNotNull(runtime.value)
                        runtime.value = state.copy(authored = state.authored.copy(phases = mapOf(boss to phase.name)))
                    }
                    compose.waitForIdle()
                    capture("-phase")
                }
                assertTrue("$label enemy stage has usable height and fits above crew",
                    stage.height > 100f && stage.bottom < party.top)
                val enemies = current!!.enemies
                assertTrue("$label enemy catalog resolved", encounter.all { id -> enemies.any { it.id == id } })
                enemies.forEach { enemy ->
                    val sprite = compose.onNodeWithContentDescription(enemy.name)
                    sprite.assertIsDisplayed()
                    val rect = sprite.fetchSemanticsNode().boundsInRoot
                    assertTrue("$label ${enemy.name} fits horizontally",
                        rect.left >= stage.left - 2f && rect.right <= stage.right + 2f)
                    assertTrue("$label ${enemy.name} fits above crew", rect.bottom <= party.top)
                }
                val hitBounds = enemies.map { enemy ->
                    compose.onNodeWithTag("combat-enemy-${enemy.id}", true).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                }
                for (first in hitBounds.indices) for (second in first + 1 until hitBounds.size) {
                    assertFalse("$label tap areas stay separate", hitBounds[first].overlaps(hitBounds[second]))
                }
            }
        } finally {
            instrumentation.runOnMainSync { current?.viewModelScope?.cancel(); current = null; services.release() }
        }
    }

    @Test fun partySizesStaySeparateFromEnemiesOnShortAndTallScreens() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val base = ApplicationProvider.getApplicationContext<Context>()
        val evidence = File(base.getExternalFilesDir(null), "combat-layout").apply { mkdirs() }
        lateinit var services: AppServices
        var current by mutableStateOf<CombatViewModel?>(null)
        var height by mutableStateOf(720)
        instrumentation.runOnMainSync { services = AppServices(IsolatedProgressionContext(base), true) }
        compose.setContent {
            StarbornTheme { current?.let { vm -> key(vm) {
                Box(Modifier.height(height.dp)) {
                    CombatScreen(rememberNavController(), vm, services.audioCuePlayer,
                        suppressFlashes = true, suppressScreenshake = true,
                        highContrastMode = false, largeTouchTargets = false,
                        showCombatActionText = true, overlayPaused = true, demoMode = true)
                }
            } } }
        }
        try {
            SystemClock.sleep(1000)
            val encounters = listOf(
                listOf("titan_walker_boss"),
                listOf("siren_skimmer", "spore_spitter"),
                List(5) { if (it % 2 == 0) "siren_skimmer" else "spore_spitter" }
            )
            for (encounter in encounters) for (screenHeight in listOf(560, 720)) for (count in 1..4) {
                instrumentation.runOnMainSync {
                    current?.viewModelScope?.cancel()
                    assertTrue(services.startDebugScenario("burgfest_boss"))
                    services.sessionStore.setPartyMembers(BurgQuestDemo.party.take(count))
                    height = screenHeight
                    current = CombatViewModelFactory(services, encounter, tutorialsEnabled = false)
                        .create(CombatViewModel::class.java)
                }
                compose.waitForIdle()
                SystemClock.sleep(500)
                val enemyArea = compose.onNodeWithTag("combat-enemies").fetchSemanticsNode().boundsInRoot
                val partyArea = compose.onNodeWithTag("combat-party").fetchSemanticsNode().boundsInRoot
                android.util.Log.i("CombatLayout", "$screenHeight/$count/${encounter.size}: enemies=$enemyArea party=$partyArea")
                val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
                File(evidence, "${screenHeight}h-${count}crew-${encounter.size}enemies.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                bitmap.recycle()
                assertTrue("Enemy area has usable height: $screenHeight/$count", enemyArea.height > 100f)
                assertTrue("Separated formations: $screenHeight/$count", enemyArea.bottom < partyArea.top)
                val portraits = current!!.playerParty.map { member ->
                    compose.onNodeWithContentDescription(member.name).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                }
                assertEquals(count, portraits.size)
                val cards = current!!.playerParty.map { member ->
                    compose.onNode(
                        hasTestTag("combat-party-${member.id}") or hasTestTag("combat-ready-${member.id}")
                    ).fetchSemanticsNode().boundsInRoot
                }
                if (count == 1) {
                    assertEquals("Lone card is centered", partyArea.center.x, cards.single().center.x, 3f)
                }
                if (count == 3) {
                    assertEquals("Third card is centered below the pair",
                        (cards[0].center.x + cards[1].center.x) / 2, cards[2].center.x, 3f)
                }
                current!!.enemies.distinctBy { it.name }.forEach { enemy ->
                    val matching = compose.onAllNodesWithContentDescription(enemy.name)
                    matching.assertCountEquals(current!!.enemies.count { it.name == enemy.name })
                    matching.fetchSemanticsNodes().forEachIndexed { index, node ->
                        matching[index].assertIsDisplayed()
                        assertTrue("Sprites do not overlap: $screenHeight/$count/${encounter.size}",
                            node.boundsInRoot.bottom < portraits.minOf { it.top })
                    }
                }
                portraits.forEach { assertTrue("Readable portrait size", it.width >= 100f && it.height >= 100f) }
            }
        } finally {
            instrumentation.runOnMainSync { current?.viewModelScope?.cancel(); current = null; services.release() }
        }
    }
}

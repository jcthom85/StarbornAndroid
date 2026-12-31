package com.example.starborn

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.viewModelScope
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.example.starborn.di.AppServices
import com.example.starborn.domain.combat.CombatAction
import com.example.starborn.domain.combat.CombatLogEntry
import com.example.starborn.domain.combat.CombatState
import com.example.starborn.domain.combat.EnemyPreparation
import com.example.starborn.feature.combat.ui.CombatScreen
import com.example.starborn.feature.combat.ui.components.DamageFxUi
import com.example.starborn.feature.combat.ui.components.DamageNumberBubble
import com.example.starborn.feature.combat.viewmodel.*
import com.example.starborn.feature.exploration.ui.CombatTransitionOverlay
import com.example.starborn.feature.exploration.ui.TransitionMode
import com.example.starborn.ui.theme.StarbornTheme
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

/** Separate cache-backed Test Session; never loads or moves the player's campaign. */
class AuthoredEncounterPresentationTest {
    @get:Rule val compose=createComposeRule()

    @Test fun enemyChargesStayVisibleThroughDepletionAndInInspect() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val base = ApplicationProvider.getApplicationContext<Context>()
        lateinit var services: AppServices
        lateinit var vm: CombatViewModel
        instrumentation.runOnMainSync {
            services = AppServices(IsolatedProgressionContext(base), true)
            assertTrue(services.startDebugScenario("boss_titan_walker"))
            services.sessionStore.setPartyMembers(listOf("nova", "zeke"))
            vm = CombatViewModelFactory(services, listOf("stalker_vine", "siren_skimmer"), false)
                .create(CombatViewModel::class.java)
        }
        try {
            val field = CombatController::class.java.getDeclaredField("_state").apply { isAccessible = true }
            @Suppress("UNCHECKED_CAST")
            val flow = field.get(vm.runtime) as MutableStateFlow<CombatState?>
            compose.setContent {
                StarbornTheme {
                    Box(Modifier.height(560.dp)) {
                        CombatScreen(rememberNavController(), vm, services.audioCuePlayer,
                            suppressFlashes = true, suppressScreenshake = true, highContrastMode = false,
                            largeTouchTargets = false, showCombatActionText = true, overlayPaused = true)
                    }
                }
            }
            val name = "Root reserves"
            fun charge(value: Int) = compose.onNodeWithContentDescription("$name, $value of 2 left", useUnmergedTree = true)
            charge(2).assertIsDisplayed()
            val root = compose.onNodeWithTag("combat-enemies")
            val before = root.fetchSemanticsNode().boundsInRoot
            compose.runOnIdle {
                val state = requireNotNull(flow.value)
                flow.value = state.copy(authored = state.authored.copy(remainingUses = mapOf("stalker_vine" to mapOf("sector9_mend" to 0))))
            }
            charge(0).assertIsDisplayed()
            assertEquals(before, root.fetchSemanticsNode().boundsInRoot)
            val output = File(base.getExternalFilesDir(null), "authored-encounters").apply { mkdirs() }
            val battle = compose.onRoot().captureToImage().asAndroidBitmap()
            File(output, "charges-depleted.png").outputStream().use { battle.compress(Bitmap.CompressFormat.PNG, 100, it) }
            battle.recycle()
            compose.onNodeWithTag("combat-enemy-stalker_vine", useUnmergedTree = true).performTouchInput { longClick() }
            compose.onAllNodesWithContentDescription("$name, 0 of 2 left", useUnmergedTree = true).assertCountEquals(2)
        } finally {
            instrumentation.runOnMainSync { vm.viewModelScope.cancel(); services.release() }
        }
    }

    @Test fun blockedAndImmuneFitAtEitherScreenEdge() {
        compose.mainClock.autoAdvance = false
        var fontScale by mutableStateOf(1f)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                StarbornTheme {
                    Box(Modifier.fillMaxSize()) {
                        Box(Modifier.align(androidx.compose.ui.Alignment.TopStart).width(56.dp).height(96.dp),
                            contentAlignment = androidx.compose.ui.Alignment.Center) {
                            DamageNumberBubble(DamageFxUi("left", "nova", 0, "blocked", false))
                        }
                        Box(Modifier.align(androidx.compose.ui.Alignment.BottomEnd).width(56.dp).height(96.dp),
                            contentAlignment = androidx.compose.ui.Alignment.Center) {
                            DamageNumberBubble(DamageFxUi("right", "enemy", 0, "shock", false, isImmune = true))
                        }
                    }
                }
            }
        }
        for (scale in listOf(1f, 1.3f)) {
            compose.runOnUiThread { fontScale = scale }
            compose.mainClock.advanceTimeBy(144)
            for (text in listOf("BLOCKED", "IMMUNE")) {
                val label = compose.onAllNodesWithText(text, useUnmergedTree = true).onLast()
                val results = mutableListOf<TextLayoutResult>()
                label.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
                val layout = results.single()
                assertFalse("$text overflow at $scale", layout.hasVisualOverflow)
                val width = label.fetchSemanticsNode().boundsInRoot.width
                assertTrue("$text clipped to $width at $scale", width >= layout.size.width * 0.95f)
            }
        }
    }

    @Test fun hitLabelsFitOnCompactPortraits() {
        compose.mainClock.autoAdvance = false
        val impact = DamageFxUi("test-impact", "nova", 14, "shock", critical = false)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1.3f)) {
                StarbornTheme {
                    Box(Modifier.fillMaxSize().background(Color(0xFF121C27)), contentAlignment = androidx.compose.ui.Alignment.Center) {
                        androidx.compose.foundation.layout.Row {
                            listOf(
                                impact.copy(id = "brace", braceDamagePrevented = 14),
                                impact.copy(id = "immune", amount = 0, isResisted = true, isImmune = true),
                                impact.copy(id = "vantage", isVantage = true),
                                impact.copy(id = "resist", isResisted = true)
                            ).forEach { fx ->
                                Box(Modifier.weight(1f).height(52.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
                                    DamageNumberBubble(fx)
                                }
                            }
                        }
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(120)
        listOf("BRACED · 14 HP SAVED", "IMMUNE", "VANTAGE", "RESISTED").forEach { label ->
            compose.onAllNodesWithText(label, useUnmergedTree = true).onLast().assertIsDisplayed()
        }
    }

    @Test fun ambushTintReachesTheViewportEdgesAndRespectsNoFlashes() {
        compose.mainClock.autoAdvance = false
        var suppressFlashes by mutableStateOf(false)
        var finished = 0
        compose.setContent {
            StarbornTheme {
                Box(Modifier.fillMaxSize().background(Color(0xFF172338))) {
                    CombatTransitionOverlay(
                        visible = true, theme = null, suppressFlashes = suppressFlashes, highContrastMode = false,
                        mode = TransitionMode.ENTER, mainText = "Ambush", isAmbush = true, onFinished = { finished++ }
                    )
                }
            }
        }
        compose.mainClock.advanceTimeBy(80)
        val flash = compose.onRoot().captureToImage().asAndroidBitmap()
        compose.runOnUiThread { suppressFlashes = true }
        compose.mainClock.advanceTimeByFrame()
        val steady = compose.onRoot().captureToImage().asAndroidBitmap()
        for (x in listOf(2, flash.width / 2, flash.width - 3)) {
            for (y in listOf(2, flash.height / 2, flash.height - 3)) {
                val withRed = android.graphics.Color.red(flash.getPixel(x, y))
                val withoutRed = android.graphics.Color.red(steady.getPixel(x, y))
                assertTrue("Tint should cover ($x, $y), including the corners", withRed - withoutRed >= 24)
            }
        }
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val folder = File(context.getExternalFilesDir(null), "enemy-markings").apply { mkdirs() }
        File(folder, "ambush-edge-to-edge.png").outputStream().use { flash.compress(Bitmap.CompressFormat.PNG, 100, it) }
        flash.recycle()
        steady.recycle()
        compose.mainClock.advanceTimeBy(620)
        compose.runOnUiThread { assertEquals(1, finished) }
    }

    @Test fun regularEnemiesShowWarningsBeforeAnUnansweredAttack() {
        data class Encounter(val checkpoint: String, val room: String, val enemies: List<String>, val skill: String)
        val encounters = listOf(
            Encounter("early", "foundry_power_core_scale_final", listOf("slag_golem", "welder_bot"), "molten_slam"),
            Encounter("middle", "orbital_executive_dock", listOf("orbital_fighter", "orbital_fighter"), "ring_guided_pass"),
            Encounter("late", "source_spire_arena", listOf("memory_leak", "nightmare_guard"), "source_memory_copy")
        )
        val base = ApplicationProvider.getApplicationContext<Context>()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        lateinit var services: AppServices
        var battle by mutableStateOf<CombatViewModel?>(null)
        var presentationPaused by mutableStateOf(false)
        instrumentation.runOnMainSync { services = AppServices(IsolatedProgressionContext(base), true) }
        compose.setContent {
            StarbornTheme {
                battle?.let { vm ->
                    key(vm) {
                        CombatScreen(rememberNavController(), vm, services.audioCuePlayer,
                            suppressFlashes = true, suppressScreenshake = true, highContrastMode = false,
                            largeTouchTargets = false, showCombatActionText = true, demoMode = true,
                            overlayPaused = presentationPaused)
                    }
                }
            }
        }
        try {
            for ((checkpoint, room, enemies, skill) in encounters) {
                instrumentation.runOnMainSync {
                    battle?.runtime?.close()
                    assertTrue(services.startDebugScenario("crew_build_$checkpoint"))
                    services.sessionStore.restore(services.sessionStore.state.value.copy(roomId = room))
                    battle = CombatViewModelFactory(services, enemies, false).create(CombatViewModel::class.java)
                }
                val vm = requireNotNull(battle)
                val lead = vm.enemyCombatantIds.first()
                compose.waitUntil(15_000) { vm.combatState?.authored?.preparations?.get(lead)?.skillId == skill }
                instrumentation.runOnMainSync {
                    vm.setBackgroundPaused(true)
                    presentationPaused = true
                }
                compose.mainClock.autoAdvance = false
                compose.mainClock.advanceTimeBy(120)
                compose.onNodeWithTag("combat-preparation-$lead").assertIsDisplayed()
                compose.onNodeWithText("TARGETED", substring = true).assertDoesNotExist()
                val eliteBadges = compose.onAllNodesWithContentDescription("Elite enemy", useUnmergedTree = true)
                eliteBadges.assertCountEquals(if (room == "foundry_power_core_scale_final") 1 else 2)
                eliteBadges[0].assertIsDisplayed()
                val folder = File(base.getExternalFilesDir(null), "elite-review").apply { mkdirs() }
                val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
                File(folder, "$room.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                bitmap.recycle()
                instrumentation.runOnMainSync {
                    vm.setBackgroundPaused(false)
                    presentationPaused = false
                }
                compose.mainClock.autoAdvance = true
                compose.waitUntil(10_000) {
                    val log = vm.combatState?.log.orEmpty()
                    val queued = log.indexOfFirst { entry ->
                        ((entry as? CombatLogEntry.ActionQueued)?.action as? CombatAction.SkillUse)?.let { use ->
                            use.actorId == lead && use.skillId == skill
                        } == true
                    }
                    queued >= 0 && log.drop(queued + 1).any { entry ->
                        entry is CombatLogEntry.Damage && entry.sourceId == lead && entry.amount > 0
                    }
                }
            }
        } finally {
            compose.mainClock.autoAdvance = true
            instrumentation.runOnMainSync { battle?.runtime?.close(); battle = null; services.release() }
        }
    }

    @Test fun silenceFormationKeepsTargetsReadableWhenAnAnchorFalls() {
        val base = ApplicationProvider.getApplicationContext<Context>()
        lateinit var services: AppServices
        lateinit var vm: CombatViewModel
        compose.runOnUiThread {
            services = AppServices(IsolatedProgressionContext(base), true)
            assertTrue(services.startDebugScenario("w3_lockdown_escape"))
            services.sessionStore.restore(services.sessionStore.state.value.copy(
                worldId = "world_6", hubId = "hub_12_singularity", roomId = "source_center"))
            vm = CombatViewModelFactory(services, listOf("ascended_god"), false).create(CombatViewModel::class.java)
            vm.setBackgroundPaused(true)
        }
        compose.setContent { StarbornTheme { Box(Modifier.height(720.dp)) {
            CombatScreen(rememberNavController(), vm, services.audioCuePlayer,
                suppressFlashes = true, suppressScreenshake = true, highContrastMode = false,
                largeTouchTargets = false, showCombatActionText = true, overlayPaused = true)
        } } }
        try {
            val ids = listOf("ascended_god", "silence_voice_anchor", "silence_memory_anchor")
            for (id in ids) {
                compose.onNodeWithTag("combat-linked-target-$id").assertIsDisplayed().performTouchInput { click() }
                compose.runOnIdle { assertEquals(id, vm.inspectedEnemyId.value); vm.dismissEnemyInspection() }
            }
            val field = com.example.starborn.feature.combat.viewmodel.CombatController::class.java
                .getDeclaredField("_state").apply { isAccessible = true }
            @Suppress("UNCHECKED_CAST")
            val state = field.get(vm.runtime) as kotlinx.coroutines.flow.MutableStateFlow<com.example.starborn.domain.combat.CombatState?>
            val folder = File(base.getExternalFilesDir(null), "world6-authored").apply { mkdirs() }
            fun shot(name: String) {
                val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
                File(folder, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                bitmap.recycle()
            }
            compose.waitForIdle()
            shot("silence-formation.png")
            val before = compose.onNodeWithTag("combat-enemies").fetchSemanticsNode().boundsInRoot
            compose.runOnIdle {
                val current = requireNotNull(state.value)
                val preparation = EnemyPreparation("ascended_god", "silence_voice_anchor",
                    "source_voice_command", listOf("nova"), "Voice Anchor closing")
                state.value = current.copy(authored = current.authored.copy(
                    preparations = mapOf(preparation.actorId to preparation)))
            }
            val voiceAnchor = requireNotNull(vm.combatState).combatants.getValue("silence_voice_anchor").combatant.name
            compose.onNodeWithText("Stop the source: $voiceAnchor", useUnmergedTree = true).assertIsDisplayed()
            compose.onNodeWithTag("combat-preparation-ascended_god").performClick()
            compose.runOnIdle { assertEquals(setOf("silence_voice_anchor"), vm.selectedEnemies.value) }
            assertEquals(before, compose.onNodeWithTag("combat-enemies").fetchSemanticsNode().boundsInRoot)
            compose.runOnIdle {
                val current = requireNotNull(state.value)
                val anchor = current.combatants.getValue("silence_voice_anchor")
                val disabled = current.copy(combatants = current.combatants + ("silence_voice_anchor" to anchor.copy(hp = 0)))
                state.value = com.example.starborn.domain.combat.AuthoredEncounterRules.reconcile(
                    disabled, vm.enemies.associateBy { it.id },
                    com.example.starborn.domain.combat.StatusRegistry(services.worldDataSource.loadStatuses()))
            }
            compose.onNodeWithTag("combat-preparation-ascended_god").assertDoesNotExist()
            compose.onNodeWithTag("combat-linked-target-silence_voice_anchor").assertIsNotEnabled()
            compose.onNodeWithTag("combat-linked-target-silence_memory_anchor").assertIsEnabled()
            assertEquals(before, compose.onNodeWithTag("combat-enemies").fetchSemanticsNode().boundsInRoot)
            shot("silence-anchor-broken.png")
        } finally { compose.runOnUiThread { vm.runtime.close(); services.release() } }
    }

    @Test fun ringDuetArtAndBothTargetsStayReadableAcrossLinkLoss() {
        val base = ApplicationProvider.getApplicationContext<Context>()
        lateinit var services: AppServices
        lateinit var vm: CombatViewModel
        compose.runOnUiThread {
            services = AppServices(IsolatedProgressionContext(base), true)
            assertTrue(services.startDebugScenario("w3_lockdown_escape"))
            services.sessionStore.restore(services.sessionStore.state.value.copy(worldId = "world_5",
                hubId = "hub_10_deep_ring", roomId = "deep_tear"))
            vm = CombatViewModelFactory(services, listOf("compliance_avatar"), false).create(CombatViewModel::class.java)
            vm.setBackgroundPaused(true)
        }
        compose.setContent { StarbornTheme { Box(Modifier.height(720.dp)) {
            CombatScreen(rememberNavController(), vm, services.audioCuePlayer,
                suppressFlashes = true, suppressScreenshake = true, highContrastMode = false,
                largeTouchTargets = false, showCombatActionText = true, overlayPaused = true)
        } } }
        try {
            val tags = listOf("compliance_avatar", "directive_conductor")
            for (id in tags) {
                compose.onNodeWithTag("combat-enemy-$id", useUnmergedTree = true).assertIsDisplayed()
                    .performTouchInput { click() }
                compose.runOnIdle { assertEquals(id, vm.inspectedEnemyId.value); vm.dismissEnemyInspection() }
            }
            val field = com.example.starborn.feature.combat.viewmodel.CombatController::class.java.getDeclaredField("_state").apply { isAccessible = true }
            @Suppress("UNCHECKED_CAST")
            val state = field.get(vm.runtime) as kotlinx.coroutines.flow.MutableStateFlow<com.example.starborn.domain.combat.CombatState?>
            val folder = File(base.getExternalFilesDir(null), "world5-authored").apply { mkdirs() }
            fun shot(name: String) {
                val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
                File(folder, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }; bitmap.recycle()
            }
            compose.waitForIdle(); shot("avatar-linked.png")
            val before = compose.onNodeWithTag("combat-enemy-compliance_avatar", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            compose.runOnIdle {
                val current = requireNotNull(state.value)
                val killed = current.copy(combatants = current.combatants + ("directive_conductor" to current.combatants.getValue("directive_conductor").copy(hp = 0)))
                val definitions = vm.enemies.associateBy { it.id }
                state.value = com.example.starborn.domain.combat.AuthoredEncounterRules.reconcile(killed, definitions,
                    com.example.starborn.domain.combat.StatusRegistry(services.worldDataSource.loadStatuses()))
            }
            compose.waitForIdle()
            assertEquals(before, compose.onNodeWithTag("combat-enemy-compliance_avatar", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot)
            shot("avatar-unlinked.png")
        } finally { compose.runOnUiThread { vm.runtime.close(); services.release() } }
    }
    @Test fun administratorReinforcementsReuseFixedVacanciesWithoutMovingSurvivors() {
        val base = ApplicationProvider.getApplicationContext<Context>()
        lateinit var services: AppServices
        lateinit var vm: CombatViewModel
        compose.runOnUiThread {
            services = AppServices(IsolatedProgressionContext(base), true)
            assertTrue(services.debugScenarioError, services.startDebugScenario("w3_lockdown_escape"))
            services.sessionStore.restore(services.sessionStore.state.value.copy(roomId = "spire_landing_pad_roof"))
            vm = CombatViewModelFactory(services, listOf("administrator_boss", "aero_drone"), false)
                .create(CombatViewModel::class.java)
            vm.setBackgroundPaused(true)
        }
        compose.setContent { StarbornTheme { Box(Modifier.height(720.dp)) {
            CombatScreen(rememberNavController(), vm, services.audioCuePlayer,
                suppressFlashes = true, suppressScreenshake = true, highContrastMode = false,
                largeTouchTargets = false, showCombatActionText = true, overlayPaused = true)
        } } }
        val controller = com.example.starborn.feature.combat.viewmodel.CombatController::class.java
        val field = controller.getDeclaredField("_state").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val state = field.get(vm.runtime) as kotlinx.coroutines.flow.MutableStateFlow<com.example.starborn.domain.combat.CombatState?>
        val deploy = controller.getDeclaredMethod("deployReserve", com.example.starborn.domain.combat.CombatState::class.java,
            String::class.java).apply { isAccessible = true }
        fun bounds(id: String) = compose.onNodeWithTag("combat-enemy-$id", useUnmergedTree = true)
            .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        fun spawn(): String {
            compose.runOnIdle { state.value = deploy.invoke(vm.runtime, state.value, "administrator_boss") as com.example.starborn.domain.combat.CombatState }
            compose.waitForIdle()
            return state.value!!.authored.reserveOwners.keys.last()
        }
        fun remove(id: String) {
            compose.runOnIdle {
                val current = state.value!!
                state.value = current.copy(combatants = current.combatants + (id to current.combatants.getValue(id).copy(hp = 0)))
            }
            compose.waitForIdle()
        }
        try {
            val boss = bounds("administrator_boss")
            val escort = bounds("aero_drone")
            val first = spawn()
            val firstPosition = bounds(first)
            assertEquals(boss, bounds("administrator_boss"))
            assertEquals(escort, bounds("aero_drone"))
            remove("aero_drone")
            assertEquals(boss, bounds("administrator_boss"))
            assertEquals(firstPosition, bounds(first))
            val second = spawn()
            assertEquals(escort, bounds(second))
            assertEquals(boss, bounds("administrator_boss"))
            assertEquals(firstPosition, bounds(first))
            remove(first)
            val third = spawn()
            assertEquals(firstPosition, bounds(third))
            assertEquals(escort, bounds(second))
            assertEquals(boss, bounds("administrator_boss"))
            val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
            File(base.getExternalFilesDir(null), "administrator-fixed-formation.png").outputStream().use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            bitmap.recycle()
        } finally { compose.runOnUiThread { vm.runtime.close(); services.release() } }
    }
    @Test fun administratorBattleScaleReview() {
        val base = ApplicationProvider.getApplicationContext<Context>()
        lateinit var services: AppServices
        lateinit var vm: CombatViewModel
        compose.runOnUiThread {
            services = AppServices(IsolatedProgressionContext(base), true)
            assertTrue(services.debugScenarioError, services.startDebugScenario("w3_lockdown_escape"))
            vm = CombatViewModelFactory(services, listOf("administrator_boss", "aero_drone"), false)
                .create(CombatViewModel::class.java)
            vm.setBackgroundPaused(true)
        }
        compose.setContent { StarbornTheme { Box(Modifier.height(720.dp)) {
            CombatScreen(rememberNavController(), vm, services.audioCuePlayer,
                suppressFlashes = true, suppressScreenshake = true, highContrastMode = false,
                largeTouchTargets = false, showCombatActionText = true, overlayPaused = true)
        } } }
        try {
            compose.onNodeWithTag("combat-enemy-administrator_boss", useUnmergedTree = true).assertIsDisplayed()
            val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
            File(base.getExternalFilesDir(null), "administrator-combat-scale.png").outputStream().use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            bitmap.recycle()
        } finally { compose.runOnUiThread { vm.runtime.close(); services.release() } }
    }
    @Test fun fiveTargetButtonsDispatchDistinctTargetIds() {
        val ids=listOf("body","missile","cutter","anchor","projector")
        val actors=ids.map { com.example.starborn.domain.combat.Combatant(it,it,
            com.example.starborn.domain.combat.CombatSide.ENEMY,
            com.example.starborn.domain.combat.StatBlock(100,5,5,5,5,5,5)) }
        val state=com.example.starborn.domain.combat.CombatState(emptyList(),0,
            actors.associate { it.id to com.example.starborn.domain.combat.CombatantState(it,100,50) })
        var selected by mutableStateOf("")
        compose.setContent { StarbornTheme {
            com.example.starborn.ui.combat.LinkedEnemyTargets(state,ids,setOf(selected),{ selected=it })
        } }
        ids.forEach { id ->
            compose.onNodeWithTag("combat-linked-target-$id").performClick()
            compose.runOnIdle { assertEquals(id,selected) }
        }
    }
    @Test fun foundryTitanTargetsAndWarningStayReadableOnShortAndLargeTextScreens() {
        val instrumentation=InstrumentationRegistry.getInstrumentation()
        val base=ApplicationProvider.getApplicationContext<Context>()
        lateinit var services:AppServices
        lateinit var vm:CombatViewModel
        var showing by mutableStateOf(false)
        var height by mutableIntStateOf(720)
        var fontScale by mutableFloatStateOf(1f)
        instrumentation.runOnMainSync {
            services=AppServices(IsolatedProgressionContext(base),true)
            assertTrue(services.debugScenarioError,services.startDebugScenario("boss_titan_walker"))
            services.sessionStore.restore(services.sessionStore.state.value.copy(
                partyMembers = listOf("nova", "zeke", "orion", "gh0st")
            ))
            vm=CombatViewModelFactory(services,listOf("titan_walker_boss"),false)
                .create(CombatViewModel::class.java)
        }
        compose.setContent {
            val density=LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density,fontScale)) {
                StarbornTheme { if(showing) Box(Modifier.height(height.dp)) {
                    CombatScreen(rememberNavController(),vm,services.audioCuePlayer,
                        suppressFlashes=true,suppressScreenshake=true,highContrastMode=false,
                        largeTouchTargets=false,showCombatActionText=true,overlayPaused=true)
                } }
            }
        }
        try {
            compose.waitUntil(20000) { vm.combatState?.authored?.preparations?.isNotEmpty()==true }
            compose.runOnIdle { showing=true };compose.waitForIdle()
            compose.runOnIdle { vm.runtime.setBackgroundPaused(true) }
            val ids=listOf("titan_walker_boss","titan_missile_battery","titan_cutting_arm","titan_anchor_cannon","titan_shield_projector")
            val field = com.example.starborn.feature.combat.viewmodel.CombatController::class.java
                .getDeclaredField("_state").apply { isAccessible = true }
            @Suppress("UNCHECKED_CAST")
            val state = field.get(vm.runtime) as kotlinx.coroutines.flow.MutableStateFlow<com.example.starborn.domain.combat.CombatState?>
            val folder=File(base.getExternalFilesDir(null),"authored-encounters").apply { mkdirs() }
            for((screenHeight,scale) in listOf(720 to 1f,560 to 1.3f)) {
                compose.runOnIdle {
                    height = screenHeight
                    fontScale = scale
                    vm.focusEnemyTarget("titan_walker_boss")
                }
                compose.waitForIdle()
                val warning = compose.onNodeWithTag("combat-preparation-titan_walker_boss").assertIsDisplayed()
                val warningBounds = warning.fetchSemanticsNode().boundsInRoot
                compose.onAllNodesWithContentDescription("Boss enemy", useUnmergedTree = true).assertCountEquals(1)
                val hpLayout = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
                compose.onNodeWithTag("enemy-label-hp-Titan Walker", useUnmergedTree = true)
                    .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult) { it(hpLayout) }
                assertEquals("The boss badge leaves the HP value on one line", 1, hpLayout.single().lineCount)
                val battery = requireNotNull(vm.combatState).combatants.getValue("titan_missile_battery").combatant.name
                val sourceHint = compose.onNodeWithText("Stop the source: $battery", useUnmergedTree = true)
                sourceHint.assertIsDisplayed()
                compose.onNodeWithTag("combat-threat-source-titan_missile_battery", useUnmergedTree = true).assertIsDisplayed()
                compose.onNodeWithTag("combat-source-diamond-$battery", useUnmergedTree = true).assertIsDisplayed()
                val readyQueueField = CombatController::class.java.getDeclaredField("readyQueue").apply { isAccessible = true }
                @Suppress("UNCHECKED_CAST")
                val readyQueue = readyQueueField.get(vm.runtime) as MutableList<String>
                compose.runOnIdle {
                    if ("nova" !in readyQueue) readyQueue.add("nova")
                    vm.selectReadyPlayer("nova")
                }
                compose.onNodeWithTag("combat-command-abilities").assertIsDisplayed()
                if (screenHeight == 560) {
                    val dock = compose.onNodeWithTag("combat-action-panel").fetchSemanticsNode().boundsInRoot
                    ids.forEach { id ->
                        val target = compose.onNodeWithTag("combat-linked-target-$id").fetchSemanticsNode().boundsInRoot
                        assertTrue("Open dock must leave $id reachable", target.bottom <= dock.top)
                    }
                    val image = compose.onRoot().captureToImage().asAndroidBitmap()
                    File(folder, "titan-dock-560.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    image.recycle()
                }
                warning.performTouchInput { click() }
                compose.onNodeWithTag("enemy-label-hp-$battery", true).assertIsDisplayed()
                compose.runOnIdle {
                    assertTrue("Warning selects the component", "titan_missile_battery" in vm.selectedEnemies.value)
                    assertNull("The hint stays visible on the battlefield", vm.inspectedEnemyId.value)
                }
                compose.onNodeWithTag("combat-command-abilities").performTouchInput { click() }
                warning.assertIsDisplayed().performTouchInput { click() }
                compose.runOnIdle {
                    assertEquals(setOf("titan_missile_battery"), vm.selectedEnemies.value)
                    assertNull(vm.inspectedEnemyId.value)
                }
                compose.onNodeWithTag("combat-abilities-close").performClick()
                if (screenHeight == 560) {
                    compose.onNodeWithTag("combat-command-party").assertIsDisplayed().performClick()
                    compose.waitForIdle()
                    compose.onNodeWithTag("combat-command-abilities").assertDoesNotExist()
                } else compose.runOnIdle { vm.dismissActionMenu("nova") }
                compose.onNodeWithTag("combat-linked-target-titan_missile_battery")
                    .assert(SemanticsMatcher.expectValue(androidx.compose.ui.semantics.SemanticsProperties.StateDescription,
                        "Preparing an action"))
                val party=compose.onNodeWithTag("combat-party").fetchSemanticsNode().boundsInRoot
                val bitmap=compose.onRoot().captureToImage().asAndroidBitmap()
                File(folder,"titan-${screenHeight}h-font$scale.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
                bitmap.recycle()
                File(folder,"bounds-${screenHeight}h-font$scale.txt").writeText(ids.joinToString("\n") { id ->
                    "$id: ${compose.onNodeWithTag("combat-linked-target-$id").fetchSemanticsNode().boundsInRoot}" } + "\nParty: $party")
                ids.forEach { id ->
                    val button=compose.onNodeWithTag("combat-linked-target-$id")
                    button.assertIsDisplayed()
                    val bounds = button.fetchSemanticsNode().boundsInRoot
                    assertTrue("Target stays above the crew: $id", bounds.bottom < party.top)
                    assertTrue("Full-sized target for $id", bounds.height >= 44 * base.resources.displayMetrics.density)
                    button.performTouchInput { click() }
                    compose.runOnIdle {
                        assertEquals("Target card must inspect $id above the sprite", id, vm.inspectedEnemyId.value)
                        vm.dismissEnemyInspection()
                    }
                }
                if (screenHeight < 640) {
                    compose.onNodeWithTag("combat-party").assertIsDisplayed()
                    warning.assertIsDisplayed()
                    assertEquals(warningBounds, warning.fetchSemanticsNode().boundsInRoot)
                    compose.onNodeWithTag("combat-linked-target-titan_shield_projector").assertIsDisplayed()
                }
            }
            compose.runOnIdle { height = 720; fontScale = 1f }
            compose.waitForIdle()
            val titanLayoutTags = listOf("combat-enemies", "combat-party", "combat-action-panel") +
                ids.map { "combat-linked-target-$it" }
            fun titanLayoutBounds() = titanLayoutTags.associateWith {
                compose.onNodeWithTag(it).fetchSemanticsNode().boundsInRoot
            }
            val beforeAffinity = titanLayoutBounds()
            compose.runOnIdle { services.sessionStore.discoverEnemyWeakness("titan_walker_boss", "shock") }
            compose.waitForIdle()
            compose.onNode(
                hasContentDescription("Shock", substring = true) and
                    hasAnyAncestor(hasTestTag("combat-linked-target-titan_walker_boss")),
                useUnmergedTree = true
            ).assertIsDisplayed()
            assertEquals("Revealing a Titan affinity must preserve the battlefield layout", beforeAffinity, titanLayoutBounds())

            val intact = requireNotNull(state.value)
            for (disabled in listOf(ids.drop(1).take(1), ids.drop(1))) {
                compose.runOnIdle {
                    height = 720
                    fontScale = 1f
                    state.value = intact.copy(
                        combatants = intact.combatants.mapValues { (id, actor) ->
                            if (id in disabled) actor.copy(hp = 0) else actor
                        },
                        authored = intact.authored.copy(preparations = emptyMap())
                    )
                }
                compose.waitForIdle()
                disabled.forEach { compose.onNodeWithTag("combat-linked-target-$it").assertIsNotEnabled() }
                compose.onNodeWithTag("combat-linked-target-titan_walker_boss").assertIsEnabled()
                val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
                File(folder, "titan-disabled-${disabled.size}.png").outputStream().use {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
                bitmap.recycle()
            }
        } finally { instrumentation.runOnMainSync { vm.viewModelScope.cancel();services.release() } }
    }
    @Test fun worldTwoBeastWarningStaysReadableWithLargePhoneText() {
        val instrumentation=InstrumentationRegistry.getInstrumentation()
        val base=ApplicationProvider.getApplicationContext<Context>()
        lateinit var services:AppServices
        lateinit var vm:CombatViewModel
        var showing by mutableStateOf(false)
        var textScale by mutableFloatStateOf(1.3f)
        instrumentation.runOnMainSync {
            services=AppServices(IsolatedProgressionContext(base),true)
            assertTrue(services.debugScenarioError,services.startDebugScenario("campaign_w2_mq04"))
            vm=CombatViewModelFactory(services,listOf("the_beast"),false).create(CombatViewModel::class.java)
        }
        compose.setContent {
            val density=LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density,textScale)) {
                StarbornTheme { if(showing) Box(Modifier.height(720.dp)) {
                    CombatScreen(rememberNavController(),vm,services.audioCuePlayer,
                        suppressFlashes=true,suppressScreenshake=true,highContrastMode=false,
                        largeTouchTargets=false,showCombatActionText=true,overlayPaused=true)
                } }
            }
        }
        try {
            compose.waitUntil(20000) { vm.combatState?.authored?.preparations?.isNotEmpty()==true }
            compose.runOnIdle { vm.runtime.setBackgroundPaused(true);showing=true }
            compose.waitForIdle()
            compose.onNodeWithTag("combat-authored-warnings").assertIsDisplayed()
            compose.onNodeWithTag("combat-preparation-the_beast").assertIsDisplayed()
            compose.onNodeWithTag("combat-enemies").assertIsDisplayed()
            compose.onNodeWithTag("combat-party").assertIsDisplayed()
            val folder=File(base.getExternalFilesDir(null),"world2-authored").apply { mkdirs() }
            val field=com.example.starborn.feature.combat.viewmodel.CombatController::class.java
                .getDeclaredField("_state").apply { isAccessible=true }
            @Suppress("UNCHECKED_CAST")
            val flow=field.get(vm.runtime) as kotlinx.coroutines.flow.MutableStateFlow<com.example.starborn.domain.combat.CombatState?>
            val warning=vm.combatState!!
            val marked=warning.authored.preparations.values.single().targetIds.single()
            for(scale in listOf(1f,1.3f,1.35f)) {
                compose.runOnIdle { textScale=scale;flow.value=warning };compose.waitForIdle()
                val tags=listOf("combat-enemies","combat-enemy-the_beast","combat-party")
                val geometry=tags.associateWith { compose.onNodeWithTag(it, useUnmergedTree=true).fetchSemanticsNode().boundsInRoot }
                val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
                File(folder, "beast-phone-font$scale.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                bitmap.recycle()
                for (line in listOf("Marked Prey · Lunge", "Guard or shield the marked ally")) {
                    val layout = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
                    compose.onNodeWithText(line, useUnmergedTree = true).assertIsDisplayed()
                        .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult) { it(layout) }
                    val text = layout.single()
                    val last = text.lineCount - 1
                    assertFalse("Shortened warning at $scale: $line", text.isLineEllipsized(last))
                    assertEquals("Missing text at $scale: $line", line.length, text.getLineEnd(last, visibleEnd = true))
                    assertTrue("Clipped line at $scale: $line", text.getLineBottom(last) <= text.size.height + 1f)
                }
                val beast = geometry.getValue("combat-enemy-the_beast")
                assertTrue("Beast must remain readable at font $scale: $beast",
                    beast.height >= with(compose.density) { 112.dp.toPx() })
                compose.onNodeWithTag("combat-threat-target-$marked", useUnmergedTree=true).assertExists()
                compose.onNodeWithTag("combat-threat-source-the_beast", useUnmergedTree=true).assertExists()
                vm.playerParty.filter { it.id!=marked }.forEach { compose.onNodeWithTag("combat-threat-target-${it.id}", useUnmergedTree=true).assertDoesNotExist() }
                compose.runOnIdle { flow.value=warning.copy(authored=warning.authored.copy(preparations=emptyMap(),phases=emptyMap())) }
                compose.waitForIdle()
                compose.onNodeWithTag("combat-preparation-the_beast").assertDoesNotExist()
                compose.onNodeWithTag("combat-threat-target-$marked", useUnmergedTree=true).assertDoesNotExist()
                for(tag in tags) assertEquals("Warning removal must not move or resize $tag at font $scale",
                    geometry.getValue(tag),compose.onNodeWithTag(tag, useUnmergedTree=true).fetchSemanticsNode().boundsInRoot)
                compose.runOnIdle { flow.value=warning.copy(authored=warning.authored.copy(preparations=emptyMap(),phases=mapOf("the_beast" to "Frenzy — two strikes, then overextension"))) }
                compose.waitForIdle()
                compose.onNodeWithTag("combat-authored-status").assertIsDisplayed()
                compose.onNodeWithText("Two strikes, then overextension", useUnmergedTree = true).assertIsDisplayed()
                if (scale > 1f) {
                    val phase = compose.onRoot().captureToImage().asAndroidBitmap()
                    File(folder, "beast-phase-large-text.png").outputStream().use { phase.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    phase.recycle()
                }
                for(tag in tags) assertEquals("Phase status must not move or resize $tag at font $scale",
                    geometry.getValue(tag),compose.onNodeWithTag(tag, useUnmergedTree=true).fetchSemanticsNode().boundsInRoot)
                File(folder,"threat-geometry-font$scale.txt").writeText(geometry.entries.joinToString("\n"))
            }
        } finally { instrumentation.runOnMainSync { vm.viewModelScope.cancel();services.release() } }
    }

    @Test fun twoIncomingAttacksFitTheExistingMessageSlotTogether() {
        val stats=com.example.starborn.domain.combat.StatBlock(100,5,5,5,5,5,5)
        val actors=listOf("orb","spitter","nova","zeke").map { id ->
            com.example.starborn.domain.combat.Combatant(id,id,
                if(id in listOf("nova","zeke")) com.example.starborn.domain.combat.CombatSide.PLAYER else com.example.starborn.domain.combat.CombatSide.ENEMY,stats)
        }
        val state=com.example.starborn.domain.combat.CombatState(emptyList(),0,actors.associate {
            it.id to com.example.starborn.domain.combat.CombatantState(it,100,50)
        },authored=com.example.starborn.domain.combat.AuthoredEncounterState(preparations=mapOf(
            "orb" to com.example.starborn.domain.combat.EnemyPreparation("orb","orb","beam",listOf("nova"),"Iris opening"),
            "spitter" to com.example.starborn.domain.combat.EnemyPreparation("spitter","spitter","spore",listOf("zeke"),"Spore bulb swelling"))))
        var selectedSource: String? = null
        compose.setContent {
            val density=LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density,1.3f)) {
                StarbornTheme { androidx.compose.foundation.layout.Box(
                    Modifier.height(56.dp)) {
                    com.example.starborn.ui.combat.AuthoredEncounterPanel(state, emptyList(), { selectedSource = it },
                        skillName = { if (it == "beam") "Iris Discharge" else "Spore Release" })
                } }
            }
        }
        compose.onNodeWithTag("combat-preparation-orb").assertIsDisplayed()
        compose.onNodeWithTag("combat-preparation-spitter").assertIsDisplayed()
        val a=compose.onNodeWithTag("combat-preparation-orb").fetchSemanticsNode().boundsInRoot
        val b=compose.onNodeWithTag("combat-preparation-spitter").fetchSemanticsNode().boundsInRoot
        assertTrue(a.bottom<=b.top)
        compose.onNodeWithText("Spore Release", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("spitter → zeke", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("combat-preparation-spitter").performClick()
        compose.runOnIdle { assertEquals("spitter", selectedSource) }
    }

}

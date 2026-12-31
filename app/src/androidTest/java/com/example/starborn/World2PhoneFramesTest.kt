package com.example.starborn

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewModelScope
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.example.starborn.core.MoshiProvider
import com.example.starborn.di.AppServices
import com.example.starborn.domain.combat.*
import com.example.starborn.domain.leveling.CrewBuildPrototype
import com.example.starborn.domain.model.DialogueLine
import com.example.starborn.feature.combat.ui.CombatScreen
import com.example.starborn.feature.combat.viewmodel.*
import com.example.starborn.feature.exploration.ui.DialogueOverlay
import com.example.starborn.feature.exploration.viewmodel.*
import com.example.starborn.ui.theme.StarbornTheme
import com.squareup.moshi.Types
import kotlinx.coroutines.cancel
import org.junit.*
import org.junit.Assert.*
import java.io.File

class World2PhoneFramesTest {
    @get:Rule val compose = createComposeRule()
    private val base get() = ApplicationProvider.getApplicationContext<Context>()
    private val folder get() = File(base.getExternalFilesDir(null), "world2-g/${base.resources.configuration.fontScale}")
    private fun capture(name: String) {
        compose.waitForIdle()
        val picture = compose.onRoot().captureToImage().asAndroidBitmap()
        File(folder.apply { mkdirs() }, "$name.png").outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun launch() = compose.runOnUiThread {
        AppServices(IsolatedProgressionContext(base), true).also { services ->
            assertTrue(services.startDebugScenario("campaign_w2_mq04"))
            services.sessionStore.restore(services.sessionStore.state.value.copy(
                partyMembers = World2Frames.crew, progressionPrototypeVersion = 1,
                unlockedSkills = setOf("orion_stasis_stitch", "nova_link")
            ))
        }
    }

    @Test fun story() {
        val services = launch()
        val vm = compose.runOnUiThread { ExplorationViewModelFactory(services).create(ExplorationViewModel::class.java) }
        try {
            val lines = MoshiProvider.instance.adapter<List<DialogueLine>>(
                Types.newParameterizedType(List::class.java, DialogueLine::class.java)
            ).fromJson(base.assets.open("dialogue.json").bufferedReader().use { it.readText() })!!
            compose.waitUntil(15000) { !vm.uiState.value.isLoading }
            val scenes = compose.runOnUiThread { World2Frames.scenes(vm.runtime, lines) }
            var ui by mutableStateOf(scenes.values.first().first())
            compose.setContent {
                StarbornTheme {
                    Box(Modifier.fillMaxSize().background(Color(0xFF101B2B)), contentAlignment = Alignment.BottomCenter) {
                        com.example.starborn.ui.cinematic.StoryDialogue(ui, Modifier, loadArt = { path ->
                            com.example.starborn.ui.background.rememberCachedAssetPainterOrNull(path)
                        }) { staged, card ->
                            DialogueOverlay(staged, emptyList(), {}, {}, {}, modifier = card.navigationBarsPadding().padding(bottom = 18.dp))
                        }
                    }
                }
            }
            scenes.forEach { (id, scene) ->
                var top: Float? = null
                scene.forEach lineFrame@{ frame ->
                    compose.runOnIdle { ui = frame }
                    compose.mainClock.advanceTimeBy(500)
                    compose.onNodeWithText(frame.line.text, useUnmergedTree = true).assertIsDisplayed()
                    if (id == World2Frames.illustrated) {
                        compose.waitUntil(timeoutMillis = 10000) { compose.onAllNodesWithTag("w1_order_v1").fetchSemanticsNodes().isNotEmpty() }
                        compose.onNodeWithTag("dialogue-active-portrait", true).assertDoesNotExist()
                        compose.onNodeWithTag("dialogue-listener-portrait", true).assertDoesNotExist()
                        compose.onNodeWithTag("w1_order_v1").assertIsDisplayed()
                        capture("dialogue-$id")
                        return@lineFrame
                    }
                    val active = compose.onNodeWithTag("dialogue-active-portrait", true).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                    val listener = compose.onNodeWithTag("dialogue-listener-portrait", true)
                    if (frame.counterpartPortrait != null) {
                        assertFalse(active.overlaps(listener.assertIsDisplayed().fetchSemanticsNode().boundsInRoot))
                    } else listener.assertDoesNotExist()
                    assertEquals(frame.speakerOnRight, active.center.x > compose.onRoot().fetchSemanticsNode().boundsInRoot.center.x)
                    capture("dialogue-${frame.line.id}")
                    assertEquals(id, top ?: active.top, active.top, 2f)
                    top = active.top
                }
            }
        } finally { compose.runOnUiThread { vm.viewModelScope.cancel(); services.release() } }
    }

    @Test fun formation() {
        val services = launch()
        val vm = compose.runOnUiThread {
            CombatViewModelFactory(services, World2Frames.enemies, false).create(CombatViewModel::class.java)
        }
        try {
            compose.waitUntil(15000) { vm.combatState != null }
            compose.runOnUiThread { World2Frames.stage(vm.runtime) }
            compose.setContent {
                StarbornTheme {
                    CombatScreen(rememberNavController(), vm, services.audioCuePlayer, suppressFlashes = true,
                        suppressScreenshake = true, highContrastMode = false, largeTouchTargets = false,
                        showCombatActionText = true, overlayPaused = true, oneHandedTargeting = true)
                }
            }
            compose.mainClock.advanceTimeBy(600)
            fun measure(label: String): List<androidx.compose.ui.geometry.Rect> {
                capture(label)
                val stage = compose.onNodeWithTag("combat-enemies").fetchSemanticsNode().boundsInRoot
                val art = vm.enemies.map { enemy ->
                    val rect = compose.onNodeWithTag("combat-sprite-${enemy.id}", true)
                        .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                    assertTrue("${enemy.id} in stage", stage.contains(rect.center))
                    with(compose.density) {
                        if (stage.width >= 290.dp.toPx() && stage.height >= 265.dp.toPx() && fontScale <= 1.35f) {
                            assertTrue("${enemy.id} too small at $fontScale: $rect", minOf(rect.width, rect.height) >= 120.dp.toPx())
                        }
                    }
                    rect
                }
                android.util.Log.i("EnemyScale", "$label ${base.resources.configuration.fontScale} $stage $art")
                val targets = vm.enemies.map { enemy ->
                    compose.onNodeWithTag("combat-enemy-${enemy.id}", true).fetchSemanticsNode().boundsInRoot
                }
                assertTrue("Overlapping ranks", art[0].overlaps(art[1]))
                assertTrue("Elite must read larger", art[0].width > art[1].width)
                for (index in art.indices) for (other in 0 until index) {
                    assertFalse(targets[index].overlaps(targets[other]))
                }
                return art
            }
            val initial = measure("formation")
            val dock = compose.onNodeWithTag("combat-action-panel").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            listOf("guard", "items", "snack", "retreat").forEach { command ->
                compose.onNodeWithTag("combat-command-$command").assertIsDisplayed().assertHeightIsAtLeast(40.dp)
            }
            assertEquals(4, vm.enemies.size)
            for (enemy in vm.enemies) {
                val bounds = compose.onNodeWithTag("combat-enemy-${enemy.id}", true).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                assertTrue(bounds.bottom <= dock.top)
            }
            val crew = World2Frames.crew.map { id ->
                compose.onNode(hasTestTag("combat-ready-$id") or hasTestTag("combat-party-$id"))
                    .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            }
            assertTrue(crew.zipWithNext().none { (a,b) -> a.overlaps(b) })
            compose.onNodeWithTag("combat-command-attack").performClick()
            compose.mainClock.advanceTimeBy(400)
            compose.onNodeWithTag("combat-enemy-target-bar").assertIsDisplayed()
            compose.onNodeWithContentDescription("Next enemy").performClick()
            compose.mainClock.advanceTimeBy(350)
            assertEquals(initial, measure("aim"))
            compose.onNodeWithContentDescription("Cancel target selection").performClick()
            compose.mainClock.advanceTimeBy(400)
            fun skill(name: String) {
                compose.onNodeWithTag("combat-command-abilities").performClick()
                compose.mainClock.advanceTimeBy(400)
                compose.onNodeWithContentDescription("Use $name").performScrollTo().performClick()
                compose.mainClock.advanceTimeBy(300)
            }
            skill("Field Patch")
            compose.onNodeWithContentDescription("Next ally").performClick()
            compose.onNode(hasText("Zeke") and hasAnyAncestor(hasTestTag("combat-ally-target-bar")), true).assertIsDisplayed()
            capture("patch")
            fun hp(id: String) = vm.combatState!!.combatants.getValue(id).hp
            val before = hp("zeke")
            compose.onNodeWithTag("combat-confirm-ally-target").performClick()
            compose.mainClock.advanceTimeBy(1400)
            assertTrue(hp("zeke") > before)
            compose.runOnIdle { vm.selectReadyPlayer("nova") }
            compose.runOnIdle {
                assertTrue("nova_link" in vm.combatState!!.combatants.getValue("nova").combatant.talents)
                assertTrue(vm.skillsForPlayer("nova").none { it.id == "nova_link" })
            }
            assertEquals(initial, measure("passive-link"))
        } finally { compose.runOnUiThread { vm.viewModelScope.cancel(); services.release() } }
    }

    private fun showEncounter(services: AppServices, current: () -> CombatViewModel?) {
        compose.setContent {
            StarbornTheme {
                current()?.let { vm ->
                    key(vm) {
                        CombatScreen(rememberNavController(), vm, services.audioCuePlayer, suppressFlashes = true,
                            suppressScreenshake = true, highContrastMode = false, largeTouchTargets = false,
                            showCombatActionText = true, overlayPaused = true, oneHandedTargeting = true)
                    }
                }
            }
        }
    }

    @Test fun linkShowsBothPartnersThenSpendsOneProtection() {
        val services = launch()
        val vm = compose.runOnUiThread {
            CombatViewModelFactory(services, World2Frames.enemies, false).create(CombatViewModel::class.java)
        }
        try {
            compose.waitUntil(15000) { vm.combatState != null }
            compose.runOnUiThread { World2Frames.stage(vm.runtime) }
            showEncounter(services) { vm }
            compose.mainClock.advanceTimeBy(600)
            val target = vm.enemyCombatantIds.first()
            val engine = CombatEngine()
            val processor = CombatActionProcessor(engine, StatusRegistry(), { null },
                forcePhysicalHit = { _, _ -> true }, random = SeededCombatRandom(17))
            // Stage one Opening and deterministic incoming damage. Use the controller's normal
            // publication path so the roster, banner and impact events all see each transition.
            fun applyStep(step: (CombatState) -> CombatState) = compose.runOnIdle {
                CombatController::class.java.getDeclaredMethod("updateState", Function1::class.java)
                    .apply { isAccessible = true }.invoke(vm.runtime, step)
            }
            applyStep { state ->
                val foe = state.combatants.getValue(target)
                val marked = foe.copy(statusEffects = listOf(StatusEffect(CrewBuildPrototype.OPENING_STATUS, 2, sourceId = "nova")))
                val before = state.copy(combatants = state.combatants + (target to marked))
                processor.execute(before, CombatAction.BasicAttack("orion", target)) { CombatReward() }
            }
            compose.onAllNodesWithText("LINK", useUnmergedTree = true).assertCountEquals(2)
            capture("link-pair")
            applyStep { state -> engine.applyDamage(state, target, "nova", 50, null) }
            compose.onAllNodesWithText("LINK", useUnmergedTree = true).assertCountEquals(1)
            assertTrue(vm.combatState!!.combatants.getValue("orion").linkProtected)
            assertEquals("Link reduced damage by 10", vm.combatBanner.value?.primary)
            capture("link-impact")
        } finally { compose.runOnUiThread { vm.viewModelScope.cancel(); services.release() } }
    }

    @Test fun crewSizes() {
        val services = launch()
        var current by mutableStateOf<CombatViewModel?>(null)
        showEncounter(services) { current }
        try {
            val roster = World2Frames.crew + "gh0st"
            for (count in 1..roster.size) {
                val party = roster.take(count)
                val vm = compose.runOnUiThread {
                    current?.viewModelScope?.cancel()
                    services.sessionStore.restore(services.sessionStore.state.value.copy(
                        roomId = "sector9_canopy_ridge", partyMembers = party
                    ))
                    CombatViewModelFactory(services, World2Frames.enemies, false).create(CombatViewModel::class.java)
                }
                compose.waitUntil(15000) { vm.combatState != null }
                compose.runOnUiThread {
                    World2Frames.stage(vm.runtime, active = "nova")
                    current = vm
                }
                compose.mainClock.advanceTimeBy(600)
                capture("crew-$count")
                assertEquals(party, vm.playerParty.map { it.id })
                val dock = compose.onNodeWithTag("combat-action-panel").fetchSemanticsNode().boundsInRoot
                val row = compose.onNodeWithTag("combat-party").fetchSemanticsNode().boundsInRoot
                compose.onNodeWithTag("combat-command-attack").assertIsDisplayed()
                val cards = party.map { id ->
                    compose.onNodeWithTag("combat-hp-$id", true).assertIsDisplayed()
                    compose.onNode(hasTestTag("combat-ready-$id") or hasTestTag("combat-party-$id"))
                        .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                }
                assertTrue("Keep portraits below controls", cards.all { it.top >= dock.bottom })
                assertEquals("Single crew row", 1, cards.map { it.top }.distinct().size)
                assertTrue("Separate tap targets", cards.zipWithNext().all { (l, r) -> l.right <= r.left })
                assertEquals("Centered crew", row.center.x, (cards.first().left + cards.last().right) / 2, 2f)
            }
        } finally {
            compose.runOnUiThread { current?.viewModelScope?.cancel(); services.release() }
        }
    }

    @Test fun fieldEncounters() {
        val services = launch()
        var current by mutableStateOf<CombatViewModel?>(null)
        showEncounter(services) { current }
        try {
            for (enemies in listOf(listOf("mist_glider"), World2Frames.enemies.take(2),
                World2Frames.enemies.take(3), listOf("spore_spitter"), listOf("stalker_vine"), listOf("the_beast"),
                listOf("the_iron_warden"), listOf("administrator_boss", "aero_drone"), listOf("titan_walker_boss"),
                listOf("crucible_champion"), listOf("compliance_avatar"), listOf("ascended_vale"),
                listOf("ascended_god"), listOf("aethel_first_choir"))) {
                val vm = compose.runOnUiThread {
                    current?.viewModelScope?.cancel()
                    val room = when (enemies.first()) {
                        "the_iron_warden" -> "launch_bay"
                        "administrator_boss" -> "spire_landing_pad_roof"
                        "titan_walker_boss" -> "foundry_titan_dock"
                        "crucible_champion" -> "foundry_crucible_arena"
                        "compliance_avatar" -> "deep_tear"
                        "ascended_vale", "ascended_god" -> "source_center"
                        "aethel_first_choir" -> "source_orion_nightmare_node_scale_01"
                        else -> "sector9_canopy_ridge"
                    }
                    val party = if (room in listOf("launch_bay", "sector9_canopy_ridge")) World2Frames.crew else World2Frames.crew + "gh0st"
                    services.sessionStore.restore(services.sessionStore.state.value.copy(roomId = room, partyMembers = party))
                    CombatViewModelFactory(services, enemies, false).create(CombatViewModel::class.java)
                }
                compose.waitUntil(15000) { vm.combatState != null }
                compose.runOnUiThread {
                    World2Frames.stage(vm.runtime, deployEscort = enemies.first() == "administrator_boss")
                    current = vm
                }
                compose.mainClock.advanceTimeBy(600)
                val id = when (enemies.first()) {
                    "the_beast" -> "beast"
                    "administrator_boss" -> "administrator_boss"
                    else -> enemies.singleOrNull()?.takeUnless { it == "mist_glider" } ?: "foes-${enemies.size}"
                }
                capture(id)
                for ((enemy, actor) in vm.enemies.zip(vm.enemyCombatantIds)) {
                    val bounds = compose.onNodeWithTag("combat-sprite-$actor", true).assertIsDisplayed()
                        .fetchSemanticsNode().boundsInRoot
                    android.util.Log.i("EnemyScale", "$id ${enemy.name} $bounds")
                    if (enemy.tier == "boss" && enemy.id != "titan_walker_boss") {
                        val stage = compose.onNodeWithTag("combat-enemies").fetchSemanticsNode().boundsInRoot
                        assertTrue("Boss fills the stage", bounds.width >= .85f * minOf(stage.width, stage.height))
                    }
                }
                if (id in listOf("aethel_first_choir", "crucible_champion", "ascended_god")) {
                    compose.runOnUiThread { World2Frames.phase(vm.runtime) }
                    compose.mainClock.advanceTimeBy(700)
                    capture("$id-phase")
                    val label = requireNotNull(vm.combatState).authored.phases.getValue(id)
                    val consequence = com.example.starborn.feature.combat.presentation.encounterPhase(label).consequence!!
                    val layouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
                    compose.onNodeWithText(consequence, true, useUnmergedTree = true).assertIsDisplayed()
                        .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult) { it(layouts) }
                    val layout = layouts.single()
                    val last = layout.lineCount - 1
                    assertEquals("Missing phase text for $id", consequence.length, layout.getLineEnd(last, visibleEnd = true))
                    for (line in 0..last) {
                        assertFalse("Shortened phase instruction for $id", layout.isLineEllipsized(line))
                        assertTrue("Line $line of $id exceeds ${layout.size.width}px at ${layout.getLineRight(line)}",
                            layout.getLineRight(line) <= layout.size.width + 1f)
                    }
                    assertTrue("$id extends below the header at ${layout.getLineBottom(last)} of ${layout.size.height}px",
                        layout.getLineBottom(last) <= layout.size.height + 1f)
                }
            }
        } finally { compose.runOnUiThread { current?.viewModelScope?.cancel(); services.release() } }
    }
}

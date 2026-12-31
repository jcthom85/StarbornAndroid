package com.example.starborn.desktop

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.asAwtImage
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.starborn.desktop.ui.DesktopCombatScreen
import com.example.starborn.desktop.ui.DesktopCombatCue
import com.example.starborn.desktop.ui.DesktopCombatHit
import com.example.starborn.desktop.ui.DesktopStarbornTheme
import kotlinx.coroutines.runBlocking
import com.example.starborn.domain.combat.*
import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.data.assets.WorldAssetDataSource
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.nio.file.Files
import javax.imageio.ImageIO

class DesktopCombatClarityTest {
    @get:Rule val compose = createComposeRule()

    @Test fun onlyContactDrawsAnImpactRing() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            Row {
                for (element in listOf("miss", "physical", "blocked")) {
                    val cue = DesktopCombatCue(1, "nova", element, Color.White,
                        amount = if (element == "physical") 10 else 0, element = element)
                    Box(Modifier.size(100.dp).background(Color.Black).testTag(element)) {
                        DesktopCombatHit(cue, false, Modifier.matchParentSize())
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(128)
        fun hasImpact(element: String): Boolean {
            val image = compose.onNodeWithTag(element).captureToImage().asAwtImage()
            return image.getRGB(0, 0, image.width, image.height, null, 0, image.width)
                .any { it and 0xFFFFFF != 0 }
        }
        assertFalse(hasImpact("miss"))
        assertTrue(hasImpact("physical"))
        assertTrue(hasImpact("blocked"))
    }

    @Test fun silenceTideShowsMissOnTheEvaderAndOnlySilencesTheHitTarget() {
        val assets = WorldAssetDataSource(AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance))
        val registry = StatusRegistry(assets.loadStatuses())
        val skills = assets.loadSkills(1).associateBy { it.id }
        val engine = CombatEngine(statusRegistry = registry)
        val processor = CombatActionProcessor(engine, registry, skills::get, prototypeMode = true,
            random = object : CombatRandom {
                override fun nextDouble(from: Double, until: Double) = until - 0.0001
                override fun nextInt(from: Int, until: Int) = from
            })
        val stats = StatBlock(5000, 30, 10, 20, 30, 5, 12)
        val caster = Combatant("silent_shore_wraith", "Wraith", CombatSide.ENEMY, stats)
        val party = listOf(Combatant("nova", "Nova", CombatSide.PLAYER, stats.copy(evasionBonus = 90.0)),
            Combatant("zeke", "Zeke", CombatSide.PLAYER, stats))
        val start = engine.beginEncounter(CombatSetup(party, listOf(caster)))
        val end = processor.execute(start, CombatAction.SkillUse(caster.id, "source_tide", party.map { it.id })) {
            CombatReward()
        }
        val miss = end.log.filterIsInstance<CombatLogEntry.Damage>().single { it.element == "miss" }
        assertEquals("nova", miss.targetId)
        assertEquals(listOf("zeke"), end.log.filterIsInstance<CombatLogEntry.StatusApplied>()
            .filter { it.statusId == "silence" }.map { it.targetId })
        compose.mainClock.autoAdvance = false
        compose.setContent { DesktopStarbornTheme {
            androidx.compose.foundation.layout.Box(
                androidx.compose.ui.Modifier.size(360.dp, 240.dp),
                contentAlignment = androidx.compose.ui.Alignment.Center
            ) {
                com.example.starborn.desktop.ui.DesktopDamageBubble(
                    com.example.starborn.desktop.ui.DesktopCombatCue(1, miss.targetId,
                        "-${miss.amount} ${miss.element?.uppercase()}", androidx.compose.ui.graphics.Color.White,
                        amount = miss.amount, element = miss.element))
            }
        } }
        compose.mainClock.advanceTimeBy(300)
        compose.onAllNodesWithText("MISS!", useUnmergedTree = true).onFirst().assertIsDisplayed()
        val output = File("build/reports/combat-clarity").apply { mkdirs() }
        ImageIO.write(compose.onRoot().captureToImage().asAwtImage(), "png", File(output, "tide-miss.png"))
    }

    @Test fun guardBreakCalloutRemainsReadableAfterOneSecond() {
        compose.mainClock.autoAdvance = false
        compose.setContent { DesktopStarbornTheme {
            androidx.compose.foundation.layout.Box(
                androidx.compose.ui.Modifier.size(360.dp, 240.dp),
                contentAlignment = androidx.compose.ui.Alignment.Center
            ) {
                com.example.starborn.desktop.ui.DesktopDamageBubble(
                    com.example.starborn.desktop.ui.DesktopCombatCue(1, "enemy", "12", androidx.compose.ui.graphics.Color.White,
                        amount = 12, isGuardBreak = true))
            }
        } }
        compose.mainClock.advanceTimeBy(1000)
        compose.onNodeWithText("GUARD BREAK!").assertIsDisplayed()
        val output = File("build/reports/combat-clarity").apply { mkdirs() }
        ImageIO.write(compose.onRoot().captureToImage().asAwtImage(), "png", File(output, "guard-break-one-second.png"))
    }

    @Test fun liveFeedFollowsNewEntriesWhenTheRetainedHistoryIsFull() {
        val history = androidx.compose.runtime.mutableStateListOf<String>()
        repeat(60) { history.add("Log line $it") }
        compose.setContent { DesktopStarbornTheme {
            com.example.starborn.desktop.ui.DesktopCombatLiveFeed(history.toList(), onExpandLog = {})
        } }
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(0)
        compose.runOnIdle { history.add("Latest combat message"); history.removeAt(0) }
        compose.waitForIdle()
        compose.onNodeWithText("Latest combat message").assertIsDisplayed()
    }

    @Test fun snackEffectsAreVisibleBeforeActivationAndExplainCooldownAfterward() {
        val directory = Files.createTempDirectory("starborn-combat-clarity-").toFile()
        val services = DesktopAppServices(directory, RecordingAudioDriver())
        try {
            services.startNewGame()
            runBlocking { services.userSettingsStore.setTutorialsEnabled(false) }
            services.sessionStore.setPartyMembers(listOf("nova"))
            services.inventoryService.addItem("comet_gummies")
            services.sessionStore.setEquippedItem("nova:snack", "comet_gummies")
            compose.setContent { DesktopStarbornTheme(services) {
                DesktopCombatScreen(services, listOf("echo_borer"), onVictory = {}, onDefeat = {}, onFlee = {})
            } }
            compose.waitUntil(15000) { compose.onAllNodesWithTag("combat-snack-preview").fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithTag("combat-snack-preview").assertTextContains("Weapon crit chance +30%", substring = true)
            compose.onNodeWithTag("combat-snack-preview").assertTextContains("Spends one action", substring = true)
            val target = File("build/reports/combat-clarity/snack-preview.png").apply { requireNotNull(parentFile).mkdirs() }
            ImageIO.write(compose.onRoot().captureToImage().asAwtImage(), "png", target)
            compose.onNodeWithTag("combat-action-snack").performClick()
            compose.waitUntil(10000) { compose.onAllNodesWithText("Ready in 5 turns for this character.", substring = true).fetchSemanticsNodes().isNotEmpty() }
            compose.waitUntil(10000) { compose.onAllNodesWithText("Accuracy +8% (4 turns for this character)", substring = true).fetchSemanticsNodes().isNotEmpty() }
            compose.onAllNodesWithText("buff_accuracy", substring = true).assertCountEquals(0)
            compose.onNodeWithTag("combat-action-retreat").performScrollTo().assertIsDisplayed()
            ImageIO.write(compose.onRoot().captureToImage().asAwtImage(), "png",
                File("build/reports/combat-clarity/snack-active-buffs.png"))
        } finally { services.close(); directory.deleteRecursively() }
    }
}

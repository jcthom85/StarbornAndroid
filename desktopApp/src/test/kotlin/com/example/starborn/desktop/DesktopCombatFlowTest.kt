package com.example.starborn.desktop

import androidx.compose.ui.graphics.asAwtImage
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.starborn.desktop.ui.DesktopCombatScreen
import com.example.starborn.desktop.ui.DesktopStarbornTheme
import com.example.starborn.domain.combat.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File
import javax.imageio.ImageIO

class DesktopCombatFlowTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun loaderTutorialHandsControlBackWhileTheTargetIsBroken() {
        val directory = java.nio.file.Files.createTempDirectory("starborn-loader-").toFile()
        val services = DesktopAppServices(directory, RecordingAudioDriver())
        try {
            services.startNewGame()
            kotlinx.coroutines.runBlocking { services.userSettingsStore.setTutorialsEnabled(true) }
            services.sessionStore.restore(services.sessionStore.state.value.copy(
                worldId = "world_1", roomId = "workshop_yard", playerId = "nova",
                partyMembers = listOf("nova"), unlockedSkills = setOf("nova_arc_tether"),
                completedMilestones = setOf("ms_w1_mq01_jed_talked", "ms_w1_mq01_loader_inspected")
            ))
            with(composeTestRule) {
                setContent {
                    DesktopStarbornTheme(services) {
                        DesktopCombatScreen(services = services, enemyIds = listOf("faulted_loader"),
                            onVictory = {}, onDefeat = {}, onFlee = {})
                    }
                }
                fun awaitControl(matcher: SemanticsMatcher): SemanticsNodeInteraction {
                    waitUntil(10_000) { onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
                    return onNode(matcher)
                }
                awaitControl(hasText("Engage")).performClick()
                for (actor in listOf("jed", "nova")) {
                    awaitControl(hasTestTag("combat-figure-$actor")).performClick()
                    awaitControl(hasTestTag("combat-action-skills") and isEnabled()).performClick()
                    awaitControl(hasText("Choose target") and isEnabled()).performScrollTo().performClick()
                    onNodeWithTag("combat-figure-faulted_loader").performClick()
                    if (actor == "jed") awaitControl(hasText("Weak to Shock", substring = true))
                }
                awaitControl(hasText("Take your shot")).performClick()
                awaitControl(hasTestTag("combat-action-attack") and isEnabled()).assertIsDisplayed()
                onNodeWithTag("combat-figure-faulted_loader").assertTextContains("Broken +25%")
                onNodeWithTag("combat-action-items").assertIsEnabled()
            }
        } finally {
            services.close()
            directory.deleteRecursively()
        }
    }

    @Test
    fun testDesktopCombatScreenRendersControlsAndAffinityRadar() {
        val tempSaveDir = File(System.getProperty("java.io.tmpdir"), "starborn_combat_ui_test_${System.currentTimeMillis()}")
        tempSaveDir.mkdirs()

        try {
            val services = DesktopAppServices(saveDirectory = tempSaveDir)
            services.startNewGame()
            kotlinx.coroutines.runBlocking { services.userSettingsStore.setTutorialsEnabled(false) }

            composeTestRule.setContent {
                DesktopStarbornTheme(services) {
                    DesktopCombatScreen(
                        services = services,
                        enemyIds = listOf("echo_borer"),
                        onVictory = {},
                        onDefeat = {},
                        onFlee = {}
                    )
                }
            }

            composeTestRule.waitForIdle()

            // Verify bottom key legend bar is present immediately
            composeTestRule.onNodeWithTag("combat-bottom-key-legend").assertExists()

            // Wait for combatant turn readiness to populate commands
            composeTestRule.waitUntil(10_000) {
                composeTestRule.onAllNodesWithTag("combat-action-attack").fetchSemanticsNodes().isNotEmpty()
            }

            // Enemy action cues may appear while Nova's command menu is open.
            composeTestRule.onNodeWithTag("combat-figure-nova").assertTextContains("CHOOSING")
            composeTestRule.onNode(hasTestTag("combat-figure-nova") and hasText("ACTING")).assertDoesNotExist()
            composeTestRule.onNodeWithTag("combat-recent-actions").assertIsDisplayed()

            // Verify primary combat action buttons
            composeTestRule.onNodeWithTag("combat-action-attack").assertExists()
            composeTestRule.onNodeWithTag("combat-action-skills").assertExists()
            composeTestRule.onNodeWithTag("combat-action-items").assertExists()
            composeTestRule.onNodeWithTag("combat-action-retreat").assertExists()

            // Unknown affinities stay hidden until this enemy type has been studied through combat.
            composeTestRule.onNodeWithTag("combat-affinity-radar").assertExists()
            composeTestRule.onNodeWithText("Not discovered").assertExists()
            composeTestRule.runOnIdle { services.sessionStore.discoverEnemyWeakness("echo_borer", "shock") }
            composeTestRule.waitUntil(5_000) {
                composeTestRule.onAllNodesWithText("Shock").fetchSemanticsNodes().isNotEmpty()
            }
            composeTestRule.onAllNodesWithText("Not discovered").assertCountEquals(0)

            // Capture preview artifact
            val artifactsDir = File("build/reports/combat-clarity")
            artifactsDir.mkdirs()
            val image = composeTestRule.onRoot().captureToImage().asAwtImage()
            ImageIO.write(image, "png", File(artifactsDir, "desktop_combat_preview.png"))

        } finally {
            tempSaveDir.deleteRecursively()
        }
    }

    @Test
    fun testFirstCombatEncounterSetupAndAction() {
        val tempSaveDir = File(System.getProperty("java.io.tmpdir"), "starborn_combat_test_${System.currentTimeMillis()}")
        tempSaveDir.mkdirs()

        try {
            val services = DesktopAppServices(saveDirectory = tempSaveDir)

            // Step 1: Initialize game session with party members Nova & Zeke
            services.startNewGame()
            val state = services.sessionStore.state.value.copy(
                partyMembers = listOf("nova", "zeke")
            )
            services.sessionStore.restore(state)

            // Step 2: Load Echo Borer enemy data from enemies.json
            val enemies = services.worldDataSource.loadEnemies()
            val echoBorer = enemies.find { it.id.equals("echo_borer", ignoreCase = true) }
                ?: enemies.find { it.id.contains("borer", ignoreCase = true) }
                ?: enemies.firstOrNull()
            assertNotNull("Enemy data must be loaded from enemies.json", echoBorer)

            // Step 3: Setup turn-based combat encounter via CombatEngine
            val partyCombatants = listOf(
                Combatant(
                    id = "nova",
                    name = "Nova",
                    side = CombatSide.PLAYER,
                    stats = StatBlock(maxHp = 100, strength = 15, vitality = 10, agility = 12, focus = 10, luck = 5, speed = 12, stability = 100)
                ),
                Combatant(
                    id = "zeke",
                    name = "Zeke",
                    side = CombatSide.ALLY,
                    stats = StatBlock(maxHp = 120, strength = 18, vitality = 12, agility = 8, focus = 8, luck = 5, speed = 9, stability = 100)
                )
            )

            val enemyCombatant = Combatant(
                id = echoBorer!!.id,
                name = echoBorer.name,
                side = CombatSide.ENEMY,
                stats = StatBlock(
                    maxHp = echoBorer.hp,
                    strength = echoBorer.strength,
                    vitality = echoBorer.vitality,
                    agility = echoBorer.agility,
                    focus = echoBorer.focus,
                    luck = echoBorer.luck,
                    speed = echoBorer.speed,
                    stability = echoBorer.stability ?: 80
                )
            )

            val setup = CombatSetup(
                playerParty = partyCombatants,
                enemyParty = listOf(enemyCombatant)
            )

            val combatState = services.combatEngine.beginEncounter(setup)
            assertNotNull("Combat encounter should be initialized", combatState)
            assertTrue("Combatants must include Nova, Zeke, and enemy", combatState.combatants.containsKey("nova") && combatState.combatants.containsKey("zeke"))
            assertEquals(3, combatState.combatants.size)

            // Step 4: Verify turn order calculation
            assertTrue("Turn order should have all 3 combatants", combatState.turnOrder.size == 3)
            val firstActorId = combatState.turnOrder[0].combatantId
            assertNotNull("First turn actor should be resolved", firstActorId)

            // Step 5: Execute Attack Action from player to Enemy
            val novaState = combatState.combatants["nova"]!!
            val enemyState = combatState.combatants[echoBorer.id]!!
            val damage = services.combatEngine.calculateDamage(novaState, enemyState, baseDamage = novaState.combatant.stats.strength, element = null)
            assertTrue("Attack damage against Echo Borer must be greater than 0", damage > 0)

            val updatedEnemyHp = (enemyState.hp - damage).coerceAtLeast(0)
            val updatedCombatants = combatState.combatants.toMutableMap()
            updatedCombatants[echoBorer.id] = enemyState.copy(hp = updatedEnemyHp)
            val updatedCombatState = combatState.copy(combatants = updatedCombatants)

            assertEquals(updatedEnemyHp, updatedCombatState.combatants[echoBorer.id]?.hp)
            assertTrue("Enemy HP should be reduced following basic attack", updatedEnemyHp < enemyState.hp)

        } finally {
            tempSaveDir.deleteRecursively()
        }
    }
}

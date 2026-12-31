package com.example.starborn.desktop

import androidx.compose.foundation.layout.*
import com.example.starborn.domain.combat.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAwtImage
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.starborn.desktop.ui.*
import com.example.starborn.feature.combat.viewmodel.CombatController
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestScope
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.nio.file.Files
import javax.imageio.ImageIO

class AuthoredEncounterDesktopTest {
    @get:Rule val compose=createComposeRule()
    @Test fun spawnedAndFallenEnemiesLeaveDesktopSurvivorsInTheirSlots() {
        val dir = Files.createTempDirectory("fixed-reserve-formation").toFile()
        val services = DesktopAppServices(dir, RecordingAudioDriver())
        fun actor(id: String) = CombatantState(Combatant(id, id, CombatSide.ENEMY,
            StatBlock(200, 8, 4, 4, 4, 1, 5)), 200, 100)
        val boss = actor("administrator_boss")
        val drone = actor("aero_drone")
        var state by mutableStateOf(CombatState(emptyList(), 0, mapOf(boss.combatant.id to boss, drone.combatant.id to drone),
            authored = AuthoredEncounterState(formationSlots = mapOf("administrator_boss" to 0, "aero_drone" to 1), formationCapacity = 3)))
        try {
            compose.setContent { DesktopStarbornTheme(services) {
                DesktopBattleFormation(state.combatants.values.toList(), services, Modifier.size(390.dp, 400.dp),
                    true, sprite = { "images/enemies/null_g_drone_combat.png" }, selectedId = null,
                    validTargets = emptySet(), targeting = false, meters = emptyMap(), intents = emptyMap(),
                    feedback = emptyMap(), cues = emptyList(),
                    lungeStyle = com.example.starborn.feature.combat.viewmodel.AttackLungeStyle.MELEE,
                    lungeActor = null, lungeToken = 0, missActor = null, missToken = 0,
                    authoredState = state, enemySize = { if (it == "administrator_boss") "massive" else "medium" }, onSelect = {})
            } }
            fun bounds(id: String) = compose.onNodeWithTag("combat-figure-$id", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            val bossBounds = bounds("administrator_boss")
            val droneBounds = bounds("aero_drone")
            compose.runOnIdle { state = state.copy(combatants = state.combatants + ("reserve1" to actor("reserve1")),
                authored = state.authored.copy(formationSlots = state.authored.formationSlots + ("reserve1" to 2))) }
            compose.waitForIdle()
            val reserveBounds = bounds("reserve1")
            assertEquals(bossBounds, bounds("administrator_boss"))
            assertEquals(droneBounds, bounds("aero_drone"))
            compose.runOnIdle { state = state.copy(combatants = state.combatants + ("aero_drone" to drone.copy(hp = 0))) }
            compose.waitForIdle()
            assertEquals(bossBounds, bounds("administrator_boss"))
            assertEquals(reserveBounds, bounds("reserve1"))
            compose.runOnIdle { state = state.copy(combatants = state.combatants + ("reserve2" to actor("reserve2")),
                authored = state.authored.copy(formationSlots = state.authored.formationSlots + ("reserve2" to 1))) }
            compose.waitForIdle()
            assertEquals(droneBounds, bounds("reserve2"))
            assertEquals(bossBounds, bounds("administrator_boss"))
            assertEquals(reserveBounds, bounds("reserve1"))
        } finally { compose.runOnIdle { services.close() }; dir.deleteRecursively() }
    }
    @Test @OptIn(ExperimentalTestApi::class)
    fun compositeTargetsStayAccessibleAtPortraitAndWideSizes() {
        val dir=Files.createTempDirectory("authored-encounter-desktop").toFile()
        val s=DesktopAppServices(dir,RecordingAudioDriver())
        val ids=listOf("titan_walker_boss","titan_missile_battery","titan_cutting_arm","titan_anchor_cannon","titan_shield_projector")
        var wide by mutableStateOf(false)
        var foreground by mutableStateOf(false)
        try {
            runBlocking {
                s.userSettingsStore.setTutorialsEnabled(false)
                s.userSettingsStore.setScreenshakeDisabled(true)
                s.userSettingsStore.setFlashesDisabled(true)
            }
            assertTrue(compose.runOnIdle { s.startDebugScenario("tut_npc_dialogue") })
            compose.waitUntil(10000) { !s.exploration.uiState.value.isLoading }
            compose.runOnIdle { s.sessionStore.restore(s.sessionStore.state.value.copy(
                worldId="world_4",hubId="hub_8_assembly_line",roomId="foundry_titan_dock",
                partyMembers=listOf("nova","zeke","orion","gh0st"),
                activeQuests=emptySet(),completedQuests=emptySet(),completedEvents=emptySet(),
                completedMilestones=emptySet(),questTasksCompleted=emptyMap())) }
            compose.setContent { DesktopStarbornTheme(s) {
                CompositionLocalProvider(
                    LocalDesktopForeground provides foreground,
                    LocalDensity provides Density(LocalDensity.current.density, fontScale = 1.25f)
                ) {
                    Box(Modifier.size(if(wide) 1024.dp else 390.dp,700.dp)) {
                        DesktopCombatScreen(s,listOf(ids.first()),{},{},{})
                    }
                }
            } }
            val output=File("build/reports/authored-encounters").apply { mkdirs() }
            for(isWide in listOf(false,true)) {
                compose.runOnIdle { wide=isWide };compose.waitForIdle()
                ImageIO.write(compose.onRoot().captureToImage().asAwtImage(),"png",File(output,if(isWide) "titan-wide.png" else "titan-portrait.png"))
                File(output,"bounds-$isWide.txt").writeText(ids.joinToString("\n") { id ->
                    "$id: ${compose.onNodeWithTag("combat-linked-target-$id").fetchSemanticsNode().boundsInRoot}" })
                ids.forEach { compose.onNodeWithTag("combat-linked-target-$it").assertIsDisplayed() }
                val labels=ids.map { compose.onNodeWithTag("combat-linked-target-$it").fetchSemanticsNode().boundsInRoot }
                assertTrue("Target bounds: $labels", labels.all { it.width>=60 && it.height>=32 })
                Thread.sleep(300)
                ImageIO.write(compose.onRoot().captureToImage().asAwtImage(),"png",File(output,if(isWide) "titan-wide.png" else "titan-portrait.png"))
            }
            compose.runOnIdle { foreground = true }
            val attack = compose.onNodeWithTag("combat-action-attack")
            compose.waitUntil(15_000) {
                val button = compose.onAllNodesWithTag("combat-action-attack").fetchSemanticsNodes().singleOrNull()
                button?.config?.contains(androidx.compose.ui.semantics.SemanticsProperties.Disabled) == false
            }
            attack.performMouseInput { click() }
            val selected = compose.onNodeWithTag("combat-selected-target")
            selected.assertIsDisplayed()
            val initial = selected.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.Text]
            repeat(ids.size) { index ->
                if (index > 0) {
                    compose.onRoot().performKeyInput { pressKey(Key.DirectionRight) }
                    assertNotEquals(initial, selected.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.Text])
                }
                val name = compose.onNodeWithTag("combat-enemy-inspection-name").assertIsDisplayed()
                val layout = mutableListOf<TextLayoutResult>()
                name.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layout) }
                assertFalse("Inspection name is clipped: ${layout.single().layoutInput.text}", layout.single().hasVisualOverflow)
            }
            ImageIO.write(compose.onRoot().captureToImage().asAwtImage(), "png", File(output, "titan-targeting-large-text.png"))
            compose.onRoot().performKeyInput { pressKey(Key.Enter) }
            selected.assertDoesNotExist()
        } finally { compose.runOnIdle { s.close() };dir.deleteRecursively() }
    }
    @Test fun warningAndTargetReticleKeepDesktopFormationBoundsFixed() {
        val dir=Files.createTempDirectory("threat-layout").toFile()
        val services=DesktopAppServices(dir,RecordingAudioDriver())
        val stats=StatBlock(200,8,4,4,4,1,5)
        val actors=listOf(Combatant("the_beast","The Source Beast",CombatSide.ENEMY,stats),
            Combatant("nova","Nova",CombatSide.PLAYER,stats),Combatant("zeke","Zeke",CombatSide.PLAYER,stats))
        val base=CombatState(emptyList(),0,actors.associate { it.id to CombatantState(it,200,100) })
        var state by mutableStateOf(base)
        var wide by mutableStateOf(false)
        val preparation=EnemyPreparation("the_beast","the_beast","beast_hunt_claw",listOf("nova"),"Prey marked — hunting lunge")
        var focused=""
        try {
            compose.setContent { DesktopStarbornTheme(services) {
                androidx.compose.foundation.layout.Column(Modifier.size(if(wide) 1024.dp else 390.dp,768.dp)) {
                    DesktopBattleFormation(state.combatants.values.filter { it.combatant.side==CombatSide.ENEMY },services,
                        Modifier.fillMaxWidth().weight(.6f),true,sprite={ "images/enemies/the_beast_combat.png" },
                        selectedId=null,validTargets=emptySet(),targeting=false,meters=emptyMap(),intents=emptyMap(),
                        feedback=emptyMap(),cues=emptyList(),lungeStyle=com.example.starborn.feature.combat.viewmodel.AttackLungeStyle.MELEE,
                        lungeActor=null,lungeToken=0,missActor=null,missToken=0,onSelect={})
                    Box(Modifier.fillMaxWidth().height(24.dp),contentAlignment=Alignment.Center) {
                        if(com.example.starborn.ui.combat.hasAuthoredPreparation(state))
                            com.example.starborn.ui.combat.AuthoredEncounterPanel(state,emptyList(),{focused=it},compact=true,skillName={"Hunting lunge"})
                        else com.example.starborn.ui.combat.AuthoredEncounterStatus(state)
                    }
                    DesktopBattleFormation(state.combatants.values.filter { it.combatant.side==CombatSide.PLAYER },services,
                        Modifier.fillMaxWidth().weight(.4f),false,sprite={ "images/characters/emotes/${it}_cool.png" },
                        selectedId=null,validTargets=emptySet(),targeting=false,meters=emptyMap(),intents=emptyMap(),
                        feedback=emptyMap(),cues=emptyList(),lungeStyle=com.example.starborn.feature.combat.viewmodel.AttackLungeStyle.MELEE,
                        lungeActor=null,lungeToken=0,missActor=null,missToken=0,authoredState=state,onSelect={})
                }
            } }
            for(isWide in listOf(false,true)) {
                compose.runOnIdle { wide=isWide;state=base };compose.waitForIdle()
                val tags=listOf("combat-sprite-the_beast","combat-figure-nova","combat-figure-zeke")
                val bounds=tags.associateWith { compose.onNodeWithTag(it, useUnmergedTree=true).fetchSemanticsNode().boundsInRoot }
                for(authored in listOf(base.authored.copy(preparations=mapOf("the_beast" to preparation)),
                    base.authored.copy(phases=mapOf("the_beast" to "Frenzy — two strikes, then overextension")),base.authored)) {
                    compose.runOnIdle { state=base.copy(authored=authored) };compose.waitForIdle()
                    tags.forEach { assertEquals("$it must stay fixed, wide=$isWide",bounds.getValue(it),compose.onNodeWithTag(it, useUnmergedTree=true).fetchSemanticsNode().boundsInRoot) }
                    if(authored.preparations.isNotEmpty()) {
                        compose.onNodeWithTag("combat-threat-target-nova", useUnmergedTree=true).assertExists()
                        compose.onNodeWithTag("combat-threat-target-zeke", useUnmergedTree=true).assertDoesNotExist()
                        compose.onNodeWithTag("combat-preparation-the_beast").performClick()
                        assertEquals("the_beast",focused)
                    } else compose.onNodeWithTag("combat-threat-target-nova", useUnmergedTree=true).assertDoesNotExist()
                }
            }
        } finally { compose.runOnIdle { services.close() };dir.deleteRecursively() }
    }

    @Test fun wardenPartnershipOutcomesAndOpenDrawerStayLegibleWithoutDamageNumbers() {
        val dir = Files.createTempDirectory("warden-partnership-desktop").toFile()
        val services = DesktopAppServices(dir, RecordingAudioDriver())
        val output = File("build/reports/authored-encounters").apply { mkdirs() }
        try {
            runBlocking {
                services.userSettingsStore.setTutorialsEnabled(false)
                services.userSettingsStore.setScreenshakeDisabled(false)
                services.userSettingsStore.setFlashesDisabled(false)
                services.userSettingsStore.setShowDamageNumbers(false)
            }
            val stats = StatBlock(685, 24, 12, 4, 10, 4, 21, stability = 150)
            val heroStats = StatBlock(150, 14, 10, 8, 12, 5, 21, stability = 100)
            val wardenCombatant = Combatant("the_iron_warden", "The Iron Warden", CombatSide.ENEMY, stats, ResistanceProfile(shock = -100))
            val novaCombatant = Combatant("nova", "Nova", CombatSide.PLAYER, heroStats)
            val zekeCombatant = Combatant("zeke", "Zeke", CombatSide.PLAYER, heroStats)
            val lock = EnemyPreparation("the_iron_warden", "the_iron_warden", "triple_burst", listOf("nova"), "Burst lock-on", shieldLock = true)
            val baseWarden = CombatantState(wardenCombatant, 685, 150, statusEffects = listOf(StatusEffect("shield", 3, 1, "the_iron_warden")))
            val baseNova = CombatantState(novaCombatant, 150, 100)
            val baseZeke = CombatantState(zekeCombatant, 168, 100)
            val baseState = CombatState(
                turnOrder = listOf(TurnSlot("the_iron_warden", 0), TurnSlot("nova", 1), TurnSlot("zeke", 2)),
                activeTurnIndex = 1,
                combatants = mapOf("the_iron_warden" to baseWarden, "nova" to baseNova, "zeke" to baseZeke),
                authored = AuthoredEncounterState(preparations = mapOf("the_iron_warden" to lock))
            )
            var state by mutableStateOf(baseState)
            var cues by mutableStateOf<List<DesktopCombatCue>>(emptyList())
            compose.setContent {
                DesktopStarbornTheme(services) {
                    Column(Modifier.size(460.dp, 768.dp).padding(12.dp)) {
                        DesktopBattleFormation(
                            members = listOf(state.combatants.getValue("the_iron_warden")),
                            services = services,
                            modifier = Modifier.fillMaxWidth().weight(0.56f),
                            enemySide = true,
                            sprite = { "images/enemies/the_iron_warden_combat.png" },
                            selectedId = "the_iron_warden",
                            validTargets = emptySet(),
                            targeting = false,
                            meters = mapOf("the_iron_warden" to 0.20f),
                            intents = emptyMap(),
                            feedback = emptyMap(),
                            cues = cues,
                            lungeStyle = com.example.starborn.feature.combat.viewmodel.AttackLungeStyle.MELEE,
                            lungeActor = null,
                            lungeToken = 0,
                            missActor = null,
                            missToken = 0,
                            authoredState = state,
                            enemySize = { "large" },
                            onSelect = {}
                        )
                        Box(Modifier.fillMaxWidth().height(56.dp), contentAlignment = Alignment.Center) {
                            if (com.example.starborn.ui.combat.hasAuthoredPreparation(state)) {
                                com.example.starborn.ui.combat.AuthoredEncounterPanel(
                                    state = state,
                                    enemies = emptyList(),
                                    onTarget = {},
                                    compact = true,
                                    skillName = { if (it == "triple_burst") "Triple Burst" else it }
                                )
                            }
                        }
                        DesktopBattleFormation(
                            members = listOf(state.combatants.getValue("nova"), state.combatants.getValue("zeke")),
                            services = services,
                            modifier = Modifier.fillMaxWidth().weight(0.44f),
                            enemySide = false,
                            sprite = { "images/characters/emotes/${it}_confident.png" },
                            selectedId = "nova",
                            validTargets = emptySet(),
                            targeting = false,
                            meters = mapOf("nova" to 1f, "zeke" to 1f),
                            intents = emptyMap(),
                            feedback = emptyMap(),
                            cues = cues,
                            lungeStyle = com.example.starborn.feature.combat.viewmodel.AttackLungeStyle.MELEE,
                            lungeActor = null,
                            lungeToken = 0,
                            missActor = null,
                            missToken = 0,
                            authoredState = state,
                            onSelect = {}
                        )
                    }
                }
            }
            compose.waitForIdle()

            // 1. Zeke holds seam open ("Nova! I've got it!")
            val seamWarden = baseWarden.copy(
                hp = 640,
                statusEffects = baseWarden.statusEffects + StatusEffect("weak", 2, 1, "zeke") +
                    StatusEffect(com.example.starborn.domain.leveling.CrewBuildPrototype.OPENING_STATUS, 2, 1, "zeke")
            )
            val handoff = CombatLogEntry.PassiveTriggered(1, "zeke", WardenLockOn.HOLD, "“Nova! I’ve got it!”")
            compose.runOnIdle {
                state = baseState.copy(combatants = baseState.combatants + ("the_iron_warden" to seamWarden),
                    log = listOf(handoff))
            }
            compose.waitUntil(5000) {
                compose.onAllNodesWithTag("warden-hold-art", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithTag("warden-hold-art", useUnmergedTree = true).assertIsDisplayed()
            compose.waitForIdle()
            compose.onNodeWithTag("warden-field-seam", useUnmergedTree = true).assertIsDisplayed()
            compose.onNodeWithText("SEAM HELD OPEN", useUnmergedTree = true).assertIsDisplayed()
            compose.onNodeWithText("“Nova! I’ve got it!”", substring = true, useUnmergedTree = true).assertIsDisplayed()
            ImageIO.write(compose.onRoot().captureToImage().asAwtImage(), "png", File(output, "warden-desktop-1-seam-held.png"))

            compose.runOnIdle { state = state.copy(log = listOf(handoff, handoff)) }
            compose.onNodeWithTag("warden-hold-art", useUnmergedTree = true).assertDoesNotExist()

            // 2. Zeke -> Nova Vent discharge (Triple Burst stops, Warden exposed, target reticle gone)
            val ventWarden = baseWarden.copy(
                hp = 590,
                statusEffects = baseWarden.statusEffects + StatusEffect("exposed", 1, 1, "nova")
            )
            val ventLog = listOf(
                CombatLogEntry.TurnSkipped(1, "the_iron_warden", "Burst lock-on interrupted"),
                CombatLogEntry.PassiveTriggered(1, "nova", WardenLockOn.VENT, "Burst stopped · Warden exposed")
            )
            compose.runOnIdle {
                state = baseState.copy(
                    combatants = baseState.combatants + ("the_iron_warden" to ventWarden),
                    authored = AuthoredEncounterState(recovery = setOf("the_iron_warden")),
                    log = ventLog
                )
            }
            compose.waitForIdle()
            compose.onNodeWithTag("warden-field-vent", useUnmergedTree = true).assertIsDisplayed()
            compose.onNodeWithText("VENTS DISCHARGED · EXPOSED", useUnmergedTree = true).assertIsDisplayed()
            compose.onNodeWithTag("combat-threat-target-nova", useUnmergedTree = true).assertDoesNotExist()
            ImageIO.write(compose.onRoot().captureToImage().asAwtImage(), "png", File(output, "warden-desktop-2-vent-exposed.png"))

            // 3. Nova -> Zeke Wedge -> Shield Gap Open
            val wedgeWarden = baseWarden.copy(
                hp = 590,
                statusEffects = baseWarden.statusEffects + StatusEffect("weak", 2, 1, "zeke")
            )
            compose.runOnIdle {
                state = baseState.copy(
                    combatants = baseState.combatants + ("the_iron_warden" to wedgeWarden),
                    authored = AuthoredEncounterState(preparations = mapOf("the_iron_warden" to lock), wedgedShield = "the_iron_warden")
                )
            }
            compose.waitForIdle()
            compose.onNodeWithTag("warden-field-wedge", useUnmergedTree = true).assertIsDisplayed()
            compose.onNodeWithText("SHIELD WEDGED · WEAKER BURST", useUnmergedTree = true).assertIsDisplayed()
            ImageIO.write(compose.onRoot().captureToImage().asAwtImage(), "png", File(output, "warden-desktop-3a-shield-wedged.png"))

            compose.runOnIdle {
                state = state.copy(
                    authored = AuthoredEncounterState(wedgedShield = "the_iron_warden"),
                    log = listOf(CombatLogEntry.PassiveTriggered(1, "nova", WardenLockOn.GAP, "Next hit bypasses shield"))
                )
            }
            compose.waitForIdle()
            compose.onNodeWithTag("warden-field-gap", useUnmergedTree = true).assertIsDisplayed()
            compose.onNodeWithText("SHIELD GAP OPEN", useUnmergedTree = true).assertIsDisplayed()
            ImageIO.write(compose.onRoot().captureToImage().asAwtImage(), "png", File(output, "warden-desktop-3b-shield-gap.png"))

            // 4. Target Defends with damage numbers hidden: shield deflection + GUARDED callout visible, numeric "18" hidden!
            val guardedNova = baseNova.copy(hp = 132, statusEffects = listOf(StatusEffect("guard", 1, 1, "nova")))
            compose.mainClock.autoAdvance = false
            compose.runOnIdle {
                state = baseState.copy(
                    combatants = baseState.combatants + ("nova" to guardedNova),
                    authored = AuthoredEncounterState()
                )
                cues = listOf(
                    DesktopCombatCue(
                        token = 99L,
                        targetId = "nova",
                        label = "-18 GUARDED / PHYSICAL",
                        color = Color(0xFFA3E1FF),
                        amount = 18,
                        guardDamagePrevented = 34,
                        isTripleBurst = true,
                        element = "physical"
                    )
                )
            }
            compose.mainClock.advanceTimeBy(180)
            compose.onNodeWithTag("combat-defended-shield-nova", useUnmergedTree = true).assertExists()
            compose.onNodeWithText("GUARDED", useUnmergedTree = true).assertIsDisplayed()
            compose.onNodeWithText("18", useUnmergedTree = true).assertDoesNotExist()
            ImageIO.write(compose.onRoot().captureToImage().asAwtImage(), "png", File(output, "warden-desktop-4-guarded-no-numbers.png"))
            // Identical attack without Guard must read as a hit with floating numbers off.
            compose.runOnIdle {
                state = state.copy(combatants = state.combatants + ("nova" to baseNova.copy(hp = 98)))
                cues = listOf(DesktopCombatCue(
                    token = 100L, targetId = "nova", label = "-52 PHYSICAL",
                    color = Color(0xFFFF9679), amount = 52, element = "physical", isTripleBurst = true
                ))
            }
            compose.mainClock.advanceTimeBy(180)
            compose.onNodeWithText("BURST HIT", useUnmergedTree = true).assertIsDisplayed()
            compose.onNodeWithText("GUARDED", useUnmergedTree = true).assertDoesNotExist()
            compose.onNodeWithText("52", useUnmergedTree = true).assertDoesNotExist()
            ImageIO.write(compose.onRoot().captureToImage().asAwtImage(), "png", File(output, "warden-desktop-4b-burst-hit.png"))
            compose.mainClock.autoAdvance = true

            // 5. Stability Break interrupts Triple Burst
            val brokenWarden = baseWarden.copy(hp = 540, stability = 0, breakTurns = 1)
            compose.runOnIdle {
                cues = emptyList()
                state = baseState.copy(
                    combatants = baseState.combatants + ("the_iron_warden" to brokenWarden),
                    authored = AuthoredEncounterState(recovery = setOf("the_iron_warden"))
                )
            }
            compose.waitForIdle()
            compose.onNodeWithTag("combat-broken-field-the_iron_warden", useUnmergedTree = true).assertExists()
            compose.onNodeWithText("STABILITY BROKEN", useUnmergedTree = true).assertIsDisplayed()
            compose.onNodeWithTag("combat-threat-target-nova", useUnmergedTree = true).assertDoesNotExist()
            ImageIO.write(compose.onRoot().captureToImage().asAwtImage(), "png", File(output, "warden-desktop-5-stability-break.png"))
        } finally {
            compose.runOnIdle { services.close() }
            dir.deleteRecursively()
        }
    }

    @Test @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun desktopWaitsForLateZekeWithinTheFirstLockGrace() {
        val dir = Files.createTempDirectory("warden-late-partner").toFile()
        val services = DesktopAppServices(dir, RecordingAudioDriver())
        try {
            assertTrue(compose.runOnIdle { services.startDebugScenario("tut_npc_dialogue") })
            compose.waitUntil(10_000) { !services.exploration.uiState.value.isLoading }
            val scope = TestScope()
            val clock = scope.testScheduler
            val rolls = object : CombatRandom by SeededCombatRandom(1) {
                var first = true
                override fun nextDouble(from: Double, until: Double): Double {
                    if (from == 0.4 && until == 0.8 && first) {
                        first = false
                        return 0.7999
                    }
                    return from
                }
            }
            services.sessionStore.restore(services.sessionStore.state.value.copy(
                worldId = "world_1", hubId = "hub_2_logistics", roomId = "launch_bay",
                partyMembers = listOf("nova", "zeke"), partyMemberLevels = mapOf("nova" to 4, "zeke" to 4),
                equippedWeapons = mapOf("nova" to "mining_pistol", "zeke" to "zeke_shock_fists"),
                partyMemberHp = mapOf("nova" to 150, "zeke" to 168),
                completedMilestones = setOf("ms_w1_zeke_recruited")
            ))
            val boss = "the_iron_warden"
            val runtime = with(services) {
                CombatController(worldDataSource, combatEngine, statusRegistry, sessionStore, inventoryService,
                    itemRepository, levelingManager, progressionData, audioRouter, themeRepository, environmentThemeManager,
                    encounterCoordinator, listOf(boss), tutorialsEnabled = false, parentScope = scope,
                    elapsedRealtime = { clock.currentTime }, random = rolls)
            }
            try {
                var firstReadyTick = -1
                for (tick in 1..180) {
                    clock.advanceTimeBy(50)
                    if (runtime.buildHint.value != null) runtime.dismissBuildHint()
                    val meters = runtime.atbMeters.value
                    if (meters["nova"] != 1f || !WardenLockOn.active(runtime.combatState!!, boss)) continue
                    if (firstReadyTick < 0) firstReadyTick = tick
                    assertEquals(0.20f, meters.getValue(boss), 0.001f)
                    if (meters["zeke"] == 1f) {
                        assertFalse(runtime.isWaitingForProtectedPairReady())
                        assertTrue("Late partner should fill within three seconds", tick - firstReadyTick in 1..60)
                        return
                    }
                    assertTrue("Nova's menu would freeze Zeke at $meters on tick $tick", runtime.isWaitingForProtectedPairReady())
                }
                fail("Both partners must be available during the first lock")
            } finally { runtime.close() }
        } finally { services.close(); dir.deleteRecursively() }
    }

    @Test @OptIn(ExperimentalTestApi::class)
    fun wardenOpenAbilitiesDrawerAndProtectedOpeningPairStayReadyOnDesktop() {
        val dir = Files.createTempDirectory("warden-open-drawer-desktop").toFile()
        val services = DesktopAppServices(dir, RecordingAudioDriver())
        val output = File("build/reports/authored-encounters").apply { mkdirs() }
        var wide by mutableStateOf(true)
        try {
            runBlocking {
                services.userSettingsStore.setTutorialsEnabled(false)
                services.userSettingsStore.setScreenshakeDisabled(true)
                services.userSettingsStore.setFlashesDisabled(true)
            }
            assertTrue(compose.runOnIdle { services.startDebugScenario("tut_npc_dialogue") })
            compose.waitUntil(10_000) { !services.exploration.uiState.value.isLoading }
            compose.runOnIdle {
                services.sessionStore.restore(
                    services.sessionStore.state.value.copy(
                        worldId = "world_1",
                        hubId = "hub_2_logistics",
                        roomId = "launch_bay",
                        partyMembers = listOf("nova", "zeke"),
                        partyMemberLevels = mapOf("nova" to 4, "zeke" to 4),
                        partyMemberHp = mapOf("nova" to 150, "zeke" to 168),
                        unlockedSkills = setOf("nova_arc_tether", "nova_hydraulic_kick", "zeke_shatter_blow"),
                        equippedWeapons = mapOf("nova" to "mining_pistol", "zeke" to "zeke_shock_fists"),
                        completedMilestones = setOf("ms_w1_zeke_recruited", "ms_w1_warden_vent_intel")
                    )
                )
            }
            compose.setContent {
                DesktopStarbornTheme(services) {
                    CompositionLocalProvider(LocalDesktopForeground provides true) {
                        Box(Modifier.size(if (wide) 1024.dp else 390.dp, 720.dp)) {
                            DesktopCombatScreen(services, listOf("the_iron_warden"), {}, {}, {})
                        }
                    }
                }
            }
            compose.waitUntil(30_000) {
                val attack = compose.onAllNodesWithTag("combat-action-attack").fetchSemanticsNodes().singleOrNull()
                attack?.config?.contains(androidx.compose.ui.semantics.SemanticsProperties.Disabled) == false
            }
            compose.onNodeWithTag("combat-action-attack").performClick()
            compose.onRoot().performKeyInput { pressKey(Key.Enter) }
            // Wait until the protected opening lock-on appears AND the pair is ready to act
            compose.waitUntil(30_000) {
                val skillsBtn = compose.onAllNodesWithTag("combat-action-skills").fetchSemanticsNodes().singleOrNull()
                val lockVisible = compose.onAllNodesWithTag("combat-preparation-the_iron_warden").fetchSemanticsNodes().isNotEmpty()
                lockVisible && skillsBtn?.config?.contains(androidx.compose.ui.semantics.SemanticsProperties.Disabled) == false
            }
            // Open Abilities drawer in wide mode and verify target warning + tactical lock-on hint + Warden sprite all remain visible
            compose.onNodeWithTag("combat-action-skills").performClick()
            compose.waitForIdle()
            compose.onNodeWithTag("combat-sprite-the_iron_warden", useUnmergedTree = true).assertIsDisplayed()
            compose.onAllNodesWithText("Triple Burst", substring = true, useUnmergedTree = true).onFirst().assertIsDisplayed()
            compose.onNodeWithText("Marks shield so Zeke can wedge a gap through", useUnmergedTree = true).assertIsDisplayed()
            ImageIO.write(compose.onRoot().captureToImage().asAwtImage(), "png", File(output, "warden-desktop-drawer-wide.png"))

            // Switch to Zeke via his ready roster card during the protected opening window (proves Zeke ALSO reached 1.0f ready!)
            compose.onNodeWithText("Back").performClick()
            compose.waitForIdle()
            val zeke = compose.onNodeWithTag("combat-party-card-zeke")
            zeke.performScrollTo().assertIsDisplayed().assertIsEnabled()
            // Invoke the card directly so an animated scroll cannot redirect the mouse click.
            zeke.performSemanticsAction(SemanticsActions.OnClick)
            zeke.assertIsNotEnabled()
            compose.onNodeWithTag("combat-party-card-nova").assertIsEnabled()
            compose.onNodeWithTag("combat-action-skills").performClick()
            compose.waitForIdle()
            compose.onNodeWithText("Holds seam open so Nova can stop Triple Burst", useUnmergedTree = true).assertIsDisplayed()

            // Switch to narrow/portrait layout with Abilities drawer open and verify threat summary stays visible inside the drawer
            compose.runOnIdle { wide = false }
            compose.waitForIdle()
            compose.onAllNodesWithText("Triple Burst", substring = true, useUnmergedTree = true).onFirst().assertIsDisplayed()
            ImageIO.write(compose.onRoot().captureToImage().asAwtImage(), "png", File(output, "warden-desktop-drawer-compact.png"))
        } finally {
            compose.runOnIdle { services.close() }
            dir.deleteRecursively()
        }
    }

}

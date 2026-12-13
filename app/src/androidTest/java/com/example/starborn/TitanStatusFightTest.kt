package com.example.starborn

import android.content.Context
import android.graphics.Bitmap
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.viewModelScope
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.example.starborn.di.AppServices
import com.example.starborn.domain.combat.ActiveBuff
import com.example.starborn.domain.combat.CombatLogEntry
import com.example.starborn.domain.combat.CombatState
import com.example.starborn.domain.combat.CombatAction
import com.example.starborn.domain.combat.CombatActionProcessor
import com.example.starborn.domain.combat.CombatRandom
import com.example.starborn.domain.combat.CombatReward
import com.example.starborn.domain.combat.StatusEffect
import com.example.starborn.domain.leveling.CrewBuildPrototype
import com.example.starborn.domain.model.BuffEffect
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.feature.combat.ui.CombatScreen
import com.example.starborn.feature.combat.viewmodel.CombatController
import com.example.starborn.feature.combat.viewmodel.CombatFxEvent
import com.example.starborn.feature.combat.viewmodel.CombatViewModel
import com.example.starborn.feature.combat.viewmodel.CombatViewModelFactory
import com.example.starborn.ui.theme.StarbornTheme
import kotlinx.coroutines.cancel
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

class TitanStatusFightTest {
    @get:Rule val compose = createComposeRule()

    @Test fun overlappingStatusesLeaveTheWarningClearAndExpireDuringLiveTurns() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = ApplicationProvider.getApplicationContext<Context>()
        lateinit var services: AppServices
        lateinit var vm: CombatViewModel
        var showBattle by mutableStateOf(false)
        var paused by mutableStateOf(true)
        val boss = "titan_walker_boss"
        val anchor = "titan_anchor_cannon"
        val projector = "titan_shield_projector"
        val battery = "titan_missile_battery"
        val crew = "nova"
        val effects = listOf(
            crew to "shield", crew to "meltdown", anchor to "freeze", projector to "short",
            battery to "brittle", projector to "radiators_exposed", "zeke" to "regen", "orion" to "exposed"
        )
        val folder = File(context.getExternalFilesDir(null), "titan-live-status").apply { mkdirs() }
        instrumentation.runOnMainSync {
            services = AppServices(IsolatedProgressionContext(context), true)
            assertTrue(services.debugScenarioError, services.startDebugScenario("boss_titan_walker"))
            vm = CombatViewModelFactory(services, listOf(boss), false).create(CombatViewModel::class.java)
        }
        compose.setContent {
            StarbornTheme {
                if (showBattle) {
                    CombatScreen(
                        rememberNavController(), vm, services.audioCuePlayer,
                        suppressFlashes = false, suppressScreenshake = true, highContrastMode = false,
                        largeTouchTargets = false, showCombatActionText = true, overlayPaused = paused
                    )
                }
            }
        }
        fun mark(id: String, status: String): SemanticsNodeInteraction {
            val effect = if (status == "radiators_exposed") "exposed" else status
            return compose.onNodeWithTag("condition-art-$id-$effect", useUnmergedTree = true)
        }
        fun capture(name: String) {
            val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
            File(folder, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
        }
        try {
            compose.waitUntil(20_000) { vm.combatState?.authored?.preparations?.containsKey(boss) == true }
            var logStart = 0
            val update = CombatController::class.java.getDeclaredMethod("updateState", Function1::class.java)
                .apply { isAccessible = true }
            fun updateCombat(transform: (CombatState) -> CombatState) {
                update.invoke(vm.runtime, transform)
            }
            compose.runOnIdle {
                vm.runtime.setBackgroundPaused(true)
                val encounter = requireNotNull(vm.combatState)
                logStart = encounter.log.size
                // Set up a repeatable overlap through the gameplay engine, then let the real ATB turns expire it.
                val seed: (CombatState) -> CombatState = { state ->
                    val zeke = state.combatants.getValue("zeke")
                    val wounded = state.copy(combatants = state.combatants + ("zeke" to zeke.copy(hp = zeke.hp / 2)))
                    effects.fold(wounded) { current, (target, status) ->
                        val duration = when (status) {
                            "meltdown" -> 3
                            "regen" -> 2
                            else -> 1
                        }
                        services.combatEngine.applyStatus(current, target, status, duration)
                    }
                }
                updateCombat(seed)
                showBattle = true
            }
            val warning = compose.onNodeWithTag("combat-preparation-$boss").assertIsDisplayed()
            compose.onNodeWithText("Stop the source: Missile Battery", useUnmergedTree = true).assertIsDisplayed()
            val warningBounds = warning.fetchSemanticsNode().boundsInRoot
            for ((target, effect) in effects) {
                val art = mark(target, effect).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                assertFalse("The warning overlaps $target's $effect artwork", warningBounds.overlaps(art))
            }
            val initialAnchors = effects.associateWith { (target, effect) ->
                mark(target, effect).fetchSemanticsNode().boundsInRoot
            }
            android.os.SystemClock.sleep(500)
            for ((target, effect) in effects) {
                assertEquals("Idle motion must not move $target's $effect artwork",
                    initialAnchors.getValue(target to effect),
                    mark(target, effect).fetchSemanticsNode().boundsInRoot)
            }
            capture("01-overlap-and-warning")

            fun expired(state: CombatState, target: String, status: String) = state.log.drop(logStart)
                .filterIsInstance<CombatLogEntry.StatusExpired>()
                .any { it.targetId == target && it.statusId == status }
            instrumentation.runOnMainSync { paused = false }
            android.os.SystemClock.sleep(100)
            instrumentation.runOnMainSync { vm.runtime.setBackgroundPaused(false) }
            fun actIfReady() {
                instrumentation.runOnMainSync {
                    val next = listOf("nova", "zeke", "orion", "gh0st").firstOrNull { id ->
                        vm.combatState?.combatants?.get(id)?.isAlive == true &&
                            (vm.atbMeters.value[id] ?: 0f) >= .999f
                    }
                    if (vm.awaitingAction.value == null && next != null) vm.selectReadyPlayer(next)
                    if (vm.awaitingAction.value != null) vm.playerAttack(boss)
                }
            }
            compose.waitUntil(35_000) {
                val state = requireNotNull(vm.combatState)
                check(state.outcome == null) { "The fight ended before the status checks finished" }
                if (expired(state, crew, "shield")) {
                    true
                } else {
                    actIfReady()
                    false
                }
            }
            instrumentation.runOnMainSync { paused = true; vm.runtime.setBackgroundPaused(true) }
            mark(crew, "shield").assertDoesNotExist()
            mark(crew, "meltdown").assertIsDisplayed()
            capture("02-shield-expired")

            instrumentation.runOnMainSync { paused = false }
            android.os.SystemClock.sleep(100)
            instrumentation.runOnMainSync { vm.runtime.setBackgroundPaused(false) }
            compose.waitUntil(55_000) {
                val state = requireNotNull(vm.combatState)
                check(state.outcome == null) { "The fight ended before the status checks finished" }
                if (effects.all { (target, status) -> expired(state, target, status) }) {
                    true
                } else {
                    actIfReady()
                    false
                }
            }
            instrumentation.runOnMainSync { paused = true; vm.runtime.setBackgroundPaused(true) }
            for ((target, effect) in effects) mark(target, effect).assertDoesNotExist()
            val state = requireNotNull(vm.combatState)
            val log = state.log.drop(logStart)
            val burnTicks = log.filterIsInstance<CombatLogEntry.Damage>()
                .filter { it.sourceId == "status_meltdown" && it.targetId == crew }
            assertEquals("Meltdown deals damage on each of its three turns", 3, burnTicks.size)
            assertEquals("Regen restores HP on both of Zeke's turns", 2,
                log.filterIsInstance<CombatLogEntry.Heal>()
                    .count { it.sourceId == "status_regen" && it.targetId == "zeke" && it.amount > 0 })
            assertTrue("Titan used its real attacks",
                log.filterIsInstance<CombatLogEntry.Damage>().any { it.sourceId == boss })
            assertTrue(effects.all { (id, status) ->
                state.combatants.getValue(id).isAlive &&
                    state.combatants.getValue(id).statusEffects.none { it.id == status }
            })
            capture("03-all-expired")
            File(folder, "turns.txt").writeText(log.joinToString("\n"))

            val shatterBlowId = "zeke_shatter_blow"
            val session = GameSessionState(progressionPrototypeVersion = 1)
            val shatterBlow = services.worldDataSource.loadSkills(1).first { it.id == shatterBlowId }
                .let { CrewBuildPrototype.tune(it, session) }
            val processor = CombatActionProcessor(
                services.combatEngine, services.statusRegistry, { shatterBlow.takeIf { skill -> skill.id == it } },
                forcePhysicalHit = { _, _ -> true },
                random = object : CombatRandom {
                    override fun nextDouble(from: Double, until: Double) = 7.5.coerceIn(from, until - .0001)
                    override fun nextInt(from: Int, until: Int) = from
                },
                explicitStatusSkillIds = setOf(shatterBlowId),
                prototypeMode = true
            )
            var paidOff by mutableStateOf(false)
            compose.runOnIdle {
                vm.viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
                    vm.fxEvents.filterIsInstance<CombatFxEvent.Impact>().first {
                        it.usedCrewOpening && it.sourceId == crew && it.targetId == battery
                    }
                    paidOff = true
                }
                updateCombat { current ->
                    val zeke = current.combatants.getValue("zeke")
                    val skilled = zeke.copy(combatant = zeke.combatant.copy(talents = zeke.combatant.talents + CrewBuildPrototype.OPENING))
                    processor.execute(
                        current.copy(combatants = current.combatants + ("zeke" to skilled)),
                        CombatAction.SkillUse("zeke", shatterBlowId, listOf(battery))
                    ) { CombatReward() }
                }
            }
            fun openingTag(tag: String) = compose.onNodeWithTag("opening-$tag", useUnmergedTree = true)
            openingTag("target-$battery").assertIsDisplayed()
            openingTag("target-$anchor").assertDoesNotExist()
            openingTag("ally-$crew").assertIsDisplayed()
            openingTag("ally-zeke").assertDoesNotExist()
            capture("04-crew-opening")
            compose.mainClock.autoAdvance = false
            instrumentation.runOnMainSync {
                updateCombat { processor.execute(it, CombatAction.BasicAttack(crew, battery)) { CombatReward() } }
            }
            compose.waitUntil(5_000) { paidOff }
            compose.mainClock.advanceTimeByFrame()
            openingTag("target-$battery").assertDoesNotExist()
            openingTag("ally-$crew").assertDoesNotExist()
            val reduceMotion = Settings.Global.getFloat(
                context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f
            ) == 0f
            if (reduceMotion) {
                openingTag("follow-up-$battery").assertDoesNotExist()
            } else {
                openingTag("follow-up-$battery").assertIsDisplayed()
            }
            compose.mainClock.advanceTimeBy(400)
            openingTag("follow-up-$battery").assertDoesNotExist()
            compose.mainClock.autoAdvance = true
            val denial = listOf(crew to "stun", battery to "stagger", "zeke" to "jammed", anchor to "silence")
            compose.runOnIdle {
                updateCombat { current ->
                    denial.fold(current) { next, (target, status) ->
                        services.combatEngine.applyStatus(next, target, status, 1)
                    }
                }
            }
            // This later phase can land between warnings. The opening phase always checks a live warning.
            val activeWarning = if (warning.isDisplayed()) warning.fetchSemanticsNode().boundsInRoot else null
            for ((target, status) in denial) {
                val effect = when (status) {
                    "stagger" -> "stun"
                    "jammed" -> "silence"
                    else -> status
                }
                val bounds = mark(target, effect).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                assertFalse("The warning overlaps $effect on $target", activeWarning?.overlaps(bounds) == true)
            }
            capture("05-action-denial")
            compose.runOnIdle {
                updateCombat { current ->
                    denial.fold(current) { next, (target, _) -> services.combatEngine.tickEndOfTurn(next, target) }
                }
            }
            for ((target, status) in denial) {
                val effect = when (status) {
                    "stagger" -> "stun"
                    "jammed" -> "silence"
                    else -> status
                }
                mark(target, effect).assertDoesNotExist()
            }

            val protection = listOf(crew to "guard", "zeke" to "braced", battery to "invulnerable", anchor to "ring_guard")
            fun applyProtection(state: CombatState) = protection.fold(state) { next, (target, status) ->
                services.combatEngine.applyStatus(next, target, status, 1)
            }
            compose.runOnIdle { updateCombat(::applyProtection) }
            val protectionWarning = if (warning.isDisplayed()) warning.fetchSemanticsNode().boundsInRoot else null
            for ((target, status) in protection) {
                val effect = if (status == "ring_guard") "mirror_guard" else status
                val bounds = mark(target, effect).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                assertFalse("The warning overlaps $effect on $target", protectionWarning?.overlaps(bounds) == true)
            }
            capture("06-protection")
            compose.runOnIdle {
                updateCombat { current ->
                    protection.fold(current) { next, (target, _) -> services.combatEngine.tickEndOfTurn(next, target) }
                }
            }
            for ((target, status) in protection) {
                mark(target, if (status == "ring_guard") "mirror_guard" else status).assertDoesNotExist()
            }

            val damageRecovery = listOf(
                crew to "erosion", crew to "shield", "zeke" to "bleed", "zeke" to CrewBuildPrototype.AFTERCARE_STATUS,
                anchor to "corrosion", battery to "bleed"
            )
            var damageLogStart = 0
            compose.runOnIdle {
                damageLogStart = requireNotNull(vm.combatState).log.size
                updateCombat { current ->
                    val zeke = current.combatants.getValue("zeke")
                    val wounded = current.copy(combatants = current.combatants + ("zeke" to zeke.copy(hp = (zeke.hp / 2).coerceAtLeast(1))))
                    damageRecovery.fold(wounded) { next, (target, status) ->
                        if (status == CrewBuildPrototype.AFTERCARE_STATUS) {
                            val actor = next.combatants.getValue(target)
                            next.copy(combatants = next.combatants + (target to actor.copy(
                                statusEffects = actor.statusEffects + StatusEffect(status, remainingTurns = 1, potency = 10)
                            )))
                        } else {
                            services.combatEngine.applyStatus(next, target, status, 1)
                        }
                    }
                }
            }
            val damageWarning = if (warning.isDisplayed()) warning.fetchSemanticsNode().boundsInRoot else null
            for ((target, status) in damageRecovery) {
                val effect = when (status) {
                    CrewBuildPrototype.AFTERCARE_STATUS -> "aftercare"
                    "corrosion" -> "erosion"
                    else -> status
                }
                val bounds = mark(target, effect).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                assertFalse("The warning overlaps $effect on $target", damageWarning?.overlaps(bounds) == true)
            }
            capture("07-damage-recovery")
            compose.runOnIdle {
                updateCombat { current ->
                    damageRecovery.map { it.first }.distinct().fold(current) { next, target ->
                        services.combatEngine.tickEndOfTurn(next, target)
                    }
                }
            }
            for ((target, status) in damageRecovery) {
                val effect = when (status) {
                    CrewBuildPrototype.AFTERCARE_STATUS -> "aftercare"
                    "corrosion" -> "erosion"
                    else -> status
                }
                mark(target, effect).assertDoesNotExist()
            }
            val damageLog = requireNotNull(vm.combatState).log.drop(damageLogStart)
            assertTrue("Erosion ticked on Nova", damageLog.filterIsInstance<CombatLogEntry.Damage>()
                .any { it.targetId == crew && it.sourceId == "status_erosion" && it.amount > 0 })
            assertTrue("Erosion ticked on Anchor Cannon", damageLog.filterIsInstance<CombatLogEntry.Damage>()
                .any { it.targetId == anchor && it.sourceId == "status_erosion" && it.amount > 0 })
            assertTrue("Bleeding ticked on Missile Battery", damageLog.filterIsInstance<CombatLogEntry.Damage>()
                .any { it.targetId == battery && it.sourceId == "status_bleed" && it.amount > 0 })
            assertTrue("Aftercare healed Zeke", damageLog.filterIsInstance<CombatLogEntry.Heal>()
                .any { it.targetId == "zeke" && it.sourceId == "status_${CrewBuildPrototype.AFTERCARE_STATUS}" && it.amount > 0 })
        } finally {
            compose.mainClock.autoAdvance = true
            File(folder, "runtime.txt").writeText("ATB: ${vm.atbMeters.value} · Ready: ${vm.awaitingAction.value}\n" +
                vm.combatState?.log?.takeLast(35)?.joinToString("\n").orEmpty())
            instrumentation.runOnMainSync { vm.viewModelScope.cancel(); services.release() }
        }
    }

    @Test fun ordinaryBrightEncounterCoversProtectionPriorityInspectReducedMotionAndOneHandedTargeting() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = ApplicationProvider.getApplicationContext<Context>()
        lateinit var services: AppServices
        lateinit var vm: CombatViewModel
        var showBattle by mutableStateOf(false)
        var oneHanded by mutableStateOf(false)
        var suppressFlashes by mutableStateOf(false)
        val enemies = listOf("siren_skimmer", "spore_spitter")
        val folder = File(context.getExternalFilesDir(null), "titan-live-status").apply { mkdirs() }
        instrumentation.runOnMainSync {
            services = AppServices(IsolatedProgressionContext(context), true)
            assertTrue(services.debugScenarioError, services.startDebugScenario("campaign_w2_mq02"))
            vm = CombatViewModelFactory(services, enemies, false).create(CombatViewModel::class.java)
        }
        compose.setContent {
            StarbornTheme {
                if (showBattle) {
                    CombatScreen(
                        rememberNavController(), vm, services.audioCuePlayer,
                        suppressFlashes = suppressFlashes, suppressScreenshake = true, highContrastMode = false,
                        largeTouchTargets = false, showCombatActionText = true,
                        oneHandedTargeting = oneHanded, overlayPaused = true
                    )
                }
            }
        }
        fun mark(id: String, effect: String) =
            compose.onNodeWithTag("condition-art-$id-$effect", useUnmergedTree = true)
        fun capture(name: String) {
            val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
            File(folder, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
        }
        val update = CombatController::class.java.getDeclaredMethod("updateState", Function1::class.java)
            .apply { isAccessible = true }
        fun updateCombat(transform: (CombatState) -> CombatState) {
            update.invoke(vm.runtime, transform)
        }
        try {
            compose.waitUntil(15_000) { vm.combatState != null }
            val enemyIds = vm.enemyCombatantIds
            val firstEnemy = enemyIds[0]
            val secondEnemy = enemyIds[1]

            // Phase 1: Protection cues on ordinary enemies in bright Sector 9.
            val protection = listOf("nova" to "guard", "zeke" to "braced", firstEnemy to "invulnerable", secondEnemy to "ring_guard")
            compose.runOnIdle {
                vm.runtime.setBackgroundPaused(true)
                updateCombat { state ->
                    protection.fold(state) { next, (target, status) ->
                        services.combatEngine.applyStatus(next, target, status, 1)
                    }
                }
                showBattle = true
            }
            val initialBounds = protection.associateWith { (target, status) ->
                val effect = if (status == "ring_guard") "mirror_guard" else status
                mark(target, effect).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            }
            android.os.SystemClock.sleep(400)
            for ((target, status) in protection) {
                val effect = if (status == "ring_guard") "mirror_guard" else status
                assertEquals(
                    "Idle motion must not move $effect on $target",
                    initialBounds.getValue(target to status),
                    mark(target, effect).fetchSemanticsNode().boundsInRoot
                )
            }
            capture("08-ordinary-protection")
            compose.runOnIdle {
                updateCombat { current ->
                    protection.fold(current) { next, (target, _) -> services.combatEngine.tickEndOfTurn(next, target) }
                }
            }
            for ((target, status) in protection) {
                mark(target, if (status == "ring_guard") "mirror_guard" else status).assertDoesNotExist()
            }

            // Phase 2: Damage/recovery, priority swap returning hidden icon, Charged in warning lane,
            // everyday stat buffs, Inspect accuracy, reduced motion, and one-handed targeting.
            compose.runOnIdle {
                updateCombat { current ->
                    var next = services.combatEngine.applyStatus(current, "nova", "erosion", 2)
                    next = services.combatEngine.applyStatus(next, "nova", "shield", 2)
                    val nova = next.combatants.getValue("nova")
                    next = next.copy(combatants = next.combatants + ("nova" to nova.copy(
                        buffs = listOf(
                            ActiveBuff(BuffEffect("strength", 4, 2), 2),
                            ActiveBuff(BuffEffect("defense", -2, 2), 2)
                        )
                    )))
                    val zeke = next.combatants.getValue("zeke")
                    next = next.copy(combatants = next.combatants + ("zeke" to zeke.copy(
                        statusEffects = zeke.statusEffects + StatusEffect(CrewBuildPrototype.AFTERCARE_STATUS, 2, potency = 10)
                    )))
                    next = services.combatEngine.applyStatus(next, firstEnemy, "bleed", 2)
                    next = services.combatEngine.applyStatus(next, firstEnemy, "charged", 1)
                    next = services.combatEngine.applyStatus(next, secondEnemy, "corrosion", 2)
                    next = services.combatEngine.applyStatus(next, secondEnemy, "freeze", 1)
                    next
                }
            }
            // Important cue + secondary cue on Nova; Aftercare on Zeke; Bleeding on first enemy (Charged stays out of overlay).
            mark("nova", "erosion").assertIsDisplayed()
            mark("nova", "shield").assertIsDisplayed()
            mark("zeke", "aftercare").assertIsDisplayed()
            mark(firstEnemy, "bleed").assertIsDisplayed()
            mark(firstEnemy, "charged").assertDoesNotExist()
            // Priority on second enemy: Freeze takes primary slot, so Erosion is hidden and its icon appears in the rail.
            mark(secondEnemy, "freeze").assertIsDisplayed()
            mark(secondEnemy, "erosion").assertDoesNotExist()
            compose.onAllNodes(hasContentDescription("Erosion", substring = true), useUnmergedTree = true)
                .onFirst().assertIsDisplayed()

            // Expire Freeze on second enemy -> Erosion art promotes into view and its duplicate rail icon disappears.
            compose.runOnIdle {
                updateCombat { current -> services.combatEngine.tickEndOfTurn(current, secondEnemy) }
            }
            mark(secondEnemy, "freeze").assertDoesNotExist()
            mark(secondEnemy, "erosion").assertIsDisplayed()
            compose.onAllNodes(hasContentDescription("Erosion", substring = true), useUnmergedTree = true)
                .assertCountEquals(1) // Only Nova's crew status row still references Erosion in Inspect semantics.

            // Inspect on Nova shows exact Erosion, Shielded, and everyday stat buff details.
            compose.onNode(hasContentDescription("Erosion", substring = true)).performClick()
            compose.onNodeWithText("Nova · Active effects").assertIsDisplayed()
            compose.onNodeWithText("Erosion", substring = true).assertIsDisplayed()
            compose.onNodeWithText("Shielded", substring = true).assertIsDisplayed()
            compose.onNodeWithText("Strength +4", substring = true).assertIsDisplayed()
            compose.onNodeWithText("Defense -2", substring = true).assertIsDisplayed()
            compose.onNodeWithText("Close").performClick()

            // Long-press first enemy to verify Bleeding and Charged in Inspect.
            compose.onNodeWithTag("combat-enemy-$firstEnemy", useUnmergedTree = true)
                .performTouchInput { longClick() }
            compose.onNodeWithText("Bleeding", substring = true).assertIsDisplayed()
            compose.onNodeWithText("Charged", substring = true).assertIsDisplayed()
            compose.onNodeWithText("Telegraphing a powerful attack", substring = true).assertIsDisplayed()
            capture("09-ordinary-inspect")
            compose.onNodeWithText("Close").performScrollTo().performClick()

            // Reduced motion + one-handed targeting keeps cues visible and readable.
            instrumentation.runOnMainSync {
                suppressFlashes = true
                oneHanded = true
            }
            compose.waitForIdle()
            mark("nova", "erosion").assertIsDisplayed()
            mark("nova", "shield").assertIsDisplayed()
            mark("zeke", "aftercare").assertIsDisplayed()
            mark(firstEnemy, "bleed").assertIsDisplayed()
            mark(secondEnemy, "erosion").assertIsDisplayed()
            capture("10-ordinary-damage-recovery-reduced-motion")

            // Phase 3: Reduced output/accuracy, Marked/Tethered, Overdrive, and Ring frequency waveforms.
            compose.runOnIdle {
                updateCombat { current ->
                    val cleared = listOf("nova", "zeke", firstEnemy, secondEnemy).fold(current) { acc, id ->
                        val actor = acc.combatants.getValue(id)
                        acc.copy(combatants = acc.combatants + (id to actor.copy(statusEffects = emptyList(), buffs = emptyList())))
                    }
                    var next = services.combatEngine.applyStatus(cleared, "nova", "overdrive", 1)
                    next = services.combatEngine.applyStatus(next, "nova", "weak", 1)
                    next = services.combatEngine.applyStatus(next, "zeke", "blind", 1)
                    next = services.combatEngine.applyStatus(next, firstEnemy, "marked", 1)
                    next = services.combatEngine.applyStatus(next, firstEnemy, "ring_frequency_shock", 1)
                    next = services.combatEngine.applyStatus(next, secondEnemy, "confuse", 1)
                    next = services.combatEngine.applyStatus(next, secondEnemy, "ring_frequency_burn", 1)
                    next
                }
            }
            mark("nova", "overdrive").assertIsDisplayed()
            mark("nova", "discord").assertIsDisplayed()
            mark("zeke", "blind").assertIsDisplayed()
            mark(firstEnemy, "marked").assertIsDisplayed()
            mark(secondEnemy, "confused").assertIsDisplayed()
            compose.onNodeWithTag("frequency-wave-ring_frequency_shock", useUnmergedTree = true).assertIsDisplayed()
            compose.onNodeWithTag("frequency-wave-ring_frequency_burn", useUnmergedTree = true).assertIsDisplayed()
            capture("11-remaining-families-and-frequencies")
            compose.runOnIdle {
                updateCombat { current ->
                    listOf("nova", "zeke", firstEnemy, secondEnemy).fold(current) { acc, id ->
                        services.combatEngine.tickEndOfTurn(acc, id)
                    }
                }
            }
            mark("nova", "overdrive").assertDoesNotExist()
            mark("nova", "discord").assertDoesNotExist()
            mark("zeke", "blind").assertDoesNotExist()
            mark(firstEnemy, "marked").assertDoesNotExist()
            mark(secondEnemy, "confused").assertDoesNotExist()
        } finally {
            instrumentation.runOnMainSync { vm.viewModelScope.cancel(); services.release() }
        }
    }
}

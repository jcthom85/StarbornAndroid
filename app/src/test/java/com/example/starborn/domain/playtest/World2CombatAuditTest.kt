package com.example.starborn.domain.playtest

import com.example.starborn.domain.combat.*
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.domain.leveling.CrewBuildPrototype
import com.example.starborn.feature.combat.viewmodel.CombatController
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class World2CombatAuditTest {
    private val directory = File("../build/reports/world2-combat-audit").apply { mkdirs() }

    private fun earned(route: String): Map<String, GameSessionState> {
        // The debug manifest ends at the lift. Its route does not loot the optional rigs.
        val launch = if (route != "geared") null else with(World1CombatAuditTest()) {
            setUp()
            try {
                Harness().use { h ->
                    collectCompletionistCheckpoints(h, mutableListOf())
                    equipBestOwnedGear(h)
                    h.sessionStore.state.value
                }
            } finally { tearDown() }
        }
        return with(LegalRouteCampaignRunnerTest()) {
            setUp()
            try { sectorNineRoute(launch, manifest = route == "manifest") } finally { tearDown() }
        }
    }

    @Test fun campaignMatrix() {
        val routes = listOf("main", "manifest", "geared").associateWith { route ->
            earned(route).also { stages ->
                File(directory, "$route.txt").writeText(stages.entries.joinToString("\n") { (stage, s) ->
                    "$stage ${s.roomId} ${s.playerLevel} AP=${s.playerAp} ${s.partyMemberHp} ${s.playerCredits} ${s.equippedArmors} ${s.equippedItems} ${s.inventory}"
                })
            }
        }
        check(routes.getValue("main").getValue("exit").playerLevel == 4)
        check(routes.getValue("geared").getValue("exit").playerLevel == 5)
        for ((route, stages) in routes) {
            check(stages.getValue("trio").playerAp == 10)
            check(stages.getValue("launch").playerAp == if (route == "geared") 14 else 12)
            check(stages.getValue("landing").playerAp == if (route == "geared") 18 else 16)
        }
        val driver = World1CombatAuditTest()
        driver.setUp()
        try {
            driver.Harness(routes.getValue("main").getValue("exit")).use { h ->
                val patrols = h.worldDataSource.loadEnemyMovement().parties.filter { it.id.startsWith("w2_") }.associateBy { it.startRoom }
                check(patrols.size == 4)
                val ridge = "sector9_canopy_ridge"
                val encounters = h.rooms.filter { it.id.startsWith("sector9_") && it.enemies.isNotEmpty() }
                    .associate { it.id to it.enemies } + patrols.mapValues { it.value.enemies } + (ridge to listOf("the_beast"))
                val tag = System.getenv("W2_AUDIT_TAG") ?: "current"
                File(directory, "$tag.csv").printWriter().use { out ->
                    out.println("route,room,stage,policy,delay,seed,win,seconds,crew,enemy,damage,prevented,ko,heal,items,weak,resist,breaks,skills,status,dr,hesitation,recoveryBreaks,paired")
                    for ((route, stages) in routes) for ((id, ids) in encounters) {
                        if (System.getenv("W2_AUDIT_ROOM")?.let { !Regex(it).containsMatchIn(id) } == true) continue
                        val room = h.roomsById.getValue(id)
                        val patrol = patrols[id]
                        val hub = h.hubNodes.first { id in it.rooms }.hubId
                        val keys = when {
                            id == ridge -> listOf("ridge", "scouted")
                            route == "manifest" -> listOf("trio")
                            else -> listOf(if (hub == "hub_4_facility") "gate" else "duo", "trio")
                        }
                        for (stage in keys) {
                            // Isolate the encounter at the earned stage, without adding HP, items or AP.
                            val snapshot = stages.getValue(stage).copy(roomId = id, hubId = hub)
                            val descriptor = room.encounterDescriptor(ids, snapshot, patrol?.id, patrol, isAmbush = patrol != null)
                            val policies = buildList {
                                addAll(listOf("basic", "guard", "team"))
                                if (stage != "scouted") addAll(listOf("greedy", "focus"))
                                if (id == ridge) add("protect")
                                if (stage == "ridge" || (stage == "trio" && id.endsWith("acoustics_lab"))) add("controller")
                                if (id.endsWith("thickets")) add("wait")
                            }
                            if (id == "sector9_conduit_junction")
                                check(descriptor.enemies.single().extraDrops.single().id == "wiring_bundle")
                            for (policy in policies) {
                                val build = if (policy == "controller") {
                                    h.restore(snapshot)
                                    driver.buyChain(h, "orion", listOf(CrewBuildPrototype.CLEAR_FOCUS,
                                        CrewBuildPrototype.PRISM_LENS, CrewBuildPrototype.SAFE_EXPOSURE))
                                    h.sessionStore.state.value.also { check(it.playerAp == snapshot.playerAp - 6) }
                                } else snapshot
                                val delays = if (policy == "basic" || id == ridge) listOf(0, 1500, 3000) else listOf(0)
                                for (delay in delays) for (seed in 1..20) {
                                    h.restore(build)
                                    h.encounterCoordinator.setPendingEncounter(descriptor)
                                    val result = h.createCombat(ids, seed, false).use { c ->
                                        fight(c, driver, if (policy == "controller") "team" else policy, delay)
                                    }
                                    out.println("$route,$id,$stage,$policy,$delay,$seed,$result")
                                }
                            }
                            out.flush()
                        }
                    }
                }
            }
        } finally { driver.tearDown() }
    }

    private fun fight(c: CombatController, driver: World1CombatAuditTest, policy: String, delay: Int): String {
        c.onScreenReady()
        val crew = c.playerParty.map { it.id }
        if ("orion" in crew) {
            val skills = c.skillsForPlayer("orion").map { it.id }
            check(CrewBuildPrototype.PATCH_SKILL in skills && "orion_prism_lance" in skills)
        }
        val clock = driver.testDispatcher.scheduler
        val start = clock.currentTime
        var ready: Long? = null
        var broken = emptySet<String>()
        var breaks = 0
        var recoveryBreaks = 0
        var recovery = false
        while (clock.currentTime - start < 300_000) {
            clock.advanceTimeBy(50)
            clock.runCurrent()
            if (c.lungeActorId.value != null) c.onLungeFinished(c.lungeToken.value)
            if (c.missLungeActorId.value != null) c.onMissLungeFinished(c.missLungeToken.value)
            val state = requireNotNull(c.combatState)
            val now = state.combatants.filter { (id, unit) -> id !in crew && unit.breakTurns > 0 }.keys
            if (recovery && "the_beast" in now - broken) recoveryBreaks++
            recovery = state.combatants["the_beast"]?.statusEffects?.any { it.id == "sector9_exposed" } == true
            breaks += (now - broken).size
            broken = now
            if (state.outcome != null) break
            if (c.buildHint.value != null) c.dismissBuildHint()
            if (c.combatTutorial.value != null) c.skipCombatTutorial()
            val available = crew.filter { (c.atbMeters.value[it] ?: 0f) >= 1f && state.combatants[it]?.isAlive == true }
            if (available.isEmpty()) { ready = null; continue }
            if (ready == null) ready = clock.currentTime
            if (clock.currentTime - ready < delay) continue
            if (policy == "wait" && clock.currentTime - start < 12000) continue
            val marks = state.authored.preparations.values.flatMap { it.targetIds }
            val pick = available.firstOrNull { policy in listOf("guard", "team", "protect") && it in marks } ?: available.first()
            c.selectReadyPlayer(pick)
            val actor = c.awaitingAction.value ?: continue
            ready = null
            val enemies = state.combatants.values.filter { it.combatant.side == CombatSide.ENEMY && it.isAlive }
            if (enemies.isEmpty()) continue
            val target = if (policy in listOf("focus", "team", "protect")) enemies.minBy { it.hp } else enemies.first()
            val foe = target.combatant.id
            val skills = c.skillsForPlayer(actor).filter { c.canUseSkill(actor, it) }
            val ally = state.combatants.values.filter { it.combatant.id in crew && it.isAlive }.minBy { it.hp.toDouble() / it.combatant.stats.maxHp }
            val patch = skills.find { it.id == CrewBuildPrototype.PATCH_SKILL }
            val kit = c.inventory.value.firstOrNull { it.item.id == "medkit" && it.quantity > 0 }
            val offense = listOf("nova_arc_tether", "nova_cryo_vent", "nova_hydraulic_kick", "nova_blast_wave",
                "zeke_shatter_blow", "zeke_overload_fists", "orion_prism_lance", "orion_disruption_pulse")
            val preferred = when {
                enemies.size > 1 -> "nova_blast_wave"
                foe.startsWith("sentinel") || foe.startsWith("moss") || foe.startsWith("mist") -> "nova_cryo_vent"
                else -> "nova_arc_tether"
            }
            val skill = if (policy == "greedy") skills.filter { it.id in offense }.maxByOrNull { it.basePower }
                else (listOf(preferred) + offense).firstNotNullOfOrNull { id -> skills.find { it.id == id } }
            when {
                policy in listOf("guard", "protect") && actor in marks -> c.guard()
                policy == "guard" && kit != null && ally.hp < .45 * ally.combatant.stats.maxHp -> c.useItem(kit, ally.combatant.id)
                policy in listOf("team", "protect") && patch != null && (marks.isNotEmpty() || ally.hp < .8 * ally.combatant.stats.maxHp) ->
                    c.useSkill(patch, listOf(marks.firstOrNull { it in crew } ?: ally.combatant.id))
                policy in listOf("greedy", "team", "protect") && skill != null ->
                    c.useSkill(skill, if (skill.id in setOf("nova_blast_wave", "orion_disruption_pulse")) null else listOf(foe))
                else -> c.playerAttack(foe)
            }
        }
        val end = requireNotNull(c.combatState)
        check(end.outcome != null) { "Timeout ${c.encounterRoomId} $policy $delay ${end.log.takeLast(5)}" }
        val actions = end.log.filterIsInstance<CombatLogEntry.ActionQueued>()
        var marked: List<String>? = null
        var paired = 0
        actions.mapNotNull { it.action as? CombatAction.SkillUse }.forEach {
            if (it.skillId == "beast_frenzy_claw") marked = it.targetIds
            if (it.skillId == "beast_frenzy_pounce") {
                check(it.targetIds == marked)
                marked = null
                paired++
            }
        }
        val hesitations = end.log.filterIsInstance<CombatLogEntry.PassiveTriggered>().count { it.label == "Metallic hesitation" }
        val scouted = ExplorationBossIntel.CASINGS in end.authored.activeBossIntel
        check(hesitations == if (scouted) 1 else 0)
        if (policy == "guard" && c.encounterRoomId == "sector9_canopy_ridge") {
            check(end.outcome is CombatOutcome.Victory)
            check(actions.any { it.action is CombatAction.Defend })
        }
        val hits = end.log.filterIsInstance<CombatLogEntry.Damage>()
        val damage = hits.filter { it.targetId in crew }
        val attacks = hits.filter { it.sourceId in crew }
        return listOf(if (end.outcome is CombatOutcome.Victory) 1 else 0, (clock.currentTime - start) / 1000.0,
            actions.count { it.actorId in crew }, actions.count { it.actorId !in crew }, damage.sumOf { it.amount },
            damage.sumOf { it.guardDamagePrevented + it.braceDamagePrevented }, damage.count { it.targetDefeated },
            end.log.filterIsInstance<CombatLogEntry.Heal>().filter { it.targetId in crew }.sumOf { it.amount },
            actions.count { it.action is CombatAction.ItemUse }, attacks.count { it.isWeakness }, attacks.count { it.isResisted },
            breaks, actions.mapNotNull { (it.action as? CombatAction.SkillUse)?.skillId }.joinToString("|"),
            end.log.filterIsInstance<CombatLogEntry.StatusApplied>().joinToString("|") { "${it.targetId}:${it.statusId}" },
            crew.joinToString("|") { end.combatants.getValue(it).combatant.stats.flatDamageReduction.toString() }, hesitations, recoveryBreaks, paired).joinToString(",")
    }
}

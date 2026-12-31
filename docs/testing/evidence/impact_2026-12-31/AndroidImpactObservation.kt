package com.example.starborn

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.viewModelScope
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.example.starborn.di.AppServices
import com.example.starborn.domain.combat.*
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.feature.combat.ui.CombatScreen
import com.example.starborn.feature.combat.ui.components.*
import com.example.starborn.feature.combat.viewmodel.*
import com.example.starborn.ui.theme.StarbornTheme
import java.io.File
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test

class AndroidImpactObservation {
    @get:Rule val compose = createComposeRule()
    private val base get() = ApplicationProvider.getApplicationContext<Context>()
    private val out get() = File(base.getExternalFilesDir(null),"impact").apply { mkdirs() }
    private fun save(name:String, image:Bitmap) {
        File(out,"$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG,100,it) }
    }

    @Test fun labels() {
        val report=File(out,"labels.csv")
        report.writeText("fontScale,label,boxWidthPx,lineWidthPx,overflow,matchingTextLayers\n")
        compose.mainClock.autoAdvance=false
        var scale by mutableStateOf(1f)
        compose.setContent {
            val density = androidx.compose.ui.platform.LocalDensity.current
            CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides Density(density.density,scale)) {
                StarbornTheme {
                    Column(Modifier.background(Color.Black)) {
                        for (tag in listOf("miss","blocked","immune")) {
                            Box(Modifier.size(220.dp,150.dp),contentAlignment=Alignment.Center) {
                                DamageNumberBubble(DamageFxUi(tag,"target",0,tag,false,isImmune=tag=="immune"))
                            }
                        }
                    }
                }
            }
        }
        for (factor in listOf(1f,1.3f)) {
            compose.runOnUiThread { scale=factor }
            compose.mainClock.advanceTimeBy(144)
            compose.waitForIdle()
            for (text in listOf("MISS!","BLOCKED","IMMUNE")) {
                val nodes=compose.onAllNodesWithText(text,useUnmergedTree=true)
                val count=nodes.fetchSemanticsNodes().size
                val results=mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
                nodes[count-1].performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult) { it(results) }
                val r=results.single()
                report.appendText("$factor,$text,${r.size.width},${r.getLineRight(0)-r.getLineLeft(0)},${r.hasVisualOverflow},$count\n")
            }
            save("labels-$factor",compose.onRoot().captureToImage().asAndroidBitmap())
        }
    }
    @Test fun layers() {
        compose.mainClock.autoAdvance=false
        val measures = File(out,"measure.txt").apply {writeText("")}
        val table = File(out,"layers.csv").apply {
            writeText("ms,basic,tether,long,miss,block,tick,unscaled,sized,physical,blank,multi,guardBreak\n")
        }
        val kinds=listOf(AttackFxStyle.NOVA_LASER,AttackFxStyle.SHOCK_ARC,AttackFxStyle.SOLAR_BEAM)
        compose.setContent {
            StarbornTheme {
                CompositionLocalProvider(LocalShowDamageNumbers provides false) {
                    Column(Modifier.testTag("grid").background(Color.Black)) {
                        repeat(4) { row -> Row {
                            repeat(3) { col ->
                                val i=row*3+col
                                Box(Modifier.size(120.dp).clipToBounds(),contentAlignment=Alignment.Center) {
                                    val d=DamageFxUi("d$i","target",if(i in 3..4) 0 else 10,
                                        when(i){1->"shock";2->"burn";3->"miss";4->"blocked";5->"burn";else->"physical"},
                                        false,isGuardBreak=i==11)
                                    val style=kinds.getOrNull(i) ?: AttackFxStyle.KINETIC_IMPACT
                                    if(i==6 || i==7) {
                                        ImpactBurst(d, (if(i==6) Modifier.align(Alignment.Center).zIndex(50f) else Modifier.matchParentSize())
                                            .onSizeChanged {measures.appendText("cell=$i size=$it\n")})
                                    } else if(i!=9) {
                                        val damage = remember {mutableStateListOf(d)}
                                        val hits = remember {mutableStateListOf<AttackHitFxUi>()}
                                        LaunchedEffect(i) {
                                            if(i<3 || i>=10) {
                                                launch {
                                                    val hit=AttackHitFxUi("a$i",d.targetId,style,false)
                                                    hits+=hit
                                                    delay(attackFxDurationFor(style)+60L)
                                                    hits.remove(hit)
                                                }
                                            }
                                            if(i==10) launch {
                                                delay(55)
                                                val second=d.copy(id="second")
                                                damage+=second
                                                val hit=AttackHitFxUi("b",d.targetId,style,false)
                                                hits+=hit
                                                delay(attackFxDurationFor(style)+60L)
                                                hits.remove(hit)
                                                delay(160)
                                                damage.remove(second)
                                            }
                                            delay(if(i==11) 1800 else 720)
                                            damage.remove(d)
                                        }
                                        CombatFxOverlay(damage,hits,emptyList(),emptyList(),emptyList(),false,
                                            shape=RectangleShape,modifier=Modifier.matchParentSize())
                                    }
                                }
                            }
                        } }
                    }
                }
            }
        }
        var last=0
        for(t in listOf(48,96,144,192,256,336,464,512,544,560,576,592,608,624,640,656,672,688,704,720,736,768,800,864,1056,1376,1776,1840)) {
            compose.mainClock.advanceTimeBy((t-last).toLong())
            last=t
            compose.waitForIdle()
            val image=compose.onNodeWithTag("grid").captureToImage().asAndroidBitmap()
            val side=image.width/3
            check(image.height==side*4)
            val counts=(0..11).map { i ->
                val px=IntArray(side*side)
                image.getPixels(px,0,side,(i%3)*side,(i/3)*side,side,side)
                px.count { it and 0xffffff != 0 }
            }
            save("grid-$t",image)
            table.appendText("$t,"+counts.joinToString(",")+"\n")
            check(counts[9]==0)
        }
    }

    @Test fun screen() {
        val enemy="welder_bot"
        val services=compose.runOnUiThread {AppServices(IsolatedProgressionContext(base),isTestSession=true)}
        val state=GameSessionState(worldId="world_1",hubId="hub_1_homestead",roomId="workshop_dock",
            playerId="nova",partyMembers=listOf("nova","zeke"),unlockedSkills=setOf("nova_arc_tether","nova_hydraulic_kick"))
        val vm=compose.runOnUiThread {
            services.itemRepository.load()
            services.sessionStore.restore(state)
            services.inventoryService.restore(state.inventory)
            CombatViewModel(services.worldDataSource,CombatEngine(statusRegistry=services.statusRegistry,random=kotlin.random.Random(17)),
                services.statusRegistry,services.sessionStore,services.inventoryService,services.itemRepository,
                services.levelingManager,services.progressionData,services.audioRouter,services.themeRepository,
                services.environmentThemeManager,services.encounterCoordinator,listOf(enemy),tutorialsEnabled=false,
                elapsedRealtime={10000L},random=SeededCombatRandom(17))
        }
        try {
            compose.waitUntil(15000){vm.combatState!=null}
            compose.mainClock.autoAdvance=false
            val c=vm.runtime
            val field=CombatController::class.java.getDeclaredField("_state").apply {isAccessible=true}
            @Suppress("UNCHECKED_CAST")
            val states=field.get(c) as MutableStateFlow<CombatState?>
            val log=File(out,"events.txt").apply {writeText("")}
            val method=CombatController::class.java.getDeclaredMethod("processNewLogEntries",CombatState::class.java,CombatState::class.java,List::class.java).apply {isAccessible=true}
            compose.runOnUiThread {
                vm.viewModelScope.launch {
                    vm.fxEvents.collect { if(it is CombatFxEvent.Impact || it is CombatFxEvent.ShieldBreak)
                        log.appendText("event=$it\n") }
                }
            }
            compose.setContent {
                StarbornTheme {
                    CombatScreen(rememberNavController(),vm,services.audioCuePlayer,
                        suppressFlashes=false,suppressScreenshake=false,highContrastMode=false,
                        largeTouchTargets=false,showCombatActionText=true,overlayPaused=true,showPlaytestControls=false)
                }
            }
            fun advance(n:Int) {compose.mainClock.advanceTimeBy(n.toLong());compose.waitForIdle()}
            advance(880)
            val initial=states.value!!
            check(enemy in initial.combatants)
            fun record(name:String) {save(name,compose.onRoot().captureToImage().asAndroidBitmap())}
            record("idle")
            for(kind in listOf("basic","tether","miss","incomingMiss","incoming","tick","block","incomingBlock","kick","multi","shieldMiss","shieldHit")) {
                val incoming=kind.startsWith("incoming")
                val actor=if(incoming) enemy else "nova"
                val target=if(incoming) "nova" else enemy
                val skill=when(kind){"tether"->"nova_arc_tether";"kick"->"nova_hydraulic_kick";else->null}
                val action=if(skill!=null) CombatAction.SkillUse(actor,skill,listOf(target)) else CombatAction.BasicAttack(actor,target)
                val isMiss=kind.endsWith("miss",true)
                val isBlock=kind.endsWith("block",true)
                val previous=if(isBlock || kind=="kick" || kind.startsWith("shield")) initial.copy(
                    combatants=initial.combatants + (target to initial.combatants.getValue(target).copy(statusEffects=listOf(StatusEffect("shield",2))))) else initial
                compose.runOnUiThread { states.value=previous }
                advance(720)
                val entries=buildList<CombatLogEntry> {
                    if(kind!="tick") add(CombatLogEntry.ActionQueued(1,actor,action))
                    repeat(if(kind=="multi") 2 else 1) {
                        add(CombatLogEntry.Damage(1,if(kind=="tick") "status_meltdown" else actor,target,if(isMiss||isBlock) 0 else 13,
                            when {isMiss->"miss";kind=="tether"->"shock";kind=="tick"->"burn";else->"physical"}))
                    }
                }
                val updated=(if(kind=="kick") initial else previous).copy(log=previous.log+entries)
                log.appendText("case=$kind\n")
                compose.runOnUiThread {
                    states.value=updated
                    method.invoke(c,previous,updated,entries)
                }
                // Controller action delay runs on wall time. Start the UI sweep after delivery.
                val expected=if(kind=="multi") 2 else 1
                compose.waitUntil(5000) {log.readText().substringAfterLast("case=").lines().count {it.startsWith("event=Impact(")}>=expected}
                var last=0
                val times=if(kind=="kick") listOf(96,192,512,592,656,800,1008,1376,1728,1856) else listOf(96,192,336,528,576,624,688,752,832)
                for(t in times) { advance(t-last);last=t;record("$kind-$t") }
                advance(1152)
            }
        } finally {
            compose.runOnUiThread {vm.runtime.close();vm.viewModelScope.cancel();services.release()}
        }
    }
}

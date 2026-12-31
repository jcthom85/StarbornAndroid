package com.example.starborn.desktop.ui
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import java.io.File
import javax.imageio.ImageIO
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class DesktopImpactObservation {
    @Test fun render() = runDesktopComposeUiTest(width = 720, height = 360) {
        mainClock.autoAdvance = false
        val out = File(System.getProperty("probe"))
        val log = File(out,"desktop.csv")
        log.writeText("ms,miss,physical,block,missDim,allyMiss,enemyMiss,defended,blank\n")
        setContent {
            Column(Modifier.fillMaxSize().background(Color.Black)) {
                repeat(2) { row ->
                    Row {
                        repeat(4) { col ->
                            val i = row*4+col
                            val element = when (i) { 1,6 -> "physical"; 2 -> "blocked"; else -> "miss" }
                            val cue = DesktopCombatCue(i.toLong(),if (i==4) "nova" else "welder_bot",
                                "-0 "+element.uppercase(),combatElementColor(element), amount=if(i==1 || i==6) 10 else 0,
                                element=element,guardDamagePrevented=if(i==6) 4 else 0)
                            Box(Modifier.size(180.dp).clipToBounds()) {
                                if(i!=7) DesktopCombatHit(cue, i==3, Modifier.fillMaxSize())
                                if(i==4 || i==5) DesktopDamageBubble(cue,Modifier.align(Alignment.Center),showDamageNumbers=true)
                            }
                        }
                    }
                }
            }
        }
        var last = 0
        for (time in listOf(32,80,128,192,240,272,320,592,736)) {
            mainClock.advanceTimeBy((time-last).toLong())
            last = time
            waitForIdle()
            val image = onRoot().captureToImage().toAwtImage()
            val counts = (0..7).map { i ->
                val px=image.getRGB((i%4)*180,(i/4)*180,180,180,null,0,180)
                px.count { it and 0xffffff != 0 }
            }
            check(counts.last()==0)
            ImageIO.write(image,"png",File(out,"desktop-$time.png"))
            log.appendText("$time,"+counts.joinToString(",")+"\n")
        }
    }
}

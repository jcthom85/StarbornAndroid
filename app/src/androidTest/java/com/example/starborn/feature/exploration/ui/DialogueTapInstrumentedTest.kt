package com.example.starborn.feature.exploration.ui

import androidx.compose.foundation.layout.*
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.background
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.example.starborn.core.MoshiProvider
import com.example.starborn.domain.model.DialogueLine
import com.example.starborn.feature.exploration.ui.hud.RoomDescriptionPanel
import com.example.starborn.feature.exploration.viewmodel.DialogueChoiceUi
import com.example.starborn.feature.exploration.viewmodel.DialogueUi
import com.example.starborn.ui.theme.StarbornTheme
import com.squareup.moshi.Types
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

class DialogueTapInstrumentedTest {
    @get:Rule val rule = createComposeRule()

    @Test fun continueArrowKeepsDialogueInPlaceAfterReveal() {
        val text = "Take the yellow rail west from Pit Landing. Mind the loader blocking my shutter."
        val dialogue = DialogueUi(DialogueLine("stable-reveal", "Jed", text), null, null)
        var finished = false
        var request by mutableIntStateOf(0)
        fun layout(): Pair<androidx.compose.ui.geometry.Rect, TextLayoutResult> {
            val node = rule.onNodeWithText(text, useUnmergedTree = true)
            val results = mutableListOf<TextLayoutResult>()
            node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
            return node.fetchSemanticsNode().boundsInRoot to results.single()
        }
        rule.mainClock.autoAdvance = false
        rule.setContent {
            StarbornTheme {
                Box(Modifier.width(330.dp).fillMaxHeight(), contentAlignment = Alignment.BottomCenter) {
                    DialogueOverlay(dialogue, emptyList(), onAdvance = {}, onChoice = {}, onPlayVoice = {},
                        onRevealFinished = { finished = true }, revealAllRequest = request)
                }
            }
        }
        rule.mainClock.advanceTimeBy(300)
        val (before, partial) = layout()
        rule.runOnIdle { assertFalse(finished); request++ }
        rule.mainClock.advanceTimeBy(100)
        val (after, complete) = layout()
        rule.runOnIdle { assertTrue(finished) }
        assertTrue(complete.lineCount > 1)
        assertEquals(partial.layoutInput.constraints.maxWidth, complete.layoutInput.constraints.maxWidth)
        assertEquals(before, after)
        assertEquals(partial.lineCount, complete.lineCount)
        for (i in 0 until complete.lineCount) assertEquals(partial.getLineEnd(i), complete.getLineEnd(i))
    }

    @Test fun overlappingPortraitsShareABaselineAndClearDialogueText() {
        val portraits = listOf(
            "Nova" to "images/characters/nova_portrait.png",
            "Jed" to "images/npcs/jed_portrait_v2.webp",
            "Nova" to "images/characters/emotes/nova_crying.png"
        )
        var portraitIndex by mutableIntStateOf(0)
        var compact by mutableStateOf(false)
        val message = "The lift is just past the workshop. We can take it down to the yard."
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1.3f)) {
                StarbornTheme {
                    val (speaker, asset) = portraits[portraitIndex]
                    Box(Modifier.fillMaxSize().background(Color(0xFF0D1320)), contentAlignment = Alignment.Center) {
                        key(asset) {
                            DialogueOverlay(
                                DialogueUi(DialogueLine("portrait-clearance", speaker, message),
                                    asset, null, skipTypewriter = true),
                                emptyList(), onAdvance = {}, onChoice = {}, onPlayVoice = {}, compact = compact
                            )
                        }
                    }
                }
            }
        }
        for (isCompact in listOf(false, true)) {
            rule.runOnIdle { compact = isCompact }
            var firstBaseline: Float? = null
            for ((index, entry) in portraits.withIndex()) {
                val (speaker, _) = entry
                rule.runOnIdle { portraitIndex = index }
                rule.waitUntil(15_000) {
                    rule.onAllNodesWithContentDescription(speaker, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
                }
                val portrait = rule.onNodeWithContentDescription(speaker, useUnmergedTree = true)
                    .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                val text = rule.onNodeWithText(message, useUnmergedTree = true)
                    .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                assertTrue("$speaker's portrait ends before the first line", portrait.bottom < text.top)
                firstBaseline?.let { assertEquals(it, portrait.bottom, 1f) }
                firstBaseline = portrait.bottom
                if (!isCompact && index < 2) capture("dialogue-portrait-${speaker.lowercase()}.png")
            }
        }
    }

    @Test fun roomLinksStayTogetherAndShortLastLinesBorrowAWord() {
        val bunk = "The bunk light buzzes above cargo netting—where Jed’s carved metal bird catches the glare—and a rusty locker."
        val shaft = "Steam beads on the ladder between the sleeping levels and Pit Landing. Jed’s amber work lamp hangs on the west jamb."
        val actions = listOf("bunk light", "cargo netting").map { com.example.starborn.domain.model.GenericAction(it, "generic") }
        val plan = com.example.starborn.feature.exploration.presentation.buildInlineActionPlan(bunk, actions, emptyMap(), null)
        val selected = mutableListOf<String>()
        rule.setContent {
            StarbornTheme {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1f)) {
                    Column(Modifier.width(354.dp)) {
                        for ((text, links) in listOf(bunk to plan, shaft to null)) {
                            com.example.starborn.feature.exploration.ui.hud.RoomDescription(
                                links, text, false, Color.White, { selected += it.name }, {}, {}, Color.Cyan,
                                Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
        fun layout(part: String): TextLayoutResult {
            val results = mutableListOf<TextLayoutResult>()
            rule.onNodeWithText(part, substring = true, useUnmergedTree = true)
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
            return results.single()
        }
        val linked = layout("buzzes above")
        assertEquals(bunk, linked.layoutInput.text.text.replace('\u00a0', ' '))
        assertEquals(linked.getLineForOffset(bunk.indexOf("cargo")), linked.getLineForOffset(bunk.indexOf("netting")))
        val plain = layout("Steam beads")
        assertEquals(plain.getLineForOffset(shaft.indexOf("west")), plain.getLineForOffset(shaft.indexOf("jamb")))
        rule.onNodeWithTag("room-action-cargo netting").performTouchInput { click() }
        rule.runOnIdle { assertEquals(listOf("cargo netting"), selected) }
    }

    @Test fun rooftopShieldAndLaunchWordsAreDistinctTouchableActions() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val type = Types.newParameterizedType(List::class.java, com.example.starborn.domain.model.Room::class.java)
        val room = context.assets.open("rooms.json").bufferedReader().use {
            requireNotNull(MoshiProvider.instance.adapter<List<com.example.starborn.domain.model.Room>>(type).fromJson(it.readText()))
        }.single { it.id == "spire_landing_pad_roof" }
        val actions = listOf(
            com.example.starborn.domain.model.GenericAction("shield window", "generic", "w3_scan_shield_gap"),
            com.example.starborn.domain.model.GenericAction("launch window", "generic", "w3_mq15_launch_astra"))
        val description = room.descriptionVariants.first().description
        val plan = com.example.starborn.feature.exploration.presentation.buildInlineActionPlan(description, actions, emptyMap(), room)
        val selected = mutableListOf<String>()
        rule.setContent { StarbornTheme { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            RoomDescriptionPanel(room, description, plan, isDark = false, textColor = Color.White,
                onAction = { selected += it.name }, onNpcClick = {}, onEnemyClick = {}, borderColor = Color.Cyan,
                accentColor = Color.Cyan, modifier = Modifier.width(340.dp).heightIn(max = 400.dp))
        } } }
        for (name in listOf("shield window", "launch window")) {
            rule.onAllNodesWithTag("room-action-$name").onFirst().performScrollTo().performTouchInput { click() }
        }
        rule.runOnIdle { assertEquals(listOf("shield window", "launch window"), selected) }
    }

    @Test fun tappingReservedChoiceAreaRevealsWithoutAccidentallySelectingAResponse() {
        var choices = 0
        var advances = 0
        rule.mainClock.autoAdvance = false
        rule.setContent { StarbornTheme { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            DialogueOverlay(DialogueUi(DialogueLine("tap-regression", "Zeke", "Read the signal carefully. ".repeat(24)), null, null),
                listOf(DialogueChoiceUi("reply", "Tell me about the signal")),
                onAdvance = { advances++ }, onChoice = { choices++ }, onPlayVoice = {})
        } } }
        rule.onNodeWithTag("dialogue-advance").performTouchInput { click(Offset(center.x, bottom - 35f)) }
        rule.mainClock.advanceTimeByFrame()
        rule.onNodeWithText("Tell me about the signal").assertIsDisplayed()
        rule.runOnIdle { assertEquals(0, choices); assertEquals(0, advances) }
        rule.onNodeWithText("Tell me about the signal").performTouchInput { click() }
        rule.runOnIdle { assertEquals(1, choices); assertEquals(0, advances) }
    }

    @Test fun noStandaloneLeaveControlExistsDuringOrdinaryDialogue() {
        rule.mainClock.autoAdvance = false
        rule.setContent { StarbornTheme {
            DialogueOverlay(DialogueUi(DialogueLine("ordinary", "Zeke", "Keep moving toward the service lift."),
                null, null), emptyList(), onAdvance = {}, onChoice = {}, onPlayVoice = {})
        } }
        rule.onNodeWithTag("dialogue-leave").assertDoesNotExist()
        rule.onNodeWithText("Leave").assertDoesNotExist()
    }

    @Test fun actualEvelynAndRobertGoodbyeChoicesReceiveTouchEvents() {
        val type = Types.newParameterizedType(List::class.java, DialogueLine::class.java)
        val lines = InstrumentationRegistry.getInstrumentation().targetContext.assets.open("dialogue.json").bufferedReader().use {
            requireNotNull(MoshiProvider.instance.adapter<List<DialogueLine>>(type).fromJson(it.readText()))
        }.associateBy { it.id }
        var who by mutableStateOf("evelyn")
        val chosen = mutableListOf<String>()
        rule.mainClock.autoAdvance = false
        rule.setContent { StarbornTheme { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val line = lines.getValue("${who}_default_talk")
            DialogueOverlay(DialogueUi(line, null, null, canDismiss = true),
                line.options.orEmpty().map { DialogueChoiceUi(it.id, it.text) },
                onAdvance = {}, onChoice = { chosen += it }, onPlayVoice = {}, onDismiss = {})
        } } }
        for (npc in listOf("evelyn", "robert")) {
            rule.mainClock.autoAdvance = false
            rule.runOnIdle { who = npc }
            rule.mainClock.advanceTimeByFrame()
            rule.onNodeWithTag("dialogue-advance").performTouchInput { click(center) }
            rule.mainClock.advanceTimeBy(8_000)
            rule.mainClock.autoAdvance = true
            rule.onNodeWithText("I'll let you get back to it. Take care.").performScrollTo().assertIsDisplayed()
            rule.onNodeWithTag("dialogue-more-responses").assertDoesNotExist()
            capture("goodbye-before-tap.png")
            rule.onNodeWithText("I'll let you get back to it. Take care.").performTouchInput { click() }
            rule.runOnIdle { assertEquals("${npc}_leave", chosen.last()) }
        }
    }

    @Test fun overflowCueWaitsForRevealedContentAndDisappearsAtTheEnd() {
        rule.mainClock.autoAdvance = false
        rule.setContent { StarbornTheme { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            DialogueOverlay(DialogueUi(DialogueLine("cue-regression", "Evelyn", "A line of dialogue.\n".repeat(24)), null, null, canDismiss = true),
                List(8) { DialogueChoiceUi("topic_$it", "Tell me about garden section $it") },
                onAdvance = {}, onChoice = {}, onPlayVoice = {}, onDismiss = {})
        } } }
        rule.onNodeWithTag("dialogue-more-text").assertDoesNotExist()
        rule.onNodeWithTag("dialogue-more-responses").assertDoesNotExist()
        rule.mainClock.advanceTimeBy(1000)
        rule.onNodeWithTag("dialogue-more-text").assertDoesNotExist()
        rule.mainClock.advanceTimeBy(7000)
        rule.onNodeWithTag("dialogue-more-text").assertIsDisplayed()
        rule.onNodeWithTag("dialogue-more-responses").assertDoesNotExist()
        rule.onNodeWithTag("dialogue-advance").performTouchInput { click(Offset(20f, 200f)) }
        rule.mainClock.advanceTimeByFrame()
        rule.onNodeWithTag("dialogue-more-text").assertIsDisplayed()
        rule.onNodeWithTag("dialogue-more-responses").assertIsDisplayed()
        capture("dialogue-overflow.png")
        repeat(12) {
            if (rule.onAllNodesWithTag("dialogue-more-text").fetchSemanticsNodes().isNotEmpty()) {
                rule.onNodeWithTag("dialogue-more-text").performTouchInput { click() }
                rule.mainClock.advanceTimeBy(600)
            }
        }
        rule.onNodeWithTag("dialogue-more-text").assertDoesNotExist()
        rule.onNodeWithTag("dialogue-leave").assertDoesNotExist()
    }

    @Test fun shortDescriptionsHaveNoCueAndLongDescriptionsCanBeScrolledToTheEnd() {
        var long by mutableStateOf(false)
        rule.mainClock.autoAdvance = false
        rule.setContent { StarbornTheme { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            RoomDescriptionPanel(null, if (long) "Rain drums against the glass.\n".repeat(24) else "A quiet room.", null,
                isDark = false, textColor = Color.White, onAction = {}, onNpcClick = {}, onEnemyClick = {},
                borderColor = Color.Cyan, accentColor = Color.Cyan, modifier = Modifier.width(330.dp).heightIn(max = 220.dp))
        } } }
        rule.onNodeWithTag("room-description-more").assertDoesNotExist()
        rule.runOnIdle { long = true }
        rule.mainClock.advanceTimeBy(400)
        rule.onNodeWithTag("room-description-more").assertIsDisplayed()
        capture("room-description-overflow.png")
        repeat(16) {
            if (rule.onAllNodesWithTag("room-description-more").fetchSemanticsNodes().isNotEmpty()) {
                rule.onNodeWithTag("room-description-more").performTouchInput { click() }
                rule.mainClock.advanceTimeBy(600)
            }
        }
        rule.onNodeWithTag("room-description-more").assertDoesNotExist()
    }

    @Test fun transitioningFromLongToShortRoomNeverFlashesMoreCue() {
        var long by mutableStateOf(true)
        rule.mainClock.autoAdvance = false
        rule.setContent { StarbornTheme { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            RoomDescriptionPanel(null, if (long) "Rain drums against the glass.\n".repeat(24) else "A quiet room.", null,
                isDark = false, textColor = Color.White, onAction = {}, onNpcClick = {}, onEnemyClick = {},
                borderColor = Color.Cyan, accentColor = Color.Cyan, modifier = Modifier.width(330.dp).heightIn(max = 220.dp))
        } } }
        rule.mainClock.advanceTimeBy(400)
        rule.onNodeWithTag("room-description-more").assertIsDisplayed()
        rule.runOnIdle { long = false }
        repeat(10) {
            rule.mainClock.advanceTimeBy(40)
            rule.onNodeWithTag("room-description-more").assertDoesNotExist()
        }
    }

    private fun capture(name: String) {
        val image = rule.onRoot().captureToImage().asAndroidBitmap()
        val file = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, name)
        file.outputStream().use { image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }
}

package com.example.starborn.ui.dialogue

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DialogueSpeakerStyleTest {

    @Test
    fun `core crew and antagonist resolve distinct signature palettes`() {
        val nova = resolveDialogueSpeakerPalette("Nova", hasPortrait = true)
        val jed = resolveDialogueSpeakerPalette("Jed", hasPortrait = true)
        val zeke = resolveDialogueSpeakerPalette("Zeke", hasPortrait = true)
        val orion = resolveDialogueSpeakerPalette("Orion", hasPortrait = true)
        val gh0st = resolveDialogueSpeakerPalette("Gh0st", hasPortrait = true)
        val vale = resolveDialogueSpeakerPalette("Arden Vale", hasPortrait = true)

        val accents = setOf(nova.accent, jed.accent, zeke.accent, orion.accent, gh0st.accent, vale.accent)
        assertEquals(6, accents.size)
        assertEquals(DialoguePresentationKind.CHARACTER, nova.kind)
        assertEquals(DialoguePresentationKind.CHARACTER, vale.kind)
    }

    @Test
    fun `portraitless consoles classify as terminal and blank speakers as narration`() {
        val console = resolveDialogueSpeakerPalette("Stasis Console", hasPortrait = false)
        assertEquals(DialoguePresentationKind.TERMINAL, console.kind)
        assertEquals("TERMINAL", console.eyebrow)

        val narration = resolveDialogueSpeakerPalette("", hasPortrait = false)
        assertEquals(DialoguePresentationKind.NARRATION, narration.kind)

        val radioWithPortrait = resolveDialogueSpeakerPalette("Zeke", hasPortrait = true)
        assertEquals(DialoguePresentationKind.CHARACTER, radioWithPortrait.kind)
        assertNotEquals(console.accent, radioWithPortrait.accent)

        val radioEyebrow = resolveDialogueSpeakerPalette("Zeke", hasPortrait = true, isRadio = true)
        assertEquals(DialoguePresentationKind.CHARACTER, radioEyebrow.kind)
        assertEquals("RADIO", radioEyebrow.eyebrow)
        assertEquals(radioWithPortrait.accent, radioEyebrow.accent)
    }

    @Test
    fun `formatDialogueText isolates leading stage directions and preserves plain speech`() {
        val plain = formatDialogueText("Check the conduit before leaving.")
        assertEquals("Check the conduit before leaving.", plain.displayText)
        assertTrue(plain.italicRanges.isEmpty())

        val staged = formatDialogueText("[She taps the relay casing.] Relax, Jed.")
        assertEquals("She taps the relay casing.\nRelax, Jed.", staged.displayText)
        assertEquals(listOf(0 until "She taps the relay casing.".length), staged.italicRanges)
    }
}

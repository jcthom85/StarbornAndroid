package com.example.starborn.shared.puzzle

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ChoirPhraseTest {
    @Test fun aCollisionReplacesTheOccupiedNoteAndKeepsTheGapSilent() {
        val original = ChoirPhrase(-1, -1, -1)
        assertEquals(listOf(1f, 1.25f, null, 1.67f), (0..3).map(original::pitchAt))
        for ((beat, voice) in mapOf(0 to "Orion", 1 to "Gh0st", 3 to "Zeke")) {
            val collision = ChoirPhrase(beat, 1, 1)
            assertTrue(collision.readout.contains("Nova covers $voice"))
            assertEquals(1.5f, collision.pitchAt(beat))
            assertNull(collision.pitchAt(2))
        }
    }

    @Test fun theLastBeatDependsOnBreathAndNovasPitchDependsOnVoicing() {
        val open = ChoirPhrase(2, 1, 1)
        assertEquals(listOf(1f, 1.25f, 1.5f, 1.67f), (0..3).map(open::pitchAt))
        assertNull(open.copy(breath = 0).pitchAt(3))
        assertEquals(1.5f, open.copy(breath = 2).pitchAt(3))
        assertEquals(1f, open.copy(interval = 0).pitchAt(2))
        assertEquals(.8f, open.copy(interval = 2).pitchAt(2))
        for (i in 0..2) assertEquals(choirSelectionPitch("interval", i), open.copy(interval = i).pitchAt(2))
    }
}

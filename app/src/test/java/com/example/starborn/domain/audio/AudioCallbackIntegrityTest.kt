package com.example.starborn.domain.audio

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.domain.model.DialogueLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** A02: Verifies the shared wrench tap cue across Workshop (W1) and Memory Stair (W6). */
class AudioCallbackIntegrityTest {
    private val reader = AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance)
    private val lines = reader.readList<DialogueLine>("dialogue.json")

    @Test
    fun workshopAndMemoryStairShareTheSameWrenchCueAndPreserveCaptions() {
        val workshop = lines.single { it.id == "jed_w1_mq01_workshop_brief_1" }
        val stair = lines.single { it.id == "w6_mq29_refuse_jed_revision_line_1" }

        val replay = lines.single { it.id == "w6_mq29_refuse_jed_revision_echo" }
        val lamp = lines.single { it.id == "jed_w1_mq01_workshop_lamp" }
        assertEquals("sfx_jed_bench_taps", workshop.voiceCue)
        assertTrue(workshop.text.contains("second tap"))
        assertTrue(lamp.text.startsWith(stair.text))
        assertEquals(stair.text, replay.text)
        for (line in listOf(stair, replay)) {
            assertEquals(workshop.voiceCue, line.voiceCue)
            assertEquals(lamp.speaker, line.speaker)
        }
        val intake = lines.single { it.id == "astra_pair_zeke_orion_w2" }
        assertEquals("sfx_astra_intake", intake.voiceCue)
        assertEquals(intake.voiceCue, lines.single { it.id == "w6_mq29_refuse_astra_revision_return" }.voiceCue)

        val assets = listOf(File("src/main/assets"), File("app/src/main/assets")).first { it.exists() }
        for (cue in listOf(workshop.voiceCue, intake.voiceCue)) {
            assertTrue(File(assets, "audio_catalog.json").readText().contains("\"$cue\""))
            assertTrue(File(assets, "audio_bindings.json").readText().contains("\"$cue\""))
            val wav = File(assets.parentFile, "res/raw/$cue.wav")
            assertTrue(wav.length() > 60_000L)
        }
    }
}

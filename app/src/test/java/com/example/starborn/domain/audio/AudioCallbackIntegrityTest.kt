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

        assertEquals("sfx_tinkering_wrench", workshop.voiceCue)
        assertEquals("sfx_tinkering_wrench", stair.voiceCue)
        assertTrue("Workshop line keeps readable mute caption", workshop.text.contains("wrench", ignoreCase = true))
        assertTrue("Memory Stair line keeps readable mute caption", stair.text.contains("wrench", ignoreCase = true))

        val assets = listOf(File("src/main/assets"), File("app/src/main/assets")).first { it.exists() }
        val catalogText = File(assets, "audio_catalog.json").readText()
        assertTrue("sfx_tinkering_wrench must exist in audio_catalog.json", catalogText.contains("\"sfx_tinkering_wrench\""))
    }
}

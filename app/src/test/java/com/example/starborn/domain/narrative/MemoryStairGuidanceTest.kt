package com.example.starborn.domain.narrative

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.domain.model.Quest
import com.example.starborn.domain.model.Room
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoryStairGuidanceTest {
    @Test
    fun arrivalJournalAndLockedExitLeaveTheResponseOpen() {
        val reader = AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance)
        val room = reader.readList<Room>("rooms.json").single { it.id == "source_memory_stair" }
        val quest = reader.readList<Quest>("quests.json").single { it.id == "w6_mq29" }
        val stage = quest.stages.first()
        val directions = listOf(
            room.description, requireNotNull(room.blockedDirections?.get("east")?.messageLocked),
            quest.summary, quest.description, stage.description, stage.tasks.first().text
        )
        for (text in directions) {
            assertFalse(text, text.contains("refuse", ignoreCase = true))
            assertFalse(text, text.contains("reject", ignoreCase = true))
        }
        for (landmark in listOf("Jed's door", "cargo pod wreckage", "Foundry catwalk")) {
            assertTrue(room.description.contains(landmark))
        }
    }
}

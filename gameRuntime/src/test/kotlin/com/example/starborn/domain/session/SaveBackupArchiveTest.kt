package com.example.starborn.domain.session

import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SaveBackupArchiveTest {
    @Test
    fun exportAndImportBackupArchive_roundTripsSlotsQuicksaveAndAutosaveAcrossDirectories() = runBlocking {
        val sourceDir = File(System.getProperty("java.io.tmpdir"), "starborn-backup-src-${System.nanoTime()}").apply { mkdirs() }
        val targetDir = File(System.getProperty("java.io.tmpdir"), "starborn-backup-dst-${System.nanoTime()}").apply { mkdirs() }
        try {
            val source = GameSessionPersistence(sourceDir)
            val slot1State = GameSessionState(
                worldId = "world_3",
                hubId = "spire_lower",
                roomId = "spire_noodle_row",
                playerId = "nova",
                playerLevel = 8,
                playerXp = 2400,
                playerAp = 18,
                playerCredits = 920,
                partyMembers = listOf("nova", "zeke", "orion", "gh0st"),
                inventory = mapOf("medkit" to 4, "angler_field_medallion" to 1),
                completedMilestones = setOf("ms_w1_complete", "ms_w2_complete")
            )
            val slot7State = slot1State.copy(
                worldId = "world_6",
                roomId = "source_threshold",
                playerLevel = 12,
                playerCredits = 1850,
                completedMilestones = slot1State.completedMilestones + "ms_game_complete"
            )
            val quickState = slot1State.copy(roomId = "astra_lounge", playerCredits = 1110)

            source.writeSlot(1, slot1State)
            source.writeSlot(7, slot7State)
            source.writeQuickSave(quickState)
            source.writeAutosave(slot1State)

            val archiveBytes = source.exportBackupArchive()
            assertTrue("Expected non-empty ZIP archive", archiveBytes.size > 128)

            val target = GameSessionPersistence(targetDir)
            val importedCount = target.importBackupArchive(archiveBytes)
            assertEquals(4, importedCount)

            val restoredSlot1 = target.readSlot(1)
            val restoredSlot7 = target.readSlot(7)
            val restoredQuick = target.readQuickSave()
            val restoredAuto = target.readAutosave()

            assertNotNull(restoredSlot1)
            assertEquals("spire_noodle_row", restoredSlot1?.roomId)
            assertEquals(920, restoredSlot1?.playerCredits)
            assertEquals(mapOf("medkit" to 4, "angler_field_medallion" to 1), restoredSlot1?.inventory)

            assertNotNull(restoredSlot7)
            assertEquals("source_threshold", restoredSlot7?.roomId)
            assertTrue("ms_game_complete" in restoredSlot7!!.completedMilestones)

            assertEquals("astra_lounge", restoredQuick?.roomId)
            assertEquals("spire_noodle_row", restoredAuto?.roomId)
        } finally {
            sourceDir.deleteRecursively()
            targetDir.deleteRecursively()
        }
    }

    @Test
    fun importBackupArchive_rejectsCorruptBytesWithoutOverwritingExistingSlot() = runBlocking {
        val dir = File(System.getProperty("java.io.tmpdir"), "starborn-backup-corrupt-${System.nanoTime()}").apply { mkdirs() }
        try {
            val persistence = GameSessionPersistence(dir)
            val existing = GameSessionState(
                worldId = "world_2",
                roomId = "sector9_camp",
                playerId = "nova",
                playerLevel = 5,
                playerCredits = 450,
                partyMembers = listOf("nova", "zeke")
            )
            persistence.writeSlot(2, existing)

            var threw = false
            try {
                persistence.importBackupArchive("not-a-valid-zip-archive".toByteArray())
            } catch (_: IllegalArgumentException) {
                threw = true
            }
            assertTrue("Expected IllegalArgumentException on corrupt archive", threw)
            assertEquals("sector9_camp", persistence.readSlot(2)?.roomId)
            assertEquals(450, persistence.readSlot(2)?.playerCredits)
        } finally {
            dir.deleteRecursively()
        }
    }
}

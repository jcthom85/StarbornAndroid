package com.example.starborn.desktop

import org.junit.Assert.*
import org.junit.Test
import java.nio.file.Files

class DesktopRewardGearTest {
    @Test fun ownedRewardGearCanBeEquippedWithoutAndroidUnlockListeners() {
        val directory = Files.createTempDirectory("starborn-reward-gear-").toFile()
        val services = DesktopAppServices(directory, RecordingAudioDriver())
        try {
            assertTrue(services.startNewGame())
            val exploration = services.exploration
            assertEquals("mining_pistol", services.sessionStore.state.value.equippedWeapons["nova"])
            assertEquals("nova_flux_liner", services.sessionStore.state.value.equippedArmors["nova"])
            exploration.equipWeapon("nova", "nova_laser_blaster")
            assertEquals("mining_pistol", services.sessionStore.state.value.equippedWeapons["nova"])
            // Isolated reward-acquisition fixture, not a claim of desktop UI campaign traversal.
            services.inventoryService.addItem("nova_laser_blaster")
            services.inventoryService.addItem("heat_liner")
            exploration.equipWeapon("nova", "nova_laser_blaster")
            exploration.equipArmor("nova", "heat_liner")
            assertEquals("nova_laser_blaster", services.sessionStore.state.value.equippedWeapons["nova"])
            assertEquals("heat_liner", services.sessionStore.state.value.equippedArmors["nova"])
            assertTrue("nova_laser_blaster" in services.sessionStore.state.value.unlockedWeapons)
            assertTrue("heat_liner" in services.sessionStore.state.value.unlockedArmors)
        } finally { services.close(); directory.deleteRecursively() }
    }
}

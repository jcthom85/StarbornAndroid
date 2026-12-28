package com.example.starborn.feature.entitlement

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FullGameAccessPolicyTest {

    @Test
    fun world1LocationsAreNeverDemoGated() {
        assertFalse(FullGameAccessPolicy.isDemoGatedLocation("world_1", "pit_nova_bunk", "hub_1_colony"))
        assertFalse(FullGameAccessPolicy.isDemoGatedLocation("world_1", "launch_pod", "hub_2_launch"))
        assertFalse(FullGameAccessPolicy.isDemoGatedLocation(null, "workshop", null))
    }

    @Test
    fun postWorld1LocationsAreDemoGated() {
        assertTrue(FullGameAccessPolicy.isDemoGatedLocation("world_2", "sector9_crash_site", "hub_3_sector9"))
        assertTrue(FullGameAccessPolicy.isDemoGatedLocation("world_3", "spire_noodle_row", "spire_lower"))
        assertTrue(FullGameAccessPolicy.isDemoGatedLocation("world_6", "source_threshold", "hub_6_source"))
        // Safety guard even if worldId is temporarily null/stale
        assertTrue(FullGameAccessPolicy.isDemoGatedLocation(null, "sector9_crash_site", null))
        assertTrue(FullGameAccessPolicy.isDemoGatedLocation(null, null, "hub_3_sector9"))
    }

    @Test
    fun crashCinematicPlaysUninterruptedThenDemoGateTriggersAtCrashSite() {
        val demoState = FullGameEntitlementUiState(
            playPurchaseUnlocked = false,
            betaFounderUnlocked = false
        )

        // While scene_launch_crash is playing, gate must stay hidden
        assertFalse(
            FullGameAccessPolicy.shouldShowDemoGate(
                worldId = "world_2",
                roomId = "sector9_crash_site",
                hubId = "hub_3_sector9",
                entitlement = demoState,
                cinematicActive = true
            )
        )

        // The moment scene_launch_crash finishes at sector9_crash_site, gate appears
        assertTrue(
            FullGameAccessPolicy.shouldShowDemoGate(
                worldId = "world_2",
                roomId = "sector9_crash_site",
                hubId = "hub_3_sector9",
                entitlement = demoState,
                cinematicActive = false
            )
        )
    }

    @Test
    fun betaFounderAndPlayPurchaseUnlockWorld2Immediately() {
        val betaFounder = FullGameEntitlementUiState(betaFounderUnlocked = true)
        assertEquals(UnlockSource.BETA_FOUNDER, betaFounder.unlockSource)
        assertTrue(betaFounder.hasFullAccess)
        assertFalse(
            FullGameAccessPolicy.shouldShowDemoGate(
                worldId = "world_2",
                roomId = "sector9_crash_site",
                hubId = "hub_3_sector9",
                entitlement = betaFounder,
                cinematicActive = false
            )
        )

        val purchased = FullGameEntitlementUiState(playPurchaseUnlocked = true)
        assertEquals(UnlockSource.PLAY_PURCHASE, purchased.unlockSource)
        assertTrue(purchased.hasFullAccess)
        assertFalse(
            FullGameAccessPolicy.shouldShowDemoGate(
                worldId = "world_2",
                roomId = "sector9_crash_site",
                hubId = "hub_3_sector9",
                entitlement = purchased,
                cinematicActive = false
            )
        )
    }

    @Test
    fun debugForceDemoOverrideAllowsTestingCutoffEvenOnBetaBuild() {
        val simulatedDemo = FullGameEntitlementUiState(
            betaFounderUnlocked = true,
            allowDebugOverride = true,
            debugOverride = AccessOverride.FORCE_DEMO
        )
        assertTrue(simulatedDemo.isDemoMode)
        assertTrue(
            FullGameAccessPolicy.shouldShowDemoGate(
                worldId = "world_2",
                roomId = "sector9_crash_site",
                hubId = "hub_3_sector9",
                entitlement = simulatedDemo,
                cinematicActive = false,
                isTestSession = true
            )
        )

        // Release builds ignore any stored debug override
        val releaseBuild = simulatedDemo.copy(allowDebugOverride = false)
        assertTrue(releaseBuild.hasFullAccess)
        assertEquals(UnlockSource.BETA_FOUNDER, releaseBuild.unlockSource)
    }

    @Test
    fun burgQuestAndNormalTestSessionsAreNotBlockedByDefault() {
        val demoState = FullGameEntitlementUiState(betaFounderUnlocked = false, playPurchaseUnlocked = false)
        assertFalse(
            FullGameAccessPolicy.shouldShowDemoGate(
                worldId = "world_2",
                roomId = "sector9_crash_site",
                hubId = "hub_3_sector9",
                entitlement = demoState,
                cinematicActive = false,
                isBurgQuestSession = true
            )
        )
        assertFalse(
            FullGameAccessPolicy.shouldShowDemoGate(
                worldId = "world_2",
                roomId = "sector9_crash_site",
                hubId = "hub_3_sector9",
                entitlement = demoState,
                cinematicActive = false,
                isTestSession = true
            )
        )
    }
}

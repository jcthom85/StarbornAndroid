package com.example.starborn.feature.entitlement

import java.util.Locale

enum class AccessOverride {
    AUTO,
    FORCE_DEMO,
    FORCE_FULL;

    companion object {
        fun fromStored(value: String?): AccessOverride =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: AUTO
    }
}

enum class UnlockSource {
    NONE,
    PLAY_PURCHASE,
    BETA_FOUNDER,
    DEBUG_OVERRIDE
}

data class FullGameEntitlementUiState(
    val isLoaded: Boolean = true,
    val playPurchaseUnlocked: Boolean = false,
    val betaFounderUnlocked: Boolean = false,
    val debugOverride: AccessOverride = AccessOverride.AUTO,
    val allowDebugOverride: Boolean = false,
    val storePurchaseEnabled: Boolean = true,
    val formattedPrice: String? = null,
    val billingAvailable: Boolean = false,
    val purchaseInProgress: Boolean = false,
    val purchasePending: Boolean = false,
    val restoreInProgress: Boolean = false,
    val statusMessage: String? = null
) {
    val effectiveOverride: AccessOverride
        get() = if (allowDebugOverride) debugOverride else AccessOverride.AUTO

    val unlockSource: UnlockSource
        get() = when (effectiveOverride) {
            AccessOverride.FORCE_DEMO -> UnlockSource.NONE
            AccessOverride.FORCE_FULL -> UnlockSource.DEBUG_OVERRIDE
            AccessOverride.AUTO -> when {
                playPurchaseUnlocked -> UnlockSource.PLAY_PURCHASE
                betaFounderUnlocked -> UnlockSource.BETA_FOUNDER
                else -> UnlockSource.NONE
            }
        }

    val hasFullAccess: Boolean
        get() = unlockSource != UnlockSource.NONE

    val isDemoMode: Boolean
        get() = isLoaded && !hasFullAccess
}

/**
 * Pure access policy governing the World 1 free demo cutoff (right after the Planetary Impact
 * crash cinematic finishes and warps/autosaves at World 2's Crash Site).
 */
object FullGameAccessPolicy {
    private val WORLD_1_IDS = setOf("world_1", "world1")
    private val POST_DEMO_ROOM_PREFIXES = listOf(
        "sector9_",
        "spire_",
        "foundry_",
        "ring_",
        "orbital_",
        "deep_",
        "zenith_",
        "source_",
        "astra_"
    )
    private val POST_DEMO_HUB_PREFIXES = listOf(
        "hub_3",
        "hub_4",
        "hub_5",
        "hub_6",
        "spire_",
        "foundry_",
        "ring_",
        "source_",
        "astra"
    )

    fun isDemoGatedLocation(
        worldId: String?,
        roomId: String?,
        hubId: String?
    ): Boolean {
        val normWorld = worldId?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (normWorld.isNotEmpty() && normWorld !in WORLD_1_IDS) {
            return true
        }
        val normRoom = roomId?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (normRoom.isNotEmpty() && POST_DEMO_ROOM_PREFIXES.any { normRoom.startsWith(it) }) {
            return true
        }
        val normHub = hubId?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (normHub.isNotEmpty() && POST_DEMO_HUB_PREFIXES.any { normHub.startsWith(it) }) {
            return true
        }
        return false
    }

    fun shouldShowDemoGate(
        worldId: String?,
        roomId: String?,
        hubId: String?,
        entitlement: FullGameEntitlementUiState,
        cinematicActive: Boolean,
        isBurgQuestSession: Boolean = false,
        isTestSession: Boolean = false
    ): Boolean {
        // Never interrupt a cinematic (especially scene_launch_crash!) mid-playback.
        if (cinematicActive) return false
        // Convention booth sampler always runs freely.
        if (isBurgQuestSession) return false
        // Debug/playtest test sessions stay unblocked unless the developer explicitly simulates Demo mode.
        if (isTestSession && entitlement.effectiveOverride != AccessOverride.FORCE_DEMO) return false
        // Never flash the demo gate before persisted ownership finishes loading.
        if (!entitlement.isLoaded) return false
        if (entitlement.hasFullAccess) return false
        return isDemoGatedLocation(worldId = worldId, roomId = roomId, hubId = hubId)
    }
}

package com.example.starborn.feature.entitlement

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.fullGameEntitlementDataStore by preferencesDataStore(name = "full_game_entitlement")

data class StoredEntitlement(
    val betaFounderUnlocked: Boolean = false,
    val playPurchaseUnlocked: Boolean = false,
    val debugOverride: AccessOverride = AccessOverride.AUTO
)

/**
 * Persists entitlement flags in `datastore/full_game_entitlement.preferences_pb`, which is
 * included in Android Auto Backup and device-to-device transfer rules so Beta Founders keep
 * their unlock across updates and phone upgrades.
 */
class FullGameEntitlementStore(context: Context) {
    private val dataStore = context.applicationContext.fullGameEntitlementDataStore

    val state: Flow<StoredEntitlement> = dataStore.data.map { prefs ->
        StoredEntitlement(
            betaFounderUnlocked = prefs[BETA_FOUNDER_UNLOCKED] ?: false,
            playPurchaseUnlocked = prefs[PLAY_PURCHASE_UNLOCKED] ?: false,
            debugOverride = AccessOverride.fromStored(prefs[DEBUG_OVERRIDE])
        )
    }

    suspend fun grantBetaFounderUnlock() {
        dataStore.edit { prefs ->
            if (prefs[BETA_FOUNDER_UNLOCKED] != true) {
                prefs[BETA_FOUNDER_UNLOCKED] = true
            }
        }
    }

    suspend fun setPlayPurchaseUnlocked(unlocked: Boolean) {
        dataStore.edit { prefs ->
            prefs[PLAY_PURCHASE_UNLOCKED] = unlocked
        }
    }

    suspend fun setDebugOverride(override: AccessOverride) {
        dataStore.edit { prefs ->
            prefs[DEBUG_OVERRIDE] = override.name
        }
    }

    companion object {
        private val BETA_FOUNDER_UNLOCKED: Preferences.Key<Boolean> =
            booleanPreferencesKey("beta_founder_unlocked")
        private val PLAY_PURCHASE_UNLOCKED: Preferences.Key<Boolean> =
            booleanPreferencesKey("play_purchase_unlocked")
        private val DEBUG_OVERRIDE: Preferences.Key<String> =
            stringPreferencesKey("debug_override")
    }
}

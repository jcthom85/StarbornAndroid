package com.example.starborn.data.local

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userSettingsDataStore by preferencesDataStore(name = "user_settings")

class UserSettingsStore(context: Context) : GameSettingsStore {
    private val dataStore = context.userSettingsDataStore

    override val settings: Flow<UserSettings> = dataStore.data.map { prefs ->
        UserSettings(
            musicVolume = prefs[MUSIC_VOLUME] ?: 1f,
            sfxVolume = prefs[SFX_VOLUME] ?: 1f,
            voiceVolume = prefs[VOICE_VOLUME] ?: 1f,
            textSpeed = prefs[TEXT_SPEED] ?: 1f,
            autoAdvanceDialogue = prefs[AUTO_ADVANCE_DIALOGUE] ?: false,
            vignetteEnabled = prefs[VIGNETTE_ENABLED] ?: true,
            tutorialsEnabled = prefs[TUTORIALS_ENABLED] ?: true,
            disableScreenshake = prefs[DISABLE_SCREENSHAKE] ?: false,
            autoBrace = prefs[AUTO_BRACE] ?: false,
            disableFlashes = prefs[DISABLE_FLASHES] ?: false,
            disableHaptics = prefs[DISABLE_HAPTICS] ?: false,
            highContrastMode = prefs[HIGH_CONTRAST_MODE] ?: false,
            largeTouchTargets = prefs[LARGE_TOUCH_TARGETS] ?: false,
            oneHandedTargeting = prefs[ONE_HANDED_TARGETING] ?: false,
            themeBandsEnabled = prefs[THEME_BANDS_ENABLED] ?: false,
            fullDirections = prefs[FULL_DIRECTIONS] ?: false,
            modernFieldMenu = prefs[MODERN_FIELD_MENU] ?: true,
            environmentalEffectsQuality = EnvironmentalEffectsQuality.fromId(prefs[stringPreferencesKey("environmental_effects_quality")]),
            showDamageNumbers = prefs[SHOW_DAMAGE_NUMBERS] ?: true
        )
    }

    override suspend fun setEnvironmentalEffectsQuality(value: com.example.starborn.data.local.EnvironmentalEffectsQuality) {
        dataStore.edit { it[stringPreferencesKey("environmental_effects_quality")] = value.name }
    }

    override suspend fun setMusicVolume(value: Float) {
        dataStore.edit { it[MUSIC_VOLUME] = value.coerceIn(0f, 1f) }
    }

    override suspend fun setSfxVolume(value: Float) {
        dataStore.edit { it[SFX_VOLUME] = value.coerceIn(0f, 1f) }
    }

    override suspend fun setVoiceVolume(value: Float) {
        dataStore.edit { it[VOICE_VOLUME] = value.coerceIn(0f, 1f) }
    }

    override suspend fun setTextSpeed(value: Float) {
        dataStore.edit { it[TEXT_SPEED] = value.coerceIn(0.5f, 4f) }
    }

    override suspend fun setAutoAdvanceDialogue(enabled: Boolean) {
        dataStore.edit { it[AUTO_ADVANCE_DIALOGUE] = enabled }
    }

    override suspend fun setVignetteEnabled(enabled: Boolean) {
        dataStore.edit { it[VIGNETTE_ENABLED] = enabled }
    }

    override suspend fun setTutorialsEnabled(enabled: Boolean) {
        dataStore.edit { it[TUTORIALS_ENABLED] = enabled }
    }

    override suspend fun setScreenshakeDisabled(disabled: Boolean) {
        dataStore.edit { it[DISABLE_SCREENSHAKE] = disabled }
    }

    override suspend fun setAutoBrace(enabled: Boolean) {
        dataStore.edit { it[AUTO_BRACE] = enabled }
    }

    override suspend fun setFlashesDisabled(disabled: Boolean) {
        dataStore.edit { it[DISABLE_FLASHES] = disabled }
    }

    override suspend fun setHapticsDisabled(disabled: Boolean) {
        dataStore.edit { it[DISABLE_HAPTICS] = disabled }
    }

    override suspend fun setHighContrastMode(enabled: Boolean) {
        dataStore.edit { it[HIGH_CONTRAST_MODE] = enabled }
    }

    override suspend fun setLargeTouchTargets(enabled: Boolean) {
        dataStore.edit { it[LARGE_TOUCH_TARGETS] = enabled }
    }

    override suspend fun setOneHandedTargeting(enabled: Boolean) {
        dataStore.edit { it[ONE_HANDED_TARGETING] = enabled }
    }

    override suspend fun setThemeBandsEnabled(enabled: Boolean) {
        dataStore.edit { it[THEME_BANDS_ENABLED] = enabled }
    }

    override suspend fun setFullDirections(enabled: Boolean) {
        dataStore.edit { it[FULL_DIRECTIONS] = enabled }
    }
    override suspend fun setModernFieldMenu(enabled: Boolean) {
        dataStore.edit { it[MODERN_FIELD_MENU] = enabled }
    }

    override suspend fun setShowDamageNumbers(enabled: Boolean) {
        dataStore.edit { it[SHOW_DAMAGE_NUMBERS] = enabled }
    }

    companion object {
        private val MUSIC_VOLUME: Preferences.Key<Float> = floatPreferencesKey("music_volume")
        private val SFX_VOLUME: Preferences.Key<Float> = floatPreferencesKey("sfx_volume")
        private val VIGNETTE_ENABLED: Preferences.Key<Boolean> = booleanPreferencesKey("vignette_enabled")
        private val TUTORIALS_ENABLED: Preferences.Key<Boolean> = booleanPreferencesKey("tutorials_enabled")
        private val DISABLE_SCREENSHAKE: Preferences.Key<Boolean> = booleanPreferencesKey("disable_screenshake")
        private val AUTO_BRACE = booleanPreferencesKey("auto_brace")
        private val DISABLE_FLASHES: Preferences.Key<Boolean> = booleanPreferencesKey("disable_flashes")
        private val DISABLE_HAPTICS: Preferences.Key<Boolean> = booleanPreferencesKey("disable_haptics")
        private val SHOW_DAMAGE_NUMBERS: Preferences.Key<Boolean> = booleanPreferencesKey("show_damage_numbers")
        private val HIGH_CONTRAST_MODE: Preferences.Key<Boolean> = booleanPreferencesKey("high_contrast_mode")
        private val LARGE_TOUCH_TARGETS: Preferences.Key<Boolean> = booleanPreferencesKey("large_touch_targets")
        private val ONE_HANDED_TARGETING = booleanPreferencesKey("one_handed_targeting")
        private val THEME_BANDS_ENABLED: Preferences.Key<Boolean> = booleanPreferencesKey("theme_bands_enabled")
        private val VOICE_VOLUME: Preferences.Key<Float> = floatPreferencesKey("voice_volume")
        private val TEXT_SPEED: Preferences.Key<Float> = floatPreferencesKey("text_speed")
        private val AUTO_ADVANCE_DIALOGUE: Preferences.Key<Boolean> = booleanPreferencesKey("auto_advance_dialogue")
        private val FULL_DIRECTIONS = booleanPreferencesKey("full_directions")
        private val MODERN_FIELD_MENU = booleanPreferencesKey("modern_field_menu")
    }
}

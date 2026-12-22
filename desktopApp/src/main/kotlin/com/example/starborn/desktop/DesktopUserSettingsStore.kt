package com.example.starborn.desktop

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.starborn.data.local.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import java.io.File

data class InitialWindowBounds(
    val width: Int,
    val height: Int,
    val x: Int?,
    val y: Int?,
    val isMaximized: Boolean,
    val displayMode: DesktopDisplayMode
)

enum class DesktopDisplayMode(val label: String) {
    WINDOWED("Windowed (1280x800)"),
    BORDERLESS("Borderless Windowed"),
    FULLSCREEN("Exclusive Fullscreen")
}

/**
 * Desktop implementation of UserSettingsStore using file-backed DataStore.
 */
class DesktopUserSettingsStore(
    baseDir: File = DesktopAppServices.defaultSaveDirectory()
) : com.example.starborn.data.local.GameSettingsStore, AutoCloseable {
    private val settingsJob = kotlinx.coroutines.SupervisorJob()
    private val dataStore: DataStore<Preferences> = PreferenceDataStoreFactory.create(
        scope = kotlinx.coroutines.CoroutineScope(settingsJob + kotlinx.coroutines.Dispatchers.IO),
        produceFile = {
            baseDir.mkdirs()
            File(baseDir, "user_settings.preferences_pb")
        }
    )

    override fun close() { settingsJob.cancel() }

    suspend fun closeAndJoin() {
        settingsJob.cancel()
        settingsJob.join()
    }

    override val settings: Flow<UserSettings> = dataStore.data.map { prefs ->
        UserSettings(
            masterVolume = prefs[MASTER_VOLUME] ?: 1f,
            musicVolume = prefs[MUSIC_VOLUME] ?: 1f,
            sfxVolume = prefs[SFX_VOLUME] ?: 1f,
            ambienceVolume = prefs[AMBIENCE_VOLUME] ?: 1f,
            voiceVolume = prefs[VOICE_VOLUME] ?: 1f,
            uiScale = prefs[UI_SCALE] ?: 1f,
            textSpeed = prefs[TEXT_SPEED] ?: 1f,
            muteWhenUnfocused = prefs[MUTE_WHEN_UNFOCUSED] ?: false,
            autoAdvanceDialogue = prefs[AUTO_ADVANCE_DIALOGUE] ?: false,
            vignetteEnabled = prefs[VIGNETTE_ENABLED] ?: true,
            tutorialsEnabled = prefs[TUTORIALS_ENABLED] ?: true,
            disableScreenshake = prefs[DISABLE_SCREENSHAKE] ?: false,
            autoBrace = prefs[AUTO_BRACE] ?: false,
            disableFlashes = prefs[DISABLE_FLASHES] ?: false,
            disableHaptics = prefs[DISABLE_HAPTICS] ?: false,
            highContrastMode = prefs[HIGH_CONTRAST_MODE] ?: false,
            largeTouchTargets = prefs[LARGE_TOUCH_TARGETS] ?: false,
            themeBandsEnabled = prefs[THEME_BANDS_ENABLED] ?: false,
            fullDirections = prefs[booleanPreferencesKey("full_directions")] ?: false,
            modernFieldMenu = prefs[booleanPreferencesKey("modern_field_menu")] ?: true,
            environmentalEffectsQuality = com.example.starborn.data.local.EnvironmentalEffectsQuality.fromId(prefs[stringPreferencesKey("environmental_effects_quality")]),
            showDamageNumbers = prefs[booleanPreferencesKey("show_damage_numbers")] ?: true
        )
    }

    override suspend fun setMasterVolume(value: Float) {
        dataStore.edit { it[MASTER_VOLUME] = value.coerceIn(0f, 1f) }
    }

    override suspend fun setEnvironmentalEffectsQuality(value: com.example.starborn.data.local.EnvironmentalEffectsQuality) {
        dataStore.edit { it[stringPreferencesKey("environmental_effects_quality")] = value.name }
    }

    override suspend fun setShowDamageNumbers(enabled: Boolean) {
        dataStore.edit { it[booleanPreferencesKey("show_damage_numbers")] = enabled }
    }

    override suspend fun setMusicVolume(value: Float) {
        dataStore.edit { it[MUSIC_VOLUME] = value.coerceIn(0f, 1f) }
    }

    override suspend fun setAmbienceVolume(value: Float) {
        dataStore.edit { it[AMBIENCE_VOLUME] = value.coerceIn(0f, 1f) }
    }

    override suspend fun setUiScale(value: Float) {
        dataStore.edit { it[UI_SCALE] = value.coerceIn(0.75f, 2.5f) }
    }

    override suspend fun setTextSpeed(value: Float) {
        dataStore.edit { it[TEXT_SPEED] = value }
    }

    override suspend fun setMuteWhenUnfocused(enabled: Boolean) {
        dataStore.edit { it[MUTE_WHEN_UNFOCUSED] = enabled }
    }

    override suspend fun setAutoAdvanceDialogue(enabled: Boolean) {
        dataStore.edit { it[AUTO_ADVANCE_DIALOGUE] = enabled }
    }

    override suspend fun setSfxVolume(value: Float) {
        dataStore.edit { it[SFX_VOLUME] = value.coerceIn(0f, 1f) }
    }

    override suspend fun setVoiceVolume(value: Float) {
        dataStore.edit { it[VOICE_VOLUME] = value.coerceIn(0f, 1f) }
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

    override suspend fun setHighContrastMode(enabled: Boolean) {
        dataStore.edit { it[HIGH_CONTRAST_MODE] = enabled }
    }

    val displayMode: Flow<DesktopDisplayMode> = dataStore.data.map { prefs ->
        val modeStr = prefs[DISPLAY_MODE] ?: DesktopDisplayMode.WINDOWED.name
        try {
            DesktopDisplayMode.valueOf(modeStr)
        } catch (_: Throwable) {
            DesktopDisplayMode.WINDOWED
        }
    }

    suspend fun setDisplayMode(mode: DesktopDisplayMode) {
        dataStore.edit { it[DISPLAY_MODE] = mode.name }
    }

    val keyBindings: Flow<DesktopKeyBindings> = dataStore.data.map { prefs ->
        val bindings = DesktopKeyBindings(DesktopAction.entries.mapNotNull { action ->
            prefs[stringPreferencesKey("desktop_key_${action.name.lowercase()}")]?.let { action to it }
        }.toMap())
        // Validate the complete map so valid swaps survive a restart.
        if (DesktopAction.entries.all { bindings.conflict(it, bindings.label(it)) == null }) bindings
        else DesktopKeyBindings()
    }

    suspend fun setKeyBinding(action: DesktopAction, keyName: String) {
        dataStore.edit { prefs ->
            val current = DesktopKeyBindings(DesktopAction.entries.mapNotNull { entry ->
                prefs[stringPreferencesKey("desktop_key_${entry.name.lowercase()}")]?.let { entry to it }
            }.toMap())
            require(current.conflict(action, keyName) == null) { current.conflict(action, keyName).orEmpty() }
            prefs[stringPreferencesKey("desktop_key_${action.name.lowercase()}")] = keyName
        }
    }

    suspend fun resetKeyBindings() {
        dataStore.edit { prefs ->
            DesktopAction.entries.forEach { prefs.remove(stringPreferencesKey("desktop_key_${it.name.lowercase()}")) }
        }
    }

    val windowWidth: Flow<Int> = dataStore.data.map { prefs -> prefs[WINDOW_WIDTH] ?: 1280 }
    val windowHeight: Flow<Int> = dataStore.data.map { prefs -> prefs[WINDOW_HEIGHT] ?: 800 }
    val windowX: Flow<Int?> = dataStore.data.map { prefs -> prefs[WINDOW_X] }
    val windowY: Flow<Int?> = dataStore.data.map { prefs -> prefs[WINDOW_Y] }
    val windowMaximized: Flow<Boolean> = dataStore.data.map { prefs -> prefs[WINDOW_MAXIMIZED] ?: false }

    suspend fun saveWindowBounds(width: Int, height: Int, x: Int?, y: Int?, isMaximized: Boolean) {
        dataStore.edit { prefs ->
            prefs[WINDOW_MAXIMIZED] = isMaximized
            if (!isMaximized) {
                if (width >= 1024) prefs[WINDOW_WIDTH] = width
                if (height >= 700) prefs[WINDOW_HEIGHT] = height
                if (x != null) prefs[WINDOW_X] = x
                if (y != null) prefs[WINDOW_Y] = y
            }
        }
    }

    fun initialWindowBounds(): InitialWindowBounds {
        return kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
            val prefs = dataStore.data.firstOrNull()
            val modeStr = prefs?.get(DISPLAY_MODE)
            val mode = if (modeStr != null) {
                runCatching { DesktopDisplayMode.valueOf(modeStr) }.getOrDefault(DesktopDisplayMode.WINDOWED)
            } else DesktopDisplayMode.WINDOWED
            InitialWindowBounds(
                width = (prefs?.get(WINDOW_WIDTH) ?: 1280).coerceAtLeast(1024),
                height = (prefs?.get(WINDOW_HEIGHT) ?: 800).coerceAtLeast(700),
                x = prefs?.get(WINDOW_X),
                y = prefs?.get(WINDOW_Y),
                isMaximized = prefs?.get(WINDOW_MAXIMIZED) ?: false,
                displayMode = mode
            )
        }
    }

    override suspend fun setThemeBandsEnabled(enabled: Boolean) {
        dataStore.edit { it[THEME_BANDS_ENABLED] = enabled }
    }

    override suspend fun setHapticsDisabled(enabled: Boolean) {
        dataStore.edit { it[booleanPreferencesKey("disable_haptics")] = enabled }
    }

    override suspend fun setLargeTouchTargets(enabled: Boolean) {
        dataStore.edit { it[booleanPreferencesKey("large_touch_targets")] = enabled }
    }

    override suspend fun setFullDirections(enabled: Boolean) {
        dataStore.edit { it[booleanPreferencesKey("full_directions")] = enabled }
    }
    override suspend fun setModernFieldMenu(enabled: Boolean) {
        dataStore.edit { it[booleanPreferencesKey("modern_field_menu")] = enabled }
    }

    companion object {
        private val MASTER_VOLUME = floatPreferencesKey("master_volume")
        private val MUSIC_VOLUME = floatPreferencesKey("music_volume")
        private val AMBIENCE_VOLUME = floatPreferencesKey("ambience_volume")
        private val SFX_VOLUME = floatPreferencesKey("sfx_volume")
        private val VOICE_VOLUME = floatPreferencesKey("voice_volume")
        private val UI_SCALE = floatPreferencesKey("ui_scale")
        private val TEXT_SPEED = floatPreferencesKey("text_speed")
        private val MUTE_WHEN_UNFOCUSED = booleanPreferencesKey("mute_when_unfocused")
        private val AUTO_ADVANCE_DIALOGUE = booleanPreferencesKey("auto_advance_dialogue")
        private val VIGNETTE_ENABLED = booleanPreferencesKey("vignette_enabled")
        private val TUTORIALS_ENABLED = booleanPreferencesKey("tutorials_enabled")
        private val DISABLE_SCREENSHAKE = booleanPreferencesKey("disable_screenshake")
        private val AUTO_BRACE = booleanPreferencesKey("auto_brace")
        private val DISABLE_FLASHES = booleanPreferencesKey("disable_flashes")
        private val DISABLE_HAPTICS = booleanPreferencesKey("disable_haptics")
        private val HIGH_CONTRAST_MODE = booleanPreferencesKey("high_contrast_mode")
        private val LARGE_TOUCH_TARGETS = booleanPreferencesKey("large_touch_targets")
        private val THEME_BANDS_ENABLED = booleanPreferencesKey("theme_bands_enabled")
        private val DISPLAY_MODE = stringPreferencesKey("display_mode")
        private val WINDOW_WIDTH = androidx.datastore.preferences.core.intPreferencesKey("window_width")
        private val WINDOW_HEIGHT = androidx.datastore.preferences.core.intPreferencesKey("window_height")
        private val WINDOW_X = androidx.datastore.preferences.core.intPreferencesKey("window_x")
        private val WINDOW_Y = androidx.datastore.preferences.core.intPreferencesKey("window_y")
        private val WINDOW_MAXIMIZED = androidx.datastore.preferences.core.booleanPreferencesKey("window_maximized")
    }
}

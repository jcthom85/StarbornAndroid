package com.example.starborn.domain.audio

import com.example.starborn.domain.cinematic.CinematicStep
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import java.util.Locale

@JsonClass(generateAdapter = true)
data class AudioBindings(
    val music: Map<String, String> = emptyMap(),
    @Json(name = "node_music") val nodeMusic: Map<String, String> = emptyMap(),
    @Json(name = "room_music") val roomMusic: Map<String, String> = emptyMap(),
    @Json(name = "combat_music") val combatMusic: Map<String, String> = emptyMap(),
    val ambience: Map<String, String> = emptyMap(),
    val weather: Map<String, String> = emptyMap(),
    val ui: Map<String, String> = emptyMap(),
    val battle: Map<String, String> = emptyMap(),
    @Json(name = "world2_beds") val world2Beds: Map<String, Map<String, Float>> = emptyMap()
)

enum class AudioCueType {
    MUSIC,
    AMBIENT,
    UI,
    BATTLE,
    VOICE
}

data class VoiceoverPlan(
    val commands: List<AudioCommand>,
    val estimatedDurationMs: Long
)

class AudioRouter(
    private val bindings: AudioBindings,
    private val catalog: AudioCatalog? = null,
    private val defaultFadeMs: Long = 600L
) {

    private var currentMusic: String? = null

    fun carriesWardenMusic(roomId: String?, enemyIds: List<String>): Boolean =
        roomId == "launch_bay" && "the_iron_warden" in enemyIds && currentMusic == "music_w1_boss_warden"
    private var currentMusicSuite: String? = null
    private val lastSuiteTrack = mutableMapOf<String, String>()
    private var currentAmbient: String? = null
    private var currentAmbientLayers: Set<String> = emptySet()
    private var managedBeds = emptyMap<String, Float>()
    private var musicGain: Float = 1f
    private var ambientGain: Float = 1f

    fun commandsForRoom(
        hubId: String?,
        roomId: String?,
        weatherId: String? = null,
        tags: Set<String> = emptySet(),
        suppressMusic: Boolean = false,
        hubNodeId: String? = null,
        worldId: String? = null,
        musicOverride: String? = null,
        fadeOverrideMs: Long? = null,
        ambientOverride: String? = null,
        session: com.example.starborn.domain.session.GameSessionState? = null,
        postponeLandingScore: Boolean = false
    ): List<AudioCommand> {
        val commands = mutableListOf<AudioCommand>()

        val mix = if (session != null && roomId != null && ambientOverride == null) {
            bindings.world2Beds[roomId]?.let {
                World2Sound.mix(roomId, it, session, musicOverride == "music_zeke_theme", postponeLandingScore)
            }
        } else null
        val rawMusicBinding = if (suppressMusic || mix?.silent == true) {
            null
        } else {
            musicOverride.normalize()
                ?: roomId?.let { bindings.roomMusic[it] }.normalize()
                ?: hubNodeId?.let { bindings.nodeMusic[it] }.normalize()
                ?: hubId?.let { bindings.music[it] }.normalize()
                ?: worldId?.let { bindings.music[it] }.normalize()
                ?: findTracksByTags(tags, AudioCueType.MUSIC).firstOrNull()
        }
        val (resolvedSuiteId, desiredMusic) = resolveSuiteSelection(rawMusicBinding)

        val desiredAmbientLayers = parseCueLayers(
            ambientOverride ?: roomId?.let { bindings.ambience[it] } ?: hubId?.let { bindings.ambience[it] }
        )
        // A blank override requests silence, including weather and tag fallbacks.
        val suppressAmbience = ambientOverride?.isBlank() == true
        val weatherLayers = if (suppressAmbience) emptyList() else parseCueLayers(weatherId?.let { bindings.weather[it] })
        val ambientFromTags = if (!suppressAmbience && desiredAmbientLayers.isEmpty() && weatherLayers.isEmpty()) {
            findTracksByTags(tags, AudioCueType.AMBIENT)
        } else emptyList()
        val combinedAmbientLayers = mix?.beds?.keys?.toList() ?: (desiredAmbientLayers + weatherLayers + ambientFromTags).distinct()
        val desiredAmbientSet = combinedAmbientLayers.toSet()

        if (desiredMusic != currentMusic) {
            currentMusic?.let { prev ->
                val baseOut = trackMetadata(prev)?.fadeOutMs ?: defaultFadeMs
                commands += AudioCommand.Stop(
                    AudioCueType.MUSIC,
                    prev,
                    fadeMs = fadeOverrideMs?.let { maxOf(baseOut, it) } ?: baseOut
                )
            }
            desiredMusic?.let { next ->
                val meta = trackMetadata(next)
                val suiteMeta = resolvedSuiteId?.let { catalog?.suite(it) }
                val baseIn = suiteMeta?.fadeInMs ?: meta?.fadeInMs ?: defaultFadeMs
                commands += AudioCommand.Play(
                    AudioCueType.MUSIC,
                    next,
                    loop = meta?.loop ?: true,
                    fadeMs = fadeOverrideMs?.let { maxOf(baseIn, it + 150L) } ?: baseIn,
                    gain = mix?.let { World2Sound.scoreGain(next) } ?: meta?.gain ?: 1f,
                    loopStartMs = meta?.loopStartMs,
                    loopEndMs = meta?.loopEndMs
                )
            }
            currentMusic = desiredMusic
            currentMusicSuite = resolvedSuiteId
            musicGain = 1f
        } else {
            currentMusicSuite = resolvedSuiteId
        }

        val nextBeds = mix?.beds.orEmpty()
        if (desiredAmbientSet != currentAmbientLayers || nextBeds != managedBeds) {
            val toStop = currentAmbientLayers - desiredAmbientSet
            toStop.forEach { cue ->
                val baseOut = trackMetadata(cue)?.fadeOutMs ?: defaultFadeMs
                commands += AudioCommand.Stop(
                    AudioCueType.AMBIENT,
                    cue,
                    fadeMs = fadeOverrideMs?.let { maxOf(baseOut, it) } ?: baseOut
                )
            }
            val toStart = combinedAmbientLayers.filter { it !in currentAmbientLayers || managedBeds[it] != nextBeds[it] }
            toStart.forEach { cue ->
                val meta = trackMetadata(cue)
                val baseIn = meta?.fadeInMs ?: defaultFadeMs
                commands += AudioCommand.Play(
                    AudioCueType.AMBIENT,
                    cue,
                    loop = meta?.loop ?: true,
                    fadeMs = when {
                        cue in currentAmbientLayers -> 450L
                        mix != null && cue == "amb_astra_interior" && roomId?.startsWith("sector9_hangar_") == true -> 2200L
                        postponeLandingScore -> 650L
                        else -> fadeOverrideMs?.let { maxOf(baseIn, it + 150L) } ?: baseIn
                    },
                    managedBed = mix != null,
                    retarget = cue in currentAmbientLayers,
                    gain = nextBeds[cue] ?: meta?.gain ?: 0.85f,
                    loopStartMs = meta?.loopStartMs,
                    loopEndMs = meta?.loopEndMs
                )
            }
            managedBeds = nextBeds
            currentAmbientLayers = desiredAmbientSet
            currentAmbient = combinedAmbientLayers.firstOrNull()
            ambientGain = 1f
        }

        return commands
    }

    fun commandsForUi(event: String, pan: Float = 0f, humanize: Boolean = true): List<AudioCommand> {
        val eventKey = event.normalize()
        val mapped = bindings.ui[event]
            ?: eventKey?.let { bindings.ui[it] }
            ?: when (eventKey) {
                "sfx_hub_node_select" -> bindings.ui["click"] ?: "sfx_ui_button_click"
                "sfx_room_transition" -> "ui_room_move"
                else -> eventKey?.takeIf { key ->
                    catalog?.cue(key) != null || bindings.ui.values.any { it.normalize() == key }
                }
            }
        val normalized = mapped.normalize() ?: return emptyList()
        val meta = cueMetadata(normalized)
        val baseGain = meta?.gain ?: 1f
        val shouldMicroVary = humanize && shouldHumanizeUiCue(normalized)
        val pitch = if (shouldMicroVary) 0.97f + kotlin.random.Random.nextFloat() * 0.06f else 1f
        val gainJitter = if (shouldMicroVary) 0.96f + kotlin.random.Random.nextFloat() * 0.06f else 1f
        return listOf(
            AudioCommand.Play(
                AudioCueType.UI,
                normalized,
                loop = false,
                fadeMs = meta?.fadeInMs ?: 0L,
                gain = (baseGain * gainJitter).coerceIn(0f, 1f),
                // Only committed actions. Combat, puzzle, movement and room taps own their feedback.
                triggerHaptic = eventKey in UI_HAPTIC_EVENTS,
                pitch = pitch,
                pan = pan.coerceIn(-1f, 1f)
            )
        )
    }

    fun commandsForBattle(event: String, pan: Float = 0f): List<AudioCommand> {
        val eventKey = event.normalize()
        val mapped = bindings.battle[event]
            ?: eventKey?.let { bindings.battle[it] }
            ?: eventKey?.takeIf { key ->
                catalog?.cue(key) != null || bindings.battle.values.any { it.normalize() == key }
            }
        val normalized = mapped.normalize() ?: return emptyList()
        val commands = mutableListOf<AudioCommand>()
        val meta = cueMetadata(normalized)
        // Short battle cues must not latch the soundtrack into a quieter mix.
        // Intentional dialogue/cinematic ducking owns its own restore lifecycle.
        val isEngageCue = eventKey in setOf("start", "combat_start", "warden_entry")
        commands += AudioCommand.Play(
            AudioCueType.BATTLE,
            normalized,
            loop = false,
            gain = meta?.gain ?: 1f,
            fadeMs = meta?.fadeInMs ?: 0L,
            triggerHaptic = isEngageCue,
            pan = pan.coerceIn(-1f, 1f)
        )
        return commands
    }

    /**
     * Multi-layer combat impact stack: pairs a stereo-panned primary hit/impact with
     * sub-bass chest punch, crystalline crit/break sweetening, and transient sidechain BGM ducking.
     */
    fun commandsForBattleImpact(
        isCrit: Boolean,
        isHeavy: Boolean = false,
        isShieldBreak: Boolean = false,
        isNormalHit: Boolean = false,
        isResisted: Boolean = false,
        isOpeningPayoff: Boolean = false,
        pan: Float = 0f
    ): List<AudioCommand> {
        val clampedPan = pan.coerceIn(-1f, 1f)
        val commands = mutableListOf<AudioCommand>()
        if (isOpeningPayoff) {
            commands += commandsForBattle("opening_payoff", pan = clampedPan * 0.65f)
        }
        if (isCrit || isHeavy || isOpeningPayoff) {
            val subCmds = commandsForBattle("impact_sub", pan = clampedPan * 0.5f).map { cmd ->
                if (cmd is AudioCommand.Play) {
                    cmd.copy(
                        gain = (cmd.gain * if (isCrit || isOpeningPayoff) 0.86f else 0.64f).coerceIn(0f, 1f),
                        pitch = 0.95f + kotlin.random.Random.nextFloat() * 0.10f
                    )
                } else cmd
            }
            commands += subCmds
        } else if (isResisted) {
            val resistCmds = commandsForBattle("resisted_hit", pan = clampedPan * 0.7f).map { cmd ->
                if (cmd is AudioCommand.Play) {
                    cmd.copy(pitch = 0.94f + kotlin.random.Random.nextFloat() * 0.12f)
                } else cmd
            }
            commands += resistCmds
        } else if (isNormalHit) {
            val lightSub = commandsForBattle("impact_sub", pan = clampedPan * 0.5f).map { cmd ->
                if (cmd is AudioCommand.Play) {
                    cmd.copy(
                        gain = (cmd.gain * 0.36f).coerceIn(0f, 1f),
                        pitch = 0.95f + kotlin.random.Random.nextFloat() * 0.12f
                    )
                } else cmd
            }
            commands += lightSub
        }
        if (isCrit) {
            val critCmds = commandsForBattle("impact_crit_sweetener", pan = clampedPan * 0.7f).map { cmd ->
                if (cmd is AudioCommand.Play) {
                    cmd.copy(
                        gain = (cmd.gain * 0.88f).coerceIn(0f, 1f),
                        pitch = 0.96f + kotlin.random.Random.nextFloat() * 0.08f
                    )
                } else cmd
            }
            commands += critCmds
        }
        if (isShieldBreak) {
            commands += commandsForBattle("shield_break", pan = clampedPan * 0.75f)
        }
        if (isCrit || isShieldBreak || isHeavy || isOpeningPayoff) {
            val duckDepth = when {
                isShieldBreak -> 0.56f
                isOpeningPayoff -> 0.58f
                isCrit -> 0.62f
                else -> 0.72f
            }
            val release = if (isShieldBreak || isCrit || isOpeningPayoff) 220L else 155L
            commands += AudioCommand.TransientDuck(
                type = AudioCueType.MUSIC,
                duckGain = duckDepth,
                attackMs = 14L,
                releaseMs = release
            )
        }
        return commands
    }

    fun commandsForStinger(cueId: String): List<AudioCommand> {
        val normalized = cueId.normalize() ?: return emptyList()
        val meta = cueMetadata(normalized)
        return listOf(
            AudioCommand.Play(
                AudioCueType.BATTLE,
                normalized,
                loop = false,
                gain = meta?.gain ?: 0.9f,
                fadeMs = meta?.fadeInMs ?: 0L,
                triggerHaptic = false
            )
        )
    }

    fun resolveCombatMusicTrack(
        enemyIds: List<String>,
        worldId: String?,
        isBoss: Boolean
    ): String? {
        for (rawEnemyId in enemyIds) {
            val normalizedEnemy = rawEnemyId.normalize() ?: continue
            bindings.combatMusic[normalizedEnemy]?.normalize()?.let { return it }
        }
        val normalizedWorld = worldId.normalize()
        if (normalizedWorld != null) {
            val worldKey = if (isBoss) "${normalizedWorld}_boss" else "${normalizedWorld}_combat"
            bindings.combatMusic[worldKey]?.normalize()?.let { return it }
            bindings.combatMusic[normalizedWorld]?.normalize()?.let { return it }
        }
        return null
    }

    fun voiceoverPlan(cueId: String, duckLayers: Boolean = false): VoiceoverPlan? {
        val normalized = cueId.normalize() ?: return null
        val commands = mutableListOf<AudioCommand>()
        if (duckLayers) {
            commands += duckForCinematic(targetGain = VOICE_DUCK_GAIN, fadeMs = VOICE_DUCK_FADE_MS)
        }
        val meta = cueMetadata(normalized)
        commands += AudioCommand.Play(
            AudioCueType.VOICE,
            normalized,
            loop = false,
            fadeMs = meta?.fadeInMs ?: 0L,
            gain = meta?.gain ?: 1f
        )
        val estimate = meta?.durationMs ?: DEFAULT_VOICE_RESTORE_MS
        return VoiceoverPlan(commands, estimate)
    }

    fun restoreAfterVoiceover(): List<AudioCommand> = restoreAfterCinematic()

    fun restoreLayer(layer: AudioCueType, fadeMs: Long = defaultFadeMs): List<AudioCommand> {
        return when (layer) {
            AudioCueType.MUSIC -> {
                if (musicGain >= 0.99f || currentMusic == null) emptyList()
                else {
                    musicGain = 1f
                    listOf(AudioCommand.Restore(AudioCueType.MUSIC, trackMetadata(currentMusic)?.fadeInMs ?: fadeMs))
                }
            }
            AudioCueType.AMBIENT -> {
                if (ambientGain >= 0.99f || currentAmbientLayers.isEmpty()) emptyList()
                else {
                    ambientGain = 1f
                    val primary = currentAmbient ?: currentAmbientLayers.firstOrNull()
                    listOf(AudioCommand.Restore(AudioCueType.AMBIENT, trackMetadata(primary)?.fadeInMs ?: fadeMs))
                }
            }
            else -> emptyList()
        }
    }

    fun reset(): List<AudioCommand> {
        val commands = mutableListOf<AudioCommand>()
        currentMusic?.let { commands += AudioCommand.Stop(AudioCueType.MUSIC, it, fadeMs = trackMetadata(it)?.fadeOutMs ?: defaultFadeMs) }
        currentAmbientLayers.forEach { cue ->
            commands += AudioCommand.Stop(AudioCueType.AMBIENT, cue, fadeMs = trackMetadata(cue)?.fadeOutMs ?: defaultFadeMs)
        }
        currentMusic = null
        currentMusicSuite = null
        currentAmbient = null
        currentAmbientLayers = emptySet()
        managedBeds = emptyMap()
        musicGain = 1f
        ambientGain = 1f
        return commands
    }

    data class TemporaryMusic(val enter: List<AudioCommand>, val restore: () -> List<AudioCommand>)

    fun temporaryMusic(cueId: String): TemporaryMusic {
        val previous = currentMusic
        val previousGain = if (managedBeds.isNotEmpty() && previous != null && musicGain == 1f)
            World2Sound.scoreGain(previous) ?: musicGain else musicGain
        val normalized = cueId.normalize()
        val enter = commandsForLayerOverride(AudioCueType.MUSIC, cueId, loop = true)
        var restored = false
        return TemporaryMusic(enter) {
            if (restored || currentMusic != normalized) emptyList()
            else {
                restored = true
                if (previous == null) commandsForLayerOverride(AudioCueType.MUSIC, stop = true)
                else commandsForLayerOverride(AudioCueType.MUSIC, previous, gain = previousGain,
                    loop = true, restartFromBeginning = false)
            }
        }
    }

    fun commandsForCinematicMusic(
        step: CinematicStep,
        fadeInMs: Long = defaultFadeMs,
        fadeOutMs: Long = defaultFadeMs
    ): List<AudioCommand> {
        val cue = step.musicCue.normalize()
        return when (cue) {
            "none", "stop", "silence" ->
                commandsForLayerOverride(AudioCueType.MUSIC, stop = true, fadeMs = step.musicFadeOutMs ?: fadeOutMs)
            else ->
                commandsForLayerOverride(AudioCueType.MUSIC, cueId = cue, gain = step.musicGain, fadeMs = fadeInMs)
        }
    }

    fun commandsForLayerOverride(
        layer: AudioCueType,
        cueId: String? = null,
        gain: Float? = null,
        fadeMs: Long? = null,
        loop: Boolean? = null,
        stop: Boolean = false,
        restartFromBeginning: Boolean = false
    ): List<AudioCommand> {
        val commands = mutableListOf<AudioCommand>()
        val resolvedFade = fadeMs ?: defaultFadeMs
        when (layer) {
            AudioCueType.MUSIC -> commands += overrideMusicLayer(cueId, gain, resolvedFade, loop, stop, restartFromBeginning)
            AudioCueType.AMBIENT -> commands += overrideAmbientLayer(cueId, gain, resolvedFade, loop, stop)
            AudioCueType.UI, AudioCueType.BATTLE, AudioCueType.VOICE -> {
                val normalized = cueId.normalize() ?: return emptyList()
                val meta = cueMetadata(normalized)
                commands += AudioCommand.Play(
                    layer,
                    normalized,
                    loop = loop ?: false,
                    fadeMs = meta?.fadeInMs ?: resolvedFade,
                    gain = gain ?: meta?.gain ?: 1f
                )
            }
        }
        return commands
    }

    private fun overrideMusicLayer(
        cueId: String?,
        gain: Float?,
        fadeMs: Long,
        loop: Boolean?,
        stop: Boolean,
        restartFromBeginning: Boolean
    ): List<AudioCommand> {
        val commands = mutableListOf<AudioCommand>()
        val normalized = cueId.normalize()
        when {
            stop -> {
                val target = normalized ?: currentMusic
                if (target != null && currentMusic == target) {
                    val catalogFadeOut = trackMetadata(target)?.fadeOutMs
                    val effectiveFadeOut = if (catalogFadeOut != null) maxOf(catalogFadeOut, fadeMs) else fadeMs
                    commands += AudioCommand.Stop(
                        AudioCueType.MUSIC,
                        target,
                        effectiveFadeOut
                    )
                    currentMusic = null
                    currentMusicSuite = null
                    musicGain = 1f
                }
            }
            normalized != null -> {
                if (normalized != currentMusic || restartFromBeginning) {
                    currentMusic?.let { prev ->
                        commands += AudioCommand.Stop(
                            AudioCueType.MUSIC,
                            prev,
                            trackMetadata(prev)?.fadeOutMs ?: fadeMs
                        )
                    }
                    val meta = trackMetadata(normalized)
                    commands += AudioCommand.Play(
                        AudioCueType.MUSIC,
                        normalized,
                        loop = loop ?: meta?.loop ?: true,
                        fadeMs = meta?.fadeInMs ?: fadeMs,
                        gain = gain ?: meta?.gain ?: 1f,
                        restartFromBeginning = restartFromBeginning,
                        loopStartMs = meta?.loopStartMs,
                        loopEndMs = meta?.loopEndMs
                    )
                    currentMusic = normalized
                    currentMusicSuite = null
                    musicGain = 1f
                } else if (gain != null) {
                    adjustLayerGain(AudioCueType.MUSIC, gain, fadeMs)?.let { commands += it }
                }
            }
            gain != null -> {
                adjustLayerGain(AudioCueType.MUSIC, gain, fadeMs)?.let { commands += it }
            }
        }
        return commands
    }

    private fun overrideAmbientLayer(
        cueId: String?,
        gain: Float?,
        fadeMs: Long,
        loop: Boolean?,
        stop: Boolean
    ): List<AudioCommand> {
        val commands = mutableListOf<AudioCommand>()
        val normalized = cueId.normalize()
        when {
            stop -> {
                if (normalized != null) {
                    if (currentAmbientLayers.contains(normalized)) {
                        commands += AudioCommand.Stop(
                            AudioCueType.AMBIENT,
                            normalized,
                            trackMetadata(normalized)?.fadeOutMs ?: fadeMs
                        )
                        currentAmbientLayers = currentAmbientLayers - normalized
                    }
                } else if (currentAmbientLayers.isNotEmpty()) {
                    currentAmbientLayers.forEach { cue ->
                        commands += AudioCommand.Stop(
                            AudioCueType.AMBIENT,
                            cue,
                            trackMetadata(cue)?.fadeOutMs ?: fadeMs
                        )
                    }
                    currentAmbientLayers = emptySet()
                }
                currentAmbient = currentAmbientLayers.firstOrNull()
                ambientGain = 1f
            }
            normalized != null -> {
                if (!currentAmbientLayers.contains(normalized)) {
                    val meta = trackMetadata(normalized)
                    commands += AudioCommand.Play(
                        AudioCueType.AMBIENT,
                        normalized,
                        loop = loop ?: meta?.loop ?: true,
                        fadeMs = meta?.fadeInMs ?: fadeMs,
                        gain = gain ?: meta?.gain ?: 0.85f,
                        loopStartMs = meta?.loopStartMs,
                        loopEndMs = meta?.loopEndMs
                    )
                    currentAmbientLayers = currentAmbientLayers + normalized
                    currentAmbient = normalized
                    ambientGain = 1f
                } else if (gain != null) {
                    adjustLayerGain(AudioCueType.AMBIENT, gain, fadeMs)?.let { commands += it }
                }
            }
            gain != null -> {
                adjustLayerGain(AudioCueType.AMBIENT, gain, fadeMs)?.let { commands += it }
            }
        }
        return commands
    }

    private fun adjustLayerGain(
        layer: AudioCueType,
        gain: Float,
        fadeMs: Long
    ): AudioCommand? {
        val clamped = gain.coerceIn(0f, 1f)
        return if (clamped >= 0.99f) {
            when (layer) {
                AudioCueType.MUSIC -> musicGain = 1f
                AudioCueType.AMBIENT -> ambientGain = 1f
                else -> Unit
            }
            AudioCommand.Restore(layer, fadeMs)
        } else {
            when (layer) {
                AudioCueType.MUSIC -> musicGain = clamped
                AudioCueType.AMBIENT -> ambientGain = clamped
                else -> Unit
            }
            AudioCommand.Duck(layer, clamped, fadeMs)
        }
    }

    fun duckForCinematic(targetGain: Float = 0.25f, fadeMs: Long = 300L): List<AudioCommand> {
        val commands = mutableListOf<AudioCommand>()
        if (currentMusic != null && musicGain > targetGain) {
            musicGain = targetGain
            commands += AudioCommand.Duck(AudioCueType.MUSIC, gain = targetGain, fadeMs = fadeMs)
        }
        if (currentAmbientLayers.isNotEmpty() && ambientGain > targetGain) {
            ambientGain = targetGain
            commands += AudioCommand.Duck(AudioCueType.AMBIENT, gain = targetGain, fadeMs = fadeMs)
        }
        return commands
    }

    fun restoreAfterCinematic(): List<AudioCommand> {
        val commands = mutableListOf<AudioCommand>()
        commands += restoreLayer(AudioCueType.MUSIC)
        commands += restoreLayer(AudioCueType.AMBIENT)
        return commands
    }

    private fun String?.normalize(): String? =
        this?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?.lowercase(Locale.getDefault())
            ?.replace('-', '_')

    private fun trackMetadata(id: String?): AudioTrackMetadata? = catalog?.track(id)
    private fun cueMetadata(id: String?): AudioCueMetadata? = catalog?.cue(id)

    private fun resolveSuiteSelection(rawBinding: String?): Pair<String?, String?> {
        if (rawBinding == null) return null to null
        if (!rawBinding.startsWith("suite:")) return null to rawBinding
        val suiteId = rawBinding.removePrefix("suite:").normalize() ?: return null to null
        if (currentMusicSuite == suiteId && currentMusic != null) {
            return suiteId to currentMusic
        }
        val candidates = catalog?.suite(suiteId)?.tracks
            ?.mapNotNull { it.normalize() }
            ?.distinct()
            .orEmpty()
        if (candidates.isEmpty()) return null to null
        val prev = lastSuiteTrack[suiteId]
        val pool = if (candidates.size > 1 && prev != null) candidates.filterNot { it == prev } else candidates
        val chosen = if (catalog?.suite(suiteId)?.shuffle != false) pool.random() else pool.first()
        lastSuiteTrack[suiteId] = chosen
        return suiteId to chosen
    }

    private fun parseCueLayers(raw: String?): List<String> =
        raw?.split(',', '+', ';')
            ?.mapNotNull { component -> component.normalize() }
            ?.distinct()
            ?: emptyList()

    private fun findTracksByTags(tags: Set<String>, type: AudioCueType): List<String> {
        if (catalog == null || tags.isEmpty()) return emptyList()
        val normalizedTags = tags.map { it.lowercase(Locale.getDefault()) }.toSet()
        val typeName = when (type) {
            AudioCueType.MUSIC -> "music"
            AudioCueType.AMBIENT -> "ambient"
            else -> return emptyList()
        }
        return catalog.tracks
            .filter { track ->
                track.type.equals(typeName, ignoreCase = true) &&
                    track.tags.any { normalizedTags.contains(it.lowercase(Locale.getDefault())) }
            }
            .mapNotNull { track -> track.id.normalize() }
    }
    companion object {
        private const val DEFAULT_VOICE_RESTORE_MS = 3_200L
        private const val VOICE_DUCK_GAIN = 0.45f
        private const val VOICE_DUCK_FADE_MS = 220L

        private val PITCH_LOCKED_UI_CUES = setOf(
            "sfx_ui_confirm",
            "ui_confirm",
            "ui_title_start",
            "sfx_ui_save_confirm",
            "sfx_ui_skill_unlock",
            "sfx_shop_transaction",
            "sfx_datapad_read",
            "quest_new_stinger",
            "quest_complete_stinger",
            "stinger_rest_recovery",
            "sfx_rest_chime",
            "sfx_fishing_catch",
            "sfx_terminal_hack_success",
            "sfx_workshop_success",
            "sfx_chime_splice",
            "sfx_intro_chime_charge",
            "sfx_astra_chime_elara",
            "sfx_w6_silence_breaks"
        )

        private val UI_HAPTIC_EVENTS = setOf(
            "menu_open", "menu_close", "menu_action", "tab_switch", "item_pickup", "equip_item"
        )

        fun shouldHumanizeUiCue(normalizedCueId: String): Boolean {
            if (normalizedCueId in PITCH_LOCKED_UI_CUES) return false
            if (normalizedCueId.startsWith("stinger_") || normalizedCueId.startsWith("quest_")) return false
            return true
        }

        /**
         * Resolves material-aware footstep foley cue from the destination room ID, environment, or weather.
         * Returns null in acoustically deadened rooms (such as Silent Walkway) where footsteps make no sound.
         */
        fun resolveRoomStepCue(roomId: String?, env: String? = null, weather: String? = null): String? {
            if (roomId.equals("echo_walkway", ignoreCase = true)) return null
            val tokens = "${roomId.orEmpty()}_${env.orEmpty()}_${weather.orEmpty()}".lowercase(Locale.ROOT)
            return when {
                listOf("tide", "beach", "stream", "pool", "sewer", "cove", "grotto", "wetland", "sluice", "rain_gutter", "sunken").any { tokens.contains(it) } ->
                    "sfx_step_water"
                listOf("wilds", "jungle", "canopy", "glade", "brush", "skypark", "forest", "new_world", "thicket", "hollow").any { tokens.contains(it) } ->
                    "sfx_step_foliage"
                listOf("astra", "orbital", "hangar", "gantry", "server", "launch", "bridge", "airlock", "conduit", "lift", "pod", "deck", "vent", "catwalk", "conveyor").any { tokens.contains(it) } ->
                    "sfx_step_metal"
                listOf("mine", "pit", "slag", "foundry", "ridge", "canyon", "dust", "obsidian", "lava", "smelter", "campfire", "dunes").any { tokens.contains(it) } ->
                    "sfx_step_gravel"
                listOf("temple", "archive", "foyer", "hall", "echo", "cathedral", "plaza", "spire", "gallery", "throne", "stasis", "sanctuary", "market").any { tokens.contains(it) } ->
                    "sfx_step_stone"
                else -> "sfx_step_metal"
            }
        }

        /**
         * Maps compass exit direction to subtle stereo soundstage panning (-0.38 Left .. +0.38 Right).
         */
        fun directionToStereoPan(direction: String?): Float {
            return when (direction?.trim()?.lowercase(Locale.ROOT)) {
                "w", "west", "left" -> -0.38f
                "nw", "northwest", "sw", "southwest" -> -0.26f
                "e", "east", "right" -> 0.38f
                "ne", "northeast", "se", "southeast" -> 0.26f
                else -> 0f
            }
        }
    }
}

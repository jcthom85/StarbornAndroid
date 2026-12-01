package com.example.starborn.data.assets

import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IntroCinematicAssetIntegrityTest {

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    @Test
    fun illustratedIntroHasCompleteReadableSequenceAndResolvablePanels() {
        val type = Types.newParameterizedType(List::class.java, CinematicSceneAsset::class.java)
        val scenes = moshi.adapter<List<CinematicSceneAsset>>(type)
            .fromJson(File("src/main/assets/cinematics.json").readText())
            .orEmpty()
        val intro = scenes.single { it.id == "intro_prologue" }
        val steps = intro.steps.orEmpty().filterNotNull()

        assertEquals("illustrated", intro.presentation)
        assertEquals(true, intro.skippable)
        assertEquals("amb_intro_containment_pressure", intro.ambientCue)
        assertEquals(10, steps.size)
        assertTrue(steps.sumOf { it.durationSeconds ?: 0.0 } in 30.0..42.0)

        val completeCopy = steps.joinToString("\n") { it.text.orEmpty() }
        listOf(
            "SECTOR 9 // TWENTY YEARS EARLIER",
            "CONTAINMENT BREACH",
            "Send the signal. Don't let them take it.",
            "Far away in the dark, something answers.",
            "Cut the sound. Seal me in."
        ).forEach { required ->
            assertTrue("Intro is missing required beat: $required", completeCopy.contains(required))
        }
        assertTrue("Intro must cut narrator prelude bloat", !completeCopy.contains("They told us"))
        assertTrue("Intro must cut post-title Pit epilogue bloat", !completeCopy.contains("Only the debt remained"))

        assertTrue("The prologue must not reveal the unknown speaker", steps.none { it.speaker == "Orion" })
        assertTrue("The prologue must not identify Orion in narration", !completeCopy.contains("Orion"))

        val interactiveSteps = steps.filter { it.interaction != null }
        assertEquals("Intro must feature two distinct directional tactile interactions", 2, interactiveSteps.size)
        assertEquals("swipe_up", interactiveSteps[0].interaction?.kind)
        assertEquals("SWIPE UP TO LAUNCH SIGNAL", interactiveSteps[0].interaction?.prompt)
        assertEquals("brass_conduit", interactiveSteps[0].interaction?.effectStyle)
        assertEquals("pull_down", interactiveSteps[1].interaction?.kind)
        assertEquals("PULL DOWN TO SEAL STASIS", interactiveSteps[1].interaction?.prompt)
        assertEquals("cryo_frost", interactiveSteps[1].interaction?.effectStyle)
        assertEquals(true, interactiveSteps[1].interaction?.duckMusicOnHold)

        val beastIndex = steps.indexOfFirst { it.imagePath?.contains("beast_strike") == true }
        val stillnessStep = steps[beastIndex - 1]
        assertEquals("Stasis seal must hold a quiet frozen stillness beat before the beast strikes", "auto", stillnessStep.advanceMode)
        assertEquals("silence", stillnessStep.musicCue)
        assertTrue("Frozen stillness beat should breathe for ~2s before impact", (stillnessStep.durationSeconds ?: 0.0) in 1.8..2.6)

        val beastStrikeStep = steps.single { it.imagePath?.contains("beast_strike") == true }
        assertEquals("none", beastStrikeStep.captionStyle)
        assertEquals("auto", beastStrikeStep.advanceMode)
        assertEquals("sfx_intro_beast_strike", beastStrikeStep.audioCue)
        assertEquals("silence", beastStrikeStep.musicCue)
        val titleCard = steps.single { it.imagePath?.contains("intro_title_wordmark") == true }
        assertEquals("The prologue must land on the title card", "none", titleCard.captionStyle)
        assertEquals("The title card must close intro_prologue before waking in Nova's bunk", titleCard, steps.last())
        val titleCardPath = titleCard.imagePath.orEmpty()
        assertEquals(
            "The title card must use the shipped Starborn wordmark",
            "images/cinematics/intro_title_wordmark",
            titleCardPath.substringBeforeLast('.')
        )
        assertTrue(
            "The title card asset must exist in the asset pack: $titleCardPath",
            File("../world_assets/src/main/assets/$titleCardPath").isFile
        )
        assertEquals("music_intro_title_sting", titleCard.musicCue)
        assertEquals("music_intro_sector9_loop", steps.first().musicCue)
        val sunoLoopWav = File("../world_assets/src/main/assets/audio/music_intro_sector9_loop.wav")
        assertTrue(
            "Suno Sector 9 looping WAV must exist in world_assets",
            sunoLoopWav.isFile && sunoLoopWav.length() > 1_000_000L
        )
        val catalogJson = File("src/main/assets/audio_catalog.json").readText()
        assertTrue(
            "Primary Sector 9 score must be registered as looping in audio_catalog.json",
            catalogJson.contains("\"id\": \"music_intro_sector9_loop\"") &&
                catalogJson.contains("\"loop_start_ms\": 38250") &&
                catalogJson.contains("\"loop_end_ms\": 70765")
        )
        val closingFadeOut = titleCard.fadeOutSeconds ?: 0.0
        assertTrue(
            "The closing title card must dim cleanly into the bunk wake-up fade",
            closingFadeOut > 0.0 && closingFadeOut < (titleCard.durationSeconds ?: 0.0)
        )
        assertTrue("The redundant Shift System card should remain removed", steps.none { it.speaker == "SHIFT SYSTEM" })
        assertTrue("The prologue should cut directly into the bunk", !completeCopy.contains("Nova got"))
        val fadeIn = scenes.single { it.id == "new_game_fade_in" }.steps.orEmpty().filterNotNull().single()
        assertEquals("sfx_intro_wake_hum", fadeIn.audioCue)
        assertTrue(
            "The wake-up fade must stay deliberate without feeling stalled",
            (fadeIn.durationSeconds ?: 0.0) in 3.5..6.0
        )

        val questCopy = File("src/main/assets/quests.json").readText()
        val roomCopy = File("src/main/assets/rooms.json").readText()
        assertTrue("Opening quest must retain immediate quota pressure", questCopy.contains("Quota is due at first cage"))
        assertTrue("Bunk reveal must retain the suppressed quota ticket", roomCopy.contains("CLOSED: WITHIN QUOTA"))
        val unknownDialogue = steps.filter { it.speaker == "????" }
        assertEquals(2, unknownDialogue.size)
        assertTrue(
            "Spoken intro lines must use clean borderless cinema subtitles without gameplay portraits",
            unknownDialogue.all { it.type == "dialogue" && it.captionStyle == "subtitle" && it.portrait == null }
        )
        val illustratedSteps = steps.filter { it.imagePath != null }
        illustratedSteps.zipWithNext().forEach { (current, next) ->
            if (current.imagePath == next.imagePath) {
                assertEquals(current.cameraEndScale, next.cameraStartScale)
                assertEquals(current.cameraEndX ?: 0.0, next.cameraStartX ?: 0.0, 0.001)
                assertEquals(current.cameraEndY ?: 0.0, next.cameraStartY ?: 0.0, 0.001)
            }
        }

        steps.mapNotNull { it.imagePath }.distinct().forEach { imagePath ->
            val file = File("../world_assets/src/main/assets/$imagePath")
            // A stub floor, not a quality bar. It was 100 KB when these panels were multi-megabyte
            // PNGs; the pack now ships WebP at roughly a tenth of that, and the title card -- a
            // wordmark on near-black -- compresses hardest of all at ~90 KB. 20 KB still catches a
            // placeholder or a truncated export, which is all this check was ever for.
            assertTrue("Missing cinematic image: $imagePath", file.isFile && file.length() > 20_000L)
        }
        // Pacing lock. The cold open used to spend 22 of its ~44 seconds on a single still --
        // four consecutive beats on the chime panel -- while the beast reaching the glass, the
        // payoff the whole scene builds to, was the shortest beat in the scene at 2.0s. Both are
        // authoring decisions that drift back silently, because nothing else measures them.
        val panelSeconds = steps
            .filter { !it.imagePath.isNullOrBlank() }
            .groupBy { it.imagePath!! }
            .mapValues { (_, panelSteps) -> panelSteps.sumOf { it.durationSeconds ?: 0.0 } }
        val totalSeconds = panelSeconds.values.sum()

        assertTrue(
            "The cold open should carry at least five distinct panels, found ${panelSeconds.size}",
            panelSeconds.size >= 5
        )
        val hog = panelSeconds.maxByOrNull { it.value }
        assertTrue(
            "No single panel should hold more than 35% of the intro; ${hog?.key} holds " +
                "${"%.0f".format(100.0 * (hog?.value ?: 0.0) / totalSeconds)}%",
            (hog?.value ?: 0.0) / totalSeconds <= 0.35
        )
        val beastStep = steps.single { it.imagePath?.contains("beast_strike") == true }
        val shortest = steps.filter { !it.imagePath.isNullOrBlank() }.minOf { it.durationSeconds ?: 0.0 }
        assertTrue(
            "The beast reaching the glass is the payoff and must hold cleanly on screen",
            (beastStep.durationSeconds ?: 0.0) >= shortest && (beastStep.durationSeconds ?: 0.0) >= 2.8
        )

        steps.mapNotNull { it.portrait }.distinct().forEach { portraitPath ->
            val file = File("../world_assets/src/main/assets/$portraitPath")
            assertTrue("Missing cinematic portrait: $portraitPath", file.isFile && file.length() > 100_000L)
        }
    }

    @Test
    fun allCampaignIllustratedCinematicsFollowTactileLivingPanelsInvariants() {
        val type = Types.newParameterizedType(List::class.java, CinematicSceneAsset::class.java)
        val scenes = moshi.adapter<List<CinematicSceneAsset>>(type)
            .fromJson(File("src/main/assets/cinematics.json").readText())
            .orEmpty()
        val illustrated = scenes.filter { it.presentation == "illustrated" && it.id != "new_game_fade_in" }
        assertTrue("Expected at least 21 campaign illustrated cinematics, found ${illustrated.size}", illustrated.size >= 21)

        illustrated.forEach { scene ->
            val steps = scene.steps.orEmpty().filterNotNull()
            assertTrue("${scene.id} must declare explicit advance_mode on every step",
                steps.all { it.advanceMode in setOf("auto", "tap", "interact") })
            steps.filter { it.advanceMode == "interact" }.forEach { interactive ->
                assertTrue("${scene.id} interact step must define non-blank prompt",
                    !interactive.interaction?.prompt.isNullOrBlank())
            }
        }

        val w2Awakening = illustrated.single { it.id == "scene_w2_orion_awakening" }
        val unsealStep = w2Awakening.steps.orEmpty().filterNotNull().first()
        assertEquals("interact", unsealStep.advanceMode)
        assertEquals("swipe_up", unsealStep.interaction?.kind)
        assertEquals("SWIPE UP TO UNSEAL STASIS", unsealStep.interaction?.prompt)
        assertEquals("cryo_thaw", unsealStep.interaction?.effectStyle)
    }
}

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
        assertTrue(steps.sumOf { it.durationSeconds ?: 0.0 } in 45.0..60.0)

        val completeCopy = steps.joinToString("\n") { it.text.orEmpty() }
        listOf(
            "They told us the sky was sealed to keep us safe.",
            "SECTOR 9 // TWENTY YEARS EARLIER",
            "CONTAINMENT BREACH",
            "Send the signal. Don't let them take it.",
            "Far away in the dark, something answers.",
            "Cut the sound. Seal me in.",
            "The chamber freezes over. The signal keeps calling.",
            "THE PIT // TWENTY YEARS LATER",
            "The signal was forgotten. Only the debt remained."
        ).forEach { required ->
            assertTrue("Intro is missing required beat: $required", completeCopy.contains(required))
        }

        assertTrue("The prologue must not reveal the unknown speaker", steps.none { it.speaker == "Orion" })
        assertTrue("The prologue must not identify Orion in narration", !completeCopy.contains("Orion"))
        val beastStrikeStep = steps.single { it.imagePath?.contains("beast_strike") == true }
        assertEquals("none", beastStrikeStep.captionStyle)
        assertEquals("sfx_intro_beast_strike", beastStrikeStep.audioCue)
        assertEquals("silence", beastStrikeStep.musicCue)
        val titleCard = steps.single { it.imagePath?.contains("intro_title_wordmark") == true }
        assertEquals("The prologue must land on the title card", "none", titleCard.captionStyle)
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
        assertEquals("music_intro_prelude", steps.first().musicCue)
        assertTrue(steps.any { it.musicCue == "music_intro_breach" })
        assertTrue(steps.any { it.musicCue == "music_intro_pit_bridge" })
        val titleFadeOut = titleCard.fadeOutSeconds ?: 0.0
        assertTrue(
            "The title card must dim cleanly into Act IV",
            titleFadeOut > 0.0 && titleFadeOut < (titleCard.durationSeconds ?: 0.0)
        )
        val closingStep = steps.last()
        val closingFadeOut = closingStep.fadeOutSeconds ?: 0.0
        assertTrue(
            "The closing Pit shot must dim into the bunk fade rather than cutting",
            closingFadeOut > 0.0 && closingFadeOut < (closingStep.durationSeconds ?: 0.0)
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
}

package com.example.starborn.data.assets

import com.example.starborn.domain.audio.AudioCatalog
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
        assertEquals(11, steps.size)
        assertTrue(steps.sumOf { it.durationSeconds ?: 0.0 } in 62.2..63.2)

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
        assertTrue(interactiveSteps[1].interaction?.duckMusicOnHold != true)

        val beastIndex = steps.indexOfFirst { it.imagePath?.contains("beast_strike") == true }
        val sealIndex = steps.indexOf(interactiveSteps[1])
        val sealedBeats = steps.subList(sealIndex + 1, beastIndex)
        assertEquals(2, sealedBeats.size)
        val (lock, stillness) = sealedBeats
        assertTrue(sealedBeats.all { it.advanceMode == "auto" && it.captionStyle == "none" && it.musicCue == null })
        assertEquals("sfx_intro_stasis_lock", lock.audioCue)
        assertEquals(null, stillness.audioCue)
        assertTrue(stillness.imagePath.orEmpty().contains("stasis_stillness"))
        assertEquals(2.0, lock.durationSeconds ?: 0.0, 0.0)
        assertEquals(2.5, stillness.durationSeconds ?: 0.0, 0.0)
        assertEquals("none", stillness.vfx)

        val beastStrikeStep = steps.single { it.imagePath?.contains("beast_strike") == true }
        assertEquals("none", beastStrikeStep.captionStyle)
        assertEquals("auto", beastStrikeStep.advanceMode)
        assertEquals("sfx_intro_beast_strike", beastStrikeStep.audioCue)
        assertEquals("stop", beastStrikeStep.musicCue)
        assertEquals(3_800L, beastStrikeStep.musicFadeOutMs)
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
        assertTrue(
            "The widescreen cosmic title backdrop must exist in world_assets",
            File("../world_assets/src/main/assets/images/cinematics/intro_title_space_backdrop.webp").isFile
        )
        assertTrue(
            "The portrait cosmic title backdrop must exist in world_assets",
            File("../world_assets/src/main/assets/images/cinematics/intro_title_space_backdrop_portrait.webp").isFile
        )
        assertEquals(29.2, titleCard.durationSeconds!!.toDouble(), 0.01)
        assertEquals("music_intro_nova_wordmark", titleCard.musicCue)
        assertEquals(8.2, titleCard.fadeOutSeconds!!.toDouble(), 0.01)
        val music = File("../world_assets/src/main/assets/audio/music_intro_nova_wordmark.wav")
        val header = java.nio.ByteBuffer.wrap(music.inputStream().use { it.readNBytes(44) })
            .order(java.nio.ByteOrder.LITTLE_ENDIAN)
        assertEquals(music.length() - 44L, header.getInt(40).toLong())
        val seconds = header.getInt(40).toDouble() / header.getInt(28)
        assertEquals(28.74, seconds, 0.02)
        assertTrue("The full recording must fit the title", seconds <= titleCard.durationSeconds!!)
        val titleLeadIn = steps[steps.lastIndex - 1]
        assertEquals(null, titleLeadIn.imagePath)
        assertEquals(null, titleLeadIn.musicCue)
        assertEquals("music_intro_prologue_pressure", steps.first().musicCue)
        assertTrue(steps.subList(1, steps.lastIndex).filterNot { it == beastStrikeStep }.all { it.musicCue.isNullOrBlank() })
        assertTrue(File("../world_assets/src/main/assets/audio/music_intro_prologue_pressure.wav").isFile)
        val sunoLoopWav = File("../world_assets/src/main/assets/audio/music_intro_sector9_loop.wav")
        assertTrue(
            "Suno Sector 9 looping WAV must exist in world_assets",
            sunoLoopWav.isFile && sunoLoopWav.length() > 1_000_000L
        )
        val catalog = requireNotNull(moshi.adapter(AudioCatalog::class.java)
            .fromJson(File("src/main/assets/audio_catalog.json").readText()))
        val score = requireNotNull(catalog.track("music_intro_sector9_loop"))
        assertTrue("Sector 9 should loop the full track", score.loop)
        assertEquals(null, score.loopStartMs)
        assertEquals(null, score.loopEndMs)
        val closingFadeOut = titleCard.fadeOutSeconds ?: 0.0
        assertTrue(
            "The closing title card must dim cleanly into the bunk wake-up fade",
            closingFadeOut > 0.0 && closingFadeOut < (titleCard.durationSeconds ?: 0.0)
        )
        assertTrue("The redundant Shift System card should remain removed", steps.none { it.speaker == "SHIFT SYSTEM" })
        assertTrue("The prologue should cut directly into the bunk", !completeCopy.contains("Nova got"))
        val fadeInSteps = scenes.single { it.id == "new_game_fade_in" }.steps.orEmpty().filterNotNull()
        assertEquals(2, fadeInSteps.size)
        assertTrue("The bunk fade should have no one-shot cue", fadeInSteps.all { it.audioCue.isNullOrBlank() })
        assertTrue(fadeInSteps.first().text.orEmpty().contains("TWENTY YEARS LATER"))
        val totalFadeInSeconds = fadeInSteps.sumOf { it.durationSeconds ?: 0.0 }
        assertTrue(
            "The wake-up bridge must stay deliberate without feeling stalled",
            totalFadeInSeconds in 3.5..6.0
        )

        val questCopy = File("src/main/assets/quests.json").readText()
        val roomCopy = File("src/main/assets/rooms.json").readText()
        assertTrue("Opening quest must retain immediate quota pressure", questCopy.contains("Quota is due at first cage"))
        assertTrue("Bunk reveal must retain the suppressed quota ticket", roomCopy.contains("CLOSED: WITHIN QUOTA"))
        val unknownDialogue = steps.filter { it.speaker == "????" }
        assertEquals(2, unknownDialogue.size)
        assertTrue(
            "Spoken intro lines must use gameplay dialogue boxes with Orion's portrait while keeping speaker masked as ????",
            unknownDialogue.all {
                it.type == "dialogue" &&
                    it.captionStyle == "dialogue" &&
                    it.portrait?.contains("orion_") == true
            }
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
            assertTrue("Intro prologue panels should ship as WebP: $imagePath", imagePath.endsWith(".webp"))
            val file = File("../world_assets/src/main/assets/$imagePath")
            // A stub floor, not a quality bar. It was 100 KB when these panels were multi-megabyte
            // PNGs; the pack now ships WebP at roughly a tenth of that, and the title card -- a
            // wordmark on near-black -- compresses hardest of all at ~90 KB. 20 KB still catches a
            // placeholder or a truncated export, which is all this check was ever for.
            assertTrue("Missing cinematic image: $imagePath", file.isFile && file.length() > 20_000L)
        }

        val epilogueCredits = scenes.single { it.id == "scene_w6_epilogue_credits" }
        val epilogueSteps = epilogueCredits.steps.orEmpty().filterNotNull()
        val codaIndex = epilogueSteps.indexOfFirst { it.musicCue == "music_nova_farewell" }
        assertTrue("Epilogue credits must reprise Nova’s Farewell", codaIndex >= 0)
        val creditRollSteps = epilogueSteps.subList(codaIndex, epilogueSteps.size)
        assertTrue("Credit roll should carry an earned multi-card curtain call", creditRollSteps.size >= 8)
        assertEquals(42.0, creditRollSteps.sumOf { it.durationSeconds ?: 0.0 }, 0.25)
        assertTrue(creditRollSteps.last().text.isNullOrBlank())
        assertTrue(creditRollSteps.last().imagePath?.contains("diner") == true)
        val creditText = creditRollSteps.joinToString("\n") { it.text.orEmpty() }
        assertTrue("Credit roll must not ship placeholder track title card", !creditText.contains("The Great Frontier"))
        listOf("Hold the Stars", "Junewire", "Nova Vance", "Zeke", "Orion", "Gh0st").forEach { expected ->
            assertTrue("Credit roll missing $expected", creditText.contains(expected))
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
            panelSeconds.size >= 9
        )
        val storyPanelSeconds = panelSeconds.filterKeys { !it.contains("intro_title_wordmark") }
        val storyTotalSeconds = storyPanelSeconds.values.sum()
        val hog = storyPanelSeconds.maxByOrNull { it.value }
        assertTrue(
            "No single story panel should hold more than 35% of the cold-open story beats; ${hog?.key} holds " +
                "${"%.0f".format(100.0 * (hog?.value ?: 0.0) / storyTotalSeconds)}%",
            (hog?.value ?: 0.0) / storyTotalSeconds <= 0.35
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
            steps.filter { !it.text.isNullOrBlank() }.forEach { step ->
                assertTrue("Use the prologue's boxed captions for story text in ${scene.id}: ${step.text}",
                    step.captionStyle != "subtitle")
            }
            steps.filter { it.advanceMode == "interact" }.forEach { interactive ->
                assertTrue("${scene.id} interact step must define non-blank prompt",
                    !interactive.interaction?.prompt.isNullOrBlank())
            }
        }

        val w2Awakening = illustrated.single { it.id == "scene_w2_orion_awakening" }
        val releaseShots = w2Awakening.steps.orEmpty().filterNotNull()
        assertEquals(3, releaseShots.size)
        assertEquals("auto", releaseShots.first().advanceMode)
        assertTrue(releaseShots.first().imagePath.orEmpty().contains("stasis_reprise"))
        assertEquals("interact", releaseShots[1].advanceMode)
        assertEquals("swipe_up", releaseShots[1].interaction?.kind)
        assertEquals(releaseShots.first().imagePath, releaseShots[1].imagePath)
        assertEquals("sfx_w2_stasis_release", releaseShots[1].interaction?.completeAudioCue)
        assertEquals("auto", releaseShots.last().advanceMode)
        assertEquals(null, releaseShots.last().interaction)
        assertTrue(releaseShots.sumOf { it.durationSeconds ?: 0.0 } in 10.0..11.0)
        assertEquals("music_intro_sector9_loop", releaseShots.first().musicCue)
        assertEquals(null, releaseShots.last().musicCue)
        assertEquals(0.24, requireNotNull(releaseShots.first().musicGain).toDouble(), 0.001)
        assertEquals(null, releaseShots.last().musicGain)
        assertEquals("images/cinematics/w2_orion_awakening_brace_v3.png", releaseShots.last().imagePath)
        assertEquals("sfx_w2_orion_first_breath", releaseShots.last().audioCue)
        assertTrue(releaseShots.all { File("../world_assets/src/main/assets/${it.imagePath}").isFile })

        val drill = illustrated.single { it.id == "scene_anchor_drill" }.steps.orEmpty().filterNotNull()
        val offeredHand = drill.indexOfFirst { it.interaction?.kind == "slide_align" }
        assertTrue(offeredHand >= 0)
        assertTrue(drill[offeredHand].imagePath.orEmpty().contains("open_hand"))
        assertTrue(drill[offeredHand + 1].imagePath.orEmpty().contains("drill_circuit"))
        assertEquals("auto", drill[offeredHand + 1].advanceMode)
        assertTrue(drill.all { File("../world_assets/src/main/assets/${it.imagePath}").isFile })

        val cutterSweep = illustrated.single { it.id == "scene_cutter_sweep" }.steps.orEmpty().filterNotNull()
        assertEquals(listOf("sfx_w1_cutter_pass", "sfx_combat_plasma_arc"), cutterSweep.map { it.audioCue })
        assertTrue(cutterSweep.all { it.advanceMode == "auto" && it.captionStyle == "none" })
        assertTrue(File("src/main/res/raw/sfx_w1_cutter_pass.wav").isFile)
        assertTrue(cutterSweep.all { it.imagePath.orEmpty().startsWith("images/cinematics/") })
        val cutoff = illustrated.single { it.id == "scene_cutter_surge" }.steps.orEmpty().filterNotNull()
        assertEquals("sfx_w1_bench_power_cut", cutoff.first().audioCue)
        assertEquals("power_cut,conduit_glow", cutoff.first().vfx)
        assertTrue(cutoff.drop(1).none { it.vfx?.contains("power_cut") == true })
        assertTrue(cutoff.none { it.audioCue == "sfx_combat_plasma_arc" })

        val crash = illustrated.single { it.id == "scene_launch_crash" }.steps.orEmpty().filterNotNull()
        val brace = crash.indexOfFirst { it.interaction?.kind == "hold" }
        assertTrue(brace >= 0)
        assertTrue(crash[brace].imagePath.orEmpty().contains("pod_unbraced"))
        assertTrue(crash[brace + 1].imagePath.orEmpty().contains("pod_brace_storm"))
        assertEquals("auto", crash[brace + 1].advanceMode)
        assertEquals("sfx_crash_impact", crash[crash.lastIndex - 1].audioCue)
        val skid = crash.last()
        assertEquals("sfx_w1_pod_glow_water_skid", skid.audioCue)
        assertEquals("auto", skid.advanceMode)
        assertEquals(null, skid.fadeOutSeconds)
        assertTrue(File("src/main/res/raw/sfx_w1_pod_glow_water_skid.wav").isFile)

        val reply = illustrated.single { it.id == "scene_relic_sync" }.steps.orEmpty().last()
        assertEquals("harmony_receiver_reply", reply?.vfx)
        assertEquals("sfx_w1_resonance_pair", reply?.audioCue)

        val worldOne = illustrated.filter { it.id in setOf("scene_cutter_sweep", "scene_cutter_surge",
            "scene_relic_sync", "scene_w1_lift_separation", "scene_launch_crash", "scene_sq04_hack", "scene_sq05_datapad") }
        assertEquals(7, worldOne.size)
        worldOne.flatMap { it.steps.orEmpty().filterNotNull() }.forEach { shot ->
            assertTrue("Missing World 1 cinematic art: ${shot.imagePath}", File("../world_assets/src/main/assets/${shot.imagePath}").isFile)
        }
        listOf("sfx_w1_bench_power_cut", "sfx_w1_datapad_battery_dead").forEach { cue ->
            assertTrue("Missing World 1 cinematic sound: $cue", File("src/main/res/raw/$cue.wav").isFile)
        }

        val descent = illustrated.single { it.id == "scene_w2_astra_descent" }
        val departure = illustrated.single { it.id == "scene_w2_astra_departure" }
        val flights = listOf(departure, descent)
        for (scene in flights) {
            val shots = scene.steps.orEmpty().filterNotNull()
            assertEquals(setOf("Nova", "Zeke", "Orion", "Gh0st"), shots.mapNotNull { it.speaker }.toSet())
            assertTrue(shots.first().text.isNullOrBlank())
            for (shot in shots) {
                assertTrue(File("../world_assets/src/main/assets/${shot.imagePath}").isFile)
                assertTrue(shot.text.orEmpty().split(" ").size <= 15)
            }
        }
        val route = flights.flatMap { it.steps.orEmpty().filterNotNull() }
        assertTrue(route.sumOf { it.durationSeconds ?: 0.0 } in 40.0..45.0)
        assertEquals(listOf("sfx_w2_astra_launch", "sfx_w2_astra_descent", "sfx_w2_astra_touchdown"),
            route.mapNotNull { it.audioCue })
        assertEquals("sfx_w2_astra_descent", descent.steps.orEmpty().first()?.audioCue)
        val touchdown = descent.steps.orEmpty().filterNotNull().last()
        assertTrue(touchdown.imagePath.orEmpty().contains("touchdown"))
        assertTrue(touchdown.text.orEmpty().contains("Keep the lights off."))
        assertEquals("sfx_w2_astra_touchdown", touchdown.audioCue)
        assertTrue(File("src/main/res/raw/sfx_w2_astra_touchdown.wav").isFile)
        assertTrue(descent.steps.orEmpty().none { it?.audioCue in setOf("sfx_crash_impact", "sfx_w2_astra_launch") })
        listOf("sfx_w2_astra_descent", "sfx_w2_orion_first_breath").forEach { cue ->
            assertTrue(File("src/main/res/raw/$cue.wav").isFile)
        }
        assertTrue(File("../world_assets/src/main/assets/${touchdown.imagePath}").isFile)
        listOf("scene_cutter_sweep", "scene_cutter_surge", "scene_w2_orion_awakening",
            "scene_w2_astra_departure", "scene_w2_astra_descent").forEach { id ->
            assertEquals(id, true, illustrated.single { it.id == id }.fadeOnExit)
        }
    }
}

package com.example.starborn.domain.audio

import com.example.starborn.core.MoshiProvider
import com.example.starborn.domain.session.GameSessionState
import java.io.File
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class World2SoundTest {
    private val assets = generateSequence(File("").absoluteFile) { it.parentFile }
        .map { File(it, "app/src/main/assets") }.first { it.isDirectory }
    private val bindings = MoshiProvider.instance.adapter(AudioBindings::class.java)
        .fromJson(File(assets, "audio_bindings.json").readText())!!
    private val router = AudioRouter(bindings)

    private fun route(room: String, session: GameSessionState = GameSessionState(), weather: String? = null,
                      node: String? = null, landing: Boolean = false): List<AudioCommand.Play> =
        router.commandsForRoom("hub_3_sector9", room, weatherId = weather, hubNodeId = node,
            session = session, postponeLandingScore = landing).filterIsInstance<AudioCommand.Play>()

    @Test fun allDestinationsHavePackagedBedsAndExistingFootsteps() {
        val rooms = MoshiProvider.instance.adapter(List::class.java).fromJson(File(assets, "rooms.json").readText())!!
            .map { (it as Map<*, *>)["id"] as String }
            .filter { it.startsWith("sector9_") || it.startsWith("astra_") || it == "spire_sewers_landing" }
        assertEquals(99, rooms.size)
        assertEquals(rooms.toSet(), bindings.world2Beds.keys)
        val root = assets.parentFile.parentFile.parentFile.parentFile
        val packaged = listOf(File(root, "world_assets/src/main/assets/audio"), File(root, "app/src/main/res/raw"))
            .flatMap { it.listFiles().orEmpty().map { file -> file.nameWithoutExtension } }.toSet()
        for (id in rooms) {
            val beds = bindings.world2Beds.getValue(id)
            assertTrue(id, beds.size in 1..2 && beds.values.all { it > 0f && it <= 1f })
            assertTrue(id, packaged.containsAll(beds.keys))
            assertTrue(id, World2Sound.surface(id)!!.cue in packaged)
        }
    }

    @Test fun weatherNeverAddsTheFacilityToCanopyOrJungleToTheSea() {
        val forest = route("sector9_canopy", weather = "resonance")
        assertEquals(listOf("music_w2_sector9_explore", "amb_w2_canopy_resonance"), forest.map { it.cueId })
        assertEquals(.80f, forest.first().gain)
        assertTrue(route("sector9_wilds_nest", weather = "resonance").isEmpty())
        val beach = route("sector9_beach_dunes", weather = "fog", node = "tideglass_beach")
        assertEquals(listOf("music_w2_tideglass_beach", "amb_w2_tideglass_shore", "amb_w2_headland_wind"), beach.map { it.cueId })
        assertEquals(World2Sound.Surface.SAND, World2Sound.surface("sector9_beach_dunes"))
        assertEquals("sfx_w2_step_sand", World2Sound.surface("sector9_beach_dunes")!!.cue)
        val flight = World2Sound.mix("astra_bridge", mapOf("amb_astra_interior" to .34f), GameSessionState(worldId = "world_2"), inFlight = true, landing = false)
        assertEquals(mapOf("amb_w2_drive" to .36f), flight?.beds)
        val cave = route("sector9_beach_cave", weather = "cave_drip", node = "tideglass_beach")
        assertTrue(cave.single { it.cueId.endsWith("shore") }.retarget)
        assertTrue(cave.single { it.cueId == "amb_cave_drips" }.managedBed)
    }

    @Test fun gatedMusicAndSluiceReturnFromSaveState() {
        val site = "sector9_crash_site"
        val first = GameSessionState(activeQuests = setOf("w2_mq01"))
        assertFalse(route(site, first).any { it.type == AudioCueType.MUSIC })
        assertTrue(route(site, first.copy(completedMilestones = setOf("ms_w2_zeke_stabilized")))
            .any { it.type == AudioCueType.MUSIC })
        assertFalse(route("sector9_temple_gate").any { it.type == AudioCueType.MUSIC })
        val passage = "sector9_stream_sunken_passage"
        val drained = GameSessionState(roomStates = mapOf(passage to mapOf("sluice_drained" to true)))
        assertEquals("amb_cave_drips", route(passage, drained).single { it.type == AudioCueType.AMBIENT }.cueId)
        assertEquals(World2Sound.Surface.WET_STONE, World2Sound.surface(passage, true))
        assertTrue(route(passage).any { it.cueId == "amb_w2_glow_stream" })
        val room = "sector9_stasis_chamber"
        assertFalse(route(room, node = "stasis_chamber").any { it.type == AudioCueType.MUSIC })
        val awake = GameSessionState(completedMilestones = setOf("ms_w2_stasis_awake"))
        assertEquals("music_w2_stasis_sanctuary", route(room, awake, node = "stasis_chamber").single().cueId)
    }

    @Test fun noLaunchOnBoardingAndNoScoreBeforeLanding() {
        val boarding = World2Cues.boarding("sfx_w2_astra_launch").filterIsInstance<AudioCommand.Play>()
        assertEquals("sfx_door_airlock_close", boarding.single().cueId)
        assertFalse(route("spire_sewers_landing", landing = true).any { it.type == AudioCueType.MUSIC })
        val after = router.commandsForRoom("hub_5_lower_city", "spire_sewers_landing", session = GameSessionState())
        assertEquals("music_w3_spire_explore", after.filterIsInstance<AudioCommand.Play>().single().cueId)
        assertEquals("music_w2_combat", router.resolveCombatMusicTrack(listOf("ruin_guardian"), "world_2", false))
        assertEquals("music_w2_boss_guardian", router.resolveCombatMusicTrack(listOf("the_beast"), "world_2", true))
    }

    @Test fun unsealIsolatedAndCancellable() = runTest {
        val trace = mutableListOf<Pair<Long, AudioCommand>>()
        val play: (List<AudioCommand>) -> Unit = { cmds -> cmds.forEach { trace += testScheduler.currentTime to it } }
        val job = launch { World2Cues.perform(World2Cues.unseal, play) }
        testScheduler.advanceTimeBy(400)
        job.cancel()
        testScheduler.advanceUntilIdle()
        assertTrue(trace.last().second is AudioCommand.Stop)
        assertEquals(1, trace.count { it.second is AudioCommand.Play })
        trace.clear()
        val base = testScheduler.currentTime
        World2Cues.perform(World2Cues.unseal, play)
        assertEquals(listOf(0L, 0L, 540L, 960L, 3430L), trace.map { it.first - base })
        assertEquals(300L, 960L - 540L - (trace[2].second as AudioCommand.Stop).fadeMs)
        assertEquals("sfx_w2_orion_first_breath", (trace[3].second as AudioCommand.Play).cueId)
        assertTrue(trace.last().second is AudioCommand.Restore)
    }

    @Test fun transientDipsOverlapWithoutPrematureRestore() {
        val env = DuckEnvelope()
        env.add(0, AudioCommand.TransientDuck(duckGain = .42f, attackMs = 20, holdMs = 720, releaseMs = 420))
        env.add(45, AudioCommand.TransientDuck(duckGain = .72f, attackMs = 14, releaseMs = 155))
        assertEquals(.42f, env.gain(60), .001f)
        assertEquals(.42f, env.gain(500), .001f)
        assertEquals(.71f, env.gain(950), .001f)
        assertEquals(1f, env.gain(1160), .001f)
        assertFalse(env.active)
    }
}

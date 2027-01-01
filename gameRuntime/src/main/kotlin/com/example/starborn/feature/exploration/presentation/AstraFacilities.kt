package com.example.starborn.feature.exploration.presentation

import com.example.starborn.domain.fishing.FishingJournalEntry
import com.example.starborn.domain.model.Item
import com.example.starborn.domain.session.GameSessionState

data class AstraFacilityEntry(val title: String, val body: String, val action: String? = null)
data class AstraFacilityUi(val title: String, val entries: List<AstraFacilityEntry>, val recordSection: String? = null)

internal data class AstraPairScene(
    val id: String,
    val title: String,
    val participants: Set<String>,
    val minChapter: Int,
    val requiredMilestones: Set<String> = emptySet()
)

private val astraPairScenes = listOf(
    AstraPairScene("astra_pair_zeke_orion_w2", "Zeke & Orion", setOf("zeke", "orion"), minChapter = 2),
    AstraPairScene("astra_pair_zeke_ghost_w3", "Zeke & Gh0st", setOf("zeke", "gh0st"), minChapter = 3),
    AstraPairScene("astra_pair_nova_orion_w3", "Nova & Orion · The Registry", setOf("nova", "orion"), minChapter = 3),
    AstraPairScene("astra_pair_nova_ghost_w4", "Nova & Gh0st · The Driver", setOf("nova", "gh0st"), minChapter = 4),
    AstraPairScene("astra_pair_nova_ghost_risk_w4", "Nova & Gh0st · Two Seconds", setOf("nova", "gh0st"), minChapter = 4),
    AstraPairScene("astra_pair_orion_ghost_w4", "Orion & Gh0st", setOf("orion", "gh0st"), minChapter = 4),
    AstraPairScene(
        "astra_pair_zeke_ghost_rylos_w5",
        "Zeke & Gh0st · Titan Dock",
        setOf("zeke", "gh0st"),
        minChapter = 5,
        requiredMilestones = setOf("ms_w4_rylos_confronted")
    ),
    AstraPairScene("astra_pair_zeke_orion_galley_w5", "Zeke & Orion · Galley Inventory", setOf("zeke", "orion"), minChapter = 5),
    AstraPairScene("astra_pair_orion_nova_w5", "Orion & Nova · The Chime", setOf("orion", "nova"), minChapter = 5)
)

internal fun eligibleAstraPairScenes(state: GameSessionState): List<AstraPairScene> {
    val chapter = state.astraConversationChapter()
    val party = state.partyMembers.toSet()
    return astraPairScenes.filter { scene ->
        chapter >= scene.minChapter &&
            party.containsAll(scene.participants) &&
            state.completedMilestones.containsAll(scene.requiredMilestones)
    }
}

internal fun isAstraPairHeard(state: GameSessionState, sceneId: String): Boolean =
    state.roomStates["astra_common_room"]?.get(sceneId) == true ||
        state.roomStates["astra_quarters"]?.get(sceneId) == true

internal fun GameSessionState.astraConversationChapter(): Int {
    fun done(id: String) = id in completedQuests || "ms_${id}_complete" in completedMilestones
    return when {
        "ms_game_complete" in completedMilestones -> 6
        done("w5_mq25") -> 5
        done("w4_mq20") -> 4
        done("w3_mq15") -> 3
        else -> 2
    }
}

private val astraStoryArtifacts = mapOf(
    "tuning_fork" to "In the Echo Chamber it answered Nova with a second pulse. Kept in the shielded cargo cradle.",
    "the_lens" to "It read Nova in the Spire vault and helped the crew find a way through the security curtain. Kept in the shielded cargo cradle.",
    "deep_core_engine" to "Recovered at the Foundry and installed below the cargo deck. Its readings are on the bridge.",
    "anchor_relic" to "Recovered at the Ring. It lets the crew hold a connection through the Tear. Kept in the shielded cargo cradle."
)

fun astraFacility(
    id: String,
    state: GameSessionState,
    item: (String) -> Item?,
    journal: List<FishingJournalEntry> = emptyList()
): AstraFacilityUi {
    if (id == "quarters") {
        val chapter = state.astraConversationChapter()
        val heard = state.roomStates["astra_quarters"].orEmpty()
        val crew = listOf("zeke" to "Zeke", "orion" to "Orion", "gh0st" to "Gh0st")
            .filter { (id, _) -> id in state.partyMembers }
            .map { (id, name) ->
                val line = "astra_private_${chapter}_$id"
                AstraFacilityEntry(name, if (heard[line] == true) "Heard" else "Available", line)
            }
        val pairs = eligibleAstraPairScenes(state).map { scene ->
            AstraFacilityEntry(scene.title, if (isAstraPairHeard(state, scene.id)) "Heard" else "Available", scene.id)
        }
        return AstraFacilityUi("Check on the crew", crew + pairs)
    }
    val owned = state.inventory.mapNotNull { (key, count) ->
        item(key)?.takeIf { count > 0 }?.let { Triple(key, it, count) }
    }
    val relics = astraStoryArtifacts.mapNotNull { (key, description) ->
        val installed = key == "deep_core_engine" && "ms_w4_engine_stolen" in state.completedMilestones
        if (!installed && (state.inventory[key] ?: 0) <= 0) return@mapNotNull null
        item(key)?.let { AstraFacilityEntry(it.name, description) }
    } + owned.filter { (key, _, _) -> key.startsWith("relic_") }
        .map { (_, value, count) -> AstraFacilityEntry("${value.name} ×$count", value.description.orEmpty()) }
    val supplyTypes = setOf("consumable", "component", "ingredient", "snack", "medicine")
    val supplies = owned.filter { (_, value, _) -> value.type.lowercase() in supplyTypes }

    if (id == "records") {
        val caught = journal.flatMap { it.species }.filter { it.caught }.distinctBy { it.itemId }
        return AstraFacilityUi("Cargo Records", listOf(
            AstraFacilityEntry("Supplies", "${supplies.size} types of stores and materials", "cargo"),
            AstraFacilityEntry("Catch Log", caught.lastOrNull()?.let { "${caught.size} species recorded · ${it.name}" }
                ?: "No catches recorded", "catch"),
            AstraFacilityEntry("Relics", relics.lastOrNull()?.title ?: "No artifacts cataloged", "relics")
        ), recordSection = "records")
    }
    val entries = if (id == "relics") relics else supplies.map { (_, value, count) ->
        AstraFacilityEntry("${value.name} ×$count", value.description.orEmpty())
    }.sortedBy { it.title }
    return AstraFacilityUi(
        if (id == "relics") "Relic Array" else "Cargo Manifest",
        entries,
        recordSection = id
    )
}

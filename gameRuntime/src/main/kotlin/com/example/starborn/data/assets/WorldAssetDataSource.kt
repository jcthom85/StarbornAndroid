package com.example.starborn.data.assets

import com.example.starborn.domain.model.Enemy
import com.example.starborn.domain.model.Hub
import com.example.starborn.domain.model.HubNode
import com.example.starborn.domain.model.Npc
import com.example.starborn.domain.model.NodeTransition
import com.example.starborn.domain.model.Player
import com.example.starborn.domain.model.Room
import com.example.starborn.domain.model.Skill
import com.example.starborn.domain.model.SkillTreeDefinition
import com.example.starborn.domain.model.SkillTreeNode
import com.example.starborn.domain.model.StatusDefinition
import com.example.starborn.domain.model.TuningPuzzle
import com.example.starborn.domain.model.World
import com.example.starborn.domain.leveling.LevelingData
import com.example.starborn.domain.leveling.ProgressionData
import com.example.starborn.domain.movement.EnemyMovementCatalog

class WorldAssetDataSource(
    private val assetReader: AssetJsonReader
) {

    val environmentalEffectsCatalog: com.example.starborn.domain.environment.EnvironmentalEffectCatalog by lazy {
        val loaded=assetReader.readObject<com.example.starborn.domain.environment.EnvironmentalEffectCatalog>("environmental_effects.json")
        val fallback=com.example.starborn.domain.environment.LegacyEnvironmentalCatalog.catalog
        if(loaded==null || loaded.schemaVersion!=1) {
            com.example.starborn.core.platform.AppLog.w("EnvironmentalEffects","Missing or unsupported catalog; using legacy compatibility effects")
            fallback
        } else {
            loaded.presets.values.filter { it.primitive=="jet" }.distinctBy { it.frameAssetPrefix to it.frameCount }.forEach { preset ->
                repeat(preset.frameCount.coerceIn(0,64)) { index ->
                    val path="${preset.frameAssetPrefix}%02d.png".format(java.util.Locale.ROOT,index)
                    if(!assetReader.assetExists(path)) com.example.starborn.core.platform.AppLog.w("EnvironmentalEffects","Missing frame $path; procedural fallback will be used")
                }
            }
            loaded.validate().forEach { com.example.starborn.core.platform.AppLog.w("EnvironmentalEffects",it) }
            loaded.copy(presets=fallback.presets+loaded.presets.filterValues {
                com.example.starborn.domain.environment.EnvironmentalEffectCatalog.presetErrors(it).isEmpty()
            })
        }
    }
    val environmentalEffectResolver: com.example.starborn.domain.environment.EnvironmentalEffectResolver by lazy {
        com.example.starborn.domain.environment.EnvironmentalEffectResolver(environmentalEffectsCatalog) { com.example.starborn.core.platform.AppLog.w("EnvironmentalEffects", it) }
    }

    fun loadWorlds(): List<World> = assetReader.readList("worlds.json")

    private val hubs by lazy { assetReader.readList<Hub>("hubs.json") }
    fun loadHubs(): List<Hub> = hubs
    private val hubNodes by lazy { assetReader.readList<HubNode>("hub_nodes.json") }
    fun loadHubNodes(): List<HubNode> = hubNodes
    fun loadNodeTransitions(): List<NodeTransition> = assetReader.readList("node_transitions.json")

    private val rooms by lazy { assetReader.readList<Room>("rooms.json") }
    fun loadRooms(): List<Room> = rooms

    private val characters by lazy { assetReader.readList<Player>("characters.json") }
    fun loadCharacters(): List<Player> = characters

    private val enemies by lazy { assetReader.readList<Enemy>("enemies.json") }
    fun loadEnemies(): List<Enemy> = enemies

    fun loadCombatPrototypeEnemies(): List<Enemy> = assetReader.readList("combat_prototypes/enemies.json")
    fun loadCombatPrototypeSkills(): List<Skill> = assetReader.readList("combat_prototypes/skills.json")

    fun loadEnemyMovement(): EnemyMovementCatalog =
        assetReader.readObject<EnemyMovementCatalog>("enemy_movement.json") ?: EnemyMovementCatalog()

    fun loadNpcs(): List<Npc> = assetReader.readList("npcs.json")

    /** Debug-only assets captured by the earned World 1 completionist route. */
    fun loadWorld1Checkpoint(id: String): com.example.starborn.domain.session.GameSessionState? {
        if (id !in setOf("w1_mq02", "w1_mq03", "w1_mq04", "w1_mq05", "w1_sq01", "w1_sq02", "w1_sq03", "w1_sq04", "w1_sq05", "w1_minecart_puzzle")) return null
        val expectedParty = if (id in setOf("w1_sq05", "w1_minecart_puzzle", "w1_mq04", "w1_mq05")) {
            listOf("nova", "zeke")
        } else {
            listOf("nova")
        }
        return assetReader.readObject<com.example.starborn.domain.session.GameSessionState>("playtest/world1/world1_$id.json")?.takeIf {
            it.worldId == "world_1" && it.partyMembers == expectedParty &&
                it.pendingBattleJson.isBlank() && it.battleCheckpoint == null
        }
    }

    fun loadCrewCheckpoint(id: String): com.example.starborn.domain.session.GameSessionState? {
        if (id !in setOf("early", "middle", "late")) return null
        return assetReader.readObject<com.example.starborn.domain.session.GameSessionState>("playtest/crew_$id.json")?.takeIf {
            com.example.starborn.domain.leveling.CrewBuildPrototype.isEnabled(it) &&
                it.partyMembers.containsAll(listOf("nova", "zeke", "orion", "gh0st")) &&
                it.purchasedSkillNodes.isEmpty() && it.pendingBattleJson.isBlank() && it.battleCheckpoint == null
        }
    }

    /** Interactive build testing supplies are separate from the earned balance checkpoints. */
    fun loadCrewPlaytestCheckpoint(id: String): com.example.starborn.domain.session.GameSessionState? {
        val checkpoint = loadCrewCheckpoint(id) ?: return null
        if (id != "late") return checkpoint
        val stock = assetReader.readMap<Int>("playtest/crew_late_gear.json")
        if (stock.isEmpty()) return null
        val inventory = checkpoint.inventory.toMutableMap()
        stock.forEach { (itemId, quantity) ->
            inventory[itemId] = maxOf(inventory[itemId] ?: 0, quantity)
        }
        return checkpoint.copy(inventory = inventory)
    }

    fun loadSkills(prototypeVersion: Int = 0): List<Skill> = assetReader.readList<Skill>("skills.json") +
        if (prototypeVersion == com.example.starborn.domain.leveling.NovaBuildPrototype.VERSION)
            com.example.starborn.domain.leveling.CrewBuildPrototype.skills else emptyList()

    fun loadStatuses(): List<StatusDefinition> = assetReader.readList("statuses.json")

    fun loadTuningPuzzles(): List<TuningPuzzle> = assetReader.readList("tuning_puzzles.json")

    fun loadLevelingData(): LevelingData? = assetReader.readObject("leveling_data.json")

    fun loadProgressionData(): ProgressionData? = assetReader.readObject("progression.json")

    fun loadSkillTrees(prototypeVersion: Int = 0): List<SkillTreeDefinition> {
        if (prototypeVersion == com.example.starborn.domain.leveling.CrewBuildPrototype.VERSION) {
            return com.example.starborn.domain.leveling.CrewBuildPrototype.trees
        }
        val files = assetReader.list(SKILL_TREE_DIR)
        if (files.isEmpty()) return emptyList()
        val trees = mutableListOf<SkillTreeDefinition>()
        files.filter { it.endsWith(".json") }.forEach { name ->
            val path = "$SKILL_TREE_DIR/$name"
            val definition = assetReader.readObject<SkillTreeDefinition>(path)
            if (definition != null) {
                trees += definition
            }
        }
        return trees
    }

    fun loadSkillNodes(prototypeVersion: Int = 0): Map<String, SkillTreeNode> =
        loadSkillTrees(prototypeVersion)
            .flatMap { tree -> tree.branches.values.flatten() }
            .associateBy { node -> node.id }

    fun loadHubNodeDescriptions(): Map<String, String> =
        assetReader.readMap("hub_node_descriptions.json")

    fun loadHubNodeLockedPreviews(): Map<String, String> =
        assetReader.readMap("hub_node_locked_previews.json")

    fun missingHubAssets(hubs: List<Hub>, nodes: List<HubNode>): List<String> {
        val missing = mutableSetOf<String>()
        hubs.mapNotNull { it.backgroundImage.takeIf { path -> path.isNotBlank() } }
            .forEach { path -> if (!assetReader.assetExists(path)) missing += path }
        nodes.mapNotNull { it.iconImage?.takeIf { path -> path.isNotBlank() } }
            .forEach { path -> if (!assetReader.assetExists(path)) missing += path }
        return missing.toList()
    }

    companion object {
        private const val SKILL_TREE_DIR = "skill_trees"
    }
}

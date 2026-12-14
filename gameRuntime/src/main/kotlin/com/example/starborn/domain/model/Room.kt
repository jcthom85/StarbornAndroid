package com.example.starborn.domain.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

data class Room(
    val id: String,
    val env: String,
    val title: String,
    @Json(name = "background_image")
    val backgroundImage: String,
    val weather: String? = null,
    val description: String,
    val npcs: List<String>,
    val items: List<String>,
    val enemies: List<String>,
    @Json(name = "enemy_parties")
    val enemyParties: List<List<String>>? = null,
    val connections: Map<String, String>,
    @Json(name = "special_exits")
    val specialExits: Map<String, String> = emptyMap(),
    val pos: List<Int>,
    val state: Map<String, Any>,
    val actions: List<Map<String, Any?>>,
    @Json(name = "blocked_directions")
    val blockedDirections: Map<String, BlockedDirection>? = null,
    @Json(name = "item_flavor")
    val itemFlavor: Map<String, String>? = null,
    @Json(name = "enemy_flavor")
    val enemyFlavor: Map<String, String>? = null,
    @Json(name = "enemy_instances")
    val enemyInstances: List<RoomEnemyInstance>? = null,
    @Json(name = "npc_presence")
    val npcPresence: List<NpcPresenceRule> = emptyList(),
    val dark: Boolean? = null,
    @Json(name = "reveal_title_when_dark")
    val revealTitleWhenDark: Boolean = false,
    @Json(name = "description_dark")
    val descriptionDark: String? = null,
    @Json(name = "description_variants")
    val descriptionVariants: List<RoomDescriptionVariant> = emptyList(),
    @Json(name = "title_options")
    val titleOptions: TitleOptions? = null,
    @Json(name = "environmental_effects")
    val environmentalEffects: List<com.example.starborn.domain.environment.RoomEffectBinding>? = null,
    val respawn: Boolean? = null
)

data class RoomDescriptionVariant(
    val description: String,
    @Json(name = "background_image")
    val backgroundImage: String? = null,
    @Json(name = "requires_state")
    val requiresState: Map<String, Boolean> = emptyMap(),
    @Json(name = "forbidden_state")
    val forbiddenState: Map<String, Boolean> = emptyMap(),
    @Json(name = "requires_milestones")
    val requiresMilestones: List<String> = emptyList(),
    @Json(name = "forbidden_milestones")
    val forbiddenMilestones: List<String> = emptyList(),
    @Json(name = "requires_events")
    val requiresEvents: List<String> = emptyList()
)


data class NpcPresenceRule(
    val npc: String,
    @Json(name = "requires_milestones")
    val requiresMilestones: List<String> = emptyList(),
    @Json(name = "forbidden_milestones")
    val forbiddenMilestones: List<String> = emptyList()
)

data class BlockedDirection(
    val type: String,
    @Json(name = "enemy_id")
    val enemyId: String? = null,
    val requires: List<Requirement>? = null,
    @Json(name = "key_id")
    val keyId: String? = null,
    val consume: Boolean? = null,
    @Json(name = "message_locked")
    val messageLocked: String? = null,
    @Json(name = "message_unlock")
    val messageUnlock: String? = null
)

data class Requirement(
    @Json(name = "room_id")
    val roomId: String,
    @Json(name = "state_key")
    val stateKey: String,
    val value: Boolean
)

data class RoomEnemyInstance(
    @Json(name = "enemy_id")
    val enemyId: String,
    val occurrence: Int? = null,
    @Json(name = "xp_reward") val xpReward: Int? = null,
    @Json(name = "credit_reward") val creditReward: Int? = null,
    @Json(name = "ap_reward") val apReward: Int? = null,
    val hp: Int? = null,
    val vitality: Int? = null,
    val stability: Int? = null,
    @Json(name = "override_drops")
    val overrideDrops: List<Drop>? = null,
    @Json(name = "extra_drops")
    val extraDrops: List<Drop> = emptyList()
)

data class TitleOptions(
    @Json(name = "underline_adjust")
    val underlineAdjust: Int? = null,
    @Json(name = "wrap_nudge")
    val wrapNudge: Int? = null
)

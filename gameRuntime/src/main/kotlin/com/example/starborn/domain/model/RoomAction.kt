package com.example.starborn.domain.model

import com.squareup.moshi.Json

sealed interface RoomAction {
    val name: String
    val hideInline: Boolean get() = false
}

data class ToggleAction(
    override val name: String,
    @Json(name = "state_key")
    val stateKey: String,
    @Json(name = "popup_title")
    val popupTitle: String?,
    @Json(name = "label_on")
    val labelOn: String,
    @Json(name = "label_off")
    val labelOff: String,
    @Json(name = "action_event_on")
    val actionEventOn: String?,
    @Json(name = "action_event_off")
    val actionEventOff: String?,
    @Json(name = "hide_inline")
    override val hideInline: Boolean = false
) : RoomAction

data class TinkeringAction(
    override val name: String,
    @Json(name = "shop_id")
    val shopId: String? = null,
    @Json(name = "condition_unmet_message")
    val conditionUnmetMessage: String? = null
) : RoomAction

data class RestStopAction(
    override val name: String,
    @Json(name = "rest_event")
    val restEvent: String? = null,
    @Json(name = "cook_source")
    val cookSource: String? = null,
    @Json(name = "message")
    val message: String? = null
) : RoomAction

data class TuningPuzzleAction(
    override val name: String,
    @Json(name = "puzzle_id")
    val puzzleId: String,
    @Json(name = "condition_unmet_message")
    val conditionUnmetMessage: String? = null,
    val opensDirectly: Boolean = false
) : RoomAction

data class ShopAction(
    override val name: String,
    @Json(name = "shop_id")
    val shopId: String?,
    @Json(name = "requires_milestones")
    val requiresMilestones: List<String>? = null,
    @Json(name = "requires_milestone")
    val requiresMilestone: String? = null,
    @Json(name = "action_event")
    val actionEvent: String? = null,
    @Json(name = "condition_unmet_message")
    val conditionUnmetMessage: String? = null
) : RoomAction

data class ContainerAction(
    override val name: String,
    @Json(name = "state_key")
    val stateKey: String?,
    val items: List<String> = emptyList(),
    @Json(name = "action_event")
    val actionEvent: String? = null,
    @Json(name = "already_open_message")
    val alreadyOpenMessage: String? = null,
    @Json(name = "popup_title")
    val popupTitle: String? = null,
    @Json(name = "discovery_message")
    val discoveryMessage: String? = null
) : RoomAction

data class NpcAction(
    override val name: String,
    val npcKey: String,
    val interactionLabel: String
) : RoomAction

data class EnemyAction(
    override val name: String,
    val enemyId: String,
    val label: String = "Enemy"
) : RoomAction

data class TravelAction(
    override val name: String,
    val direction: String
) : RoomAction

data class GenericAction(
    override val name: String,
    val type: String,
    @Json(name = "action_event")
    val actionEvent: String? = null,
    @Json(name = "zone_id")
    val zoneId: String? = null,
    @Json(name = "requires_milestones")
    val requiresMilestones: List<String>? = null,
    @Json(name = "requires_milestone")
    val requiresMilestone: String? = null,
    @Json(name = "condition_unmet_message")
    val conditionUnmetMessage: String? = null,
    @Json(name = "cabinet_id")
    val cabinetId: String? = null,
    @Json(name = "hide_inline")
    override val hideInline: Boolean = false,
    val completedInspection: Boolean = false,
    val travelLabel: String? = null,
    val drawAttention: Boolean = false
) : RoomAction

fun RoomAction.actionKey(): String = when (this) {
    is ToggleAction -> listOf("toggle", stateKey, actionEventOn, actionEventOff, name).joinToString(":")
    is TinkeringAction -> listOf("tinkering", shopId, name).joinToString(":")
    is RestStopAction -> listOf("rest_stop", restEvent, cookSource, name).joinToString(":")
    is TuningPuzzleAction -> listOf("tuning_puzzle", puzzleId, name).joinToString(":")
    is ShopAction -> listOf("shop", shopId, actionEvent, name).joinToString(":")
    is ContainerAction -> listOf("container", stateKey, actionEvent, name).joinToString(":")
    is NpcAction -> listOf("npc", npcKey, interactionLabel, name).joinToString(":")
    is EnemyAction -> listOf("enemy", enemyId, label, name).joinToString(":")
    is TravelAction -> listOf("travel", direction, name).joinToString(":")
    is GenericAction -> listOf("generic", type, actionEvent, zoneId, name).joinToString(":")
}

fun RoomAction.serviceTag(): String? = when (this) {
    is TinkeringAction -> "Tinkering"
    is RestStopAction -> "Rest"
    is TuningPuzzleAction -> "Tuning"
    is ShopAction -> "Shop"
    is NpcAction -> interactionLabel
    is EnemyAction -> label
    is TravelAction -> null
    else -> null
}

/** Services live in the room entity strip rather than requiring a description link. */
fun RoomAction.isRoomServiceAction(): Boolean = this is ShopAction || this is RestStopAction || this is TinkeringAction

fun RoomAction.isFishingSpot(): Boolean = this is GenericAction && type.equals("fishing", ignoreCase = true)

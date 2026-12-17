package com.example.starborn.domain.model

import com.squareup.moshi.Json

data class DialogueLine(
    val id: String,
    val speaker: String,
    val text: String,
    val next: String? = null,
    val condition: String? = null,
    val trigger: String? = null,
    val options: List<DialogueOption>? = null,
    val emote: String? = null,
    val portrait: String? = null,
    @Json(name = "scripted_only")
    val scriptedOnly: Boolean = false,
    @Json(name = "voice")
    val voiceCue: String? = null,
    @Json(name = "music")
    val musicCue: String? = null,
    @Json(name = "choice_style")
    val choiceStyle: String? = null,
    @Json(name = "choice_heading")
    val choiceHeading: String? = null,
    @Json(name = "replay_on_revisit")
    val replayOnRevisit: Boolean = false
)

data class DialogueOption(
    val id: String,
    val text: String,
    val next: String? = null,
    val trigger: String? = null,
    val condition: String? = null,
    val exit: Boolean = false
)

package com.example.starborn.ui.dialogue

import androidx.compose.ui.graphics.Color
import java.util.Locale

enum class DialoguePresentationKind {
    CHARACTER,
    TERMINAL,
    NARRATION
}

data class DialogueSpeakerPalette(
    val accent: Color,
    val secondary: Color,
    val bgTop: Color,
    val bgBottom: Color,
    val glow: Color,
    val kind: DialoguePresentationKind,
    val eyebrow: String? = null
)

data class FormattedDialogueText(
    val displayText: String,
    val italicRanges: List<IntRange>
)

private val TerminalKeywords = listOf(
    "system", "terminal", "console", "scanner", "controls", "interlock",
    "mural array", "maintenance bot", "sentinel", "monitor", "intercom",
    "pa system", "broadcast", "uplink", "relay log", "log"
)

private val WarmNpcKeywords = listOf(
    "jed", "maddie", "ellie", "mika", "elara", "pam", "kasey", "bill",
    "orlo", "rylan", "cheno", "scrapper", "chef", "cook", "ren", "david",
    "miner", "forge", "penny", "meeko", "oliver", "charlie", "caretaker",
    "shopkeeper", "merchant", "barkeep"
)

fun resolveDialogueSpeakerPalette(
    speaker: String,
    hasPortrait: Boolean,
    isRadio: Boolean = false
): DialogueSpeakerPalette {
    val normalized = speaker.trim().lowercase(Locale.ROOT)
    if (!hasPortrait && (normalized.isEmpty() || normalized == "narrator" || normalized == "narration")) {
        return DialogueSpeakerPalette(
            accent = Color(0xFFCBD5E1),
            secondary = Color(0xFF94A3B8),
            bgTop = Color(0xF00E131D),
            bgBottom = Color(0xF8080B12),
            glow = Color(0x28CBD5E1),
            kind = DialoguePresentationKind.NARRATION
        )
    }
    if (!hasPortrait && TerminalKeywords.any { normalized == it || normalized.contains(it) }) {
        return DialogueSpeakerPalette(
            accent = Color(0xFF34D399),
            secondary = Color(0xFF6EE7B7),
            bgTop = Color(0xF5061614),
            bgBottom = Color(0xFA050C0E),
            glow = Color(0x3D34D399),
            kind = DialoguePresentationKind.TERMINAL,
            eyebrow = "TERMINAL"
        )
    }
    val base = when {
        normalized == "nova" || normalized == "player" -> DialogueSpeakerPalette(
            accent = Color(0xFFE879F9),
            secondary = Color(0xFFFB923C),
            bgTop = Color(0xF21F0E26),
            bgBottom = Color(0xFA090B12),
            glow = Color(0x4DE879F9),
            kind = DialoguePresentationKind.CHARACTER
        )
        normalized == "jed" || normalized.startsWith("jed ") -> DialogueSpeakerPalette(
            accent = Color(0xFFFFB866),
            secondary = Color(0xFFF59E0B),
            bgTop = Color(0xF21E130A),
            bgBottom = Color(0xFA0A0A0E),
            glow = Color(0x4DFFB866),
            kind = DialoguePresentationKind.CHARACTER
        )
        normalized == "zeke" || normalized == "ollie" -> DialogueSpeakerPalette(
            accent = Color(0xFF60A5FA),
            secondary = Color(0xFFFBBF24),
            bgTop = Color(0xF20C1626),
            bgBottom = Color(0xFA080C14),
            glow = Color(0x4D60A5FA),
            kind = DialoguePresentationKind.CHARACTER
        )
        normalized == "orion" || normalized == "???" || normalized == "????" -> DialogueSpeakerPalette(
            accent = Color(0xFF67E8F9),
            secondary = Color(0xFFE2E8F0),
            bgTop = Color(0xF20A1823),
            bgBottom = Color(0xFA070B13),
            glow = Color(0x4D67E8F9),
            kind = DialoguePresentationKind.CHARACTER
        )
        normalized == "gh0st" || normalized == "ghost" -> DialogueSpeakerPalette(
            accent = Color(0xFF38BDF8),
            secondary = Color(0xFFF97316),
            bgTop = Color(0xF209141F),
            bgBottom = Color(0xFA070A10),
            glow = Color(0x4D38BDF8),
            kind = DialoguePresentationKind.CHARACTER
        )
        normalized == "vale" || normalized == "arden vale" ||
            normalized.contains("administrator") || normalized.contains("dominion") -> DialogueSpeakerPalette(
            accent = Color(0xFFC084FC),
            secondary = Color(0xFFF59E0B),
            bgTop = Color(0xF5190C24),
            bgBottom = Color(0xFA090810),
            glow = Color(0x52C084FC),
            kind = DialoguePresentationKind.CHARACTER
        )
        WarmNpcKeywords.any { normalized.contains(it) } -> DialogueSpeakerPalette(
            accent = Color(0xFFFFC078),
            secondary = Color(0xFFF59E0B),
            bgTop = Color(0xF21B130C),
            bgBottom = Color(0xFA090B11),
            glow = Color(0x40FFC078),
            kind = DialoguePresentationKind.CHARACTER
        )
        else -> DialogueSpeakerPalette(
            accent = Color(0xFF7BE4FF),
            secondary = Color(0xFF38BDF8),
            bgTop = Color(0xF20B1724),
            bgBottom = Color(0xFA070C14),
            glow = Color(0x407BE4FF),
            kind = DialoguePresentationKind.CHARACTER
        )
    }
    return if (isRadio) base.copy(eyebrow = "RADIO") else base
}

private val StageDirectionRegex = Regex("\\[([^\\]]+)]")

fun formatDialogueText(raw: String): FormattedDialogueText {
    val trimmed = raw.trim()
    if (!trimmed.contains('[')) {
        return FormattedDialogueText(displayText = trimmed, italicRanges = emptyList())
    }
    val out = StringBuilder(trimmed.length)
    val italicRanges = mutableListOf<IntRange>()
    var cursor = 0
    val matches = StageDirectionRegex.findAll(trimmed).toList()
    matches.forEachIndexed { idx, match ->
        if (match.range.first > cursor) {
            out.append(trimmed.substring(cursor, match.range.first))
        }
        val inner = match.groupValues[1].trim()
        if (inner.isNotEmpty()) {
            val start = out.length
            out.append(inner)
            val end = out.length
            italicRanges += start until end
        }
        val after = match.range.last + 1
        val remaining = if (after < trimmed.length) trimmed.substring(after) else ""
        if (idx == 0 && match.range.first == 0 && remaining.isNotBlank()) {
            out.append('\n')
            cursor = after + remaining.takeWhile { it == ' ' || it == '\t' }.length
        } else {
            cursor = after
        }
    }
    if (cursor < trimmed.length) {
        out.append(trimmed.substring(cursor))
    }
    return FormattedDialogueText(displayText = out.toString().trim(), italicRanges = italicRanges)
}

package com.example.starborn.domain.dialogue

import com.example.starborn.domain.model.DialogueLine
import com.example.starborn.domain.model.DialogueOption
import java.util.Locale

class DialogueService(
    dialogueLines: List<DialogueLine>,
    private val conditionEvaluator: DialogueConditionEvaluator,
    private val triggerHandler: DialogueTriggerHandler
) {
    private val dialogueById: Map<String, DialogueLine> = dialogueLines.associateBy { it.id }
    private val dialogueBySpeaker: Map<String, List<DialogueLine>> =
        dialogueLines.groupBy { it.speaker.lowercase(Locale.getDefault()) }

    private val referencedNextIds: Set<String> = buildSet {
        for (line in dialogueLines) {
            line.next?.let { add(it) }
            line.options?.forEach { option ->
                option.next?.let { add(it) }
            }
        }
    }

    /** Honor an NPC's declared talk speaker when its display name has no dialogue catalog. */
    fun resolveNpcSpeaker(displayName: String, declaredLineId: String?): String {
        if (dialogueBySpeaker.containsKey(displayName.lowercase(Locale.getDefault()))) return displayName
        return declaredLineId?.let { dialogueById[it]?.speaker } ?: displayName
    }

    /** Scripted radio calls enter a specific line without changing the NPC's normal greeting. */
    fun startDialogueAt(lineId: String): DialogueSession? {
        val line = dialogueById[lineId] ?: return null
        if (!conditionEvaluator.isConditionMet(line.condition)) return null
        return DialogueSession(dialogueById, line, conditionEvaluator, triggerHandler)
    }

    fun startDialogue(speaker: String): DialogueSession? {
        val entries = dialogueBySpeaker[speaker.lowercase(Locale.getDefault())] ?: return null
        // Default greetings can be referenced by looping conversation topics and still be entry points.
        val candidates = entries.filter { !it.scriptedOnly && (it.id !in referencedNextIds || it.id.endsWith("_default_talk")) }
        val (conditioned, unconditioned) = candidates.partition { !it.condition.isNullOrBlank() }
        // Continue an eligible quest before offering another one. Preserve author
        // order within each group; an old optional offer must not hide progress.
        val ordered = conditioned.sortedByDescending { line ->
            line.condition.orEmpty().split(',').any { token ->
                token.trim().substringBefore(':') in setOf("quest", "quest_active")
            }
        } + unconditioned
        val start = ordered.firstOrNull { conditionEvaluator.isConditionMet(it.condition) } ?: return null
        return DialogueSession(dialogueById, start, conditionEvaluator, triggerHandler)
    }
}

class DialogueSession(
    private val dialogueById: Map<String, DialogueLine>,
    start: DialogueLine,
    private val conditionEvaluator: DialogueConditionEvaluator,
    private val triggerHandler: DialogueTriggerHandler
) {
    companion object {
        const val RESPONSE_EXIT_ID = "__response_leave"
        private val REWARD_TRIGGER_TOKENS = listOf("give_item:", "start_quest:", "complete_quest:", "advance_quest_stage:")
        private val PET_SPEAKERS = setOf("oliver", "penny", "meeko", "charlie")
        private val PUZZLE_HEADINGS_BY_LINE_ID = mapOf(
            "w2_stasis_1" to "Pressure ring",
            "w2_stasis_2" to "Memory ring",
            "w2_stasis_3" to "Return ring"
        )
    }
    private var currentId: String? = start.id
    private val visitedLineIds = mutableSetOf<String>()
    private val chosenOptions = mutableSetOf<Pair<String, String>>()
    private var currentLineRevisited: Boolean = false

    val reachableLines: List<DialogueLine> by lazy {
        val ordered = mutableListOf<DialogueLine>()
        val seen = HashSet<String>()
        val queue = ArrayDeque<String>()
        queue.add(start.id)
        while (queue.isNotEmpty() && ordered.size < 96) {
            val id = queue.removeFirst()
            if (!seen.add(id)) continue
            val node = dialogueById[id] ?: continue
            ordered += node
            node.next?.let { if (it !in seen) queue.add(it) }
            node.options?.forEach { opt ->
                opt.next?.let { if (it !in seen) queue.add(it) }
            }
        }
        ordered
    }

    val hasHubOrPuzzleLoop: Boolean by lazy {
        start.id.endsWith("_default_talk") || reachableLines.any { node ->
            node.id.endsWith("_default_talk") ||
                node.choiceStyle.equals("puzzle", ignoreCase = true) ||
                node.id in PUZZLE_HEADINGS_BY_LINE_ID ||
                node.options.orEmpty().any { opt ->
                    val targetId = opt.next
                    opt.id.equals("wrong", ignoreCase = true) ||
                        opt.id.equals("correct", ignoreCase = true) ||
                        (targetId != null && dialogueById[targetId]?.next == node.id)
                }
        }
    }

    val hasShopTrigger: Boolean by lazy {
        reachableLines.any { node ->
            node.trigger?.contains("shop", ignoreCase = true) == true ||
                node.options.orEmpty().any { it.trigger?.contains("shop", ignoreCase = true) == true }
        }
    }

    fun current(): DialogueLine? = currentId?.let { dialogueById[it] }

    fun isCurrentLineRevisited(): Boolean = currentLineRevisited

    fun isPuzzleChoice(): Boolean {
        val line = current() ?: return false
        if (line.choiceStyle.equals("puzzle", ignoreCase = true)) return true
        if (line.id in PUZZLE_HEADINGS_BY_LINE_ID) return true
        val opts = line.options ?: return false
        return opts.any { opt ->
            val targetId = opt.next
            opt.id.equals("wrong", ignoreCase = true) ||
                opt.id.equals("correct", ignoreCase = true) ||
                (targetId != null && targetId.endsWith("_retry") && dialogueById[targetId]?.next == line.id)
        }
    }

    fun choiceHeading(): String? {
        val line = current() ?: return null
        line.choiceHeading?.takeIf { it.isNotBlank() }?.let { return it }
        PUZZLE_HEADINGS_BY_LINE_ID[line.id]?.let { return it }
        return if (isPuzzleChoice()) "Choose a setting" else null
    }

    fun isTopicHub(): Boolean {
        val line = current() ?: return false
        // A deliberately repeatable action is not a checklist of conversation topics.
        if (isPuzzleChoice() || line.choiceStyle == "repeatable") return false
        if (line.id.endsWith("_default_talk")) return true
        val opts = line.options ?: return false
        return opts.any { opt ->
            val targetId = opt.next ?: return@any false
            dialogueById[targetId]?.next == line.id
        }
    }

    fun isExitOption(option: DialogueOption): Boolean =
        option.id == RESPONSE_EXIT_ID || option.exit ||
            (option.next == null && option.trigger.isNullOrBlank() &&
                (option.id.contains("leave", true) || option.text.contains("later", true) ||
                    option.text.contains("step away", true) || option.text.contains("never mind", true) ||
                    option.text.contains("busy", true) || option.text.contains("back to it", true)))

    fun isOptionVisited(optionId: String): Boolean {
        val lineId = currentId ?: return false
        if (isPuzzleChoice() || current()?.choiceStyle == "repeatable") return false
        return (lineId to optionId) in chosenOptions
    }

    fun hasFavorOrReward(option: DialogueOption): Boolean {
        val line = current() ?: return false
        if (!line.id.endsWith("_default_talk") || isExitOption(option)) return false
        if (line.speaker.trim().lowercase(Locale.getDefault()) in PET_SPEAKERS) return false
        val optTrigger = option.trigger.orEmpty()
        val nextTrigger = option.next?.let { dialogueById[it]?.trigger }.orEmpty()
        val combined = "$optTrigger $nextTrigger"
        if (REWARD_TRIGGER_TOKENS.any { combined.contains(it, ignoreCase = true) }) return true
        return option.id.contains("favor", ignoreCase = true) ||
            (option.next?.contains("favor", ignoreCase = true) == true)
    }

    fun advance(): DialogueLine? {
        val currentLine = current()
        if (currentLine != null && choices().isNotEmpty()) {
            return currentLine
        }
        currentLine?.id?.let { visitedLineIds.add(it) }
        currentLine?.trigger?.let { triggerHandler.handleTrigger(it) }

        val nextLine = resolveNext(currentLine?.next)
        currentLineRevisited = nextLine?.id != null && nextLine.id in visitedLineIds
        currentId = nextLine?.id
        return nextLine
    }

    fun isFinished(): Boolean = current() == null

    fun choices(): List<DialogueOption> {
        val line = current() ?: return emptyList()
        val options = line.options ?: return emptyList()
        val available = options.filter { conditionEvaluator.isConditionMet(it.condition) }
        if (available.isEmpty()) return emptyList()
        val exits = available.filter(::isExitOption)
        return if (exits.isNotEmpty()) available.filterNot { it in exits } + exits
        else {
            val isControl = listOf("control", "console", "terminal").any { line.speaker.contains(it, true) }
            available + DialogueOption(RESPONSE_EXIT_ID,
                if (isControl) "Step away from the controls." else "Let's leave it there for now.")
        }
    }

    fun choose(optionId: String): DialogueLine? {
        val currentLine = current()
        val choice = choices().firstOrNull { it.id.equals(optionId, ignoreCase = true) }
            ?: return currentLine
        if (choice.id == RESPONSE_EXIT_ID) {
            currentId = null
            currentLineRevisited = false
            return null
        }
        val originatingLineId = currentLine?.id
        if (originatingLineId != null) {
            visitedLineIds.add(originatingLineId)
            chosenOptions.add(originatingLineId to choice.id)
        }
        currentLine?.trigger?.let { triggerHandler.handleTrigger(it) }
        choice.trigger?.let { triggerHandler.handleTrigger(it) }
        val nextLine = resolveNext(choice.next)
        currentLineRevisited = nextLine?.id != null && nextLine.id in visitedLineIds
        currentId = nextLine?.id
        return nextLine
    }

    private fun resolveNext(startId: String?): DialogueLine? {
        var nextId = startId
        while (nextId != null) {
            val candidate = dialogueById[nextId] ?: return null.also { currentId = null }
            if (conditionEvaluator.isConditionMet(candidate.condition)) {
                return candidate
            }
            candidate.trigger?.let { triggerHandler.handleTrigger(it) }
            nextId = candidate.next
        }
        currentId = null
        return null
    }
}

fun interface DialogueConditionEvaluator {
    fun isConditionMet(condition: String?): Boolean
}

fun interface DialogueTriggerHandler {
    fun handleTrigger(trigger: String)
}

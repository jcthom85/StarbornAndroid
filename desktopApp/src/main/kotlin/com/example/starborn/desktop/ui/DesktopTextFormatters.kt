package com.example.starborn.desktop.ui

/**
 * Adapts player-facing mobile instructions (e.g. tap, swipe) into native PC terminology
 * (click, WASD / arrow keys, press hotkey).
 */
internal fun String.adaptInputVocabularyForDesktop(bindings: com.example.starborn.desktop.DesktopKeyBindings = com.example.starborn.desktop.DesktopKeyBindings()): String {
    val actionsKey = bindings.label(com.example.starborn.desktop.DesktopAction.ACTIONS)
    val quickSaveKey = bindings.label(com.example.starborn.desktop.DesktopAction.QUICK_SAVE)
    val attackKey = bindings.label(com.example.starborn.desktop.DesktopAction.COMBAT_ATTACK)
    val skillsKey = bindings.label(com.example.starborn.desktop.DesktopAction.COMBAT_SKILLS)
    val moveKeys = listOf(com.example.starborn.desktop.DesktopAction.NORTH, com.example.starborn.desktop.DesktopAction.WEST, com.example.starborn.desktop.DesktopAction.SOUTH, com.example.starborn.desktop.DesktopAction.EAST).joinToString("/") { bindings.label(it) }
    if (isEmpty()) return this
    return this
        .replace("Swipe toward any open exit to move. The minimap pips and connecting lines show nearby routes.",
            "Use $moveKeys, arrow keys, or the edge arrows to travel.")
        .replace("Swipe in the highlighted direction to move between rooms.",
            "Use $moveKeys, arrow keys, or the edge arrows to move between rooms.")
        .replace("Tap a highlighted character name to start a conversation.",
            "Click a highlighted character name or choose them from Actions [$actionsKey].")
        .replace("Tap a character's name and choose Talk to start a conversation.",
            "Click a character's name and choose Talk (or choose Actions [$actionsKey]) to start a conversation.")
        .replace("Tap the dialogue card to continue the conversation and advance the story.",
            "Click or press Enter on the dialogue card to advance the story.")
        .replace("Highlighted room details are interactive. Tap one to inspect it or use its available action.",
            "Highlighted room details are interactive. Click one or choose Actions [$actionsKey] to inspect or interact.")
        .replace("Head out of the Pit toward Jed. Tap highlighted exits or swipe toward open connections to keep moving.",
            "Head out of the Pit toward Jed. Use $moveKeys, arrow keys, or the edge arrows to keep moving.")
        .replace("Open the menu to save your progress. Tap the Save icon in the top-right corner for a quick checkpoint, or open Settings > Save Slot to choose a manual save slot.",
            "Open the menu to save your progress. Press Quick Save [$quickSaveKey], or open Settings > Save Archive > Manage saves.")
        .replace("Tap Tide Fishing at coastal pools to cast your line.",
            "Choose Fish at coastal pools to cast your line.")
        .replace("Party > Nova > Abilities", "Party > Nova > Skills")
        .replace("View Nova's Abilities", "View Nova's Skills")
        .replace("Tap a portrait to switch the active character. Each party member has unique skills.",
            "Click a portrait or press Tab to switch the active character. Each party member has unique skills.")
        .replace("Head into Tyson's stall and tap the Talk prompt to hear his request.",
            "Head into Tyson's stall and click the Talk prompt (or choose Actions [$actionsKey]) to hear his request.")
        .replace("Tap the tinkering table when Jed calls you over to begin the tutorial.",
            "Click the tinkering table (or choose Actions [$actionsKey]) when Jed calls you over to begin the tutorial.")
        .replace("Tap an info icon to inspect an item. Equipment is in Party: choose a character, then tap an equipment slot.",
            "Click an item to inspect it. Equipment is in Party: choose a character, then click an equipment slot.")
        .replace("Tap Weapon to equip her cutter, then check Armor and available mod slots before heading into the mines.",
            "Click Weapon to equip her cutter, then check Armor and available mod slots before heading into the mines.")
        .replace("When Nova is ready, tap her, choose Abilities, then Arc Tether. Select the Faulted Loader to exploit its Shock weakness.",
            "When Nova is ready, select Abilities [$skillsKey], then Arc Tether. Select the Faulted Loader to exploit its Shock weakness.")
        .replace("Tap Nova when her action is ready.", "Nova is ready. Click Nova to choose Attack [$attackKey].")
        .replace("Nova is ready. Tap Nova to choose an action.", "Nova is ready. Click Nova to choose an action.")
        .replace("Nova is ready again. Tap Nova to break the guard.", "Nova is ready again. Click Nova and choose Abilities [$skillsKey] to break the guard.")
        .replace("Tap the Faulted Loader to engage in combat!", "Engage the Faulted Loader to enter combat!")
        .replace(Regex("\\bTap\\b"), "Click")
        .replace(Regex("\\btap\\b"), "click")
        .replace(Regex("\\bSwipe\\b"), "Move")
        .replace(Regex("\\bswipe\\b"), "move")
}

package com.example.starborn.domain.playtest

import com.example.starborn.domain.model.MilestoneEffects
import com.example.starborn.domain.session.GameSessionStore

// Match AppServices and DesktopAppServices. The manager's default callback is a no-op,
// which otherwise leaves earned checkpoints without abilities granted by dialogue.
internal fun GameSessionStore.applyCampaignMilestoneEffects(effects: MilestoneEffects) {
    effects.unlockAbilities.orEmpty().forEach(::unlockSkill)
    effects.unlockAreas.orEmpty().forEach(::unlockArea)
    effects.unlockExits.orEmpty().forEach { unlockExit(it.roomId, it.direction) }
}

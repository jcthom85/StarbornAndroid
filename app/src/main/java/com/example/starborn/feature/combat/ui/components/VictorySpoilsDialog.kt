package com.example.starborn.feature.combat.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.data.local.Theme
import com.example.starborn.domain.leveling.LevelUpSummary
import com.example.starborn.domain.model.Item
import com.example.starborn.domain.model.Player
import com.example.starborn.feature.combat.ui.CombatNameFont
import com.example.starborn.feature.exploration.ui.components.rememberItemIconPainter
import com.example.starborn.feature.exploration.ui.menu.FieldMenuDesign
import com.example.starborn.navigation.CombatResultPayload
import com.example.starborn.ui.components.maestroTag

enum class VictoryDialogStage {
    SPOILS,
    LEVEL_UPS
}

@Composable
fun VictoryDialog(
    stage: VictoryDialogStage,
    payload: CombatResultPayload,
    itemNameResolver: (String) -> String,
    itemResolver: (String) -> Item?,
    party: List<Player>,
    portraitById: Map<String, String>,
    highContrastMode: Boolean,
    followUp: String? = null,
    theme: Theme? = null,
    onContinue: () -> Unit
) {
    val palette = CombatOutcomePalette(theme, highContrastMode)
    val transformation = payload.enemyIds == listOf("ascended_vale")
    val buttonLabel = when {
        stage == VictoryDialogStage.SPOILS && payload.levelUps.isNotEmpty() -> "Next"
        transformation -> "Return to The Center"
        else -> "Continue"
    }
    val (eyebrow, title) = when (stage) {
        VictoryDialogStage.SPOILS -> if (transformation) {
            "VALE’S TRANSFORMATION" to "The Silence Rises"
        } else {
            "★ BATTLE REWARDS" to "Victory!"
        }
        VictoryDialogStage.LEVEL_UPS -> "✦ PROGRESSION" to "Level Up!"
    }
    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xFF03070D).copy(alpha = 0.78f))
            .systemBarsPadding().padding(horizontal = 16.dp, vertical = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 470.dp).fillMaxWidth(),
            color = Color.Transparent,
            shape = RoundedCornerShape(22.dp),
            shadowElevation = 18.dp,
            border = BorderStroke(1.dp, palette.border)
        ) {
            Column(Modifier.background(Brush.verticalGradient(palette.background))) {
                Box(
                    Modifier.fillMaxWidth().height(3.dp).background(
                        Brush.horizontalGradient(
                            0f to Color.Transparent, 0.25f to palette.accent,
                            0.65f to CombatGold, 1f to Color.Transparent
                        )
                    )
                )
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(13.dp)
                ) {
                    CombatOutcomeHeading(eyebrow, title, CombatGold)
                    if (stage == VictoryDialogStage.SPOILS && followUp != null) {
                        Text("Crew Follow-up", color = CombatGold, style = MaterialTheme.typography.labelLarge)
                        Text(followUp, color = CombatCream, style = MaterialTheme.typography.bodySmall)
                    }
                    val contentModifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).weight(1f, fill = false)
                    when (stage) {
                        VictoryDialogStage.SPOILS -> VictorySpoilsContent(
                            payload, party, itemNameResolver, itemResolver, contentModifier, palette
                        )
                        VictoryDialogStage.LEVEL_UPS -> VictoryLevelUpContent(
                            payload.levelUps, portraitById, contentModifier, palette
                        )
                    }
                    CombatOutcomeButton(
                        buttonLabel,
                        gradient = listOf(Color(0xFFF7D488), Color(0xFFD4983A)),
                        textColor = Color(0xFF191206),
                        borderColor = CombatCream.copy(alpha = 0.52f),
                        onClick = onContinue,
                        modifier = Modifier.maestroTag("combat-spoils-continue")
                    )
                }
            }
        }
    }
}

@Composable
private fun VictorySpoilsContent(
    payload: CombatResultPayload,
    party: List<Player>,
    itemNameResolver: (String) -> String,
    itemResolver: (String) -> Item?,
    modifier: Modifier,
    palette: CombatOutcomePalette
) {
    val rewards = buildList {
        if (payload.rewardXp > 0) add(Triple("XP", payload.rewardXp, CombatSky))
        if (payload.rewardAp > 0) add(Triple("AP", payload.rewardAp, CombatGold))
        if (payload.rewardCredits > 0) add(Triple("CREDITS", payload.rewardCredits, CombatCream))
    }
    val loot = payload.rewardItems.entries.filter { it.value > 0 }.sortedBy { itemNameResolver(it.key) }
    LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (party.isNotEmpty()) {
            item { OutcomePartyPortraits(party, victory = true, accentColor = CombatGold) }
        }
        if (rewards.isNotEmpty()) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rewards.forEach { (label, amount, tint) ->
                        RewardStat(label, "+$amount", tint, Modifier.weight(1f), palette.card)
                    }
                }
            }
        }
        if (loot.isNotEmpty()) {
            item {
                Text(
                    "SPOILS RECOVERED", color = CombatMuted, fontSize = 11.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 0.9.sp
                )
            }
            items(loot, key = { it.key }) { (id, quantity) ->
                val item = itemResolver(id)
                val painter = rememberItemIconPainter(
                    itemId = item?.id ?: id, fallbackType = item?.type, explicitIconPath = item?.icon
                )
                Surface(
                    shape = RoundedCornerShape(13.dp), color = palette.card,
                    border = BorderStroke(1.dp, palette.border.copy(alpha = 0.28f))
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val tileShape = RoundedCornerShape(10.dp)
                        Box(
                            Modifier.size(38.dp).background(Color(0xFF060B12), tileShape)
                                .border(1.dp, CombatGold.copy(alpha = 0.38f), tileShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(painter, null, Modifier.size(28.dp))
                        }
                        Text(
                            itemNameResolver(id), Modifier.weight(1f), color = Color.White,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        RewardPill("×$quantity", CombatGold, displayNumber = true)
                    }
                }
            }
        }
        if (rewards.isEmpty() && loot.isEmpty()) {
            item { EmptyRewardText("No spoils collected.") }
        }
    }
}

@Composable
private fun RewardStat(label: String, value: String, tint: Color, modifier: Modifier, background: Color) {
    Surface(
        modifier, shape = RoundedCornerShape(13.dp), color = background,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.36f))
    ) {
        Column(
            Modifier.padding(horizontal = 4.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                value, color = tint, textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = CombatNameFont, fontSize = 17.sp, fontFeatureSettings = "tnum"
                )
            )
            Text(
                label, color = CombatMuted, fontSize = 10.sp,
                letterSpacing = 0.5.sp, fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun VictoryLevelUpContent(
    levelUps: List<LevelUpSummary>,
    portraitById: Map<String, String>,
    modifier: Modifier,
    palette: CombatOutcomePalette
) {
    if (levelUps.isEmpty()) {
        EmptyRewardText("No level ups recorded.")
    } else {
        LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(levelUps, key = { it.characterId }) { summary ->
                LevelUpCard(
                    summary,
                    portraitById[summary.characterId]?.takeIf { it.isNotBlank() }
                        ?: "images/characters/${summary.characterId}_portrait.png",
                    palette
                )
            }
        }
    }
}

@Composable
private fun LevelUpCard(summary: LevelUpSummary, portraitPath: String, palette: CombatOutcomePalette) {
    val signature = combatSignatureColor(summary.characterId)
    val previousLevel = summary.newLevel - summary.levelsGained
    val levelText = if (summary.levelsGained > 0 && previousLevel > 0) {
        "Lv $previousLevel → Lv ${summary.newLevel}"
    } else {
        "LEVEL ${summary.newLevel}"
    }
    Surface(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        border = BorderStroke(1.1.dp, signature.copy(alpha = 0.54f))
    ) {
        Column(
            Modifier.background(Brush.linearGradient(listOf(palette.card, palette.background.last())))
                .carbonTacticalChrome(
                    accent = signature,
                    topRimAlpha = 0.78f,
                    bracketAlpha = 0.45f
                )
                .padding(start = 8.dp, end = 13.dp, top = 10.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CombatBust(portraitPath, signature, Modifier.size(64.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(summary.characterName, color = Color.White, fontFamily = CombatNameFont, fontSize = 17.sp)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RewardPill(levelText, signature)
                        summary.statChanges.firstOrNull { it.label == "AP" }?.let { ap ->
                            Text(
                                "${ap.value} AP", color = signature,
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum")
                            )
                        }
                    }
                }
            }
            if (summary.unlockedSkills.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(start = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(summary.unlockedSkills, key = { it.id }) { skill ->
                        RewardPill("✦ ${skill.name}", CombatGold)
                    }
                }
            }
        }
    }
}

@Composable
private fun RewardPill(text: String, tint: Color, displayNumber: Boolean = false) {
    Surface(
        shape = CircleShape, color = tint.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.55f))
    ) {
        Text(
            text, Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
            color = if (displayNumber) CombatGold else CombatCream,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFeatureSettings = "tnum", fontWeight = FontWeight.Bold,
                fontFamily = if (displayNumber) CombatNameFont else MaterialTheme.typography.labelMedium.fontFamily
            )
        )
    }
}

@Composable
private fun EmptyRewardText(text: String) {
    Text(
        text, Modifier.fillMaxWidth(), color = CombatMuted,
        style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center
    )
}

package com.example.starborn.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.ui.background.rememberCachedAssetPainterOrNull
import com.example.starborn.ui.theme.OxaniumFont
import java.util.Locale

data class TargetSelectionOption(
    val id: String,
    val name: String,
    val detail: String?,
    val hpProgress: Float? = null,
    val portraitPath: String? = null,
    val level: Int? = null
)

private fun crewSignatureColor(id: String): Color = when (id.trim().lowercase(Locale.US)) {
    "nova" -> StarbornDialogTokens.Sky
    "zeke" -> StarbornDialogTokens.Amber
    "orion" -> StarbornDialogTokens.Emerald
    "gh0st", "ghost" -> StarbornDialogTokens.Violet
    "jed" -> StarbornDialogTokens.Ember
    else -> StarbornDialogTokens.Gold
}

private fun reactiveHpColor(fraction: Float): Color = when {
    fraction > 0.55f -> StarbornDialogTokens.Emerald
    fraction > 0.30f -> StarbornDialogTokens.Amber
    else -> StarbornDialogTokens.Coral
}

private val HpFractionRegex = Regex("(\\d+)\\s*/\\s*(\\d+)")

private fun resolveHpFraction(option: TargetSelectionOption): Float? {
    option.hpProgress?.let { return it.coerceIn(0f, 1f) }
    val match = option.detail?.let { HpFractionRegex.find(it) } ?: return null
    val cur = match.groupValues[1].toFloatOrNull() ?: return null
    val max = match.groupValues[2].toFloatOrNull()?.takeIf { it > 0f } ?: return null
    return (cur / max).coerceIn(0f, 1f)
}

@Composable
fun ItemTargetSelectionDialog(
    itemName: String,
    targets: List<TargetSelectionOption>,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
    backgroundColor: Color = Color.Black.copy(alpha = 0.4f),
    borderColor: Color = Color.White.copy(alpha = 0.2f),
    textColor: Color = Color.White,
    accentColor: Color = Color.White
) {
    if (targets.isEmpty()) return
    StarbornDialog(
        onDismissRequest = onDismiss,
        title = itemName,
        kicker = "Use Item · Choose Crew Target",
        tone = StarbornDialogTone.SKY,
        content = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                targets.forEach { option ->
                    val signature = remember(option.id) { crewSignatureColor(option.id) }
                    val hpFraction = remember(option.hpProgress, option.detail) { resolveHpFraction(option) }
                    val hpColor = remember(hpFraction) {
                        hpFraction?.let(::reactiveHpColor) ?: StarbornDialogTokens.Emerald
                    }
                    val portrait = option.portraitPath?.takeIf { it.isNotBlank() }?.let {
                        rememberCachedAssetPainterOrNull(it)
                    }
                    val rowShape = RoundedCornerShape(14.dp)

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(rowShape)
                            .clickable { onSelect(option.id) },
                        shape = rowShape,
                        color = Color(0xFF0A1424),
                        border = BorderStroke(1.dp, signature.copy(alpha = 0.34f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(signature.copy(alpha = 0.14f), Color.Transparent)
                                    )
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .fillMaxHeight()
                                    .background(signature)
                            )
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(
                                            Brush.radialGradient(
                                                listOf(signature.copy(alpha = 0.24f), Color(0xFF070E18))
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (portrait != null) {
                                        Image(
                                            painter = portrait,
                                            contentDescription = option.name,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(42.dp)
                                        )
                                    } else {
                                        Text(
                                            text = option.name.take(1).uppercase(Locale.US),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = OxaniumFont,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = signature
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = option.name,
                                                color = StarbornDialogTokens.Cream,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFamily = OxaniumFont,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 16.sp
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            option.level?.let { lv ->
                                                Text(
                                                    text = "Lv $lv",
                                                    color = StarbornDialogTokens.Gold,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontFeatureSettings = "tnum"
                                                    )
                                                )
                                            }
                                        }
                                        option.detail?.takeIf { it.isNotBlank() }?.let { detail ->
                                            Text(
                                                text = detail,
                                                color = hpColor,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFeatureSettings = "tnum"
                                                )
                                            )
                                        }
                                    }
                                    if (hpFraction != null) {
                                        LinearProgressIndicator(
                                            progress = { hpFraction },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(999.dp)),
                                            color = hpColor,
                                            trackColor = Color.Black.copy(alpha = 0.52f),
                                            gapSize = 0.dp,
                                            drawStopIndicator = {}
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        actions = {
            StarbornDialogGhostButton(
                label = "Cancel",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
        }
    )
}

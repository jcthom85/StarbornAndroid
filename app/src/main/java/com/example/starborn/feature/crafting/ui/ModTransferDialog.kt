package com.example.starborn.feature.crafting.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.domain.inventory.ModLocation
import com.example.starborn.domain.inventory.ModTransferRequest
import com.example.starborn.ui.components.StarbornDialog
import com.example.starborn.ui.components.StarbornDialogActionRow
import com.example.starborn.ui.components.StarbornDialogTokens
import com.example.starborn.ui.components.StarbornDialogTone
import com.example.starborn.ui.theme.OxaniumFont

@Composable
fun ModTransferDialog(
    request: ModTransferRequest,
    name: String,
    onDismiss: () -> Unit,
    onMove: (ModLocation) -> Unit
) {
    var selectedKey by remember(request) { mutableStateOf(request.sources.first().key) }
    StarbornDialog(
        onDismissRequest = onDismiss,
        title = "Move $name?",
        kicker = "Mod Transfer",
        tone = StarbornDialogTone.VIOLET,
        bodyText = "Choose the equipped copy to move to ${request.target.label}. Its current slot will become empty.",
        content = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                request.sources.forEach { source ->
                    val selected = selectedKey == source.key
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedKey = source.key },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) {
                            StarbornDialogTokens.Violet.copy(alpha = 0.16f)
                        } else {
                            Color.White.copy(alpha = 0.04f)
                        },
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) {
                                StarbornDialogTokens.Violet.copy(alpha = 0.72f)
                            } else {
                                Color.White.copy(alpha = 0.12f)
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = source.label,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 14.5.sp
                                ),
                                color = if (selected) StarbornDialogTokens.Cream else StarbornDialogTokens.BodyText
                            )
                            if (selected) {
                                Text(
                                    text = "SELECTED",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = OxaniumFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        letterSpacing = 1.sp
                                    ),
                                    color = StarbornDialogTokens.Violet
                                )
                            }
                        }
                    }
                }
            }
        },
        actions = {
            StarbornDialogActionRow(
                primaryLabel = "Move Mod",
                onPrimary = { request.sources.firstOrNull { it.key == selectedKey }?.let(onMove) },
                tone = StarbornDialogTone.VIOLET,
                primaryModifier = Modifier.testTag("mod-transfer-confirm"),
                dismissLabel = "Cancel",
                onDismiss = onDismiss
            )
        }
    )
}

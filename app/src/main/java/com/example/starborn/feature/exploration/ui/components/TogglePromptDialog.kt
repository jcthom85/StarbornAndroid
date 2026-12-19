package com.example.starborn.feature.exploration.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.starborn.feature.exploration.viewmodel.TogglePromptUi
import com.example.starborn.ui.components.StarbornDialog
import com.example.starborn.ui.components.StarbornDialogGhostButton
import com.example.starborn.ui.components.StarbornDialogPrimaryButton
import com.example.starborn.ui.components.StarbornDialogTone
import com.example.starborn.ui.components.maestroTag

@Composable
fun TogglePromptDialog(
    prompt: TogglePromptUi,
    onSelect: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    tone: StarbornDialogTone = StarbornDialogTone.SKY
) {
    ChoicePromptDialog(
        title = prompt.title,
        message = prompt.message,
        primaryLabel = prompt.enableLabel,
        secondaryLabel = prompt.disableLabel,
        dismissLabel = "Cancel",
        primaryTag = "room-toggle-enable",
        primaryEnabled = !prompt.isOn,
        secondaryEnabled = prompt.isOn,
        onPrimary = { onSelect(true) },
        onSecondary = { onSelect(false) },
        onDismiss = onDismiss,
        modifier = modifier,
        tone = tone
    )
}

@Composable
fun ChoicePromptDialog(
    title: String,
    message: String,
    primaryLabel: String,
    secondaryLabel: String,
    dismissLabel: String,
    onPrimary: () -> Unit,
    onSecondary: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    primaryTag: String = "choice-primary",
    primaryEnabled: Boolean = true,
    secondaryEnabled: Boolean = true,
    tone: StarbornDialogTone = StarbornDialogTone.SKY
) {
    StarbornDialog(
        onDismissRequest = onDismiss,
        title = title,
        kicker = "Room Control",
        tone = tone,
        bodyText = message,
        modifier = modifier,
        actions = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StarbornDialogPrimaryButton(
                        label = primaryLabel,
                        onClick = onPrimary,
                        tone = tone,
                        enabled = primaryEnabled,
                        modifier = Modifier
                            .weight(1f)
                            .maestroTag(primaryTag)
                    )
                    StarbornDialogGhostButton(
                        label = secondaryLabel,
                        onClick = onSecondary,
                        enabled = secondaryEnabled,
                        modifier = Modifier.weight(1f)
                    )
                }
                StarbornDialogGhostButton(
                    label = dismissLabel,
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    )
}

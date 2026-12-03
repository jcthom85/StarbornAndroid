package com.example.starborn.feature.reminder

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.starborn.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun ReturnReminderFieldMenuAction(controls: ReturnReminderControls, canOffer: Boolean) {
    val reminder = controls.reminder
    val scheduled by reminder.campaignScheduled.collectAsState()
    var showOffer by remember { mutableStateOf(false) }
    LaunchedEffect(canOffer) {
        if (canOffer && reminder.shouldOffer() && withContext(Dispatchers.IO) {
            runCatching { reminder.hasCampaignSave() }.getOrDefault(false)
        }) {
            reminder.markOffered()
            showOffer = true
        }
    }
    if (scheduled || showOffer) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
            TextButton(onClick = {
                showOffer = false
                if (scheduled) controls.cancel() else controls.request(ReminderKind.CAMPAIGN)
            }) {
                Text(stringResource(if (scheduled) R.string.return_reminder_cancel else R.string.return_reminder_schedule))
            }
        }
    }
}

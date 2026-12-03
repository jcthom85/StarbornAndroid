package com.example.starborn.feature.reminder

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.starborn.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class ReturnReminderControls(
    val reminder: ReturnReminder,
    val request: (ReminderKind) -> Unit,
    val cancel: () -> Unit
)

@Composable
internal fun rememberReturnReminderControls(): ReturnReminderControls {
    val context = LocalContext.current
    val reminder = remember(context) { ReturnReminder.get(context) }
    val scope = rememberCoroutineScope()
    var permissionKind by rememberSaveable { mutableStateOf<String?>(null) }

    fun feedback(message: Int) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

    fun schedule(kind: ReminderKind) {
        val message = when {
            !reminder.notificationsEnabled() -> {
                reminder.denied(kind)
                R.string.return_reminder_settings
            }
            !reminder.schedule(kind) -> R.string.return_reminder_failed
            kind == ReminderKind.TEST -> R.string.return_reminder_test_scheduled
            else -> R.string.return_reminder_scheduled
        }
        feedback(message)
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        val kind = ReminderKind.entries.firstOrNull { it.name == permissionKind }
        permissionKind = null
        if (kind != null) {
            if (allowed) schedule(kind)
            else {
                reminder.denied(kind)
                feedback(R.string.return_reminder_settings)
            }
        }
    }

    return remember(reminder, permission, scope) {
        ReturnReminderControls(
            reminder = reminder,
            request = { kind ->
                scope.launch {
                    if (kind == ReminderKind.CAMPAIGN && !withContext(Dispatchers.IO) {
                        runCatching { reminder.hasCampaignSave() }.getOrDefault(false)
                    }) {
                        feedback(R.string.return_reminder_no_save)
                    } else {
                        reminder.requested(kind)
                        if (reminder.needsRuntimePermission()) {
                            if (permissionKind == null) {
                                permissionKind = kind.name
                                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        } else schedule(kind)
                    }
                }
            },
            cancel = {
                reminder.cancelCampaign()
                feedback(R.string.return_reminder_canceled)
            }
        )
    }
}

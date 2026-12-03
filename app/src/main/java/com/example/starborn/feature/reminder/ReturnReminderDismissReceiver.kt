package com.example.starborn.feature.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.starborn.BuildConfig

class ReturnReminderDismissReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (BuildConfig.ENABLE_SCENARIO_MENU) ReturnReminder.get(context).handleDismiss(intent)
    }
}

package com.example.starborn.feature.reminder

import android.app.job.JobParameters
import android.app.job.JobService
import com.example.starborn.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ReturnReminderJob : JobService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val running = mutableMapOf<Int, Job>()

    override fun onStartJob(params: JobParameters): Boolean {
        if (!BuildConfig.ENABLE_SCENARIO_MENU) return false
        val kind = ReminderKind.entries.firstOrNull { it.jobId == params.jobId } ?: return false
        val token = params.extras.getLong(ReturnReminder.TOKEN)
        val reminder = ReturnReminder.get(this)
        if (!reminder.isCurrent(kind, token)) return false
        val window = ReminderWindow(
            params.extras.getLong(ReturnReminder.STARTS),
            params.extras.getLong(ReturnReminder.EXPIRES)
        )
        running[params.jobId] = scope.launch {
            val saveExists = kind == ReminderKind.TEST || withContext(Dispatchers.IO) {
                runCatching { reminder.hasCampaignSave() }.getOrDefault(false)
            }
            reminder.deliver(kind, token, window, saveExists)
            running.remove(params.jobId)
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        running.remove(params.jobId)?.cancel()
        return true
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}

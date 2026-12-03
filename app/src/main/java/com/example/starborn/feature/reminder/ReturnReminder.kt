package com.example.starborn.feature.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PersistableBundle
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.starborn.BuildConfig
import com.example.starborn.MainActivity
import com.example.starborn.R
import com.example.starborn.domain.session.GameSessionPersistence
import com.example.starborn.domain.session.GameSessionSlotInfo
import com.example.starborn.domain.session.SessionSaveRepository
import com.example.starborn.domain.telemetry.LocalPlaytestTelemetry
import java.io.File
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal enum class ReminderKind(val jobId: Int, val label: String) {
    CAMPAIGN(601, "campaign"),
    TEST(602, "test")
}

internal data class ReminderWindow(val startsAt: Long, val expiresAt: Long) {
    fun contains(now: Long) = now in startsAt until expiresAt

    companion object {
        fun tomorrow(now: Instant, zone: ZoneId): ReminderWindow {
            val date = now.atZone(zone).toLocalDate().plusDays(1)
            return ReminderWindow(
                date.atTime(12, 0).atZone(zone).toInstant().toEpochMilli(),
                date.atTime(20, 0).atZone(zone).toInstant().toEpochMilli()
            )
        }

        fun isDaytime(now: ZonedDateTime) =
            now.toLocalTime() >= LocalTime.of(9, 0) && now.toLocalTime() < LocalTime.of(20, 0)
    }
}

internal class ReturnReminder private constructor(private val context: Context) {
    private val preferences = context.getSharedPreferences("return_reminder", Context.MODE_PRIVATE)
    private val scheduler = context.getSystemService(JobScheduler::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private val telemetry by lazy {
        LocalPlaytestTelemetry(File(context.noBackupFilesDir, "playtest/return-reminder"))
    }
    private val saves by lazy {
        val directory = if (BuildConfig.IS_PLAYTEST_BUILD) "debug-test-session/datastore" else "datastore"
        GameSessionPersistence(File(context.filesDir, directory))
    }
    private val scheduled = MutableStateFlow(hasRequest(ReminderKind.CAMPAIGN))
    val campaignScheduled = scheduled.asStateFlow()
    var isForeground: Boolean = false
    private var openedAt: Long? = null

    fun shouldOffer() = !preferences.getBoolean("campaign_offered", false) && !scheduled.value

    fun markOffered() {
        if (!shouldOffer()) return
        preferences.edit().putBoolean("campaign_offered", true).apply()
        record("offered", ReminderKind.CAMPAIGN)
    }

    suspend fun hasCampaignSave(): Boolean {
        if (saves.quickSaveInfo().hasLocation() || saves.autosaveInfo().hasLocation()) return true
        return SessionSaveRepository.MANUAL_SLOTS.any { saves.slotInfo(it).hasLocation() }
    }

    private fun GameSessionSlotInfo?.hasLocation(): Boolean =
        this?.state?.let { it.worldId != null || it.hubId != null || it.roomId != null } == true

    fun needsRuntimePermission(): Boolean =
        Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

    fun notificationsEnabled(): Boolean = !needsRuntimePermission() && notifications.areNotificationsEnabled() &&
        notifications.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE

    fun requested(kind: ReminderKind) = record("requested", kind)

    fun denied(kind: ReminderKind) = record("permission_blocked", kind)

    fun schedule(kind: ReminderKind): Boolean {
        if (!notificationsEnabled()) return false
        val now = Instant.now()
        val window = if (kind == ReminderKind.TEST) {
            ReminderWindow(now.plusSeconds(30).toEpochMilli(), now.plusSeconds(600).toEpochMilli())
        } else ReminderWindow.tomorrow(now, ZoneId.systemDefault())
        val token = now.toEpochMilli()
        val delay = window.startsAt - token
        val extras = PersistableBundle().apply {
            putLong(TOKEN, token)
            putLong(STARTS, window.startsAt)
            putLong(EXPIRES, window.expiresAt)
        }
        val job = JobInfo.Builder(kind.jobId, ComponentName(context, ReturnReminderJob::class.java))
            .setMinimumLatency(delay)
            .setPersisted(kind == ReminderKind.CAMPAIGN)
            .setExtras(extras)
            .apply { if (kind == ReminderKind.TEST) setOverrideDeadline(delay) }
            .build()
        if (scheduler.schedule(job) != JobScheduler.RESULT_SUCCESS) {
            record("schedule_failed", kind)
            return false
        }
        preferences.edit()
            .putLong(key(kind, TOKEN), token)
            .putLong(key(kind, EXPIRES), window.expiresAt)
            .remove(key(kind, POSTED))
            .apply()
        notifications.cancel(kind.jobId)
        refresh()
        record("scheduled", kind)
        return true
    }

    fun refresh() {
        ReminderKind.entries.forEach { kind ->
            if (preferences.contains(key(kind, TOKEN)) && !hasRequest(kind)) clear(kind, "expired")
        }
        scheduled.value = hasRequest(ReminderKind.CAMPAIGN)
    }

    fun cancelCampaign() = clear(ReminderKind.CAMPAIGN, "canceled")

    fun campaignEntered(resumedSavedGame: Boolean) {
        val age = openedAt?.let { System.currentTimeMillis() - it }
        if (resumedSavedGame && age != null && age in 0L..300_000L) record("campaign_resumed", ReminderKind.CAMPAIGN)
        openedAt = null
        clear(ReminderKind.CAMPAIGN, "resumed_early")
    }

    fun isCurrent(kind: ReminderKind, token: Long): Boolean =
        token > 0L && preferences.getLong(key(kind, TOKEN), 0L) == token

    fun deliver(kind: ReminderKind, token: Long, window: ReminderWindow, saveExists: Boolean) {
        if (!isCurrent(kind, token) || preferences.getBoolean(key(kind, POSTED), false)) return
        val time = ZonedDateTime.now()
        val suppression = when {
            !window.contains(time.toInstant().toEpochMilli()) -> "outside_window"
            !notificationsEnabled() -> "permission_blocked"
            kind == ReminderKind.CAMPAIGN && !ReminderWindow.isDaytime(time) -> "quiet_hours"
            kind == ReminderKind.CAMPAIGN && isForeground -> "already_foreground"
            kind == ReminderKind.CAMPAIGN && !saveExists -> "save_missing"
            else -> null
        }
        if (suppression != null) {
            clear(kind, suppression, cancelJob = false)
            return
        }

        notifications.createNotificationChannel(NotificationChannel(
            CHANNEL, context.getString(R.string.return_reminder_channel), NotificationManager.IMPORTANCE_LOW
        ).apply {
            setShowBadge(false)
            enableVibration(false)
        })
        val launch = Intent(context, MainActivity::class.java).apply {
            action = ACTION_OPEN
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(KIND, kind.name)
            putExtra(TOKEN, token)
        }
        val pending = PendingIntent.getActivity(
            context, kind.jobId, launch, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val dismiss = PendingIntent.getBroadcast(
            context, kind.jobId,
            Intent(context, ReturnReminderDismissReceiver::class.java).putExtra(KIND, kind.name).putExtra(TOKEN, token),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val title = if (kind == ReminderKind.TEST) R.string.return_reminder_test_title else R.string.return_reminder_title
        val body = if (kind == ReminderKind.TEST) R.string.return_reminder_test_body else R.string.return_reminder_body
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_return_reminder)
            .setContentTitle(context.getString(title))
            .setContentText(context.getString(body))
            .setContentIntent(pending)
            .setDeleteIntent(dismiss)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setSilent(true)
            .setAutoCancel(true)
            .setTimeoutAfter(window.expiresAt - time.toInstant().toEpochMilli())
            .build()
        try {
            notifications.notify(kind.jobId, notification)
            preferences.edit().putBoolean(key(kind, POSTED), true).apply()
            record("posted", kind)
        } catch (_: SecurityException) {
            clear(kind, "permission_blocked", cancelJob = false)
        }
    }

    fun handleTap(intent: Intent?) {
        if (intent?.action != ACTION_OPEN) return
        val kind = ReminderKind.entries.firstOrNull { it.name == intent.getStringExtra(KIND) } ?: return
        if (!matchesPosted(intent, kind)) return
        if (kind == ReminderKind.CAMPAIGN) openedAt = System.currentTimeMillis()
        clear(kind, "tapped")
    }

    fun handleDismiss(intent: Intent) {
        val kind = ReminderKind.entries.firstOrNull { it.name == intent.getStringExtra(KIND) } ?: return
        if (matchesPosted(intent, kind)) clear(kind, "dismissed")
    }

    private fun matchesPosted(intent: Intent, kind: ReminderKind): Boolean = hasRequest(kind) &&
        preferences.getBoolean(key(kind, POSTED), false) && isCurrent(kind, intent.getLongExtra(TOKEN, 0L))

    private fun clear(kind: ReminderKind, reason: String, cancelJob: Boolean = true) {
        if (!preferences.contains(key(kind, TOKEN))) return
        preferences.edit().remove(key(kind, TOKEN)).remove(key(kind, POSTED)).remove(key(kind, EXPIRES)).apply()
        if (cancelJob) scheduler.cancel(kind.jobId)
        notifications.cancel(kind.jobId)
        if (kind == ReminderKind.CAMPAIGN) scheduled.value = false
        record(reason, kind)
    }

    private fun hasRequest(kind: ReminderKind) =
        preferences.getLong(key(kind, EXPIRES), 0L) > System.currentTimeMillis()

    private fun key(kind: ReminderKind, name: String) = "${kind.label}_$name"

    private fun record(event: String, kind: ReminderKind) {
        runCatching { telemetry.record("return_reminder_$event", mapOf("kind" to kind.label)) }
    }

    companion object {
        private const val CHANNEL = "campaign_reminders"
        private const val ACTION_OPEN = "com.example.starborn.OPEN_RETURN_REMINDER"
        private const val KIND = "kind"
        internal const val TOKEN = "token"
        internal const val STARTS = "starts"
        internal const val EXPIRES = "expires"
        private const val POSTED = "posted"

        @Volatile private var instance: ReturnReminder? = null

        fun get(context: Context): ReturnReminder = instance ?: synchronized(this) {
            instance ?: ReturnReminder(context.applicationContext).also { instance = it }
        }
    }
}

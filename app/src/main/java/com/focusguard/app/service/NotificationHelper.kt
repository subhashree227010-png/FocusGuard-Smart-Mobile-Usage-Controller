package com.focusguard.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.focusguard.app.MainActivity
import com.focusguard.app.R
import com.focusguard.app.domain.FocusRuleEngine
import com.focusguard.app.domain.MonitoringStatus
import com.focusguard.app.domain.TimeFormatters
import com.focusguard.app.util.PermissionHelper

/**
 * Manages all FocusGuard notifications matching the 4 SRS/design states:
 * 1) Persistent monitoring status
 * 2) Limit alert & task reminder (respecting hideTaskOnLockScreen)
 * 3) Ongoing break countdown with direct Emergency Unlock
 * 4) Break finished completion update
 */
class NotificationHelper(private val context: Context) {

    private val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    companion object {
        const val CHANNEL_MONITORING = "fg_monitoring"
        const val CHANNEL_ALERTS = "fg_alerts"
        const val CHANNEL_BREAK = "fg_break"
        const val CHANNEL_BREAK_DONE = "fg_break_done"

        const val NOTIF_MONITORING_ID = 1001
        const val NOTIF_LIMIT_ALERT_ID = 1002
        const val NOTIF_BREAK_DONE_ID = 1003
        const val NOTIF_PERMISSION_ID = 1004
        const val NOTIF_RESUME_ID = 1005

        const val EXTRA_NAV_ROUTE = "extra_nav_route"
        const val ROUTE_LIMIT_ALERT = "limit_alert"
        const val ROUTE_COUNTDOWN = "countdown"
        const val ROUTE_EMERGENCY_UNLOCK = "emergency_unlock"
        const val ROUTE_BREAK_FINISHED = "break_finished"
        const val ROUTE_DASHBOARD = "dashboard"
        const val ROUTE_PERMISSIONS = "permissions"
    }

    fun createChannels() {
        val monitoring = NotificationChannel(
            CHANNEL_MONITORING,
            context.getString(R.string.channel_monitoring),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.channel_monitoring_desc)
            setShowBadge(false)
        }

        val alerts = NotificationChannel(
            CHANNEL_ALERTS,
            context.getString(R.string.channel_alerts),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_alerts_desc)
            // Sound & vibration are handled explicitly by AlarmPlayer so we can enforce
            // user toggles, DND checks, and the 15-second auto-stop (FR-28, FR-29).
            setSound(null, null)
            enableVibration(false)
        }

        val breakChannel = NotificationChannel(
            CHANNEL_BREAK,
            context.getString(R.string.channel_break),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.channel_break_desc)
            setShowBadge(false)
        }

        val breakDone = NotificationChannel(
            CHANNEL_BREAK_DONE,
            context.getString(R.string.channel_break_done),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.channel_break_done_desc)
        }

        manager.createNotificationChannels(listOf(monitoring, alerts, breakChannel, breakDone))
    }

    fun buildMonitoringNotification(
        status: MonitoringStatus,
        sessionSeconds: Int,
        limitMinutes: Int
    ): Notification {
        val openDashboard = mainActivityPendingIntent(ROUTE_DASHBOARD, 10)
        val stopIntent = broadcastActionPendingIntent(MonitoringActionReceiver.ACTION_STOP_MONITORING, 11)

        val title = when (status) {
            MonitoringStatus.STUDY_MODE -> "FocusGuard · Study Mode"
            MonitoringStatus.PERMISSION_NEEDED -> "FocusGuard · Permission needed"
            else -> "FocusGuard · Monitoring"
        }
        val usedText = TimeFormatters.formatCompactDuration(sessionSeconds)
        val body = when (status) {
            MonitoringStatus.STUDY_MODE -> "Study apps are excluded. Session: $usedText / ${limitMinutes}m."
            MonitoringStatus.PERMISSION_NEEDED -> "Usage Access is off. Tap to restore monitoring."
            else -> "Recreational session: $usedText / ${limitMinutes}m."
        }

        return NotificationCompat.Builder(context, CHANNEL_MONITORING)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setContentTitle(title)
            .setContentText(body)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openDashboard)
            .addAction(0, "Stop", stopIntent)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
    }

    fun buildBreakCountdownNotification(
        remainingMillis: Long,
        pendingTaskTitle: String?,
        hideTaskOnLockScreen: Boolean
    ): Notification {
        val formatted = TimeFormatters.formatCountdownMmSs(remainingMillis)
        val openCountdown = mainActivityPendingIntent(ROUTE_COUNTDOWN, 20)
        val unlockIntent = mainActivityPendingIntent(ROUTE_EMERGENCY_UNLOCK, 21)

        val bodyText = if (!pendingTaskTitle.isNullOrBlank()) {
            "Task: $pendingTaskTitle · Calls still work."
        } else {
            "Selected apps are paused. Calls still work."
        }

        val publicVersion = NotificationCompat.Builder(context, CHANNEL_BREAK)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setContentTitle("No scrolling for now. $formatted left.")
            .setContentText("Focus break active. Task hidden on lock screen.")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()

        return NotificationCompat.Builder(context, CHANNEL_BREAK)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setContentTitle("No scrolling for now. $formatted left.")
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openCountdown)
            .addAction(0, "Emergency Unlock", unlockIntent)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setVisibility(
                if (hideTaskOnLockScreen) NotificationCompat.VISIBILITY_PRIVATE
                else NotificationCompat.VISIBILITY_PUBLIC
            )
            .setPublicVersion(publicVersion)
            .build()
    }

    fun showLimitAlertNotification(
        limitMinutes: Int,
        breakMinutes: Int,
        pendingTaskTitle: String?,
        hideTaskOnLockScreen: Boolean
    ) {
        if (!PermissionHelper.hasNotificationPermission(context)) return

        val openAlert = mainActivityPendingIntent(ROUTE_LIMIT_ALERT, 30)
        val startBreak = broadcastActionPendingIntent(MonitoringActionReceiver.ACTION_START_BREAK, 31)
        val remindLater = broadcastActionPendingIntent(MonitoringActionReceiver.ACTION_REMIND_LATER, 32)

        val reminderText = if (!pendingTaskTitle.isNullOrBlank()) {
            "${FocusRuleEngine.formatTaskReminder(pendingTaskTitle)} Time for a short $breakMinutes-minute break?"
        } else {
            "Time for a short break? Tap to start your $breakMinutes-minute countdown."
        }

        val publicVersion = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setContentTitle("You've reached $limitMinutes minutes")
            .setContentText("Time for a short $breakMinutes-minute break? (Task hidden on lock screen)")
            .build()

        val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setContentTitle("You've reached $limitMinutes minutes")
            .setContentText(reminderText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(reminderText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openAlert)
            .setFullScreenIntent(openAlert, false)
            .addAction(0, "Start break", startBreak)
            .addAction(0, "Remind me later", remindLater)
            .setVisibility(
                if (hideTaskOnLockScreen) NotificationCompat.VISIBILITY_PRIVATE
                else NotificationCompat.VISIBILITY_PUBLIC
            )
            .setPublicVersion(publicVersion)
            .build()

        manager.notify(NOTIF_LIMIT_ALERT_ID, notification)
    }

    fun cancelLimitAlertNotification() {
        manager.cancel(NOTIF_LIMIT_ALERT_ID)
    }

    fun showBreakFinishedNotification(pendingTaskTitle: String?, hideTaskOnLockScreen: Boolean) {
        if (!PermissionHelper.hasNotificationPermission(context)) return

        val openFinished = mainActivityPendingIntent(ROUTE_BREAK_FINISHED, 40)
        val openDashboard = mainActivityPendingIntent(ROUTE_DASHBOARD, 41)

        val body = if (!pendingTaskTitle.isNullOrBlank() && !hideTaskOnLockScreen) {
            "Session counter reset to 0m. Remember: $pendingTaskTitle"
        } else {
            "Your session counter has been reset to 0m."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_BREAK_DONE)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setContentTitle("Break complete. Your apps are available again.")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(openFinished)
            .addAction(0, "Open dashboard", openDashboard)
            .setVisibility(
                if (hideTaskOnLockScreen) NotificationCompat.VISIBILITY_PRIVATE
                else NotificationCompat.VISIBILITY_PUBLIC
            )
            .build()

        manager.notify(NOTIF_BREAK_DONE_ID, notification)
    }

    fun showPermissionRemovedNotification() {
        if (!PermissionHelper.hasNotificationPermission(context)) return

        val openPermissions = mainActivityPendingIntent(ROUTE_PERMISSIONS, 50)
        val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setContentTitle("Monitoring paused")
            .setContentText("Usage Access was turned off. Tap to restore permission.")
            .setAutoCancel(true)
            .setContentIntent(openPermissions)
            .build()

        manager.notify(NOTIF_PERMISSION_ID, notification)
    }

    fun showResumeAfterBootNotification() {
        if (!PermissionHelper.hasNotificationPermission(context)) return

        val openDashboard = mainActivityPendingIntent(ROUTE_DASHBOARD, 60)
        val resumeIntent = broadcastActionPendingIntent(MonitoringActionReceiver.ACTION_RESUME_MONITORING, 61)
        val notification = NotificationCompat.Builder(context, CHANNEL_BREAK_DONE)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setContentTitle("Welcome back to FocusGuard")
            .setContentText("Your phone restarted. Tap Resume to continue monitoring.")
            .setAutoCancel(true)
            .setContentIntent(openDashboard)
            .addAction(0, "Resume", resumeIntent)
            .build()

        manager.notify(NOTIF_RESUME_ID, notification)
    }

    fun updateForegroundNotification(notification: Notification) {
        if (!PermissionHelper.hasNotificationPermission(context)) return
        manager.notify(NOTIF_MONITORING_ID, notification)
    }

    private fun mainActivityPendingIntent(route: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NAV_ROUTE, route)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun broadcastActionPendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, MonitoringActionReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

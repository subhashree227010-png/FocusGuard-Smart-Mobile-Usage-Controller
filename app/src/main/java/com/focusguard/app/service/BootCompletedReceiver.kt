package com.focusguard.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.focusguard.app.FocusGuardApp
import com.focusguard.app.util.PermissionHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Prompts the user to resume monitoring after a phone reboot (FR-25)
 * or resumes an ongoing break countdown if still within its end time.
 */
class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }

        val pendingResult = goAsync()
        val app = context.applicationContext as? FocusGuardApp
        if (app == null) {
            pendingResult.finish()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = app.repository.preferences.getSnapshot()
                val now = System.currentTimeMillis()
                if (prefs.isBreakActive && prefs.activeBreakEndEpochMillis > now) {
                    // Resume the existing break countdown without creating a duplicate BreakEvent row.
                    val resumeIntent = Intent(context, MonitoringService::class.java)
                    androidx.core.content.ContextCompat.startForegroundService(context, resumeIntent)
                } else if (prefs.monitoringOn && PermissionHelper.hasUsageAccess(context)) {
                    // Friendly prompt after restart (safer and more reliable across OEM battery policies).
                    app.notificationHelper.showResumeAfterBootNotification()
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

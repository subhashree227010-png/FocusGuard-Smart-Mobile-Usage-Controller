package com.focusguard.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Handles notification action taps (Start break, Remind me later, Stop, Resume).
 */
class MonitoringActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_START_BREAK -> MonitoringService.startBreak(context, -1)
            ACTION_REMIND_LATER -> MonitoringService.remindLater(context)
            ACTION_STOP_MONITORING -> MonitoringService.stopMonitoring(context)
            ACTION_RESUME_MONITORING -> MonitoringService.startMonitoring(context)
        }
    }

    companion object {
        const val ACTION_START_BREAK = "com.focusguard.app.ACTION_START_BREAK"
        const val ACTION_REMIND_LATER = "com.focusguard.app.ACTION_REMIND_LATER"
        const val ACTION_STOP_MONITORING = "com.focusguard.app.ACTION_STOP_MONITORING"
        const val ACTION_RESUME_MONITORING = "com.focusguard.app.ACTION_RESUME_MONITORING"
    }
}

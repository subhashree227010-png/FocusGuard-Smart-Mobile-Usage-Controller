package com.focusguard.app.domain

/**
 * Pure domain models and builder for Daily Usage Report (UI-12, FR-60 to FR-66).
 */
data class AppBreakdownItem(
    val packageName: String,
    val label: String,
    val durationSeconds: Int,
    val isTopApp: Boolean
)

data class UnlockReportItem(
    val id: Long,
    val timeMillis: Long,
    val reason: String
)

data class DailyReportSummary(
    val dateIso: String,
    val totalSeconds: Int,
    val goalMinutes: Int,
    val goalPercent: Int,
    val goalProgressFraction: Float,
    val appBreakdown: List<AppBreakdownItem>,
    val mostUsedAppName: String?,
    val completedBreaks: Int,
    val emergencyUnlocks: Int,
    val tasksCompletedToday: Int,
    val totalPendingTasks: Int,
    val unlockEvents: List<UnlockReportItem>
) {
    val hasAnyActivity: Boolean
        get() = totalSeconds > 0 || completedBreaks > 0 || emergencyUnlocks > 0 || tasksCompletedToday > 0
}

object ReportBuilder {

    fun buildSummary(
        dateIso: String,
        recordedDailySeconds: Int,
        goalMinutes: Int,
        appSeconds: List<Pair<String, Int>>,
        labelsByPackage: Map<String, String>,
        completedBreaks: Int,
        unlockEvents: List<UnlockReportItem>,
        tasksCompletedToday: Int,
        totalPendingTasks: Int
    ): DailyReportSummary {
        val sortedApps = appSeconds
            .filter { it.second > 0 }
            .sortedByDescending { it.second }

        val sumAppSeconds = sortedApps.sumOf { it.second }
        val totalSeconds = maxOf(recordedDailySeconds, sumAppSeconds)
        val safeGoalMinutes = goalMinutes.coerceAtLeast(1)
        val goalSeconds = safeGoalMinutes * 60
        val rawPercent = ((totalSeconds.toFloat() / goalSeconds.toFloat()) * 100f).toInt()
        val progressFraction = (totalSeconds.toFloat() / goalSeconds.toFloat()).coerceIn(0f, 1f)

        val breakdown = sortedApps.mapIndexed { index, (pkg, seconds) ->
            val label = labelsByPackage[pkg]?.takeIf { it.isNotBlank() } ?: pkg.substringAfterLast('.')
            AppBreakdownItem(
                packageName = pkg,
                label = label,
                durationSeconds = seconds,
                isTopApp = index == 0
            )
        }

        return DailyReportSummary(
            dateIso = dateIso,
            totalSeconds = totalSeconds,
            goalMinutes = safeGoalMinutes,
            goalPercent = rawPercent.coerceAtLeast(0),
            goalProgressFraction = progressFraction,
            appBreakdown = breakdown,
            mostUsedAppName = breakdown.firstOrNull()?.label,
            completedBreaks = completedBreaks,
            emergencyUnlocks = unlockEvents.size,
            tasksCompletedToday = tasksCompletedToday,
            totalPendingTasks = totalPendingTasks,
            unlockEvents = unlockEvents.sortedByDescending { it.timeMillis }
        )
    }
}

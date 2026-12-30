package com.focusguard.app.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Consistent time and date formatting utilities with tabular-nums friendly outputs.
 */
object TimeFormatters {

    private val shortDateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())
    private val chipDateFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
    private val clockTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())

    fun todayIsoDate(): String = LocalDate.now().toString()

    fun recentDates(daysBack: Int = 7): List<LocalDate> {
        val today = LocalDate.now()
        return (0..daysBack).map { today.minusDays(it.toLong()) }
    }

    fun formatHeaderDate(isoDate: String): String {
        val date = runCatching { LocalDate.parse(isoDate) }.getOrElse { LocalDate.now() }
        val today = LocalDate.now()
        return when (date) {
            today -> "Today, ${date.format(chipDateFormatter)}"
            today.minusDays(1) -> "Yesterday, ${date.format(chipDateFormatter)}"
            else -> date.format(shortDateFormatter)
        }
    }

    fun formatChipDate(date: LocalDate): String {
        val today = LocalDate.now()
        return when (date) {
            today -> "Today (${date.format(chipDateFormatter)})"
            today.minusDays(1) -> "Yesterday (${date.format(chipDateFormatter)})"
            else -> date.format(shortDateFormatter)
        }
    }

    fun formatClockTime(epochMillis: Long): String {
        val instant = Instant.ofEpochMilli(epochMillis)
        return instant.atZone(ZoneId.systemDefault()).format(clockTimeFormatter)
    }

    /**
     * Compact duration for dashboards and reports (e.g. "0m", "18m", "1h 12m").
     */
    fun formatCompactDuration(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val totalMinutes = safe / 60
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return when {
            hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
            hours > 0 -> "${hours}h"
            totalMinutes == 0 && safe > 0 -> "<1m"
            else -> "${minutes}m"
        }
    }

    /**
     * Remaining duration rounded up cleanly so "12m left" feels calm and clear.
     */
    fun formatRemainingCompact(remainingSeconds: Int): String {
        val safe = remainingSeconds.coerceAtLeast(0)
        if (safe == 0) return "0m left"
        val roundedMinutes = (safe + 59) / 60
        return if (roundedMinutes >= 60) {
            val h = roundedMinutes / 60
            val m = roundedMinutes % 60
            if (m == 0) "${h}h left" else "${h}h ${m}m left"
        } else {
            "${roundedMinutes}m left"
        }
    }

    /**
     * Exact MM:SS timer string for No-Scroll Countdown and ongoing notification.
     */
    fun formatCountdownMmSs(remainingMillis: Long): String {
        val totalSeconds = ((remainingMillis.coerceAtLeast(0L) + 999L) / 1000L).toInt()
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }

    fun formatGoalLabel(goalMinutes: Int): String {
        return if (goalMinutes % 60 == 0 && goalMinutes >= 60) {
            "${goalMinutes / 60}h"
        } else {
            "${goalMinutes}m"
        }
    }
}

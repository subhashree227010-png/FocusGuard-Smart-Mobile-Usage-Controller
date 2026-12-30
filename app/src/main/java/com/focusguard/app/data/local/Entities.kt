package com.focusguard.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Stores user-selected recreational and study apps (SRS Section 8.2).
 * Both isRecreational and isStudy may be true for the same app; when Study Mode is ON,
 * study status takes priority (FR-56, BR-02).
 */
@Entity(tableName = "selected_apps")
data class SelectedAppEntity(
    @PrimaryKey
    val packageName: String,
    val appLabel: String,
    val isRecreational: Boolean = false,
    val isStudy: Boolean = false
)

/**
 * Stores individual foreground usage sessions per app per local date.
 */
@Entity(tableName = "usage_sessions")
data class UsageSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val packageName: String,
    val date: String, // ISO-8601 local date yyyy-MM-dd
    val startTimeMillis: Long,
    val durationSeconds: Int = 0
)

/**
 * Daily aggregate record for recreational time and goal minutes.
 */
@Entity(tableName = "daily_records")
data class DailyRecordEntity(
    @PrimaryKey
    val date: String, // ISO-8601 local date yyyy-MM-dd
    val totalSeconds: Int = 0,
    val goalMinutes: Int = 120
)

/**
 * User responsibility task (1 to 100 chars). At most one pending task should be pinned.
 */
@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val status: String = STATUS_PENDING, // "Pending" or "Done"
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
) {
    companion object {
        const val STATUS_PENDING = "Pending"
        const val STATUS_DONE = "Done"
    }
}

/**
 * Records every focus break started by the user.
 */
@Entity(tableName = "break_events")
data class BreakEventEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val date: String,
    val startTimeMillis: Long,
    val endTimeMillis: Long? = null, // null while active
    val plannedMinutes: Int,
    val status: String = STATUS_ACTIVE, // "Active", "Completed", or "Unlocked"
    val taskId: Long? = null
) {
    companion object {
        const val STATUS_ACTIVE = "Active"
        const val STATUS_COMPLETED = "Completed"
        const val STATUS_UNLOCKED = "Unlocked"
    }
}

/**
 * Records every Emergency Unlock used during a restricted break.
 */
@Entity(tableName = "unlock_events")
data class UnlockEventEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val breakId: Long,
    val timeMillis: Long,
    val reason: String // "Important call", "Family emergency", or "Other"
) {
    companion object {
        const val REASON_IMPORTANT_CALL = "Important call"
        const val REASON_FAMILY_EMERGENCY = "Family emergency"
        const val REASON_OTHER = "Other"

        val ALL_REASONS = listOf(
            REASON_IMPORTANT_CALL,
            REASON_FAMILY_EMERGENCY,
            REASON_OTHER
        )
    }
}

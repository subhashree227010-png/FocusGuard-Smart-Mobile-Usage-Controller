package com.focusguard.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Aggregated per-app usage projection for the daily report.
 */
data class AppUsageTotal(
    val packageName: String,
    val totalSeconds: Int
)

@Dao
interface FocusGuardDao {

    // --- Selected Apps ---
    @Query("SELECT * FROM selected_apps ORDER BY appLabel COLLATE NOCASE ASC")
    fun observeSelectedApps(): Flow<List<SelectedAppEntity>>

    @Query("SELECT * FROM selected_apps ORDER BY appLabel COLLATE NOCASE ASC")
    suspend fun getSelectedApps(): List<SelectedAppEntity>

    @Query("SELECT * FROM selected_apps WHERE isRecreational = 1")
    suspend fun getRecreationalApps(): List<SelectedAppEntity>

    @Query("SELECT * FROM selected_apps WHERE isStudy = 1")
    suspend fun getStudyApps(): List<SelectedAppEntity>

    @Query("SELECT * FROM selected_apps WHERE packageName = :packageName LIMIT 1")
    suspend fun getSelectedApp(packageName: String): SelectedAppEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSelectedApp(app: SelectedAppEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSelectedApps(apps: List<SelectedAppEntity>)

    @Query("UPDATE selected_apps SET isRecreational = 0")
    suspend fun clearAllRecreationalFlags()

    @Query("UPDATE selected_apps SET isStudy = 0")
    suspend fun clearAllStudyFlags()

    @Query("DELETE FROM selected_apps WHERE isRecreational = 0 AND isStudy = 0")
    suspend fun pruneUnselectedApps()

    // --- Usage Sessions ---
    @Insert
    suspend fun insertUsageSession(session: UsageSessionEntity): Long

    @Query("UPDATE usage_sessions SET durationSeconds = durationSeconds + :deltaSeconds WHERE id = :sessionId")
    suspend fun addSecondsToSession(sessionId: Long, deltaSeconds: Int)

    @Query("SELECT * FROM usage_sessions WHERE date = :date ORDER BY startTimeMillis DESC")
    fun observeSessionsForDate(date: String): Flow<List<UsageSessionEntity>>

    @Query("SELECT * FROM usage_sessions WHERE date = :date")
    suspend fun getSessionsForDate(date: String): List<UsageSessionEntity>

    @Query(
        """
        SELECT packageName, SUM(durationSeconds) AS totalSeconds
        FROM usage_sessions
        WHERE date = :date
        GROUP BY packageName
        HAVING SUM(durationSeconds) > 0
        ORDER BY totalSeconds DESC
        """
    )
    fun observeAppTotalsForDate(date: String): Flow<List<AppUsageTotal>>

    @Query(
        """
        SELECT packageName, SUM(durationSeconds) AS totalSeconds
        FROM usage_sessions
        WHERE date = :date
        GROUP BY packageName
        HAVING SUM(durationSeconds) > 0
        ORDER BY totalSeconds DESC
        """
    )
    suspend fun getAppTotalsForDate(date: String): List<AppUsageTotal>

    @Query("SELECT COALESCE(SUM(durationSeconds), 0) FROM usage_sessions WHERE date = :date AND packageName = :packageName")
    suspend fun getAppSecondsForDate(date: String, packageName: String): Int

    // --- Daily Records ---
    @Query("SELECT * FROM daily_records WHERE date = :date LIMIT 1")
    fun observeDailyRecord(date: String): Flow<DailyRecordEntity?>

    @Query("SELECT * FROM daily_records WHERE date = :date LIMIT 1")
    suspend fun getDailyRecord(date: String): DailyRecordEntity?

    @Query("SELECT * FROM daily_records ORDER BY date DESC LIMIT 8")
    fun observeRecentDailyRecords(): Flow<List<DailyRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyRecord(record: DailyRecordEntity)

    @Query("UPDATE daily_records SET totalSeconds = totalSeconds + :deltaSeconds WHERE date = :date")
    suspend fun addSecondsToDailyRecord(date: String, deltaSeconds: Int)

    @Query("UPDATE daily_records SET goalMinutes = :goalMinutes WHERE date = :date")
    suspend fun updateDailyGoal(date: String, goalMinutes: Int)

    // --- Tasks ---
    @Query("SELECT * FROM tasks ORDER BY CASE WHEN status = 'Pending' THEN 0 ELSE 1 END, isPinned DESC, createdAt ASC")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE status = 'Pending' ORDER BY isPinned DESC, createdAt ASC")
    fun observePendingTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE status = 'Pending' ORDER BY isPinned DESC, createdAt ASC LIMIT 1")
    suspend fun getActivePendingTask(): TaskEntity?

    @Query("SELECT * FROM tasks WHERE status = 'Pending' ORDER BY isPinned DESC, createdAt ASC LIMIT 1")
    fun observeActivePendingTask(): Flow<TaskEntity?>

    @Query("SELECT COUNT(*) FROM tasks WHERE status = 'Pending'")
    suspend fun countPendingTasks(): Int

    @Query("SELECT * FROM tasks WHERE status = 'Done' AND completedAt >= :startMillis AND completedAt <= :endMillis")
    suspend fun getTasksCompletedBetween(startMillis: Long, endMillis: Long): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE status = 'Done'")
    fun observeCompletedTasks(): Flow<List<TaskEntity>>

    @Insert
    suspend fun insertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Query("UPDATE tasks SET isPinned = 0")
    suspend fun unpinAllTasks()

    @Transaction
    suspend fun pinTaskExclusive(taskId: Long) {
        unpinAllTasks()
        pinTask(taskId)
    }

    @Query("UPDATE tasks SET isPinned = 1 WHERE id = :taskId")
    suspend fun pinTask(taskId: Long)

    @Query("UPDATE tasks SET isPinned = 0 WHERE id = :taskId")
    suspend fun unpinTask(taskId: Long)

    @Query("UPDATE tasks SET status = 'Done', isPinned = 0, completedAt = :completedAt WHERE id = :taskId")
    suspend fun markTaskDone(taskId: Long, completedAt: Long)

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTask(taskId: Long)

    // --- Break Events ---
    @Insert
    suspend fun insertBreakEvent(event: BreakEventEntity): Long

    @Query("SELECT * FROM break_events WHERE id = :breakId LIMIT 1")
    suspend fun getBreakEvent(breakId: Long): BreakEventEntity?

    @Query("SELECT * FROM break_events WHERE status = 'Active' ORDER BY startTimeMillis DESC LIMIT 1")
    suspend fun getActiveBreak(): BreakEventEntity?

    @Query("UPDATE break_events SET status = :status, endTimeMillis = :endTimeMillis WHERE id = :breakId")
    suspend fun closeBreakEvent(breakId: Long, status: String, endTimeMillis: Long)

    @Query("SELECT * FROM break_events WHERE date = :date ORDER BY startTimeMillis DESC")
    fun observeBreaksForDate(date: String): Flow<List<BreakEventEntity>>

    @Query("SELECT * FROM break_events WHERE date = :date ORDER BY startTimeMillis DESC")
    suspend fun getBreaksForDate(date: String): List<BreakEventEntity>

    @Query("SELECT COUNT(*) FROM break_events WHERE date = :date AND status = 'Completed'")
    fun observeCompletedBreaksCount(date: String): Flow<Int>

    // --- Unlock Events ---
    @Insert
    suspend fun insertUnlockEvent(event: UnlockEventEntity): Long

    @Query("SELECT * FROM unlock_events WHERE timeMillis >= :startMillis AND timeMillis <= :endMillis ORDER BY timeMillis DESC")
    fun observeUnlockEventsBetween(startMillis: Long, endMillis: Long): Flow<List<UnlockEventEntity>>

    @Query("SELECT * FROM unlock_events WHERE timeMillis >= :startMillis AND timeMillis <= :endMillis ORDER BY timeMillis DESC")
    suspend fun getUnlockEventsBetween(startMillis: Long, endMillis: Long): List<UnlockEventEntity>

    // --- Retention & Delete All Data (FR-70, Section 8.4) ---
    @Query("DELETE FROM usage_sessions WHERE date < :cutoffDate")
    suspend fun deleteSessionsBefore(cutoffDate: String)

    @Query("DELETE FROM daily_records WHERE date < :cutoffDate")
    suspend fun deleteDailyRecordsBefore(cutoffDate: String)

    @Query("DELETE FROM break_events WHERE date < :cutoffDate")
    suspend fun deleteBreaksBefore(cutoffDate: String)

    @Query("DELETE FROM unlock_events WHERE timeMillis < :cutoffMillis")
    suspend fun deleteUnlocksBefore(cutoffMillis: Long)

    @Query("DELETE FROM selected_apps")
    suspend fun deleteAllSelectedApps()

    @Query("DELETE FROM usage_sessions")
    suspend fun deleteAllUsageSessions()

    @Query("DELETE FROM daily_records")
    suspend fun deleteAllDailyRecords()

    @Query("DELETE FROM tasks")
    suspend fun deleteAllTasks()

    @Query("DELETE FROM break_events")
    suspend fun deleteAllBreakEvents()

    @Query("DELETE FROM unlock_events")
    suspend fun deleteAllUnlockEvents()

    @Transaction
    suspend fun deleteAllData() {
        deleteAllUnlockEvents()
        deleteAllBreakEvents()
        deleteAllUsageSessions()
        deleteAllDailyRecords()
        deleteAllTasks()
        deleteAllSelectedApps()
    }
}

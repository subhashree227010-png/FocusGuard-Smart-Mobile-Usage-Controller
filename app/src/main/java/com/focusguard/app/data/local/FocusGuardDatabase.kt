package com.focusguard.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SelectedAppEntity::class,
        UsageSessionEntity::class,
        DailyRecordEntity::class,
        TaskEntity::class,
        BreakEventEntity::class,
        UnlockEventEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class FocusGuardDatabase : RoomDatabase() {
    abstract fun dao(): FocusGuardDao

    companion object {
        private const val DB_NAME = "focusguard.db"

        @Volatile
        private var instance: FocusGuardDatabase? = null

        fun getInstance(context: Context): FocusGuardDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    FocusGuardDatabase::class.java,
                    DB_NAME
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { instance = it }
            }
        }
    }
}

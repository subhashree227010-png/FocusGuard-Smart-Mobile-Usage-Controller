package com.focusguard.app

import android.app.Application
import com.focusguard.app.data.local.FocusGuardDatabase
import com.focusguard.app.data.preferences.FocusPreferencesRepository
import com.focusguard.app.data.repository.FocusRepository
import com.focusguard.app.data.repository.InstalledAppsRepository
import com.focusguard.app.service.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Application class holding simple, transparent manual dependency wiring.
 */
class FocusGuardApp : Application() {

    lateinit var repository: FocusRepository
        private set

    lateinit var notificationHelper: NotificationHelper
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        val database = FocusGuardDatabase.getInstance(this)
        val preferences = FocusPreferencesRepository(this)
        val installedApps = InstalledAppsRepository(this)
        repository = FocusRepository(database.dao(), preferences, installedApps)
        notificationHelper = NotificationHelper(this)
        notificationHelper.createChannels()

        // Keep storage tidy (keeps last 30 days, well above the 7-day minimum).
        appScope.launch {
            runCatching { repository.pruneOldData() }
        }
    }
}

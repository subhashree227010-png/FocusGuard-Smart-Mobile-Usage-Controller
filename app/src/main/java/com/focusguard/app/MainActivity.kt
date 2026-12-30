package com.focusguard.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.focusguard.app.service.NotificationHelper
import com.focusguard.app.ui.FocusGuardRoot
import com.focusguard.app.ui.FocusGuardViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: FocusGuardViewModel by viewModels()
    private var pendingDeepLinkRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingDeepLinkRoute = intent?.getStringExtra(NotificationHelper.EXTRA_NAV_ROUTE)

        setContent {
            FocusGuardRoot(
                viewModel = viewModel,
                pendingDeepLinkRoute = pendingDeepLinkRoute,
                onDeepLinkConsumed = { pendingDeepLinkRoute = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingDeepLinkRoute = intent.getStringExtra(NotificationHelper.EXTRA_NAV_ROUTE)
    }

    override fun onResume() {
        super.onResume()
        // FR-03: Always recheck permission statuses whenever the user returns from system Settings.
        viewModel.refreshPermissions()
    }
}

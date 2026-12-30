package com.focusguard.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.focusguard.app.ui.components.FocusBrandHeader
import com.focusguard.app.ui.components.FocusCard
import com.focusguard.app.ui.components.PrimaryPillButton
import com.focusguard.app.ui.components.SoftPillButton
import com.focusguard.app.ui.components.StatusPill
import com.focusguard.app.ui.theme.FocusTheme
import com.focusguard.app.util.PermissionHelper
import com.focusguard.app.util.PermissionStatusSnapshot

/**
 * UI-01 Welcome & UI-02 Permission Setup screen.
 * Explains FocusGuard's purpose, privacy promise, and every Android permission in plain English.
 */
@Composable
fun WelcomePermissionsScreen(
    permissions: PermissionStatusSnapshot,
    darkMode: Boolean,
    isFromSettings: Boolean,
    onToggleDarkMode: () -> Unit,
    onRefreshPermissions: () -> Unit,
    onContinue: () -> Unit
) {
    val context = LocalContext.current
    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onRefreshPermissions()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp)
    ) {
        FocusBrandHeader(
            subtitle = "Private & offline",
            darkMode = darkMode,
            onToggleDarkMode = onToggleDarkMode
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = if (isFromSettings) {
                    "Permissions & privacy"
                } else {
                    "Take calm breaks,\nfinish what matters"
                },
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                text = "FocusGuard tracks only the recreational apps you pick, reminds you of your real-life task, and stays 100% on your phone—no account or internet needed.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = "Permissions explained",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )

            PermissionCard(
                icon = Icons.Filled.QueryStats,
                iconTint = MaterialTheme.colorScheme.primary,
                title = "Usage Access",
                description = "Measures time spent in your chosen apps. We never read messages, searches, websites, or screen content. Required to start monitoring.",
                isGranted = permissions.usageAccessGranted,
                grantLabel = "Grant access",
                skipLabel = if (!permissions.usageAccessGranted) "Not now" else null,
                onGrant = { PermissionHelper.openUsageAccessSettings(context) },
                onSkip = onContinue
            )

            PermissionCard(
                icon = Icons.Filled.Layers,
                iconTint = FocusTheme.semantics.studyPurple,
                title = "Display over apps",
                description = "Shows the calm No-Scroll Countdown over restricted apps during a focus break. If skipped, reminders still work without blocking.",
                isGranted = permissions.overlayGranted,
                grantLabel = "Allow overlay",
                skipLabel = null,
                onGrant = { PermissionHelper.openOverlaySettings(context) },
                onSkip = null
            )

            PermissionCard(
                icon = Icons.Filled.Notifications,
                iconTint = MaterialTheme.colorScheme.primary,
                title = "Notifications",
                description = "Sends limit alerts, task reminders, and break-finished updates. Phone calls and emergency calls are never blocked.",
                isGranted = permissions.notificationsGranted,
                grantLabel = "Allow alerts",
                skipLabel = null,
                onGrant = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        PermissionHelper.openNotificationSettings(context)
                    }
                },
                onSkip = null
            )

            // Helpful battery optimization note (SRS Section 11.3 & Android version differences)
            FocusCard(
                containerColor = FocusTheme.semantics.surfaceSubtle,
                cornerRadius = 18.dp
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Filled.BatterySaver,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (permissions.batteryOptimizationIgnored) {
                                "Battery optimization: Unrestricted"
                            } else {
                                "Tip: Keep background timer reliable"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Some Android phones stop background apps to save battery. You can set FocusGuard to Unrestricted if monitoring stops early.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!permissions.batteryOptimizationIgnored) {
                            Spacer(modifier = Modifier.height(10.dp))
                            SoftPillButton(
                                text = "Open battery settings",
                                onClick = { PermissionHelper.openBatteryOptimizationSettings(context) }
                            )
                        }
                    }
                }
            }

            // Clear honest limitations summary
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "What FocusGuard cannot do: It cannot freeze the whole phone, block calls, or detect whether you watch Reels, Shorts, or a lesson inside an app.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            PrimaryPillButton(
                text = if (isFromSettings) "Back to Settings" else "Continue to Dashboard",
                onClick = onContinue,
                leadingIcon = null
            )
            if (!isFromSettings) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "You can change or revoke any permission anytime.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    description: String,
    isGranted: Boolean,
    grantLabel: String,
    skipLabel: String?,
    onGrant: () -> Unit,
    onSkip: (() -> Unit)?
) {
    FocusCard(cornerRadius = 20.dp) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (isGranted) {
                    StatusPill(
                        label = "Granted",
                        icon = Icons.Filled.CheckCircle,
                        containerColor = FocusTheme.semantics.successContainer,
                        contentColor = FocusTheme.semantics.onSuccessContainer
                    )
                } else {
                    StatusPill(
                        label = "Needed",
                        icon = Icons.Filled.WarningAmber,
                        containerColor = FocusTheme.semantics.warningContainer,
                        contentColor = FocusTheme.semantics.onWarningContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!isGranted) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onGrant,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = grantLabel,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    if (skipLabel != null && onSkip != null) {
                        SoftPillButton(
                            text = skipLabel,
                            onClick = onSkip
                        )
                    }
                }
            }
        }
    }
}

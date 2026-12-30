package com.focusguard.app.data.repository

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.Telephony
import android.telecom.TelecomManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lightweight UI model representing a launchable installed app.
 */
data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val icon: Drawable?,
    val categoryHint: String
)

/**
 * Queries launchable apps using limited package visibility (<queries> in AndroidManifest.xml).
 * Strictly excludes FocusGuard, dialer, default messaging, Settings, and home launchers (FR-16).
 */
class InstalledAppsRepository(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager

    fun getProtectedPackages(): Set<String> {
        val protected = mutableSetOf<String>()
        // FocusGuard itself
        protected.add(context.packageName)

        // System Settings
        protected.add("com.android.settings")

        // Default dialer & telecom apps (never restrict phone or emergency calls - NFR-14)
        val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
        telecomManager?.defaultDialerPackage?.let { protected.add(it) }
        resolvePackagesForIntent(Intent(Intent.ACTION_DIAL)).forEach { protected.add(it) }
        protected.add("com.android.dialer")
        protected.add("com.google.android.dialer")
        protected.add("com.android.incallui")
        protected.add("com.android.server.telecom")
        protected.add("com.android.emergency")

        // Default SMS/messaging app
        Telephony.Sms.getDefaultSmsPackage(context)?.let { protected.add(it) }
        resolvePackagesForIntent(
            Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:"))
        ).forEach { protected.add(it) }

        // Home launchers
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        resolvePackagesForIntent(homeIntent).forEach { protected.add(it) }

        // System UI
        protected.add("com.android.systemui")

        return protected
    }

    suspend fun getLaunchableApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val protected = getProtectedPackages()
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                launcherIntent,
                PackageManager.ResolveInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(launcherIntent, 0)
        }

        val seen = mutableSetOf<String>()
        resolveInfos.mapNotNull { info ->
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            if (pkg in protected || !seen.add(pkg)) return@mapNotNull null
            val label = runCatching { info.loadLabel(packageManager).toString() }
                .getOrDefault(pkg)
                .ifBlank { pkg }
            val icon = runCatching { info.loadIcon(packageManager) }.getOrNull()
            val hint = inferSimpleHint(pkg, label)
            InstalledAppInfo(
                packageName = pkg,
                label = label,
                icon = icon,
                categoryHint = hint
            )
        }.sortedBy { it.label.lowercase() }
    }

    /**
     * Resolves an app label safely even if the app was uninstalled (FR-18).
     */
    fun resolveLabelOrFallback(packageName: String, storedLabel: String? = null): String {
        return runCatching {
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getApplicationInfo(
                    packageName,
                    PackageManager.ApplicationInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.getApplicationInfo(packageName, 0)
            }
            packageManager.getApplicationLabel(appInfo).toString()
        }.getOrElse {
            storedLabel?.takeIf { it.isNotBlank() } ?: packageName.substringAfterLast('.')
        }
    }

    private fun resolvePackagesForIntent(intent: Intent): Set<String> {
        val list = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(intent, 0)
        }
        return list.mapNotNull { it.activityInfo?.packageName }.toSet()
    }

    private fun inferSimpleHint(pkg: String, label: String): String {
        val s = "$pkg $label".lowercase()
        return when {
            "instagram" in s || "snapchat" in s || "twitter" in s || "facebook" in s || "reddit" in s || "threads" in s -> "Social"
            "youtube" in s || "tiktok" in s || "netflix" in s || "prime" in s || "twitch" in s -> "Video"
            "game" in s || "subway" in s || "pubg" in s || "clash" in s || "minecraft" in s || "roblox" in s || "candy" in s -> "Games"
            "khan" in s || "coursera" in s || "udemy" in s || "duolingo" in s || "byju" in s || "classroom" in s -> "Learning"
            "code" in s || "solo" in s || "pydroid" in s || "git" in s || "termux" in s -> "Coding"
            "kindle" in s || "book" in s || "pdf" in s || "reader" in s || "docs" in s || "notion" in s -> "Reading"
            "chrome" in s || "browser" in s || "firefox" in s || "brave" in s || "edge" in s -> "Browser"
            else -> "App"
        }
    }
}

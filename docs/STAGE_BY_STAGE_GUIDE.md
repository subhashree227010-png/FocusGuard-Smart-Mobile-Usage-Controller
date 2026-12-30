# FocusGuard Complete Stage-by-Stage Beginner Guide (Stages 1–10)

## Stage 1 — Planning, Requirements & Honest Limits

**What FocusGuard is:** A simple, offline, rule-based Android digital wellbeing app (no AI/ML, no server, no login).

### Honest Android Limits (Designed Around Honestly)
1. **Can a normal app freeze the whole phone?** No. Android does not allow normal apps to lock the device or block emergency calls.
2. **How does FocusGuard restrict apps? Overlay vs. Accessibility Service:**
   - **Overlay screen (`SYSTEM_ALERT_WINDOW`) — *Recommended & used in v1.0*:** Draws a calm FocusGuard countdown screen over selected recreational apps during a break. Simpler permission, does not read screen content, easier to explain to users and reviewers.
   - **Accessibility Service (`BIND_ACCESSIBILITY_SERVICE`) — *Not used in v1.0*:** Can inspect UI elements on screen, but carries strict privacy responsibilities and Google Play Store policy restrictions (limited to genuine accessibility tools or approved declarations).
3. **Never blocked:** Phone dialer, emergency calls, default messaging/SMS, System Settings, home launcher, and FocusGuard itself.
4. **No content inspection:** `UsageStatsManager` tells FocusGuard *which app* is in front, **not** whether you are watching Reels, Shorts, or a lesson. FocusGuard never reads URLs, searches, messages, or screen text.
5. **Android Version Differences:**
   - **Android 8.0–12 (API 26–32):** Notifications are allowed automatically. Usage Access and Display over apps are granted manually in System Settings.
   - **Android 13+ (API 33+):** Adds the runtime `POST_NOTIFICATIONS` permission prompt. FocusGuard handles this cleanly.
   - **Android 14–15 (API 34–35):** Requires an explicit `foregroundServiceType` (`specialUse`) declaration with a subtype description in `AndroidManifest.xml`.
   - **Battery optimization (all versions, especially Xiaomi/Oppo/Vivo/OnePlus/Samsung):** Manufacturers may stop background services. FocusGuard includes a quick button to open Battery Optimization settings and saves usage every 30 seconds.

---

## Stage 2 — Android Studio Setup (How to Open & Run This Project)

1. Install **Android Studio** (latest stable Ladybug / Meerkat release) on your PC.
2. Open Android Studio → click **Open** → select the folder:
   `C:\Users\admin\.gemini\antigravity\scratch\FocusGuard`
3. Wait for **Gradle Sync** to finish (first time needs internet to download Android libraries; the **built app itself** has zero internet permission).
4. Let Android Studio install any requested SDK Platform (`Android 15 / API 35`) and JDK 17/21.
5. Connect a physical Android phone (Android 8.0+) with **USB Debugging** enabled, or create an Emulator.
6. Click the green **Run ▶** button to install FocusGuard on your phone.

---

## Stages 3–9 — Implemented Modules Overview

- **Stage 3 (Screens & Dashboard):** `ui/theme/Theme.kt`, `ui/components/CommonComponents.kt`, `ui/screens/WelcomePermissionsScreen.kt`, `ui/screens/DashboardScreen.kt`
- **Stage 4 (Timer & Rules):** `domain/FocusRuleEngine.kt`, `domain/TaskValidator.kt`, `domain/TimeFormatters.kt`
- **Stage 5 (Alarms, Notifications & Tasks):** `service/NotificationHelper.kt`, `service/AlarmPlayer.kt`, `ui/screens/TasksScreen.kt`, `ui/screens/LimitAlertScreen.kt`
- **Stage 6 (Usage Monitoring & Study Mode):** `service/UsageTracker.kt`, `service/MonitoringService.kt`, `ui/screens/AppSelectionScreen.kt`, `ui/screens/StudyModeScreen.kt`
- **Stage 7 (No-Scroll Countdown Break):** `ui/screens/BreakScreens.kt` (`CountdownScreen`, `BreakFinishedScreen`)
- **Stage 8 (App Restriction & Emergency Unlock):** `service/BreakOverlayManager.kt`, `ui/screens/BreakScreens.kt` (`EmergencyUnlockScreen`)
- **Stage 9 (Daily Report & Settings):** `domain/ReportBuilder.kt`, `ui/screens/DailyReportScreen.kt`, `ui/screens/SettingsScreen.kt`, `ui/screens/LimitSettingsScreen.kt`
- **Stage 10 (Testing & Docs):** `src/test/.../FocusRuleEngineTest.kt`, `TaskValidatorAndReportTest.kt`, `docs/ARCHITECTURE.md`, `docs/TEST_CASES.md`

---

## Suggested Screenshot List for Your Project Report
1. Welcome & Permission explanations (with status badges)
2. Home Dashboard — Off state & Monitoring state
3. Recreational App Selection screen (with search)
4. Add Responsibility / Pending Tasks (with pinned task)
5. Limits & Breaks settings (20/30/45/60m + break slider)
6. Limit Alert screen (with personalized task reminder)
7. No-Scroll Countdown overlay over a restricted app
8. Emergency Unlock reason picker
9. Break Complete screen
10. Study Mode screen
11. Daily Usage Report (with 7-day dropdown & breakdown)
12. Settings screen (including Delete all data & permissions)
13. Dark Mode comparison screenshot
14. Android notification shade (Monitoring, Limit warning, Break countdown, Break complete)

## Running Unit Tests
In Android Studio: right-click `app/src/test/java/com/focusguard/app/domain` → **Run 'Tests in domain'**.
All rule-engine, task-validation, formatter, and report-builder tests run purely on JVM with no phone needed.

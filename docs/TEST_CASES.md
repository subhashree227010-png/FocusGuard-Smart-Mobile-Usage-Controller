# FocusGuard Verification & Test Cases (SRS Section 10)

| ID | Test and steps | Expected result | Covers | Implementation reference |
|----|----------------|-----------------|--------|--------------------------|
| TC-01 | Install and open for the first time | Welcome screen and plain permission explanations with live status | FR-01 to 03 | `WelcomePermissionsScreen.kt`, `PermissionHelper.kt` |
| TC-02 | Refuse Usage Access, then notifications, then overlay | Monitoring blocked without Usage Access; other limits clearly explained | FR-04 to 06 | `DashboardScreen.kt`, `FocusGuardViewModel.kt` |
| TC-03 | Open dashboard, start, then stop | Values, status badge (icon+text), controls, and task shown; refreshes every 1s (<=5s) | FR-07 to 12 | `DashboardScreen.kt`, `LiveMonitorBus.kt` |
| TC-04 | Search, select apps, restart, uninstall one | Protected apps absent; selection persisted in Room; uninstalled app handled safely | FR-13 to 18 | `InstalledAppsRepository.kt`, `AppSelectionScreen.kt` |
| TC-05 | Use a selected app for 30 timed minutes | Recorded time within 1 minute; persistent notification visible | FR-19 to 22 | `MonitoringService.kt`, `UsageTracker.kt` |
| TC-06 | Lock screen; use an unselected app | No time added | FR-21 | `FocusRuleEngineTest.br01_doesNotCountWhenScreenLockedOrOff` |
| TC-07 | Set a limit and reach it | Single alert within 10s with pending task text | FR-26, 27, 32, 37 | `FocusRuleEngineTest.br03_triggersAlertOnceAtLimitAndPreventsDuplicates` |
| TC-08 | Reach limit with sound on, silent, and DND | Alarm respects ringer & DND; stops on user response or after 15s | FR-28, 29 | `AlarmPlayer.kt` |
| TC-09 | Choose Remind me later | Alert repeats after 5 more counted minutes | FR-30, 31 | `FocusRuleEngineTest.br05_remindMeLaterAddsFiveMinutes` |
| TC-10 | Add, edit, pin, complete, delete tasks; try 0 and 101 chars; hide on lock screen | Valid actions work; invalid lengths rejected; lock-screen text hidden when enabled | FR-33 to 39 | `TasksScreen.kt`, `TaskValidatorAndReportTest.kt`, `NotificationHelper.kt` |
| TC-11 | Start a break and open a restricted app | Overlay covers restricted app within 2s with countdown | FR-40 to 43 | `BreakOverlayManager.kt`, `MonitoringService.kt` |
| TC-12 | Make and receive a call during a break | Calls and emergency calling always work | FR-44, NFR-14 | `InstalledAppsRepository.getProtectedPackages()` |
| TC-13 | Use Emergency Unlock | Ends restriction immediately (<2s); reason saved; session resets | FR-48 to 53 | `BreakScreens.kt`, `MonitoringService.ACTION_EMERGENCY_UNLOCK` |
| TC-14 | Turn screen off during break and wait | Countdown stays accurate using epoch end time; restores access at zero | FR-45 to 47 | `MonitoringService.kt`, `FocusPreferencesRepository.kt` |
| TC-15 | Mark an app both study and recreational; enable Study Mode | Not counted or restricted; other recreational apps still counted | FR-54 to 58 | `FocusRuleEngineTest.br02_studyModeExcludesAppEvenIfAlsoMarkedRecreational` |
| TC-16 | Set Study Mode automatic end | Mode turns off automatically at chosen time | FR-59 | `FocusRuleEngineTest.fr59_studyModeAutoEndsWhenTimerReached` |
| TC-17 | Open report after use and for an empty day | Totals, apps, top app, breaks, unlocks, tasks, goal shown; helpful empty message | FR-60 to 66 | `DailyReportScreen.kt`, `TaskValidatorAndReportTest.kt` |
| TC-18 | Change settings and restart | Changes apply and persist in DataStore | FR-67 to 69 | `LimitSettingsScreen.kt`, `SettingsScreen.kt` |
| TC-19 | Delete data; revoke a permission | Data erased after confirmation; returns to onboarding; status & fix link shown | FR-70, 71 | `SettingsScreen.kt`, `FocusGuardDao.deleteAllData()` |
| TC-20 | Force stop, reboot, and cross midnight | Progress flushed every 30s; resume notification after reboot; counters reset at midnight | FR-23 to 25 | `BootCompletedReceiver.kt`, `MonitoringService.kt` |

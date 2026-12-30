# FocusGuard — Smart Mobile Usage Controller

Rule-based Android digital wellbeing application built with **Kotlin**, **Jetpack Compose (Material Design 3)**, **Room**, **DataStore Preferences**, **UsageStatsManager**, a **Foreground Service**, and a **WindowManager Break Overlay**.

- **100% Offline & Private:** No `INTERNET` permission, no login, no server, no cloud backup.
- **No Accessibility Service:** Uses `SYSTEM_ALERT_WINDOW` overlay during breaks with always-visible **Emergency Unlock**.
- **Safety First:** Never restricts Phone dialer, emergency calling, default messaging, Settings, home launcher, or FocusGuard itself.
- **All 13 UI Screens (UI-01 to UI-13)** implementing **FR-01 to FR-71** and **BR-01 to BR-11**.

## How to Open & Run
1. Open this folder (`FocusGuard`) in **Android Studio**.
2. Wait for Gradle Sync to finish.
3. Run unit tests: right-click `app/src/test/java` → **Run All Tests**.
4. Press **Run ▶** on a physical Android phone (Android 8.0 / API 26 or newer).

See [`docs/STAGE_BY_STAGE_GUIDE.md`](docs/STAGE_BY_STAGE_GUIDE.md), [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md), and [`docs/TEST_CASES.md`](docs/TEST_CASES.md).

# FocusGuard System Architecture

FocusGuard is a 100% offline, rule-based Android digital wellbeing application built with **Kotlin**, **Jetpack Compose (Material Design 3)**, **Room**, **DataStore Preferences**, **UsageStatsManager**, **Foreground Service**, and a **WindowManager overlay**. It does **not** request `INTERNET` permission and does **not** use the Accessibility Service.

## 1. Layered Architecture

```mermaid
flowchart TD
    subgraph Presentation["Presentation Layer"]
        UI["Compose Screens (UI-01 to UI-13)"]
        VM["FocusGuardViewModel"]
        OV["BreakOverlayManager (TYPE_APPLICATION_OVERLAY)"]
    end

    subgraph Domain["Domain Layer (Pure Kotlin - Unit Tested)"]
        RE["FocusRuleEngine (BR-01 to BR-11)"]
        TV["TaskValidator (1-100 chars)"]
        RB["ReportBuilder (Daily Report)"]
    end

    subgraph Data["Data Layer (On-Device Only)"]
        REPO["FocusRepository & InstalledAppsRepository"]
        ROOM["Room Database (focusguard.db)"]
        DS["DataStore Preferences (focusguard_prefs)"]
    end

    subgraph Platform["Android Platform Layer"]
        SVC["MonitoringService (Foreground Service)"]
        USM["UsageStatsManager (UsageTracker)"]
        NOTIF["NotificationHelper & AlarmPlayer"]
        BOOT["BootCompletedReceiver"]
    end

    UI --> VM
    VM --> REPO
    VM --> RB
    REPO --> ROOM
    REPO --> DS
    SVC --> RE
    SVC --> USM
    SVC --> NOTIF
    SVC --> OV
    SVC --> REPO
    BOOT --> SVC
```

## 2. Monitoring State Diagram

```mermaid
stateDiagram-v2
    [*] --> Off
    Off --> Monitoring : Start (Usage Access granted)
    Monitoring --> Off : Stop
    Monitoring --> StudyMode : Study Mode ON
    StudyMode --> Monitoring : Study Mode OFF / Auto-end
    Monitoring --> AlertOpen : Session >= Limit
    AlertOpen --> Monitoring : Remind me later (+5m)
    AlertOpen --> OnBreak : Start break
    OnBreak --> Monitoring : Countdown reaches 0 or Emergency Unlock
    Monitoring --> PermissionNeeded : Usage Access removed
    StudyMode --> PermissionNeeded : Usage Access removed
    OnBreak --> PermissionNeeded : Usage Access removed
```

## 3. Sequence Diagram: Limit Alert, Break & Emergency Unlock

```mermaid
sequenceDiagram
    actor User
    participant Service as MonitoringService
    participant Engine as FocusRuleEngine
    participant Overlay as BreakOverlayManager
    participant DB as Room Database

    Service->>Engine: evaluateTick() every 1s
    Engine-->>Service: limit reached (BR-03)
    Service-->>User: Alert + Alarm (15s auto-stop) + pending task
    User->>Service: Start break (BR-06)
    Service->>DB: insert BreakEvent (Active)
    Service->>Overlay: show over restricted recreational app
    Overlay-->>User: Countdown MM:SS + Emergency Unlock
    User->>Overlay: Tap Emergency Unlock + choose reason + confirm
    Overlay-->>Service: ACTION_EMERGENCY_UNLOCK
    Service->>DB: close BreakEvent (Unlocked) + insert UnlockEvent
    Service->>Overlay: hide immediately (<2s)
    Service-->>User: Access restored, session reset to 0m
```

## 4. Entity Relationship Diagram

```mermaid
erDiagram
    SelectedApp ||--o{ UsageSession : "tracks"
    DailyRecord ||--o{ UsageSession : "aggregates"
    DailyRecord ||--o{ BreakEvent : "logs"
    Task ||--o{ BreakEvent : "reminds during"
    BreakEvent ||--o| UnlockEvent : "ended early by"
```

# Velon

**Velon** is a local-first Android workout, routine, and flow tracker built with **Kotlin** and **Jetpack Compose**. Organize structured training into routines, build nested round-based workouts, chain workouts into back-to-back **Flows**, track habits and progression, time sessions with a built-in **Focus Time** stopwatch, and personalize the app with dark/light color schemes and animated seasonal themes.

For a complete, design-free functional specification (screens, components, data models, and business rules), see [`APP.md`](./APP.md).

---

## Features

- **Routines & Treasure Vault** — Manage active training routines with optional start/end dates, weekday schedules (`Mon`–`Sun`), daily notes/constraints (`counter`, `yesno`, or `text`), and an archive (**Treasure Vault**) for completed routines.
- **Workout Builder** — Create workouts with tags (`Main`, `Warm-up`, `Activation`, `Cooldown`, `Relaxed`, `Accessory`), workout-level loop counts, nested rounds, round loops/breaks, and **timed** or **rep-based** exercises with live duration estimates.
- **Workout Flows** — Chain multiple workouts inside a routine into an ordered **Flow** that runs automatically back-to-back in the player with seamless transitions.
- **Active Workout Player** — Guided portrait and landscape player with a 5-second prepare countdown, circular progress ring, rep/set tracker chips, breaks, keep-screen-awake support, and distinct audio cues (per-second ticks, last-5-second countdown cue, and phase-end chime).
- **Solo Activities & Local Music** — Track standalone activities (walks, runs, mobility) with optional local audio playlists via Android's document picker (no broad storage permissions required).
- **Focus Time Stopwatch** — Dedicated **Focus** tab in the bottom navigation bar featuring a 60-tick sweeping chrono dial, centisecond readout, laps with **Fastest / Average / Slowest** split analytics, background persistence across tab switches, and one-tap **Save to Activity Log**.
- **Progress & Weekly Goals** — Track weekly `Main` session goals (with manual `−`/`+` overrides), active minutes, exercise progression charts (`4W`, `3M`, `All`), and routine note adherence.
- **Up Next Hero & Motivation Quotes** — Bold accent **Up Next** card on Home with side-by-side **Start** and **Mark Done** actions, plus a clickable quote card leading to full quote CRUD with Shuffle and Pinned modes.
- **Smart Reminders** — Local `AlarmManager` notifications for active routines' scheduled workouts, Workout Flows, and solo activities.
- **Themes & Animated Seasonal Atmospheres** — Minimal Flat UI with Dark/Light mode and 14 color schemes:
  - **Calm & Classic (10):** Soft Steel *(default)*, Warm Terracotta, Crimson, Dusty Rose, Deep Slate, Soft Plum, Warm Sand, Twilight Lavender, Titanium Mist, Muted Copper.
  - **Live Seasonal Themes (4):** **Spring** (drifting blossom petals), **Summer** (rising sunlight motes), **Autumn** (tumbling leaves), and **Winter** (falling snowflakes)—complete with atmospheric gradients, translucent rim-tinted cards, and a smooth reload transition when switching themes.
- **Backup & Restore** — Export and import backups as JSON covering all 10 Room tables (`routines`, `workouts`, `rounds`, `exercises`, `soloActivities`, `notes`, `quotes`, `flows`, `progressEntries`, `sessionLogs`), plus **Reset Routine Schedule** and **Clean Slate** options.

---

## Navigation

Bottom navigation provides 5 top-level tabs:

| Tab | Route | Screen |
|---|---|---|
| **Home** | `routine` | Daily landing hub: quote, Up Next hero card, Today's Progress checklist, active routines, quick create actions |
| **Builder** | `builder` | Workout library across all routines and unassigned workouts |
| **Focus** | `focus` | Focus Time precision stopwatch and lap tracker |
| **Progress** | `progress` | Weekly goal, active minutes, progression charts, note adherence, routine completion |
| **Settings** | `settings` | Dark/Light mode, color schemes & seasonal themes, playback toggles, Treasure Vault, backup/reset |

Additional nested/modal routes include `routine_details`, `routine_setup`, `quotes`, `builder_edit`, `add_exercise/{mode}`, `player`, `solo_player/{playMusic}/{loopMusic}`, and `summary`.

---

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose + Material 3 (Edge-to-Edge, `WindowInsets` handling, adaptive max-width layouts)
- **Navigation:** Navigation Compose
- **Architecture:** MVVM (`VelonViewModel` + `StateFlow` + `VelonRepository`)
- **Local Persistence:** Room SQLite (`velon.db`, schema v6 with migrations `1→6`) + Jetpack DataStore (`velon_prefs`)
- **Background & Media:** `AlarmManager` + `BroadcastReceiver` (`ReminderReceiver`), `MediaPlayer` (`SoloAudioController`), `ToneGenerator`
- **Build System:** Gradle (Kotlin DSL) with Version Catalog (`gradle/libs.versions.toml`) and KSP

---

## Project Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt                  # App entry point, NavHost, theme reload transition
├── audio/
│   └── SoloAudioController.kt       # Local playlist MediaPlayer wrapper
├── data/
│   ├── Entities.kt                  # Room entities, weekday/day-parsing helpers, domain models
│   ├── PreferencesManager.kt        # DataStore preferences & stats
│   ├── VelonBackupHelper.kt         # JSON export/import across all 10 tables
│   ├── VelonDao.kt                  # Room DAO queries & clear/insert helpers
│   ├── VelonDatabase.kt             # Room database (v6) & migrations
│   └── VelonRepository.kt           # Data layer, cascades, seeding, completion logic
├── reminders/
│   └── VelonReminderScheduler.kt    # AlarmManager scheduler & ReminderReceiver
└── ui/
    ├── VelonViewModel.kt            # Shared UI state, flows, stopwatch, actions
    ├── components/                  # Reusable cards, UpNextHeroCard, backdrop particles, pickers, dialogs
    ├── screens/                     # 13 active Jetpack Compose screens
    └── theme/                       # Material 3 theme, typography, VelonPalette (14 dark/light pairs)
```

---

## Getting Started

### Requirements
- Android Studio (with AGP / Kotlin compatible toolchain)
- JDK 11+
- Android SDK (`minSdk = 24`, `targetSdk = 37`, `compileSdk = 37`)

### Build & Run
1. Open the repository in Android Studio, or build from the command line:
   ```bash
   ./gradlew :app:assembleDebug
   ```
2. Run unit tests:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```
3. Install and launch on an Android 7.0+ (API 24+) device or emulator.

> **Note:** No backend server, account, or API keys are required—all user data stays on device.

---

## Permissions

- **`POST_NOTIFICATIONS`** — Runtime permission requested on Android 13+ for workout, flow, and solo reminder notifications.
- **Local Audio & Backups** — Accessed exclusively via the Android Storage Access Framework (`OpenMultipleDocuments` / `CreateDocument` / `OpenDocument`), avoiding broad storage permissions.

---

## Documentation

- [`APP.md`](./APP.md) — Complete functional specification, screen-by-screen breakdown, Room schema, DataStore keys, and core business logic.

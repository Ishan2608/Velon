# Velon — Functional Specification & Architecture Reference

> **Purpose:** This document is the single source of truth for **Velon** (a local-first Android structured workout, routine, and flow tracker). It documents the **current version** of the app—its screens, reusable components, user flows, Room **v9** database schema, DataStore preferences, business rules, and strict separation between **generalized app features** and **illustrative examples**.

---

## 0. CRITICAL FOR UI BUILDERS: Examples vs. Generalized App Contract

Read this section **first** before designing, generating, or rebuilding any screen or component.

| Rule | Meaning |
|---|---|
| **Clean slate by default** | First launch seeds **zero** sample routines, workouts, rounds, exercises, solo activities, flows, daily constraints, progress entries, tracked values, or session logs. Only the **4 built-in motivation quotes** are seeded so the app starts calm and ready for the user's own data. |
| **NO hardcoded exercises in Progress or UI** | Exercises like *"Push-ups"*, *"Forearm Plank"*, *"Wall Sit"*, *"Jumping Jacks"*, or *"Bulgarian Split Squat"* are **NOT** built-in trackers or required metrics. They must **never** appear as fixed progress bars, fixed chart titles, or hardcoded rows on the Progress screen or anywhere else in the UI. |
| **100% dynamic user-driven data** | Routines, workouts, rounds, exercises, solo activities, daily constraints, and custom tracked values are all created and owned dynamically by the user and read from Room. |
| **Empty states are first-class** | When the user has no completed sessions, no routines, or has not added a custom value yet, Home, Progress charts, and **My trackers** **must** show clean empty states—never fake/example numbers, fake streaks, or pre-filled progress bars. |
| **Two distinct tracking mechanisms** | 1. **Auto Exercise Progression (`progress_entries`):** Recorded **only** when a user finishes (or marks done) a workout that actually contains that exercise.<br>2. **My trackers (`tracked_values` / `tracked_value_entries`):** Freeform numeric metrics explicitly created by the user (e.g., any lift, rep max, bodyweight, or distance) logged on **any** date with no strict interval. |
| **Daily Constraints reset daily** | Routine Notes & Constraints (`routine_note_daily_logs`) are tracked **per calendar day** (`dateIso`), never as one permanent global counter. |
| **Single Calm theme (Light & Dark)** | Velon uses one unified **Calm** aesthetic (lavender & sage tonal palettes, **Figtree** UI font with **Tinos** serif for quotes, soft shadows, mostly borderless elevated cards with a subtle `1.dp` lavender-tinted frame on the quote card, natural-case headings). Do **not** re-introduce a multi-theme picker or seasonal particle overlays. |

### Where Examples May Appear (And Nowhere Else)
Throughout this specification, concrete names appear **only** inside:
- Text field `placeholder` / hint text (e.g., `"e.g. Push-ups, Body Weight"`, `"e.g. reps, kg, min, km"`).
- Parenthetical prose examples labeled *"(e.g., …)"*.

> **Litmus test:** If a user opens the app for the first time (or after **Clean slate**) and builds a brand-new workout containing only *"Kettlebell Swings"* and *"Dead Hang"*, the words *"Push-up"* or *"Plank"* must **never** appear anywhere outside input placeholder text.

---

## 1. Current Version Snapshot & App Overview

**Velon** (*Spanish velón*, a steady candle or oil lamp, rooted in Latin *vigilāre*, "to keep watch") lets users:
- Organize training into **Routines** (active routines + archived completed routines in a **Treasure Vault**). Routines configured with a **future start date** (`startDateIso > todayIso`) are excluded from Today's checklist and Up Next until that date arrives.
- Build **Workouts** composed of nested **Rounds** (with icon-based delete) and **Exercises** (**timed** intervals or **rep-based** sets), with workout-level loops, round-level loops, breaks, and **4 Tags**: `Warm Up`, `Main`, `Cool Down`, `Endurance`.
- Chain multiple workouts in a routine into ordered **Workout Flows** with a configurable inter-workout break (`breakBetweenWorkoutsSec`) that auto-transitions sequentially.
- Create and **edit** **Solo Activities** (e.g., walks, runs, cycling, mobility) that can be **Standalone** (`routineId = 0L`) **or** assigned to an active routine (including choosing existing solos from **Routine Setup**), scheduled on weekdays (`Mon`–`Sun`) with per-item reminder times and optional **local device audio playlists**.
- Track daily **Routine Notes & Constraints** (**counter**, tri-state **Yes/No**, or **daily text note**), logged **per day** (`yyyy-MM-dd`) with real 7-day adherence computed strictly from `counter` and `yesno` constraints.
- Track freeform custom numeric metrics in **My trackers** (any name, optional unit, integer or decimal number, loggable on **any** date with no strict daily/weekly interval, optional note) with interactive trend charts.
- Run workouts in a stylized **Active Workout Player** featuring a 5-second **`Get Ready`** prepare countdown (hiding the exercise name from the main headline), ambient phase glow, chronograph-style animated timer ring, sound cues, keep-screen-awake, and portrait/landscape layouts.
- Monitor **Today's Progress**, **Today's Constraints**, equal-height **Weekly Goal** (counting only `Main` workouts and manual adjustments) and **Active Time** cards, **My trackers**, dynamic **Exercise Progression** charts, **Streak**, and **7-Day Constraint Adherence**.
- Use a persistent **Focus** tab with both **Stopwatch** (laps & split analytics) and **Countdown Timer** (custom duration, `+1m` quick-add, optional local audio playlists with **Loop** / **Play once**, completion cue, save-to-log).
- Manage **Motivation Quotes** (Shuffle or Pinned mode, enlarged quote cards, full CRUD) with **4 built-in quotes** preserved on fresh install, Reset, and Clean slate.
- Switch **Calm** appearance between **Light** *(default)* and **Dark** mode in **Settings**, plus read the **About the name** origin card for *Velon*.
- Export and import full JSON backups (covering all **13 Room tables**), reset all data to clean defaults, or wipe everything to a **Clean slate** (both keep/restore the 4 built-in quotes).

### System Capabilities, Persistence & Build Tooling
- **Local persistence:** Room SQLite (`velon.db`, **schema v9**, **13 tables**, migrations `1→9`) + Jetpack DataStore (`velon_prefs`). No cloud backend or accounts.
- **Reminders:** `AlarmManager` (`RTC_WAKEUP`) + `BroadcastReceiver` (`ReminderReceiver`, `exported="false"`) + notification channel (`velon_reminders`). Supports active routines' workouts and both routine-assigned and standalone solo activities. (Flows derive schedules from their member workouts and do not schedule separate alarms.)
- **Permissions:** `POST_NOTIFICATIONS` (runtime permission on Android 13+).
- **Local audio access:** Android Storage Access Framework (`ActivityResultContracts.OpenMultipleDocuments()` with `audio/*`) with persisted URI read permissions where supported. Zero broad storage permissions.
- **Backup I/O:** JSON export/import via document picker (`VelonBackupHelper`, backward-compatible with older backups).
- **CLI / ZIP-to-APK Setup:** Includes `gradlew.bat`, `build-apk.sh`, `build-apk.ps1`, `.github/workflows/build-apk.yml`, and CLI-focused instructions in `README.md`.
- **Screen control:** Edge-to-edge `WindowInsets` handling (dynamic light/dark status & navigation bar icons) and optional `FLAG_KEEP_SCREEN_ON` during active Workout, Solo, and Focus playback.

---

## 2. Navigation Map & Screen Inventory

Velon has **14 active routes** wired into Navigation Compose (`NavHost`), starting at `routine` (Home). The **4-tab** bottom navigation bar (**Home**, **Builder**, **Focus**, **Progress**) appears on top-level routes and `routine_details`. **Settings** is opened from the gear icon button next to the streak pill on Home (and from `Progress → View Vault`).

| # | Screen Name | Route | Bottom Bar | Primary Role |
|---|---|---|---|---|
| 1 | **Home** | `routine` | Yes (Home) | Daily hub: streak, Settings gear, quote, Up Next, Today's Progress, Today's Constraints, Routines, quick-create actions |
| 2 | **Routine Details** | `routine_details` | Yes (Home) | Routine switcher, weekday schedule view, day's flows/workouts/solos, interactive Daily Notes & Constraints |
| 3 | **Routine Setup** | `routine_setup` | No | Edit routine metadata, start/end dates, assigned workouts, Workout Flows (with break duration), existing & new solo activities, daily constraint definitions, delete routine |
| 4 | **Motivation Quotes** | `quotes` | No | Manage quotes library (enlarged quote cards), Shuffle vs. Pinned mode, full CRUD |
| 5 | **Builder Library** | `builder` | Yes (Builder) | Top segmented tabs synced with swipeable `HorizontalPager`: **Workouts** \| **Solo Activities** |
| 6 | **Workout Builder (Editor)** | `builder_edit` | No | Edit workout title, description, tag (`WORKOUT_TAGS`), workout loop count, rounds (with delete icon), exercises, and ordering |
| 7 | **Add Exercise / Solo Activity** | `add_exercise/{mode}` | No | Creation screen for Timed exercise, Rep-based exercise, or Solo activity (`mode`: `timed`, `reps`, `solo`) |
| 8 | **Edit Solo Activity** | `edit_solo/{soloId}` | No | Reuses `AddExerciseScreen` in edit mode for an existing solo activity (name, duration, routine, days, reminder, music) |
| 9 | **Active Workout Player** | `player` | No | Stylized real-time player for single workouts and multi-workout Flows |
| 10 | **Solo Activity Player** | `solo_player/{playMusic}/{loopMusic}` | No | Solo session timer with optional local audio playlist controls |
| 11 | **Workout / Flow Complete Summary** | `summary` | No | Post-session completion summary with duration, loops, reps, tag/goal status, and actual workout highlights |
| 12 | **Focus (Stopwatch & Timer)** | `focus` | Yes (Focus) | Background-safe centisecond stopwatch with laps **and** countdown timer with optional local audio playlists |
| 13 | **Progress Tracker** | `progress` | Yes (Progress) | Equal-height Weekly Goal & Active Time cards, **My trackers**, dynamic exercise charts, solo adherence, 7-day constraint adherence, routine milestone & archive |
| 14 | **Settings** | `settings` | No | **About the name** ("Velon") card, Calm **Light / Dark** toggle, playback toggles, Treasure Vault, JSON backup/import, reset & clean slate |

### Bottom Navigation Behavior
- Tabs: `Home` (`routine`), `Builder` (`builder`), `Focus` (`focus`), `Progress` (`progress`).
- Tab switching uses `popUpTo("routine") { saveState = true }`, `launchSingleTop = true`, and `restoreState = true`.
- Bottom bar shown on: `routine`, `routine_details`, `builder`, `focus`, `progress`. Hidden on `settings` and all editor, creation, player, summary, and quotes screens.

---

## 3. Screen-by-Screen Breakdown

### Screen 1: Home (`routine`)
- **Brand Header (`VelonBrandHeader`):** App mark, wordmark, streak pill (`{streakDays}d`), and **Settings** gear icon button.
- **Title & Date + Motivation Quote Card:** Formatted date (`EEE, MMM d`) and flat clickable quote card (`minHeight = 120.dp`, regular italic **Tinos** serif `26.sp` / `36.sp` line height, `1.dp` subtle lavender border, overlapping opening-quote badge inset near the top-left border, centered text, sage hairline rule, and faint bottom-right watermark).
- **Up Next Section:** Active routine badge + `Full Routine` link + dynamic hero card (`UpNextHeroCard`) or fallback (`Starts MMM d`, `All done for today`, `Rest Day`, or `Start from scratch`). Routines with `startDateIso > todayIso` are **excluded** from Today's Up Next and Today's Progress.
- **Today's Progress Card:** Shows today's scheduled workouts + solo activities (including standalone solos `routineId == 0L`, excluding items belonging to future-start routines) as `done / total`, remaining pill, progress bar, and interactive rows.
- **Today's Constraints Card (`DailyConstraintsCard`):** Shown when the active non-future routine has notes/constraints; interactive daily counters, tri-state Yes/No pills, and tap-to-edit daily notes for today's date.
- **Routines Section:** `+ New Routine` link + active routine cards showing name, `Active` / `Starts MMM d` badge, active weekday summary, and workout/solo counts.
- **Create Quick Actions:** 3 equal tiles (**Routine**, **Workout**, **Solo**).
- **Key Actions:**
  - Tap quote → `quotes`.
  - Tap Settings gear → `settings`.
  - Tap `Full Routine` or a routine card → selects routine and opens `routine_details`.
  - Play Flow / Workout → opens `player`.
  - **Mark Done** on Up Next Workout → calls `markWorkoutDoneToday` (logs session, updates goal if `Main`, adds active minutes, and records exercise progress entries for that workout's actual exercises).
  - Play Solo → opens Music Prompt (if tracks exist) or `solo_player/{playMusic}/{loopMusic}`.
  - Log Solo → toggles `isCompletedToday` and updates `loggedCount`.

### Screen 2: Routine Details (`routine_details`)
- Back button, routine title, **Edit Routine** button, routine switcher, `MotivationQuoteCard`, future-start notice if `startDateIso > todayIso`, 7-day weekday selector (`Mon`–`Sun`), scheduled **Flows**, scheduled **Workouts**, scheduled **Solo Activities**, and **`DailyConstraintsCard`**.
- Daily constraint interaction reads/writes today's `RoutineNoteDailyLogEntity` row only.

### Screen 3: Routine Setup (`routine_setup`)
- Header with Back & Delete Routine confirmation.
- Routine name, Start Date picker, End Date toggle + Target End Date picker (`>= startDateIso`).
- **Assigned Workouts:** Reorder (`routineSortOrder`), inline weekday toggles, reminder time picker, tag selector (`WORKOUT_TAGS`), unassign (`routineId = 0L`), Create New Workout, Assign Existing Workout.
- **Auto-Play Flows:** Ordered back-to-back workout sequences with configurable **Break between workouts** (`breakBetweenWorkoutsSec`, `0..600s`, default `30s`), sequence strips, edit/delete, `+ Create Flow` (`FlowEditorDialog`). Flows derive eligible days from their member workouts' schedules and do not have their own schedule, reminder time, or session logs.
- **Solo Activities:** Assign **existing** standalone/other solo activities via picker **or** create a new solo assigned to this routine (`add_exercise/solo` with `targetSoloRoutineId = currentRoutine.id`), plus unassign.
- **Daily Notes & Constraints:** Create/edit/delete constraint definitions (`counter` target `1..30`, `yesno`, or `text` daily note). Preview reflects today's real log status from `noteDailyLogs`.

### Screen 4: Motivation Quotes (`quotes`)
- Shuffle vs. Pinned mode toggle, add/edit/delete/pin quotes with flat quote cards in regular italic **Tinos** serif (`20.sp` / `30.sp` line height via `VelonTokens.textRoles.quoteCard`). Adding a quote pins it; deleting the active quote falls back to the first remaining quote.

### Screen 5: Builder Library (`builder`)
- **Swipeable Segmented Tabs:** Top **`Workouts`** | **`Solo Activities`** segmented bar synced with a 2-page `HorizontalPager` (left/right swipe switches tabs; paging is disabled while dragging a workout card). Each tab maintains its own `LazyColumn` scroll state.
- **Workouts Tab:** Direct long-press drag-and-drop reordering, tag badge, title, rounds/loops/estimated minutes, Play, circular pencil **Edit** icon button (`48.dp` touch target), and Delete. Does **not** display scheduled weekdays (scheduling belongs to Routines).
- **Solo Activities Tab (`BuilderSoloCard`):** Lists **all** solo activities (Standalone `routineId = 0L` and routine-assigned). Tapping the card opens **`edit_solo/{soloId}`** to edit it. Supports Play (with music prompt), Log/Done toggle, assigning/moving between Standalone and active routines, Edit, and Delete.

### Screen 6: Workout Builder / Editor (`builder_edit`)
- Edit workout **Title**, **Description**, **Tag** (`WORKOUT_TAGS`: `Warm Up`, `Main`, `Cool Down`, `Endurance`), and **Workout Loop Count**.
- Manage ordered **Rounds** (title, loop count `1..10`, break `0..600s`, reorder, **delete via icon button**).
- Manage ordered **Exercises** per round (`timed` or `reps`, reorder, inline edit dialog, delete, **Add Timed**, **Add Reps**).
- Sticky bottom bar shows live estimated duration & exercise count + **Save Workout**.

### Screen 7 & 8: Add Exercise / Solo Activity (`add_exercise/{mode}`) & Edit Solo (`edit_solo/{soloId}`)
- Unified creation/editing screen supporting `timed`, `reps`, and `solo` (create or edit via `editingSolo`).
- **Timed form:** Name (fallback `"Interval Hold"`), work duration (`>= 5s`), break duration (`>= 0s`).
- **Reps form:** Name (fallback `"Bodyweight Exercise"`), sets (`>= 1`), target reps (`>= 1`), rest between sets (`>= 0s`).
- **Solo form:** Name (fallback `"Brisk Walk"`), duration (`>= 1 min`), optional **Routine assignment** (`0L` Standalone or any active routine), weekday multi-select (`Mon`–`Sun`), reminder time (`VelonTimePickerDialog`), and multi-file local audio picker (`audio/*`) with track list and **Loop playlist** toggle.

### Screen 9: Active Workout Player (`player`)
- Portrait (scrollable) and landscape/wide (4-zone non-scrolling) layouts; respects `keepScreenAwake`.
- Starts every workout (and each subsequent workout in a Flow, unless skipped by a Flow transition break) in `PREPARE` (`5s`, headline **`"Get Ready"`**).
- Stylized timer ring (`TimerAmbientGlow` + `StylizedTimerRing`): ambient aura, sonar pulse, rotating dashed orbital arc, 36 dial ticks, glowing sweep arc + leading bead, phase pill with breathing status dot, spring-pop animated countdown digits.
- Smooth phase color transitions, headline crossfades, and overall progress bar interpolation.
- Rep-based set tracker chips (`−`/`+` reps, 4-per-row sets).
- Audio cues when `soundCuesEnabled = true`.
- Completion logs session, updates goal if `Main`, adds active minutes, records exercise progress entries for **only** the exercises in this workout, and advances Flow or opens `summary`.

### Screen 10: Solo Activity Player (`solo_player/{playMusic}/{loopMusic}`)
- Session timer with Play/Pause & Finish; optional local audio controls (play/pause, prev/next, loop toggle persisted to DB, graceful error feedback for missing URIs).
- Finishing marks `isCompletedToday = true`, increments `loggedCount`, inserts non-goal `SessionLogEntity(workoutId = 0L, countedForGoal = false)`, adds active minutes, releases `MediaPlayer`, and pops back.

### Screen 11: Workout / Flow Complete Summary (`summary`)
- Shows `workoutTitle` (or Flow name), tag badge, goal-counting status, duration, rounds/workouts count, loops completed, total reps logged, and dynamic highlights. Actions: **View Progress** and **Back to Routine**.

### Screen 12: Focus (`focus` — `FocusStopwatchScreen` + `FocusTimerContent`)
- Top segmented toggle between **Stopwatch** and **Timer**, both backed by persistent `StateFlow` state in `VelonViewModel` using `SystemClock.elapsedRealtime()`.
- **Stopwatch Mode:** 60-tick analog sweep ring, `MM:SS.cc` / `HH:MM:SS.cc` readout, live lap delta, `Start / Pause / Resume`, `Lap`, `Reset`, `Save` (logs non-goal `SessionLogEntity` with actual elapsed seconds `>= 1`), Fastest/Average/Slowest split analytics, newest-first lap list.
- **Timer Mode:** Configurable countdown duration (hours/minutes/seconds picker + quick presets), `+1m` extension while running or paused, **optional local audio playlist** (`OpenMultipleDocuments("audio/*")`, persisted to DataStore) with **Loop** or **Play once** toggle, play/pause/next/prev controls, completion chime (respects `soundCuesEnabled`), and `Save` (logs non-goal `SessionLogEntity` with actual elapsed seconds `>= 1`).

### Screen 13: Progress Tracker (`progress`)
- **Header:** Title + **Timeframe Switcher** (`4W`, `3M`, `All`).
- **Overview 2-Column Row (Equal Height):** `Weekly Goal` (`weeklySessionsDone / weeklySessionsGoal`, `Main only`, manual `−`/`+` overrides) and `Active Time` (sum of `session_logs` durations filtered by timeframe).
- **My trackers (`TrackYourValuesCard`):** Freeform custom numeric metrics (name required, optional unit, finite integer/decimal value on any date, optional note), quick `+ Log` button, **First → Latest → Change** summary strip, auto-scaled Canvas line trend chart (≥ 2 entries), expandable recent entries with delete, plus edit/delete value dialogs.
- **Empty State:** Clean empty state when no logs, progress entries, featured solos, constraints, or custom trackers exist.
- **Dynamic Exercise Progression Charts:** Only timed/rep exercises actually recorded by completed or marked-done workouts (zero hardcoded exercise names).
- **Solo Activity Adherence & Daily Constraints 7-Day Adherence:** Real adherence percentages strictly from `routine_note_daily_logs` for `counter` and `yesno` constraints (text notes excluded from % calculation).
- **Routine Milestone & Archive Card:** Start date, weeks active, **Enable End Date** switch, clickable **Target End Date**, **Complete Routine** (archives to Treasure Vault), and `"View Vault"` link to Settings.

### Screen 14: Settings (`settings`)
- **About the name Card:** Gradient hero card (`settings_about_name_card`) explaining **Velon** (*Spanish velón*, steady candle or oil lamp, rooted in Latin *vigilāre*, "to keep watch").
- **Appearance:** Calm **Dark / Light** segmented pill toggle (`isDarkMode`, defaults to **Light**). No multi-theme picker.
- **Player preferences:** `Sound & voice cues`, `Auto-rotate player`, `Keep screen awake`.
- **Treasure vault:** Archived completed routines count and real total session count (`state.sessionLogs.size`).
- **Data:**
  - **Backup workouts & progress** (export JSON covering all 13 tables).
  - **Upload progress** (import JSON backup).
  - **Reset routine schedule** (clears all 13 tables, resets preferences to Light mode defaults, and restores the 4 built-in quotes).
  - **Clean slate** (clears all 13 tables and zeroes stats while keeping the 4 built-in quotes).

---

## 4. Data Models & Storage Schema

### 4.1 Room Database (`velon.db`, Version 9 — 13 Tables)

1. **`routines` (`RoutineEntity`):** `id`, `name`, `startedLabel`, `startDateIso`, `weeksActive`, `endDateEnabled`, `endDateIso`, `isCompleted`, `completedDateLabel`, `completedSummaryMeta`, `sortOrder`.
2. **`workouts` (`WorkoutEntity`):** `id`, `routineId` (`0L` = unassigned), `title`, `description`, `loopCount`, `assignedDaysCsv`, `reminderTime`, `notes`, `sortOrder`, `routineSortOrder`, `tag` (`WORKOUT_TAGS`: `"Warm Up"`, `"Main"`, `"Cool Down"`, `"Endurance"`, default `"Main"`).
3. **`workout_flows` (`WorkoutFlowEntity`):** `id`, `routineId`, `name`, `workoutIdsCsv`, `assignedDaysCsv`, `reminderTime`, `sortOrder`, **`breakBetweenWorkoutsSec`** (default `30`, coerced `0..600`).
4. **`rounds` (`RoundEntity`):** `id`, `workoutId`, `title`, `loopCount` (`1..10`), `breakSec` (`0..600`), `sortOrder`.
5. **`exercises` (`ExerciseEntity`):** `id`, `roundId`, `name`, `type` (`"timed"` \| `"reps"`), `workSec` (`>= 5`), `breakSec` (`>= 0`), `sets` (`>= 1`), `targetReps` (`>= 1`), `sortOrder`.
6. **`solo_activities` (`SoloActivityEntity`):** `id`, `routineId` (`0L` = Standalone), `name`, `durationMin` (`>= 1`), `subtitle`, `assignedDaysCsv`, `isCompletedToday`, `loggedCount`, `weeklyGoal`, `sortOrder`, `musicTracksJson`, `loopMusic`, `reminderTime`.
7. **`routine_notes` (`RoutineNoteEntity`):** `id`, `routineId`, `prompt`, `type` (`"counter"` \| `"yesno"` \| `"text"`), `dailyTarget` (`1..30`), `sortOrder` (legacy `currentCount`, `yesNoValue`, `adherenceLogged`, `adherenceTotal` remain for schema compatibility; real state lives in `routine_note_daily_logs`).
8. **`routine_note_daily_logs` (`RoutineNoteDailyLogEntity`):** Unique index on `(noteId, dateIso)`. Fields: `id`, `noteId`, `routineId`, `dateIso`, `counterValue`, `yesNoState` (`0` / `1` / `-1`), `noteText`.
9. **`quotes` (`MotivationQuoteEntity`):** `id`, `text`, `sortOrder`.
10. **`progress_entries` (`ProgressEntryEntity`):** `id`, `exerciseName`, `type`, `weekLabel`, `value`, `targetValue`, `barLabel`, `timeframe`, `sortOrder`. Inserted strictly from real completed/marked-done workouts.
11. **`session_logs` (`SessionLogEntity`):** `id`, `routineId`, `workoutTitle`, `durationSec`, `loopsCompleted`, `repsLogged`, `completedAtMillis`, `workoutId` (`0L` for solo/focus/manual), `isManualEntry`, `countedForGoal`.
12. **`tracked_values` (`TrackedValueEntity`):** `id`, `name`, `unit`, `sortOrder`, `createdAtMillis`.
13. **`tracked_value_entries` (`TrackedValueEntryEntity`):** Indexed on `valueId`. Fields: `id`, `valueId`, `dateIso`, `numericValue`, `note`, `recordedAtMillis`.

#### Database Migrations
- `1 → 2`: Added `musicTracksJson`, `loopMusic` to `solo_activities`.
- `2 → 3`: Added `reminderTime` to `solo_activities`.
- `3 → 4`: Added `startDateIso` to `routines`; added `routineSortOrder` to `workouts`.
- `4 → 5`: Added `tag` to `workouts`; added `workoutId`, `isManualEntry`, `countedForGoal` to `session_logs`.
- `5 → 6`: Created `workout_flows` table.
- `6 → 7`: Created `routine_note_daily_logs` table with unique index on `(noteId, dateIso)`.
- `7 → 8`: Created `tracked_values` and `tracked_value_entries` tables with index on `valueId`.
- `8 → 9`: Added `breakBetweenWorkoutsSec INTEGER NOT NULL DEFAULT 30` to `workout_flows`.

### 4.2 DataStore Preferences (`velon_prefs` / `VelonPreferences`)
- `is_dark_mode` (default `false` — Light mode)
- `sound_cues` (`true`), `auto_rotate` (`true`), `keep_awake` (`true`)
- `quote_mode` (`"shuffle"`), `active_quote_id` (`0L`)
- `streak_days` (`0`), `weekly_done` (`0`), `weekly_goal` (`5`), `weekly_minutes` (`0`)
- `focus_timer_duration_sec` (default `420` = 7 min), `focus_timer_music_json` (`"[]"`), `focus_timer_loop_music` (`true`)
- One-time migration/initialization flags: `has_initialized`, `progress_seed_cleanup_v1`, `default_quotes_seeded_v1`, `clean_slate_default_v1`.

### 4.3 In-Memory State Models (`VelonViewModel`)
- **`VelonUiState`:** Reactive `StateFlow` combining all 13 Room tables + `VelonPreferences` + selection state (`selectedRoutineId`, `selectedDay`, `activeBuilderWorkoutId`, `activePlayerWorkoutId`, `activeFlow`, `activeSoloId`, `targetAddRoundId`, `targetSoloRoutineId`, `lastSessionSummary`). Effective streak is computed dynamically from `sessionLogs` when non-empty.
- **`FocusMode` (`Stopwatch` | `Timer`), `FocusStopwatchState`, `FocusLap`, `FocusTimerState`, `SoloAudioState`.**
- **`ActiveFlowSession` (includes `breakBetweenWorkoutsSec`), `PlayerStep`, `LastSessionSummary`, `SoloMusicTrack`.**

---

## 5. Core Data Flows & Business Rules

1. **Startup & Clean-Slate Default:** `seedIfEmpty()` runs once when `has_initialized == false`: seeds **only** the 4 built-in quotes (no sample routines, workouts, solos, logs, streaks, or progress entries). Older pre-fix installs run one-time cleanup helpers (`cleanupLegacySeededProgressEntries()`, `removeLegacySeededSampleData()`, and `ensureDefaultQuotesPresent()`).
2. **Clean Slate vs. Reset:**
   - **Clean slate:** Clears all **13** Room tables, zeroes DataStore stats (`streakDays = 0`, `weeklySessionsDone = 0`, `weeklyActiveMinutes = 0`), sets `has_initialized = true`, re-seeds the 4 built-in quotes, cancels/reschedules reminders.
   - **Reset routine schedule:** Clears all **13** Room tables, resets preferences to Light mode defaults (`resetDefaults()`), re-seeds the 4 built-in quotes, reschedules reminders.
3. **Future-Start Routine Rule:** `RoutineEntity.isFutureStart(todayIso)` returns `true` when `startDateIso > todayIso`. Future-start routines are excluded from Home's **Up Next**, **Today's Progress**, and **Today's Constraints**, and labeled `Starts MMM d` on Home and Routine Details.
4. **Cascades:**
   - **Delete Routine:** Unassigns its workouts and solo activities to `routineId = 0L` (preserving them as Standalone in Builder); deletes its notes (+ daily logs) and workout flows; reschedules reminders.
   - **Delete Workout:** Deletes owned rounds & exercises; removes workout ID from all flows; reschedules reminders.
   - **Delete Note / Constraint:** Deletes all owned `routine_note_daily_logs`.
   - **Delete Tracked Value:** Deletes all owned `tracked_value_entries`.
5. **Auto Exercise Progress Recording:** `recordWorkoutExerciseProgress(workout)` deduplicates exercises by `(lowercase name, type)` inside the completed/marked-done workout and inserts only those exercises into `progress_entries`.
6. **Daily Constraint Adherence:** Computed over `recentDaysIso(7)` from `routine_note_daily_logs`. Only `counter` (capped at `dailyTarget`) and `yesno` (`yesNoState == 1`) contribute to the 7-day percentage; `text` daily notes are never penalized.
7. **Weekly Goal vs. Active Time:** Only workouts tagged **`Main`** and manual `+` entries increment `weeklySessionsDone`. Non-`Main` workouts (`Warm Up`, `Cool Down`, `Endurance`), Solo Activities, and Focus sessions still add active minutes (`durationSec / 60`, min `1` min when `durationSec > 0`) with `countedForGoal = false`.
8. **Reminders (`VelonReminderScheduler`):** Schedules the single earliest upcoming alarm across active routines' workouts, routine-assigned solos, and standalone solos (`routineId = 0L`), searching up to 366 days ahead (starting no earlier than `routine.startDateIso`) and rescheduling via `goAsync()` after each trigger.
9. **Backup Export/Import (`VelonBackupHelper`):** JSON (`app: "Velon"`, `version: 1`) containing all **13** Room table arrays, including `breakBetweenWorkoutsSec` on `workout_flows`. Newer arrays import conditionally for backward compatibility with older backup files.

---

## 6. Reusable UI Components (`ui/components/`)

| Component File | Key Composable(s) / Helper(s) | Used On | Purpose |
|---|---|---|---|
| `VelonStyles.kt` | `Modifier.velonTopInset`, `velonElevation`, `velonOptionalBorder`, `velonCardSurface`, `velonHeroSurface`, `velonInputColors`, `velonPrimaryButtonColors`, `velonDestructiveButtonColors`, `velonTonalButtonColors`, `velonSwitchColors`, `velonDialogShape`, `velonDialogContainerColor` | All screens & components | Reusable CSS-class-equivalent style helpers consuming `VelonTokens` |
| `VelonComponents.kt` | `VelonBrandHeader`, `VelonBottomNavBar`, `VelonCard`, `VelonCircleIconButton`, `VelonSegmentedControl`, `formatTimeMmSs`, `formatTime12Hour` | All primary screens | Shared header (with optional Settings gear), 4-tab bottom nav, Calm soft-shadow cards, segmented pills, time formatting |
| `VelonBackdrop.kt` | `VelonAmbientBackdrop`, `velonScreenBackgroundColor` | App root & screens | Clean Calm solid background layer |
| `StylizedTimerRing.kt` | `StylizedTimerRing`, `TimerAmbientGlow` | Active Workout Player | Ambient phase aura, rotating dashed orbital ring, 36 dial ticks, expanding pulse halo, glowing progress arc + leading dot, animated countdown digits |
| `TrackYourValuesSection.kt` | `TrackYourValuesCard` | Progress Tracker | Custom numeric metric CRUD (`My trackers`), freeform-date entry logging, Canvas trend chart, expandable entry history |
| `DailyConstraintsSection.kt` | `DailyConstraintsCard` | Home, Routine Details | Daily counter stepper, tri-state Yes/No pills, tap-to-edit daily note dialog (backed by `routine_note_daily_logs`) |
| `BuilderSoloCard.kt` | `BuilderSoloCard` | Builder (`Solo Activities` tab) | Tap-to-edit card for standalone & assigned solo activities with play, log, assign-routine picker, and delete |
| `UpNextHeroCard.kt` | `UpNextHeroCard` | Home | Hero card for next scheduled Flow, Workout, or Solo Activity |
| `FlowEditorDialog.kt` | `FlowEditorDialog`, `FlowSequenceStrip` | Routine Setup, Home, Routine Details | Create/edit ordered Workout Flows (with inter-workout break) and compact flow sequence strips |
| `VelonPickers.kt` | `VelonTimePickerDialog`, `VelonDatePickerDialog` | Routine Setup, Add/Edit Solo, Progress, My trackers | Reusable 24h time picker and ISO date picker (with optional `minDateIso`) |
| `SoloMusicPromptDialog.kt` | `SoloMusicPromptDialog` | Home, Routine Details, Builder | Prompt to launch a solo activity with or without attached local audio + loop toggle |
| `MotivationQuoteCard.kt` | `MotivationQuoteCard` | Home, Routine Details | Flat bordered quote card with regular italic **Tinos** serif, overlapping top-left opening-quote badge (`48.dp` touch target), centered copy, sage hairline rule, and faint bottom-right watermark; links to `quotes` |

---

## 7. Design Token & Component Style Architecture

Velon separates **visual styling** from **screen layout and logic** so a future **theme builder** can adjust colors, typography, spacing, radii, borders, shadows, motion, and component recipes from one centralized layer (equivalent to CSS custom properties and reusable CSS classes on the web).

| Web Analogy | File / API | Responsibility |
|---|---|---|
| **CSS Color Variables (`--color-*`)** | `ui/theme/VelonPalette.kt` | Semantic Light/Dark palette (`VelonColors`, `VelonThemePair`, `CalmThemePair`) |
| **CSS Structural Variables (`--space-*`, `--radius-*`, `--border-*`, `--shadow-*`, `--duration-*`) & Component Recipes (`.card`, `.btn`, `.input`, `.nav`, `.quote-card`)** | `ui/theme/VelonDesignTokens.kt` | `VelonSpacing`, `VelonRadii`, `VelonBorders`, `VelonElevation`, `VelonMotion`, `VelonComponentStyles` (incl. `VelonQuoteCardStyle`: `useGradient`, `badgeSize`, `badgeStartOffset`, `showFloatingQuoteIcon`, `showAccentRule`, `showWatermark`), `VelonDesignSystem`, and `CalmDesignSystem` preset |
| **CSS Typography Roles (`--font-*`, `.quote-hero`, `.hero-title`)** | `ui/theme/Type.kt` | `FigtreeFontFamily`, `QuoteSerifFontFamily` (`R.font.tinos`, metric-compatible Times New Roman), `buildVelonTypography`, `VelonMonoStyles` (`VelonTokens.mono`), and `VelonTextRoles` (`VelonTokens.textRoles`) |
| **Root Theme Provider (`:root` / `ThemeProvider`)** | `ui/theme/Theme.kt` | `VelonTheme(isDark, themePair, designSystem, fontFamily)` provides all `CompositionLocal` tokens and exposes them via `VelonTokens` |
| **Reusable CSS Classes (`.card`, `.hero`, `.btn-primary`, `.input`, `.dialog`)** | `ui/components/VelonStyles.kt` | Composable modifiers and Material 3 color/shape helpers (`velonCardSurface`, `velonHeroSurface`, `velonElevation`, `velonGradientBrush`, `velonInputColors`, `velonPrimaryButtonColors`, `velonDestructiveButtonColors`, `velonTonalButtonColors`, `velonSwitchColors`, `velonDialogShape`, `velonDialogContainerColor`) |

To plug in a future custom theme or theme builder, pass a customized `VelonThemePair`, `VelonDesignSystem`, and/or `FontFamily` into `VelonTheme(...)` in `MainActivity.kt`—shared components and screens update automatically without per-screen edits.


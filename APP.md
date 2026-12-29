# Velon — Functional Specification & Architecture Reference

> **Purpose:** This document is the single source of truth for **Velon** (a local-first Android structured workout, routine, and flow tracker). It documents the **current version** of the app—its screens, reusable components, user flows, Room **v8** database schema, business rules, and strict separation between **generalized app features** and **illustrative examples**.

---

## 0. CRITICAL FOR UI BUILDERS: Examples vs. Generalized App Contract

Read this section **first** before designing, generating, or rebuilding any screen or component.

| Rule | Meaning |
|---|---|
| **NO hardcoded exercises in Progress or UI** | Exercises like *"Push-ups"*, *"Forearm Plank"*, *"Wall Sit"*, *"Jumping Jacks"*, or *"Bulgarian Split Squat"* are **NOT** built-in trackers or required metrics. They must **never** appear as fixed progress bars, fixed chart titles, or hardcoded rows on the Progress screen or anywhere else in the UI. |
| **100% dynamic user-driven data** | Routines, workouts, rounds, exercises, solo activities, daily constraints, and custom tracked values are all created and owned dynamically by the user and read from Room. |
| **Empty states are first-class** | When the user has no completed sessions or has not added a custom value yet, Progress charts and **Track Your Values** **must** show clean empty states—never fake/example numbers, fake streaks, or pre-filled progress bars. |
| **Two distinct tracking mechanisms** | 1. **Auto Exercise Progression (`progress_entries`):** Recorded **only** when a user finishes (or marks done) a workout that actually contains that exercise.<br>2. **Track Your Values (`tracked_values` / `tracked_value_entries`):** Freeform numeric metrics explicitly created by the user (e.g., any lift, rep max, bodyweight, or distance) logged on **any** date with no strict interval. |
| **Daily Constraints reset daily** | Routine Notes & Constraints (`routine_note_daily_logs`) are tracked **per calendar day** (`dateIso`), never as one permanent global counter. |
| **Monochrome tonal themes** | All 14 themes use calm **monochrome tonal palettes** (single-hue shades across background, cards, borders, and text Hierarchy). Do **not** invent multi-color rainbow themes. |

### Where Examples May Appear (And Nowhere Else)
Throughout this specification, concrete names appear **only** inside:
- Text field `placeholder` / hint text (e.g., `"e.g. Push-ups, Body Weight"`, `"e.g. reps, kg, min, km"`).
- Optional first-launch starter routines in `seedDefaultData()` (which **never** seeds `progress_entries`, `tracked_values`, `tracked_value_entries`, or `routine_note_daily_logs`).
- Parenthetical prose examples labeled *"(e.g., …)"*.

> **Litmus test:** If a user opens the app after **Clean Slate** and builds a brand-new workout containing only *"Kettlebell Swings"* and *"Dead Hang"*, the words *"Push-up"* or *"Plank"* must **never** appear anywhere in the app.

---

## 1. Current Version Snapshot & App Overview

**Velon** lets users:
- Organize training into **Routines** (active routines + archived completed routines in a **Treasure Vault**).
- Build **Workouts** composed of nested **Rounds** and **Exercises** (**timed** intervals or **rep-based** sets), with workout-level loops, round-level loops, breaks, and **Tags** (`Main`, `Warm-up`, `Activation`, `Cooldown`, `Relaxed`, `Accessory`).
- Chain multiple workouts in a routine into ordered **Workout Flows** that auto-transition sequentially.
- Create **Solo Activities** (e.g., walks, runs, cycling, mobility) that can be **Standalone** (`routineId = 0L`) **or** assigned to an active routine, scheduled on weekdays (`Mon`–`Sun`) with per-item reminder times and optional **local device audio playlists**.
- Track daily **Routine Notes & Constraints** (**counter**, tri-state **Yes/No**, or **daily text note**), logged **per day** (`yyyy-MM-dd`) with real 7-day adherence computed strictly from `counter` and `yesno` constraints.
- Track freeform custom numeric metrics in **Track Your Values** (any name, optional unit, integer or decimal number, loggable on **any** date with no strict daily/weekly interval, optional note) with interactive trend charts.
- Run workouts in a stylized **Active Workout Player** featuring a 5-second **`Get Ready`** prepare countdown (hiding the exercise name from the main headline), ambient phase glow, chronograph-style animated timer ring, sound cues, keep-screen-awake, and portrait/landscape layouts.
- Monitor **Today's Progress**, **Today's Constraints**, equal-height **Weekly Goal** (counting only `Main` workouts and manual adjustments) and **Active Time** cards, **Track Your Values**, dynamic **Exercise Progression** charts, **Streak**, and **7-Day Constraint Adherence**.
- Use a persistent **Focus Time** precision stopwatch with laps and split analytics.
- Manage **Motivation Quotes** (Shuffle or Pinned mode, full CRUD).
- Customize appearance with **Dark/Light mode** and **14 calm monochrome tonal themes** (10 classic + 4 live seasonal themes with subtle drifting particles).
- Export and import full JSON backups (covering all 13 Room tables), reset to starter data, or wipe everything to a **Clean Slate**.

### System Capabilities, Persistence & Build Tooling
- **Local persistence:** Room SQLite (`velon.db`, **schema v8**, **13 tables**) + Jetpack DataStore (`velon_prefs`). No cloud backend or accounts.
- **Reminders:** `AlarmManager` (`RTC_WAKEUP`) + `BroadcastReceiver` (`ReminderReceiver`, `exported="false"`) + notification channel (`velon_reminders`). Supports active routines' workouts and both routine-assigned and standalone solo activities (Flows do not schedule separate reminders).
- **Permissions:** `POST_NOTIFICATIONS` (runtime permission on Android 13+).
- **Local audio access:** Android Storage Access Framework (`ActivityResultContracts.OpenMultipleDocuments()` with `audio/*`) with persisted URI read permissions where supported. Zero broad storage permissions.
- **Backup I/O:** JSON export/import via document picker / sharing (`VelonBackupHelper`, backward-compatible with older backups).
- **CLI / ZIP-to-APK Setup:** Includes `gradlew.bat`, `build-apk.sh`, `build-apk.ps1`, `.github/workflows/build-apk.yml`, and CLI-focused instructions in `README.md`.
- **Screen control:** Edge-to-edge `WindowInsets` handling and optional `FLAG_KEEP_SCREEN_ON` during active Workout, Solo, and Focus playback.

---

## 2. Navigation Map & Screen Inventory

Velon has **13 active screens** wired into Navigation Compose (`NavHost`), starting at `routine` (Home). The 5-tab bottom navigation bar (**Home**, **Builder**, **Focus**, **Progress**, **Settings**) appears on top-level routes and `routine_details`.

| # | Screen Name | Route | Bottom Bar | Primary Role |
|---|---|---|---|---|
| 1 | **Home** | `routine` | Yes (Home) | Daily hub: streak, quote, Up Next, Today's Progress, Today's Constraints, Routines, quick-create actions |
| 2 | **Routine Details** | `routine_details` | Yes (Home) | Routine switcher, weekday schedule view, day's flows/workouts/solos, interactive Daily Notes & Constraints |
| 3 | **Routine Setup** | `routine_setup` | No | Edit routine metadata, start/end dates, assigned workouts, Workout Flows, solo activities, daily constraint definitions, delete routine |
| 4 | **Motivation Quotes** | `quotes` | No | Manage quotes library, Shuffle vs. Pinned mode, full CRUD |
| 5 | **Builder Library** | `builder` | Yes (Builder) | Top segmented tabs: **Workouts** \| **Solo Activities** (standalone & routine-assigned) |
| 6 | **Workout Builder (Editor)** | `builder_edit` | No | Edit workout title, description, tag, workout loop count, rounds, exercises, and ordering |
| 7 | **Add Exercise / Solo Activity** | `add_exercise/{mode}` | No | Creation screen for Timed exercise, Rep-based exercise, or Solo activity (`mode`: `timed`, `reps`, `solo`) |
| 8 | **Active Workout Player** | `player` | No | Stylized real-time player for single workouts and multi-workout Flows |
| 9 | **Solo Activity Player** | `solo_player/{playMusic}/{loopMusic}` | No | Solo session timer with optional local audio playlist controls |
| 10 | **Workout / Flow Complete Summary** | `summary` | No | Post-session completion summary with duration, loops, reps, tag/goal status, and actual workout highlights |
| 11 | **Focus Time (Stopwatch)** | `focus` | Yes (Focus) | Background-safe centisecond stopwatch with laps, analytics, and save-to-log |
| 12 | **Progress Tracker** | `progress` | Yes (Progress) | Equal-height Weekly Goal & Active Time cards, **Track Your Values**, dynamic exercise charts, solo adherence, 7-day constraint adherence, routine milestone & archive |
| 13 | **Settings** | `settings` | Yes (Settings) | Dark/Light toggle, 14 monochrome tonal themes (10 classic + 4 seasonal), playback toggles, Treasure Vault, JSON backup/import, reset/clean slate |

### Bottom Navigation Behavior
- Tabs: `Home` (`routine`), `Builder` (`builder`), `Focus` (`focus`), `Progress` (`progress`), `Settings` (`settings`).
- Tab switching uses `popUpTo("routine") { saveState = true }`, `launchSingleTop = true`, and `restoreState = true`.
- Bottom bar shown on: `routine`, `routine_details`, `builder`, `focus`, `progress`, `settings`. Hidden on all editor, creation, player, summary, and quotes screens.

---

## 3. Screen-by-Screen Breakdown

### Screen 1: Home (`routine`)
- **Layout Rhythm (Section Hierarchy):**
  - **Parent section gap:** uniform **`28.dp`** between distinct top-level sections (`Brand Header` → `Home Title & Quote` → `Up Next` → `Today's Progress` → `Today's Constraints` → `Routines` → `CREATE`).
  - **Intra-section gap:** uniform **`12.dp`** between headers, cards, checklist rows, routine cards, and quick-create tiles inside each section.
- **Components:**
  - **Brand Header (`VelonBrandHeader`):** App mark, wordmark, and streak pill (`{streakDays}d`).
  - **Title & Date + Motivation Quote Card:** Formatted date (`EEE, MMM d`) and clickable quote card.
  - **Up Next Section (own parent section):** Active routine badge + `Full Routine` link + dynamic hero card (`UpNextHeroCard`) or fallback (`All done for today`, `Rest Day`, or `Start from scratch`).
  - **Today's Progress Card (own parent section, separated from Up Next by `28.dp`):** Shows scheduled workouts + solo activities (including standalone solos `routineId == 0L` scheduled for today) as `done / total`, remaining pill, progress bar, and interactive rows.
  - **Today's Constraints Card (`DailyConstraintsCard`, own parent section, shown when active routine has notes):** Interactive daily counters, tri-state Yes/No pills, and tap-to-edit daily notes for today's date.
  - **Routines Section (header + cards grouped with `12.dp` spacing):** `+ New Routine` link + active routine cards showing name, `Active`/`Scheduled` badge, active weekday summary, and workout/solo counts.
  - **CREATE Quick Actions:** 3 equal tiles (**Routine**, **Workout**, **Solo**) spaced evenly at `12.dp`.
  - **Solo Music Prompt Dialog:** Shown when starting a solo activity that has attached audio tracks.
- **Key Actions:**
  - Tap quote → `quotes`.
  - Tap `Full Routine` or a routine card → selects routine and opens `routine_details`.
  - Play Flow / Workout → opens `player`.
  - **Mark Done** on Up Next Workout → calls `markWorkoutDoneToday` (logs session, updates goal if `Main`, adds active minutes, **and** records exercise progress entries for that workout's actual exercises).
  - Play Solo → opens Music Prompt (if tracks exist) or `solo_player/{playMusic}/{loopMusic}`.
  - Log Solo → toggles `isCompletedToday` and updates `loggedCount`.
  - `+ New Routine` / `Routine` → creates routine → `routine_setup`.
  - `Workout` → creates unassigned workout (`routineId = 0L`) → `builder_edit`.
  - `Solo` → opens `add_exercise/solo` (defaults to Standalone `routineId = 0L`).

### Screen 2: Routine Details (`routine_details`)
- **Components:** Back button, routine title, **Edit Routine** button, routine switcher, `MotivationQuoteCard`, 7-day weekday selector (`Mon`–`Sun`), scheduled **Flows**, scheduled **Workouts**, scheduled **Solo Activities** (assigned to this routine), and **`DailyConstraintsCard`** (`"Daily Notes & Constraints"` for today's date).
- **Daily Constraint Interaction:** Reads/writes today's `RoutineNoteDailyLogEntity` row only—yesterday's logs stay untouched and tomorrow starts fresh.

### Screen 3: Routine Setup (`routine_setup`)
- **Components:**
  - Header with Back & Delete Routine confirmation.
  - Routine name, Start Date picker, End Date toggle + Target End Date picker (`>= startDateIso`).
  - **Assigned Workouts:** Reorder (`routineSortOrder`), inline weekday toggles, reminder time picker, tag display/picker, unassign (`routineId = 0L`), Create New Workout, Assign Existing Workout.
  - **Auto-Play Flows:** Optional back-to-back auto-play helper with sequence strips, edit/delete, `+ Create Flow` (`FlowEditorDialog`). Flows do **not** have their own weekday schedule, reminder time, or session logs; they derive eligible days from their member workouts' schedules and each workout still logs individually.
  - **Solo Activities:** Add solo assigned to this routine (`add_exercise/solo` with `targetSoloRoutineId = currentRoutine.id`).
  - **Daily Notes & Constraints:** Create/edit/delete constraint definitions (`counter` with target 1–30, `yesno`, or `Daily Note` text). Copy clarifies: *"Counter targets, Yes/No check-ins, or notes — reset every day."* Preview reflects **today's** real log status from `noteDailyLogs`.

### Screen 4: Motivation Quotes (`quotes`)
- Shuffle vs. Pinned mode toggle, add/edit/delete/pin quotes. Adding a quote pins it; deleting the active quote falls back to the first remaining quote.

### Screen 5: Builder Library (`builder`)
- **Top Segmented Tabs:** **`Workouts`** | **`Solo Activities`**
- **Workouts Tab:**
  - Ordered list of all workouts (routine-assigned and unassigned `routineId = 0L`).
  - Each card shows **Tag**, title, rounds/loops/estimated minutes, description (or fallback), direct long-press drag-and-drop reordering (no separate Order mode button), **Play**, **circular pencil Edit icon button** (`Icons.Filled.Edit`, `48.dp` touch target — no `"Edit"` text label), and **Delete**.
  - **Does NOT show scheduled weekdays** on workout cards — performing a workout on specific days is a Routine scheduling concern shown inside Routine Details / Routine Setup.
- **Solo Activities Tab (`BuilderSoloCard`):**
  - Lists **all** solo activities—both **Standalone** (`routineId = 0L`) and **routine-assigned**.
  - Allows quick Play (with music prompt if tracks exist), Log/Done toggle, assigning/moving between Standalone and any active routine, Edit (name/duration/days/reminder/music), and Delete.
- **Header CTA:** Creates a workout (on Workouts tab) or opens `add_exercise/solo` (on Solo Activities tab).

### Screen 6: Workout Builder / Editor (`builder_edit`)
- Edit workout **Title**, **Description**, **Tag** (`WORKOUT_TAGS`), and **Workout Loop Count**.
- Manage ordered **Rounds** (title, loop count `1..10`, break `0..600s`, reorder, delete).
- Manage ordered **Exercises** per round (`timed` or `reps`, reorder, inline edit dialog, delete, **Add Timed**, **Add Reps**).
- Sticky bottom bar shows live estimated duration & exercise count + **Save Workout**.

### Screen 7: Add Exercise / Solo Activity (`add_exercise/{mode}`)
- Unified creation screen for `timed`, `reps`, or `solo`.
- **Timed form:** Name (fallback `"Interval Hold"`), work duration (`>= 5s`), break duration (`>= 0s`).
- **Reps form:** Name (fallback `"Bodyweight Exercise"`), sets (`>= 1`), target reps (`>= 1`), rest between sets (`>= 0s`).
- **Solo form:** Name (fallback `"Brisk Walk"`), duration (`>= 1 min`), optional **Routine assignment** (**Standalone** `0L` or any active routine), weekday multi-select (`Mon`–`Sun`), reminder time (`VelonTimePickerDialog`), and multi-file local audio picker (`audio/*`) with track list and **Loop playlist** toggle.

### Screen 8: Active Workout Player (`player`)
- **Orientation & Layout:** Supports portrait (scrollable single-column) and landscape/wide (non-scrolling 4-zone layout). Optional manual wide toggle; respects `keepScreenAwake`.
- **5-Second Prepare Phase Behavior:**
  - Starts every workout (and each subsequent workout in a Flow) in `PREPARE` (`5` seconds).
  - Main headline shows **`"Get Ready"`** (and ring sublabel shows **`"Breathe & settle in"`**, subtitle shows `"Starting in Xs · Get into position"`). **Does NOT display the exercise name in the main headline.**
  - The secondary `SKIP PREPARE` / Up Next card below previews the first exercise and its duration/reps.
- **Stylized Timer Effects & Animations (`TimerAmbientGlow` + `StylizedTimerRing`):**
  - Soft breathing **ambient radial aura** behind the stage synced to the active phase color.
  - Concentric **expanding sonar pulse ring** while running (snappier during Prepare & final 3 seconds).
  - Translucent inner stage disc with radial gradient depth.
  - Delicate **rotating dashed orbital arc** that drifts smoothly while running and pauses when paused.
  - **36 precision chronograph tick marks** (every 3rd mark elongated) lighting up progressively with the arc.
  - Glowing sweep arc with outer halo stroke and luminous **leading indicator bead** at the arc tip.
  - Live phase pill with **breathing status dot** (switches to `"PAUSED"` when paused).
  - **Spring-pop + vertical slide `AnimatedContent`** on countdown digits during `PREPARE` and final 3 seconds.
  - Smooth `animateColorAsState` phase color transitions (`PREPARE` → `WORK` → `BREAK` → `SET BREAK` → `ROUND BREAK`).
  - Smooth `AnimatedContent` crossfade on the main headline (`"Get Ready"` → Exercise name → `"NEXT: ..."`).
  - Smooth `animateFloatAsState` on the overall workout progress bar.
  - Subtle **breathing scale pulse** on the Play/Pause button when paused.
- **Rep-Based Tracker:** Set indicator, `−`/`+` rep counter, 4-per-row set completion chips, dynamic action button.
- **Audio Cues (when `soundCuesEnabled = true`):** Soft tick (`> 5s`), countdown beep (`1..5s`), transition chime on completion.
- **Completion:** Logs session, updates goal if `Main`, adds active minutes, calls `recordWorkoutExerciseProgress(workout)` to record **only the exercises actually present in this workout**, and advances Flow or navigates to `summary`.

### Screen 9: Solo Activity Player (`solo_player/{playMusic}/{loopMusic}`)
- Session timer with Play/Pause & Finish; optional local audio playback controls (play/pause, prev/next, loop toggle persisted to DB, graceful error message for missing/unplayable URIs).
- Finishing marks `isCompletedToday = true`, increments `loggedCount`, inserts non-goal `SessionLogEntity(workoutId = 0L, countedForGoal = false)`, adds active minutes, releases `MediaPlayer`, and pops back.

### Screen 10: Workout / Flow Complete Summary (`summary`)
- Shows `workoutTitle` (or Flow name), tag badge, goal-counting status, duration, rounds/workouts count, loops completed, total reps logged, and dynamic highlights (completed Flow workouts or up to 4 real exercises from the finished workout). Actions: **View Progress** and **Back to Routine (Home)**.

### Screen 11: Progress Tracker (`progress`)
- **Header:** Brand bar + title + **Timeframe Switcher** (`4W`, `3M`, `All`).
- **Overview 2-Column Row (Equal Height):**
  - Row uses `Modifier.height(IntrinsicSize.Max)` and both cards use `Modifier.weight(1f).fillMaxHeight()` with `SpaceBetween` internal columns so **Weekly Goal** and **Active Time** **always match heights evenly**.
  - **Weekly Goal Card:** `weeklySessionsDone / weeklySessionsGoal`, progress bar, `Main only` label, and manual `−` / `+` override buttons.
  - **Active Time Card:** Real sum of logged `session_logs` durations filtered strictly by the active timeframe (`4W` = last 28 days, `3M` = last 90 days, `All` = all time) — never multiplied — with real period comparison or session count footer.
- **Track Your Values Section (`TrackYourValuesCard` — Freeform Custom Metric Tracking):**
  - Positioned directly under the overview row.
  - Allows users to create **any custom metric** (`name` required, `unit` optional—e.g., placeholder hints like `"e.g. Push-ups, Body Weight"` / `"e.g. reps, kg, min, km"`).
  - Log **any finite number** (integers or decimals) on **any date** (defaults to today; tappable date row opens `VelonDatePickerDialog`), with an optional short note—**no strict daily or weekly interval**.
  - Each tracked value card displays:
    - Name, entry count & date span.
    - Quick **`+ Log`** button (`48.dp` min touch target).
    - **FIRST → LATEST → CHANGE** summary strip (formatted cleanly without `.0` on whole numbers, plus `%` change when `first != 0`).
    - Auto-scaled **Canvas line trend chart** once ≥ 2 entries exist in the active timeframe (dashed mid-guide, baseline, hollow past dots, filled latest dot, non-crowded date labels).
    - Expandable **Recent Entries** list (newest first, up to 12) with per-entry delete buttons, plus **Edit** and **Delete** buttons for the tracked value itself (with confirmation dialog).
  - Respects the top `4W` / `3M` / `All` switcher; if entries exist outside the active range, shows a `"Show All"` link.
  - Empty state explains freeform tracking with no hardcoded sample values.
- **Empty State (Conditional):** Shown only when there are zero exercise progression entries, zero featured solos, zero trackable constraints, zero custom tracked values, and zero session logs.
- **Dynamic Exercise Progression Charts (Auto-recorded from real sessions only):**
  - **Time Progression** line chart (shows only timed exercises actually completed/marked done; selector pills built dynamically from distinct DB names).
  - **Rep Progression** bar chart (shows only rep exercises actually completed/marked done; selector pills built dynamically from distinct DB names).
  - **Zero hardcoded exercise names!** If no workout has recorded entries yet, these cards are completely hidden and a **Recent Sessions** summary appears instead (when session logs exist).
- **Solo Activity Adherence Card:** Weekly progress bar for the featured solo activity (assigned to the active routine or standalone).
- **Daily Constraints — 7-Day Adherence Card:** Real percentage computed strictly from `routine_note_daily_logs` for `counter` and `yesno` constraints (**text daily notes never lower adherence %**). Each row shows today's real status, `X / 7 Yes` or `X / target`, a **7-day dot strip** (oldest → today), and a progress bar.
- **Routine Milestone & Archive Card:** Active routine name, start label, weeks active, **Enable End Date** switch, clickable **Target End Date** picker, **Complete Routine** button (moves to Treasure Vault), and `"View Vault"` confirmation link.

### Screen 12: Settings (`settings`)
- **Appearance:** Dark/Light mode toggle (`isDarkMode`) + **14 calm monochrome tonal themes**:
  - **10 Classic:** `soft_steel`, `warm_terracotta`, `crimson`, `dusty_rose`, `deep_slate`, `soft_plum`, `warm_sand`, `twilight_lavender`, `titanium_mist`, `muted_copper`.
  - **4 Live Seasonal (calm single-hue tonal gradients + subtle drifting particles):** `spring`, `summer`, `autumn`, `winter`.
  - Design style is fixed to **Minimal Flat** (`VelonDesignStyles`).
- **Playback & Behavior:** `Sound Cues`, `Auto-Rotate`, `Keep Screen Awake`.
- **Treasure Vault:** Archived completed routines with completion date & summary meta.
- **Data Management:** Export Backup (JSON), Import Backup (JSON), Reset Routine Schedule (re-seeds starter data), Clean Slate (wipes all 13 tables & zeroes stats without re-seeding).

### Screen 13: Focus Time (`focus`)
- Persistent stopwatch living in `VelonViewModel` using `SystemClock.elapsedRealtime()`.
- 60-tick analog sweep ring, `MM:SS.cc` / `HH:MM:SS.cc` readout, live current-lap delta, `Start/Pause/Resume`, `Lap`, `Reset`, `Save to Activity Log` (inserts non-goal `SessionLogEntity` with minimum `60s`), Fastest/Average/Slowest analytics strip, newest-first lap list.

---

## 4. Data Models & Storage Schema

### 4.1 Room Database (`velon.db`, Version 8 — 13 Tables)

#### 1. `routines` (`RoutineEntity`)
`id`, `name`, `startedLabel`, `startDateIso`, `weeksActive`, `endDateEnabled`, `endDateIso`, `isCompleted`, `completedDateLabel`, `completedSummaryMeta`, `sortOrder`.

#### 2. `workouts` (`WorkoutEntity`)
`id`, `routineId` (`0L` = unassigned), `title`, `description`, `loopCount`, `assignedDaysCsv`, `reminderTime`, `notes`, `sortOrder` (Builder order), `routineSortOrder` (Routine order), `tag` (`WORKOUT_TAGS`, default `"Main"`).

#### 3. `workout_flows` (`WorkoutFlowEntity`)
`id`, `routineId`, `name`, `workoutIdsCsv`, `assignedDaysCsv`, `reminderTime`, `sortOrder`.

#### 4. `rounds` (`RoundEntity`)
`id`, `workoutId`, `title`, `loopCount` (`1..10`), `breakSec` (`0..600`), `sortOrder`.

#### 5. `exercises` (`ExerciseEntity`)
`id`, `roundId`, `name`, `type` (`"timed"` \| `"reps"`), `workSec` (`>= 5`), `breakSec` (`>= 0`), `sets` (`>= 1`), `targetReps` (`>= 1`), `sortOrder`.

#### 6. `solo_activities` (`SoloActivityEntity`)
`id`, `routineId` (`0L` = **Standalone**), `name`, `durationMin` (`>= 1`), `subtitle`, `assignedDaysCsv`, `isCompletedToday`, `loggedCount`, `weeklyGoal`, `sortOrder`, `musicTracksJson`, `loopMusic`, `reminderTime`.

#### 7. `routine_notes` (`RoutineNoteEntity`) — *Constraint Definitions*
`id`, `routineId`, `prompt`, `type` (`"counter"` \| `"yesno"` \| `"text"`), `dailyTarget` (`1..30`), `sortOrder` (legacy `currentCount`, `yesNoValue`, `adherenceLogged`, `adherenceTotal` default to `0`/`false`/`7`; real daily state lives in `routine_note_daily_logs`).

#### 8. `routine_note_daily_logs` (`RoutineNoteDailyLogEntity`) — *Daily Constraint Entries*
Unique index on `(noteId, dateIso)`.
| Field | Type | Default | Notes |
|---|---|---|---|
| `id` | `Long` (PK, auto) | `0` | Unique ID |
| `noteId` | `Long` | — | FK-like link to `routine_notes.id` |
| `routineId` | `Long` | — | Owning routine ID |
| `dateIso` | `String` | — | `yyyy-MM-dd` calendar day |
| `counterValue` | `Int` | `0` | Today's count (`0..dailyTarget`) |
| `yesNoState` | `Int` | `0` | `0` = unanswered, `1` = Yes, `-1` = No (re-tapping active option resets to `0`) |
| `noteText` | `String` | `""` | Today's freeform note text |

#### 9. `quotes` (`MotivationQuoteEntity`)
`id`, `text`, `sortOrder`.

#### 10. `progress_entries` (`ProgressEntryEntity`) — *Auto Exercise Progression*
`id`, `exerciseName`, `type` (`"timed"` \| `"reps"`), `weekLabel` (short date label), `value`, `targetValue`, `barLabel`, `timeframe`, `sortOrder`.
> **Rule:** Never pre-seeded. Inserted strictly by `recordWorkoutExerciseProgress(workout)` when a user finishes or marks done a workout containing those exercises.

#### 11. `session_logs` (`SessionLogEntity`)
`id`, `routineId`, `workoutTitle`, `durationSec`, `loopsCompleted`, `repsLogged`, `completedAtMillis`, `workoutId` (`0L` for solo/focus/manual), `isManualEntry`, `countedForGoal`.

#### 12. `tracked_values` (`TrackedValueEntity`) — *Custom User Metrics*
| Field | Type | Default | Notes |
|---|---|---|---|
| `id` | `Long` (PK, auto) | `0` | Unique ID |
| `name` | `String` | — | User-chosen metric name |
| `unit` | `String` | `""` | Optional unit (e.g., `reps`, `kg`, `min`, `km`) |
| `sortOrder` | `Int` | `0` | Display order |
| `createdAtMillis` | `Long` | `System.currentTimeMillis()` | Creation timestamp |

#### 13. `tracked_value_entries` (`TrackedValueEntryEntity`) — *Freeform Custom Logs*
Indexed on `valueId`.
| Field | Type | Default | Notes |
|---|---|---|---|
| `id` | `Long` (PK, auto) | `0` | Unique ID |
| `valueId` | `Long` | — | FK-like link to `tracked_values.id` |
| `dateIso` | `String` | — | Any `yyyy-MM-dd` date chosen by user |
| `numericValue` | `Double` | — | Finite integer or decimal value |
| `note` | `String` | `""` | Optional short entry note |
| `recordedAtMillis` | `Long` | `System.currentTimeMillis()` | Tie-breaker for multiple logs on the same day |

#### Database Migrations
- `1 → 2`: Added `musicTracksJson`, `loopMusic` to `solo_activities`.
- `2 → 3`: Added `reminderTime` to `solo_activities`.
- `3 → 4`: Added `startDateIso` to `routines`; added `routineSortOrder` to `workouts`.
- `4 → 5`: Added `tag` to `workouts`; added `workoutId`, `isManualEntry`, `countedForGoal` to `session_logs`.
- `5 → 6`: Created `workout_flows` table.
- `6 → 7`: Created `routine_note_daily_logs` table with unique index on `(noteId, dateIso)`.
- `7 → 8`: Created `tracked_values` and `tracked_value_entries` tables with index on `valueId`.

### 4.2 DataStore Preferences (`velon_prefs` / `VelonPreferences`)
- `theme_id` (default `"soft_steel"`), `is_dark_mode` (`true`), `sound_cues` (`true`), `auto_rotate` (`true`), `keep_awake` (`true`), `quote_mode` (`"shuffle"`), `active_quote_id` (`0L`), `streak_days`, `weekly_done`, `weekly_goal` (`5`), `weekly_minutes`, `has_initialized` (`false`), `progress_seed_cleanup_v1` (one-time flag that removes exact legacy hardcoded sample rows from older installs).

### 4.3 In-Memory State Models (`VelonViewModel`)
- **`VelonUiState`:** Combines reactive Flows for all 13 Room tables (`routines`, `workouts`, `flows`, `rounds`, `exercises`, `soloActivities`, `notes`, `noteDailyLogs`, `quotes`, `progressEntries`, `sessionLogs`, `trackedValues`, `trackedValueEntries`) + `VelonPreferences` + selection state (`selectedRoutineId`, `selectedDay`, `activeBuilderWorkoutId`, `activePlayerWorkoutId`, `activeFlow`, `activeSoloId`, `targetAddRoundId`, `targetSoloRoutineId`, `lastSessionSummary`).
- **`FocusStopwatchState` / `FocusLap`:** Elapsed-realtime stopwatch state surviving tab switches.
- **`ActiveFlowSession`, `PlayerStep`, `LastSessionSummary`, `SoloMusicTrack`, `SoloAudioState`.**

---

## 5. Core Data Flows & Business Rules

1. **Startup & Seeding:** `seedIfEmpty()` runs once when `has_initialized == false` and DB is empty (seeds starter routines/workouts/solos/constraints/quotes, **never** seeds progress entries, tracked values, or daily constraint logs). Existing pre-fix installs run `cleanupLegacySeededProgressEntries()` once via `progress_seed_cleanup_v1`.
2. **Clean Slate vs. Reset:**
   - **Clean Slate:** Clears all **13** Room tables, zeroes DataStore stats (`streakDays = 0`, `weeklySessionsDone = 0`, `weeklyActiveMinutes = 0`), sets `has_initialized = true`, does **not** re-seed, cancels reminders.
   - **Reset Routine Schedule:** Clears all **13** Room tables, restores default preferences, re-runs `seedDefaultData()`, reschedules reminders.
3. **Cascades:**
   - **Delete Routine:** Unassigns its workouts and solo activities to `routineId = 0L` (preserving them as Standalone in Builder); deletes its notes (+ daily logs) and workout flows; reschedules reminders.
   - **Delete Workout:** Deletes owned rounds & exercises; removes workout ID from all flows; reschedules reminders.
   - **Delete Note / Constraint:** Deletes all owned `routine_note_daily_logs`.
   - **Delete Tracked Value:** Deletes all owned `tracked_value_entries`.
4. **Auto Exercise Progress Recording:**
   - `recordWorkoutExerciseProgress(workout)` deduplicates exercises by `(lowercase name, type)` inside the completed/marked-done workout and inserts **only** those exercises into `progress_entries` stamped with today's short date.
5. **Daily Constraint Adherence:**
   - Computed over `recentDaysIso(7)` from `routine_note_daily_logs`.
   - Only `counter` (capped at `dailyTarget` per day) and `yesno` (`yesNoState == 1`) contribute to the 7-day percentage; `text` daily notes are never penalized.
6. **Weekly Goal vs. Active Time:**
   - Only workouts tagged **`Main`** and manual `+` entries increment `weeklySessionsDone`.
   - Non-`Main` workouts, Solo Activities, and Focus Time sessions still add `durationSec / 60` to `weeklyActiveMinutes` (with `countedForGoal = false`).
7. **Home Up Next Priority:**
   - Empty state (no active routine) → first incomplete Flow today → first incomplete Workout today → first incomplete Solo today (including standalone solos scheduled today) → `"All done for today"` → `"Rest Day"` → empty routine prompt.
8. **Active Player Phase Machine:**
   - Starts in `PREPARE` (5s, main headline **`"Get Ready"`**) → `WORK` (`timed` countdown or `reps` set tracker) → `BREAK` / `SET BREAK` / `ROUND BREAK` (headline `"NEXT: {exercise}"` or next Flow workout) → next step or Flow auto-advance or `summary`.
9. **Reminders (`VelonReminderScheduler`):**
   - Schedules the single earliest upcoming alarm across active routines' workouts, assigned solos, and **standalone solos** (`routineId = 0L`), searching up to 366 days ahead and rescheduling via `goAsync()` after each trigger. (Flows do not schedule separate alarms.)
10. **Backup Export/Import (`VelonBackupHelper`):**
    - JSON (`app: "Velon"`, `version: 1`) containing all **13** Room table arrays: `routines`, `workouts`, `rounds`, `exercises`, `soloActivities`, `notes`, `noteDailyLogs`, `quotes`, `flows`, `progressEntries`, `sessionLogs`, `trackedValues`, `trackedValueEntries`. Newer arrays are imported conditionally for full backward compatibility with older backup files.

---

## 6. Reusable UI Components (`ui/components/`)

| Component File | Key Composable(s) | Used On | Purpose |
|---|---|---|---|
| `VelonComponents.kt` | `VelonBrandHeader`, `VelonBottomNavBar`, `VelonCard`, `VelonCircleIconButton` | All primary screens | Shared top brand/streak header, bottom nav bar, tonal/seasonal translucent card wrapper, 48dp icon button |
| `VelonBackdrop.kt` | `VelonAmbientBackdrop`, `velonScreenBackgroundColor`, `isSeasonalTheme` | App root & screens | Calm monochrome tonal backdrop and subtle live drifting particles for the 4 seasonal themes |
| `StylizedTimerRing.kt` | `StylizedTimerRing`, `TimerAmbientGlow` | Active Workout Player | Ambient phase aura, rotating dashed orbital ring, 36 dial ticks, expanding pulse halo, glowing progress arc + leading dot, animated countdown digits |
| `TrackYourValuesSection.kt` | `TrackYourValuesCard` | Progress Tracker | Custom numeric value CRUD, freeform-date entry logging, Canvas trend chart, expandable entry history |
| `DailyConstraintsSection.kt` | `DailyConstraintsCard` | Home, Routine Details | Daily counter stepper, tri-state Yes/No pills, tap-to-edit daily note dialog (backed by `routine_note_daily_logs`) |
| `BuilderSoloCard.kt` | `BuilderSoloCard` | Builder (`Solo Activities` tab) | Card for standalone & assigned solo activities with play, log, assign-routine picker, edit, and delete |
| `UpNextHeroCard.kt` | `UpNextHeroCard` | Home | Hero card for next scheduled Flow, Workout, or Solo Activity |
| `FlowEditorDialog.kt` | `FlowEditorDialog`, `FlowSequenceStrip` | Routine Setup, Home, Routine Details | Create/edit ordered Workout Flows and display compact flow sequence strips |
| `VelonPickers.kt` | `VelonTimePickerDialog`, `VelonDatePickerDialog` | Routine Setup, Add Exercise (Solo), Progress, Track Your Values | Reusable 24h time picker and ISO date picker (with optional `minDateIso`) |
| `SoloMusicPromptDialog.kt` | `SoloMusicPromptDialog` | Home, Routine Details, Builder | Prompt to launch a solo activity with or without attached local audio + loop toggle |
| `MotivationQuoteCard.kt` | `MotivationQuoteCard` | Home, Routine Details | Clickable daily/pinned quote card linking to `quotes` |

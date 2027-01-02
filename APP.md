# Velon — Functional Specification & Architecture Reference

> **Purpose:** This document is the single source of truth for **Velon** (a local-first Android structured workout, routine, and flow tracker). It documents the **current version** of the app—every screen, its UI components, dialogs, state & data flows, user actions, navigation routes, Room **v9** database schema, DataStore preferences, business rules, and strict separation between **generalized app features** and **illustrative examples**.

---

## 0. CRITICAL FOR UI BUILDERS: Examples vs. Generalized App Contract

Read this section **first** before designing, generating, or rebuilding any screen or component.

| Rule | Meaning |
|---|---|
| **Clean slate by default (with built-in starter library)** | First launch seeds **zero** sample routines, flows, daily constraints, progress entries, tracked values, or session logs. It seeds only the **4 built-in motivation quotes**, **4 default standalone workouts** (`Full Body Activation`, `Full Body Strength`, `Isometric Holds`, `Cool Down`), and **1 default standalone solo activity** (`LISS Cardio`, 40 min, Tue/Thu/Sat). |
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
- Quick-preset buttons inside `AddExerciseScreen` (`QUICK_PRESETS`) that only pre-fill form inputs when explicitly tapped by the user.

> **Litmus test:** If a user opens the app for the first time (or after **Clean slate**) and builds a brand-new workout containing only *"Kettlebell Swings"* and *"Dead Hang"*, the words *"Push-up"* or *"Plank"* must **never** appear anywhere outside input placeholder text or opt-in creation presets.

---

## 1. Current Version Snapshot & App Overview

**Velon** (*Spanish velón*, a steady candle or oil lamp, rooted in Latin *vigilāre*, "to keep watch") lets users:
- Organize training into **Routines** (active routines + archived completed routines in a **Treasure Vault**). Routines configured with a **future start date** (`startDateIso > todayIso`) are excluded from Today's checklist and constraints until that date arrives, and previewed cleanly on Home's **Next** card and Routine Details.
- Build **Workouts** composed of nested **Rounds** (with icon-based delete) and **Exercises** (**timed** intervals or **rep-based** sets), with workout-level loops, round-level loops, breaks, and **4 Tags**: `Warm Up`, `Main`, `Cool Down`, `Endurance`.
- Chain multiple workouts in a routine into ordered **Workout Flows** with a configurable inter-workout break (`breakBetweenWorkoutsSec`) that auto-transitions sequentially.
- Create and **edit** **Solo Activities** (e.g., walks, runs, cycling, mobility) that can be **Standalone** (`routineId = 0L`) **or** assigned to an active routine (including choosing existing solos from **Routine Setup**), scheduled on weekdays (`Mon`–`Sun`) with per-item reminder times and optional **local device audio playlists**.
- Track daily **Routine Notes & Constraints** (**counter**, tri-state **Yes/No**, or **daily text note**), logged **per day** (`yyyy-MM-dd`) with real 7-day adherence computed strictly from `counter` and `yesno` constraints.
- Track freeform custom numeric metrics in **My trackers** (any name, optional unit, integer or decimal number, loggable on **any** date with no strict daily/weekly interval, optional note) with interactive trend charts.
- Run workouts in a stylized **Active Workout Player** featuring a 5-second **`Get Ready`** prepare countdown (hiding the exercise name from the main headline), ambient phase glow, chronograph-style animated timer ring, sound cues, keep-screen-awake, and portrait/landscape layouts.
- Monitor **Today's Progress**, **Today's Constraints**, equal-height **Weekly Goal** (counting only `Main` workouts and manual adjustments) and **Active Time** cards, **My trackers**, dynamic **Exercise Progression** charts, **Streak**, and **7-Day Constraint Adherence**.
- Use a persistent **Focus** tab with both **Stopwatch** (laps & split analytics) and **Countdown Timer** (custom duration, `+1m` quick-add, optional local audio playlists with **Loop** / **Play once**, completion cue, save-to-log).
- Manage **Motivation Quotes** (Shuffle or Pinned mode, enlarged quote cards, full CRUD) with **4 built-in quotes** preserved on fresh install, Reset, and Clean slate.
- Switch **Calm** appearance between **Light** *(default)* and **Dark** mode in **Settings** (with instant cold-start theme restore via `velon_startup_prefs` and no light-to-dark flash), plus read the **About the name** origin card for *Velon*.
- Export and import full JSON backups (covering all **13 Room tables**, validated in memory with a 10 MB safety limit on `Dispatchers.IO`), use **Reset Progress** to wipe logs/stats while keeping routines & workouts, or wipe everything to a **Clean slate** (preserving/re-seeding the 4 built-in quotes).

### System Capabilities, Persistence & Codebase Footprint
- **Codebase:** **43 Kotlin files** under `app/src/main/java/com/example`: `MainActivity.kt` (1), `audio/` (2: `SoloAudioController.kt`, `SoundCueHelper.kt`), `data/` (6), `domain/` (1: `WorkoutPlanning.kt`), `reminders/` (1), `ui/VelonViewModel.kt` (1), `ui/components/` (12), `ui/screens/` (14: 13 screens + `FocusTimerContent.kt`), `ui/theme/` (4), and `util/` (1: `VelonDateUtils.kt`). Plus **3** unit test files under `app/src/test/java/com/example/` (`ExampleUnitTest.kt`, `ExampleRobolectricTest.kt`, `VelonLogicTest.kt`). Bundled fonts in `res/font/`: `figtree.ttf` and `tinos.ttf`.
- **Local persistence:** Room SQLite (`velon.db`, **schema v9**, **13 tables**, migrations `1→9`) + Jetpack DataStore (`velon_prefs`) + fast synchronous launch theme cache (`velon_startup_prefs`). Explicit cloud/device backup rules live in `res/xml/data_extraction_rules.xml`. No cloud backend or accounts.
- **Reminders:** `AlarmManager` (`RTC_WAKEUP`) + `BroadcastReceiver` (`ReminderReceiver`, `exported="false"`) + notification channel (`velon_reminders`). Supports active routines' workouts and both routine-assigned and standalone solo activities, with strict `VelonDateUtils` parsing and guarded alarm calls. (Flows derive schedules from their member workouts and do not schedule separate alarms.)
- **Permissions:** `POST_NOTIFICATIONS` (runtime permission on Android 13+).
- **Local audio access:** Android Storage Access Framework (`ActivityResultContracts.OpenMultipleDocuments()` with `audio/*`) with persisted URI read permissions where supported. Zero broad storage permissions. Playback uses `prepareAsync()`, a `playbackGeneration` guard, and a lowercase local URI scheme allowlist (`content`, `file`, `android.resource`).
- **Backup I/O:** JSON export/import via document picker (`VelonBackupHelper`, returning `sealed interface BackupImportResult`, enforcing `MAX_BACKUP_BYTES = 10 MB`, running on `Dispatchers.IO`, validating fully before atomic `runInTransaction` restore, reconciling solo daily flags, and syncing `STREAK_DAYS`).
- **CLI / ZIP-to-APK Setup:** Includes `gradlew.bat`, `build-apk.sh`, `build-apk.ps1`, `.github/workflows/build-apk.yml`, and CLI-focused instructions in `README.md`.
- **Screen control:** Edge-to-edge `WindowInsets` handling (matching `themes.xml` / `values-night/themes.xml` window backgrounds and dynamic light/dark system bar icons) and optional `FLAG_KEEP_SCREEN_ON` during active Workout, Solo, and Focus playback.

---

## 2. Navigation Map & Screen Inventory

Velon has **14 active routes** wired into Navigation Compose (`NavHost` in `MainActivity.kt`), starting at `routine` (Home). The **4-tab** bottom navigation bar (**Home**, **Builder**, **Focus**, **Progress**) appears on top-level routes and `routine_details`. **Settings** is opened from the gear icon button next to the streak pill on Home (and from `Progress → View vault`). Global toast feedback is rendered via `SnackbarHost` fed by `vm.toastMessage`.

| # | Screen Name | Route | Bottom Bar | Primary Role |
|---|---|---|---|---|
| 1 | **Home** | `routine` | Yes (`Home`) | Daily hub: date, streak pill, greeting, Settings gear, quote, **Next** card, **Today** progress & timeline, Today's Constraints, Routines, Quick create |
| 2 | **Routine Details** | `routine_details` | Yes (`Home`) | Routine switcher, weekday schedule view, future-start preview banner, day's flows/workouts/solos, Daily Notes & Constraints |
| 3 | **Routine Setup** | `routine_setup` | No | Edit routine metadata, start/end dates, assigned workouts, Workout Flows (with break duration), existing & new solo activities, daily constraint definitions, delete routine |
| 4 | **Motivation Quotes** | `quotes` | No | Manage quotes library (enlarged quote cards), Shuffle vs. Pinned mode, full CRUD |
| 5 | **Builder Library** | `builder` | Yes (`Builder`) | Top segmented tabs synced with swipeable `HorizontalPager`: **Workouts** \| **Solo Activities** |
| 6 | **Workout Builder (Editor)** | `builder_edit` | No | Edit workout title, description, tag (`WORKOUT_TAGS`), workout loop count, rounds (with delete icon), exercises, and ordering |
| 7 | **Add Exercise / Solo Activity** | `add_exercise/{mode}` | No | Creation screen for Timed exercise, Rep-based exercise, or Solo activity (`mode`: `timed`, `reps`, `solo`) |
| 8 | **Edit Solo Activity** | `edit_solo/{soloId}` | No | Reuses `AddExerciseScreen` in edit mode for an existing solo activity (name, duration, routine, days, reminder, music) |
| 9 | **Active Workout Player** | `player` | No | Stylized real-time player for single workouts and multi-workout Flows |
| 10 | **Solo Activity Player** | `solo_player/{playMusic}/{loopMusic}` | No | Solo session timer with optional local audio playlist controls |
| 11 | **Workout / Flow Complete Summary** | `summary` | No | Post-session completion summary with duration, loops/workouts, reps, tag/goal status, and dynamic highlights |
| 12 | **Focus (Stopwatch & Timer)** | `focus` | Yes (`Focus`) | Background-safe centisecond stopwatch with laps **and** countdown timer with optional local audio playlists |
| 13 | **Progress Tracker** | `progress` | Yes (`Progress`) | Equal-height Weekly Goal & Active Time cards, **My trackers**, dynamic exercise charts, solo adherence, 7-day constraint adherence, routine milestone & archive |
| 14 | **Settings** | `settings` | No | **About the name** ("Velon") card, Calm **Light / Dark** toggle, playback toggles, Treasure Vault, JSON backup/import, **Reset Progress**, and **Clean slate** |

### Bottom Navigation Behavior
- Tabs (`VelonTab`): `Home` (`routine`), `Builder` (`builder`), `Focus` (`focus`), `Progress` (`progress`).
- Tab switching uses `popUpTo(VelonTab.Routine.route) { saveState = true }`, `launchSingleTop = true`, and `restoreState = true`.
- Bottom bar shown on: `routine`, `routine_details`, `builder`, `focus`, `progress`. Hidden on `settings` and all editor, creation, player, summary, and quotes screens.

---

## 3. Screen-by-Screen Breakdown

---

### Screen 1: Home (`routine`)
- **File / Shell:** `ui/screens/HomeScreen.kt` · Bottom bar: **Visible (`Home` tab)** · Root start destination (system Back exits app).
- **UI Components & Dialogs:**
  - Inline Calm greeting header (NOT `VelonBrandHeader`): formatted date (`EEE, MMM d`), streak pill (`Icons.Outlined.LocalFireDepartment` + `{streakDays}d`), time-of-day greeting, and `VelonCircleIconButton` (Settings gear, `home_settings_btn`).
  - `MotivationQuoteCard` (flat card, `minHeight = 120.dp`, regular italic **Tinos** serif `26.sp` / `36.sp`, `1.dp` subtle lavender border, top-left inset quote badge, sage hairline rule, bottom-right watermark).
  - **Next** section (`home_next_section`): `UpNextHeroCard` (for next unfinished Flow, Workout, or Solo today), `FutureRoutineStartCard` (private composable for future-start routines), rest-day card, or empty-routine prompt. *(No redundant `"Upcoming routine"` section.)*
  - **Today** section (`home_today_section`): progress count (`Today, X of Y done`), remaining/`All done` pill, rounded progress bar, and compact vertical timeline (`TimelineRow` private composable with `TimelineItemState`: `DONE`, `NEXT`, `UPCOMING`).
  - `DailyConstraintsCard` (`home_daily_constraints`) when the active non-future routine has notes/constraints.
  - **Routines** section (`home_routines_section`): active routine cards with `Active` / `Starts MMM d` badge, active weekday summary, and workout/solo counts.
  - **Quick create** section (`home_create_actions`): 3 equal `HomeCreateTileButton` tiles (**Routine**, **Workout**, **Solo**).
  - Dialog: `SoloMusicPromptDialog` (when launching a solo activity that has saved local audio tracks).
- **State & Data Flows:**
  - **Reads:** `VelonUiState` — `activeRoutines`, `currentRoutine`, `workouts`, `workoutFlows`, `rounds`, `exercises`, `soloActivities`, `routineNotes`, `noteDailyLogs` (today's `dateIso`), `sessionLogs`, `quotes`, `prefs` (`streakDays`, `quoteMode`, `activeQuoteId`), plus `estimateWorkoutMinutes`.
  - **Computed:** `upcomingNextDaySession` searches up to **366 days** ahead, respects optional `endDateEnabled`/`endDateIso`, preserves `WorkoutFlowEntity` items, scopes solos to `activeRoutine.id` when `isFutureRoutineStart`, and keys `remember` on `todayStartMs` and `isFutureRoutineStart`.
  - **Writes via `VelonViewModel`:** `selectRoutine`, `createRoutineAndOpen`, `createWorkout`, `setTargetAddRound(null)` + `setTargetSoloRoutine(0L)`, `openWorkoutPlayer`, `startFlowPlayer`, `updateSoloActivity` (persisting `loopMusic`) + `openSoloPlayer`, `toggleSoloLogged`, `markWorkoutDoneToday` (logs `SessionLogEntity`, updates weekly goal if `Main`, adds active minutes, records `progress_entries`), `updateNoteCounter`, `updateNoteYesNo`, `updateNoteDailyText`.
- **User Actions & Navigation:**
  - Tap Settings gear → `settings`.
  - Tap quote card → `quotes`.
  - Tap `Full routine` link or any routine card → `selectRoutine` → `routine_details`.
  - Tap `+ New routine` or Quick create **Routine** → `createRoutineAndOpen("New Routine")` → `routine_setup`.
  - Tap Quick create **Workout** → `createWorkout("New Circuit", routineId = 0L)` → `builder_edit`.
  - Tap Quick create **Solo** → sets `targetAddRoundId = null`, `targetSoloRoutineId = 0L` → `add_exercise/solo`.
  - Play Flow / Workout on **Next** or timeline → `player`.
  - **Mark done** on Up Next workout → `markWorkoutDoneToday`.
  - Play Solo → opens `SoloMusicPromptDialog` (if tracks exist) or directly → `solo_player/{playMusic}/{loopMusic}`.
  - Toggle Solo done / Log → `toggleSoloLogged`.
  - Adjust daily counter (`−`/`+`), tap tri-state `Yes/No`, or edit daily text note → writes today's `routine_note_daily_logs` row.
- **Empty, Edge & Special States:**
  - When `activeRoutine == null && todayTotalCount == 0`, renders **`home_empty_start`** (`"Today"` + `"Start from scratch"` card with prompts to create a routine or build a workout).
  - When `activeRoutine.isFutureStart(todayIso)`, the routine is **excluded** from **Today** and **Today's Constraints**; its first scheduled session is previewed inside **Next** via `FutureRoutineStartCard` (showing duration, reminder time, rounds/loop, `Starts MMM d`, and `View routine`).
  - On rest days or when all today's items are finished, **Next** shows the next upcoming session day (`Rest day · Next {day}` / `All done for today`) with optional early play, while **Today** shows completion status or an honest empty state (`Nothing scheduled today`, `Rest day today`, or `No progress logged today`).

---

### Screen 2: Routine Details (`routine_details`)
- **File / Shell:** `ui/screens/RoutineDetailsScreen.kt` · Bottom bar: **Visible (`Home` tab)** · `BackHandler(onBack = onBack)`.
- **UI Components & Dialogs:**
  - Header with `VelonCircleIconButton` (Back & Edit routine).
  - Horizontal active routine switcher chips.
  - 7-day weekday circle selector (`Mon`–`Sun`).
  - Future-start preview banner (`routine_details_future_banner`) shown below weekday tabs when `startDateIso > todayIso`.
  - `MotivationQuoteCard`.
  - Hero card with `FlowSequenceStrip` for scheduled Workout Flows.
  - `VelonCard` items for scheduled Workouts, Solo Activities, empty day state, and (when future-start) a read-only preview card replacing active Daily Notes logging.
  - `DailyConstraintsCard` (interactive for active started routines only).
  - Dialog: `SoloMusicPromptDialog`.
- **State & Data Flows:**
  - **Reads:** `currentRoutine`, `activeRoutines`, `selectedDay` (defaults to `todayWeekdayShort()`), `workouts`, `workoutFlows`, `soloActivities`, `routineNotes`, `noteDailyLogs`, `quotes`, `estimateWorkoutMinutes`.
  - **Writes via `VelonViewModel`:** `selectRoutine`, `selectDay`, `createRoutineAndOpen`, `openWorkoutPlayer`, `startFlowPlayer`, `openWorkoutBuilder`, `updateSoloActivity` (persists `loopMusic`) + `openSoloPlayer`, `toggleSoloLogged`, `markWorkoutDoneToday`, `updateNoteCounter`, `updateNoteYesNo`, `updateNoteDailyText`.
- **User Actions & Navigation:**
  - Back → pops to `routine`.
  - Edit routine button → `routine_setup`.
  - Switch routine chip or weekday circle (`Mon`–`Sun`) → filters displayed Flows, Workouts, and Solos for that day.
  - Play Flow / Workout → `player`.
  - Tap/edit Workout → `openWorkoutBuilder` → `builder_edit`.
  - Mark Workout done today → `markWorkoutDoneToday`.
  - Play Solo → `SoloMusicPromptDialog` (if audio tracks attached) or `solo_player/{playMusic}/{loopMusic}`.
  - Log/toggle Solo → `toggleSoloLogged`.
  - Tap quote card → `quotes`.
  - Tap Edit notes link on `DailyConstraintsCard` → `routine_setup`.
  - Interact with daily counters, Yes/No pills, or daily text note (when routine has started) → updates today's `routine_note_daily_logs`.
- **Empty, Edge & Special States:**
  - Future-start routines display `routine_details_future_banner` with start date and swap interactive `DailyConstraintsCard` for a preview card explaining when daily tracking begins.
  - Days with no scheduled Flows, Workouts, or Solos render a calm rest-day empty card.

---

### Screen 3: Routine Setup (`routine_setup`)
- **File / Shell:** `ui/screens/RoutineSetupScreen.kt` · Bottom bar: **Hidden** · `BackHandler(onBack = onBack)`.
- **UI Components & Dialogs:**
  - Header with `VelonCircleIconButton` (Back) and Delete Routine icon button.
  - `VelonCard` sections:
    1. Routine metadata (name, Start Date, End Date toggle + Target End Date).
    2. **Assigned Workouts** (drag-to-reorder via `routineSortOrder`, inline weekday chips, reminder time button, tag selector `WORKOUT_TAGS`, unassign, create new).
    3. **Auto-Play Flows** (ordered sequences rendered with `FlowSequenceStrip`, edit/delete, `+ Create Flow`).
    4. **Assign Existing Workout** picker section.
    5. **Solo Activities** (routine-assigned solos with full-width, evenly spaced equal-width weekday cards, unassign/edit, plus **Assign Existing Solo** section).
    6. **Daily Notes & Constraints** definitions (`counter`, `yesno`, `text`) with today's live preview status.
  - Sticky bottom action bar (`Add solo activity`, `Save routine`).
  - Dialogs:
    - `VelonDatePickerDialog` (Start Date picker).
    - `VelonDatePickerDialog` (End Date picker with `minDateIso = startDateIso`).
    - `VelonTimePickerDialog` (workout reminder time).
    - `FlowEditorDialog` (create/edit ordered Workout Flow + `breakBetweenWorkoutsSec` `0..600s`, presets & stepper).
    - `AlertDialog`: **Edit constraint**.
    - `AlertDialog`: **Delete constraint?**.
    - `AlertDialog`: **Delete routine?**.
    - `AlertDialog`: **Delete Flow?**.
- **State & Data Flows:**
  - **Reads:** `currentRoutine`, `workouts`, `workoutFlows`, `soloActivities`, `routineNotes`, `noteDailyLogs`, `estimateWorkoutMinutes`.
  - **Writes via `VelonViewModel`:** `saveRoutine`, `deleteRoutine` (unassigns workouts & solos to `routineId = 0L`, deletes owned notes/daily logs/flows, reschedules alarms), `createWorkout` (assigned to routine), `assignWorkoutToRoutine` (`routineId` or `0L`), `updateWorkoutScheduleAndTag`, `reorderRoutineWorkouts`, `saveWorkoutFlow`, `deleteWorkoutFlow`, `assignSoloToRoutine`, `setTargetAddRound(null)` + `setTargetSoloRoutine(currentRoutine.id)`, `addRoutineNote`, `updateRoutineNote`, `deleteRoutineNote`.
- **User Actions & Navigation:**
  - Back or **Save routine** → saves changes and pops back (to `routine_details` or `routine`).
  - Delete routine → confirmation dialog → deletes routine and clears back stack to `routine`.
  - Edit routine name, start date, end date toggle, target end date (`>= startDateIso`).
  - Drag to reorder assigned workouts, toggle weekdays, pick reminder time, change workout tag (`Warm Up` / `Main` / `Cool Down` / `Endurance`), unassign workout (`routineId = 0L`), or assign existing unassigned/other workout.
  - Create new workout in routine → `createWorkout` → `builder_edit`.
  - Create/edit/delete Workout Flow (ordered workouts + break between workouts `0..600s`, default `30s`).
  - Assign existing solo (from Standalone or another routine) or unassign solo (`routineId = 0L`).
  - **Add solo activity** → sets `targetSoloRoutineId = currentRoutine.id` → `add_exercise/solo`.
  - Add, edit, or delete daily constraint definitions (`counter` target `1..30`, `yesno`, or `text`).
- **Empty, Edge & Special States:**
  - Empty sections for Workouts, Flows, Solos, and Constraints show concise prompts to create or assign items.
  - Setting `startDateIso` in the future immediately makes `RoutineEntity.isFutureStart(todayIso)` return `true` across Home and Routine Details and defers reminder alarms until `startDateIso`.

---

### Screen 4: Motivation Quotes (`quotes`)
- **File / Shell:** `ui/screens/MotivationQuotesScreen.kt` · Bottom bar: **Hidden** · `BackHandler(onBack = onBack)`.
- **UI Components & Dialogs:**
  - Header with `VelonCircleIconButton` (Back).
  - `VelonSegmentedControl` switching between **Shuffle** and **Pinned** mode.
  - `VelonCard` add/edit quote composer form.
  - List of flat bordered quote cards rendered in regular italic **Tinos** serif (`20.sp` / `30.sp` line height via `VelonTokens.textRoles.quoteCard`), each with pin, edit, and delete controls.
- **State & Data Flows:**
  - **Reads:** `quotes`, `prefs.quoteMode`, `prefs.activeQuoteId`.
  - **Writes via `VelonViewModel`:** `setQuoteMode`, `pinQuote`, `addCustomQuote` (automatically pins newly added quote), `updateQuote`, `deleteQuote` (falls back to first remaining quote if active quote is deleted).
- **User Actions & Navigation:**
  - Back → pops back to `routine` or `routine_details`.
  - Toggle **Shuffle** / **Pinned** mode.
  - Add a new custom quote (pinned automatically on save).
  - Pin any quote as active, edit quote text inline in form, or delete a quote.
- **Empty, Edge & Special States:**
  - Starts with the **4 built-in quotes** seeded on first launch (and preserved on Reset / Clean slate).
  - Deleting the last quote gracefully keeps the card state empty without crashing.

---

### Screen 5: Builder Library (`builder`)
- **File / Shell:** `ui/screens/WorkoutsListScreen.kt` · Bottom bar: **Visible (`Builder` tab)** · Root tab destination.
- **UI Components & Dialogs:**
  - `VelonBrandHeader` (app mark, wordmark, streak pill).
  - Top `VelonSegmentedControl` (**Workouts** \| **Solo Activities**) synchronized with a 2-page `HorizontalPager`.
  - Independent `LazyColumn` scroll states for each tab.
  - **Workouts tab:** Draggable `VelonCard` rows (tag badge, title, rounds/loops/estimated minutes, Play button, circular pencil Edit icon button with `48.dp` touch target, Delete button).
  - **Solo Activities tab:** `BuilderSoloCard` list showing all solo activities (Standalone `routineId = 0L` and routine-assigned).
  - Dialogs:
    - `AlertDialog`: **Delete Workout?**.
    - `AlertDialog`: **Delete Solo Activity?**.
    - `SoloRoutineAssignDialog` (defined in `BuilderSoloCard.kt`, moves solo between Standalone and any active routine).
    - `SoloMusicPromptDialog` (when launching a solo activity that has saved audio tracks).
- **State & Data Flows:**
  - **Reads:** `workouts`, `rounds`, `exercises`, `soloActivities`, `activeRoutines`, `prefs.streakDays`, `estimateWorkoutMinutes`.
  - **Writes via `VelonViewModel`:** `createWorkout` (`routineId = 0L`), `openWorkoutBuilder`, `openWorkoutPlayer`, `reorderWorkouts`, `deleteWorkout` (cascades rounds/exercises, removes from flows, reschedules alarms), `setTargetAddRound(null)` + `setTargetSoloRoutine(0L)`, `updateSoloActivity` (persists `loopMusic`) + `openSoloPlayer`, `toggleSoloLogged`, `assignSoloToRoutine`, `deleteSoloActivity` (reschedules alarms).
- **User Actions & Navigation:**
  - Swipe left/right or tap top segment to switch between **Workouts** and **Solo Activities**.
  - **Workouts:** Create new workout → `builder_edit`; long-press drag to reorder (`HorizontalPager` scroll disabled during drag); Play → `player`; Edit → `builder_edit`; Delete → confirmation dialog.
  - **Solo Activities:** Create new solo → `add_exercise/solo`; tap card → `edit_solo/{soloId}`; Play → `SoloMusicPromptDialog` or `solo_player/{playMusic}/{loopMusic}`; toggle logged/done → `toggleSoloLogged`; assign routine → `SoloRoutineAssignDialog`; Delete → confirmation dialog.
- **Empty, Edge & Special States:**
  - Workouts tab intentionally omits weekday labels (scheduling belongs to Routines).
  - Empty Workouts or Solo Activities tab displays a clean creation prompt.

---

### Screen 6: Workout Builder / Editor (`builder_edit`)
- **File / Shell:** `ui/screens/WorkoutBuilderScreen.kt` · Bottom bar: **Hidden**.
- **UI Components & Dialogs:**
  - Header with `VelonCircleIconButton` (Back) and Play button.
  - `VelonCard` for workout metadata (Title, Description, Tag selector from `WORKOUT_TAGS`, Workout loop count).
  - Ordered Round cards (`VelonCard`) with loop count, break duration, reorder controls, icon-based Delete Round button, Edit Round button, and nested draggable Exercise rows (timed/reps summary, reorder, edit, delete, **Add Timed**, **Add Reps**).
  - Sticky bottom bar showing live estimated duration & exercise count + **Save workout** button.
  - Dialogs:
    - `AlertDialog`: **Add Round**.
    - `AlertDialog`: **Edit Round** (title, loop count `1..10`, break `0..600s`).
    - `AlertDialog`: **Delete "{round.title}"?**.
    - `AlertDialog`: **Edit Exercise** (name, work/break sec or sets/reps).
- **State & Data Flows:**
  - **Reads:** `currentBuilderWorkout`, `rounds` (filtered by `workoutId`), `exercises`, `estimateWorkoutMinutes`.
  - **Writes via `VelonViewModel`:** `saveWorkout`, `addRound`, `updateRound`, `deleteRound`, `reorderRounds`, `updateExercise`, `deleteExercise`, `reorderExercises`, `setTargetAddRound(roundId)`, `openWorkoutPlayer`, `createWorkout`.
- **User Actions & Navigation:**
  - Back → pops back to previous screen.
  - Play → `openWorkoutPlayer` → `player`.
  - Edit workout title, description, tag (`Warm Up`, `Main`, `Cool Down`, `Endurance`), and workout loop count.
  - Add, edit, reorder, or delete rounds (icon button with confirmation dialog).
  - Reorder, edit, or delete exercises within a round.
  - **Add Timed** / **Add Reps** → sets `targetAddRoundId = roundId` → `add_exercise/timed` or `add_exercise/reps`.
  - **Save workout** → persists changes and pops back.
- **Empty, Edge & Special States:**
  - A workout with zero rounds shows an empty prompt inviting the user to tap **Add Round**; rounds with zero exercises invite adding timed or rep-based exercises.

---

### Screen 7 & 8: Add Exercise / Solo Activity (`add_exercise/{mode}`) & Edit Solo (`edit_solo/{soloId}`)
- **File / Shell:** `ui/screens/AddExerciseScreen.kt` · Bottom bar: **Hidden** · `BackHandler(onBack = onClose)`.
- **Navigation Arguments:**
  - `add_exercise/{mode}`: `mode: String` (`"timed"`, `"reps"`, or `"solo"`).
  - `edit_solo/{soloId}`: `soloId: Long` (reuses `AddExerciseScreen` with `editingSolo` populated and `initialMode = "solo"`).
- **UI Components & Dialogs:**
  - Header with `VelonCircleIconButton` (Back).
  - Mode switcher tabs (`timed`, `reps`, `solo`) — **hidden in edit-solo mode**.
  - Quick presets (`preset_${preset.type}` — `QUICK_PRESETS`: `"Forearm Plank"` timed `60s`/`15s`, `"Bicep Curls"` reps `3×12`/`30s`, `"40-Min Brisk Walk"` solo `40 min`). Only applied on explicit tap.
  - `VelonCard` form tailored by active mode:
    - **Timed:** Name (fallback `"Interval Hold"`), work duration (`>= 5s`), break duration (`>= 0s`).
    - **Reps:** Name (fallback `"Bodyweight Exercise"`), sets (`>= 1`), target reps (`>= 1`), rest between sets (`>= 0s`).
    - **Solo:** Name (fallback `"Brisk Walk"`), duration (`>= 1 min`, coerced `1..300` on edit), Routine assignment chips (`Standalone` `0L` + all active routines), weekday chips (`Mon`–`Sun`), reminder time button, local audio picker (`ActivityResultContracts.OpenMultipleDocuments("audio/*")`) with track list/removal, and **Loop playlist** switch.
  - Dialog: `VelonTimePickerDialog` (solo reminder time).
- **State & Data Flows:**
  - **Reads:** `targetAddRoundId` (falls back to first round of `currentBuilderWorkout` or first round), `targetSoloRoutineId`, `activeRoutines`, and (for edit mode) matching `SoloActivityEntity` from `state.soloActivities`.
  - **Writes via `VelonViewModel`:**
    - `add_exercise/timed` or `reps` → `addExercise(round.id, exName, type, workSec, breakSec, sets, reps)`.
    - `add_exercise/solo` → `addSoloActivity(name, durationMin, daysCsv, musicTracksJson, loopMusic, reminderTime, routineId)`.
    - `edit_solo/{soloId}` → `updateSoloActivity(updatedSolo)`.
    - Audio URIs attempt `takePersistableUriPermission(READ)` where supported.
- **User Actions & Navigation:**
  - Back or Close → pops back without saving.
  - Switch mode tab (create mode only) or tap a quick preset to pre-fill fields.
  - Pick reminder time via `VelonTimePickerDialog`.
  - Attach/remove local audio files and toggle playlist loop.
  - Save / Add → inserts or updates record (rescheduling reminders for solos) and pops back.
- **Empty, Edge & Special States:**
  - In `edit_solo/{soloId}`, if `soloId` no longer exists in `state.soloActivities`, nothing is rendered rather than crashing.
  - Blank names gracefully fall back to generic defaults on creation (`"Interval Hold"`, `"Bodyweight Exercise"`, `"Brisk Walk"`) or retain the existing name on edit.

---

### Screen 9: Active Workout Player (`player`)
- **File / Shell:** `ui/screens/ActivePlayerScreen.kt` · Bottom bar: **Hidden** · `BackHandler(onBack = onExit)`.
- **UI Components & Dialogs:**
  - Adaptive **portrait** (scrollable) and **landscape/wide** (4-zone non-scrolling) layouts. In **landscape**, the **Timer**, **Reps**, and **Rotation** icon controls are stacked vertically in a `Column` beside the vertical progress bar.
  - Top bar with `VelonCircleIconButton` (exit), workout/flow label (`{flowName} · {idx+1}/{size}` when in Flow), overall progress bar, and mode switcher (`timed` / `reps`).
  - `TimerAmbientGlow` + `StylizedTimerRing` (ambient aura, sonar pulse, rotating dashed orbital arc, 36 dial ticks, glowing sweep arc + leading bead, breathing phase dot, spring-pop animated countdown digits).
  - Phase states & labels: **`Prepare`** (`5s`, headline **`"Get Ready"`**, hides exercise name until work starts), **`Work`**, **`Break`**, **`Set break`**, **`Round break`**, and **`Workout break`** (for Flow inter-workout transitions).
  - Up Next card (`player_up_next_card`) showing upcoming exercise or next Flow workout, plus Skip prepare / Skip break control.
  - Rep-based controls: `−`/`+` rep stepper (`rep_dec_btn` / `rep_inc_btn`), set chips (`rep_set_$setNum`, 4 per row), and complete step button (`rep_complete_step_btn`).
  - Transport bar: Previous (`player_prev_btn`), Play/Pause (`player_pause_btn`), Next (`player_next_btn`).
- **State & Data Flows:**
  - **Reads:** `currentPlayerWorkout`, `buildPlayerSteps(workout)` (delegated to `WorkoutPlanning`), `rounds`, `exercises`, `activeFlow` (`flowLabel`, `nextFlowWorkoutTitle`, `flowBreakAfterSec`, `skipInitialPrepare`), `prefs.soundCuesEnabled`, `prefs.keepScreenAwakeEnabled`. Keyed via `key(workout.id, activeFlow?.flowId, activeFlow?.currentIndex)` so Flow transitions cleanly reset player state.
  - **Writes / Side Effects:** Keeps screen awake when `keepScreenAwakeEnabled = true`; plays audio cues via `SoundCueHelper` (`SoundCuePlayer`) when `soundCuesEnabled = true`. On completion calls `finishWorkoutSession(workout, roundCount, durationSec, repsLogged, onAdvanceInFlow, onDone)` (logs `SessionLogEntity`, increments weekly goal if `Main`, adds active minutes, records deduplicated `progress_entries` for the workout's actual exercises). On exit calls `exitPlayer()`.
- **User Actions & Navigation:**
  - Back or Exit button → `exitPlayer()` → pops back.
  - Play / Pause timer, jump Previous / Next step, skip prepare or break.
  - Switch between `timed` / `reps` view mode where applicable.
  - Adjust rep count (`−`/`+`), toggle set completion chips, advance rep step.
  - Completing the final step of a standalone workout (or final workout in a Flow) navigates to `summary` with `popUpTo("player") { inclusive = true }`. Completing an earlier workout inside a Flow auto-advances in place (using `flowBreakAfterSec` before the next workout and setting `skipInitialPrepare = true` when break > 0).
- **Empty, Edge & Special States:**
  - Respects `skipInitialPrepare` when transitioning between Flow workouts after a positive inter-workout break so the user is not shown a second `5s` prepare countdown back-to-back.
  - Pause halts countdown immediately without advancing phases.

---

### Screen 10: Solo Activity Player (`solo_player/{playMusic}/{loopMusic}`)
- **File / Shell:** `ui/screens/SoloPlayerScreen.kt` · Bottom bar: **Hidden** · `BackHandler` exits player.
- **Navigation Arguments:** `playMusic: Boolean`, `loopMusic: Boolean`.
- **UI Components & Dialogs:**
  - Header with `VelonCircleIconButton` (Exit), `"Solo activity"` title, and `{durationMin} min · {subtitle}` meta line.
  - `StylizedTimerRing` showing elapsed/remaining solo session time.
  - `VelonCard` for local audio playlist controls: `"Pick songs from phone"` (`OpenMultipleDocuments("audio/*")`), loop toggle, track display, and Previous / Play-Pause / Next transport buttons.
  - Primary CTA button **`Finish & log activity`** (`solo_finish_log_btn`).
- **State & Data Flows:**
  - **Reads:** `currentActiveSolo`, `playMusic`, `loopMusic`, `prefs.keepScreenAwakeEnabled`.
  - **Writes / Side Effects:** Manages local `MediaPlayer` playback via `SoloAudioController` (`prepareAsync()`, `playbackGeneration` guard, lowercase local URI scheme allowlist `content`/`file`/`android.resource`, graceful error feedback and safe release on dispose/finish/error). Keeps screen awake when `keepScreenAwakeEnabled = true`.
  - **Writes via `VelonViewModel`:** `updateSoloActivity` (persists newly added tracks or toggled `loopMusic`), `completeSoloSession(solo, elapsedSec)` (sets `isCompletedToday = true`, increments `loggedCount`, inserts non-goal `SessionLogEntity(workoutId = 0L, countedForGoal = false)`, adds active minutes).
- **User Actions & Navigation:**
  - Back or Exit → releases `MediaPlayer` and pops back without logging.
  - Play / Pause session timer.
  - Add local audio tracks, toggle **Loop**, or skip tracks / toggle music playback.
  - Tap **Finish & log activity** → calls `completeSoloSession`, releases `MediaPlayer`, and pops back.
- **Empty, Edge & Special States:**
  - If `currentActiveSolo` is null, no player content is rendered.
  - If a previously picked URI is revoked or missing, displays graceful error feedback rather than crashing.

---

### Screen 11: Workout / Flow Complete Summary (`summary`)
- **File / Shell:** `ui/screens/WorkoutCompleteScreen.kt` · Bottom bar: **Hidden** · `BackHandler(onBack = onBackToRoutine)`.
- **UI Components & Dialogs:**
  - Gradient hero card (`velonHeroSurface`): trophy icon, `"Flow complete"` / `"Session complete"` eyebrow, hero duration (`formatTimeMmSs`), workout/flow title, completion subtitle (rounds/workouts × loops), and goal-status pill (`Counted toward weekly goal` / `Not counted toward weekly goal`).
  - 3-column stat tile row (`SummaryStatTile`): **Duration**, **Workouts** (for Flow) or **Loops**, and **Reps**.
  - `VelonCard` breakdown (`"Flow breakdown"` / `"Completed"` for Flows, or `"Session highlights"` / `"New bests"` for single workouts) listing dynamic `(name, metric)` highlight rows from `summary.highlights`.
  - Bottom actions: **`View progress`** (`summary_view_progress_btn`) and **`Back to home`** (`summary_back_routine_btn`).
- **State & Data Flows:**
  - **Reads:** `state.lastSessionSummary` (`LastSessionSummary`: `workoutTitle`, `workoutTag`, `roundsCount`, `loopsCompleted`, `totalLoops`, `durationSec`, `repsLogged`, `countedForGoal`, `highlights`).
  - **Writes:** None (session persistence already completed when leaving `player`).
- **User Actions & Navigation:**
  - **View progress** → navigates to `progress` (`popUpTo(VelonTab.Routine.route) { saveState = true }`).
  - **Back to home** or system Back → navigates to `routine` (`popUpTo(VelonTab.Routine.route) { inclusive = true }`).
- **Empty, Edge & Special States:**
  - If `state.lastSessionSummary` is null, falls back cleanly to a neutral `"Session Complete"` placeholder (`1` round, `1/1` loop, `00:00`).

---

### Screen 12: Focus — Stopwatch & Timer (`focus`)
- **File / Shell:** `ui/screens/FocusStopwatchScreen.kt` + `ui/screens/FocusTimerContent.kt` · Bottom bar: **Visible (`Focus` tab)** · Root tab destination.
- **UI Components & Dialogs:**
  - `VelonBrandHeader` (app mark, wordmark, streak pill).
  - Top `VelonSegmentedControl` toggling between **`Stopwatch`** and **`Timer`**.
  - **Stopwatch mode (`FocusStopwatchScreen.kt`):**
    - `StylizedTimerRing` with 60-tick analog sweep, `MM:SS.cc` / `HH:MM:SS.cc` readout, and live lap delta.
    - Controls: **Reset**, **Start / Pause / Resume**, **Lap**, **Save**.
    - Split analytics (`Fastest`, `Average`, `Slowest`) and newest-first lap list inside `VelonCard`.
  - **Timer mode (`FocusTimerContent.kt`):**
    - `StylizedTimerRing` countdown readout (`MM:SS` or `H:MM:SS`).
    - Preset chips (`FOCUS_TIMER_PRESETS`: `45s`, `1m`, `5m`, `7m`, `15m`, `25m`, `40m`) + **Custom** chip (`timer_preset_custom`).
    - Controls: **Reset**, **Start / Pause / Resume**, **`+1m`**, **Save**.
    - Local audio playlist `VelonCard` (pick songs via `OpenMultipleDocuments("audio/*")`, remove track, clear list, **Loop** / **Play once** toggle, Prev / Play-Pause / Next).
  - Dialog: Custom duration `AlertDialog` (`timer_input_hours` `0..23`, `timer_input_minutes`, `timer_input_seconds`, `timer_dialog_confirm_btn`).
- **State & Data Flows:**
  - **Reads:** `focusMode`, `focusStopwatch`, `focusTimer`, `focusAudioState`, `prefs` (`streakDays`, `soundCuesEnabled`, `keepScreenAwakeEnabled`, `focusTimerDurationSec`, `focusTimerMusicJson`, `focusTimerLoopMusic`). Both timers use `SystemClock.elapsedRealtime()` inside `VelonViewModel` so elapsed time stays accurate across tab switches and backgrounding.
  - **Writes via `VelonViewModel`:** `setFocusMode`, stopwatch start/pause/lap/reset/`logFocusSession`, timer duration select/`addFocusTimerSeconds(60)`/start/pause/reset/`logFocusTimerSession`, audio playlist update/loop toggle (persisted to DataStore). Both Save actions log a non-goal `SessionLogEntity` with actual elapsed seconds `>= 1`.
- **User Actions & Navigation:**
  - Switch between **Stopwatch** and **Timer** tabs.
  - Stopwatch: Start/Pause/Resume, record Lap, Reset, Save session to logs.
  - Timer: Pick preset or custom duration, add `+1m` while running or paused, Start/Pause/Resume, Reset, manage local audio playlist & loop mode, Save session to logs.
- **Empty, Edge & Special States:**
  - Save is only meaningful when elapsed seconds `>= 1`.
  - Timer completion triggers chime respecting `soundCuesEnabled`.
  - Audio playback gracefully handles revoked/unreadable URIs.

---

### Screen 13: Progress Tracker (`progress`)
- **File / Shell:** `ui/screens/ProgressTrackerScreen.kt` · Bottom bar: **Visible (`Progress` tab)** · Root tab destination.
- **UI Components & Dialogs:**
  - `VelonBrandHeader` (app mark, wordmark, streak pill).
  - Header row with `"Progress"` title and timeframe switcher (`4W`, `3M`, `All`).
  - Equal-height 2-column overview row:
    - **Weekly Goal** card (`weeklySessionsDone / weeklySessionsGoal`, `Main only`, manual `−`/`+` buttons).
    - **Active Time** card (sum of `session_logs` durations filtered by timeframe).
  - **`TrackYourValuesCard`** (`My trackers` — from `TrackYourValuesSection.kt`): create/edit/delete custom metrics, `+ Log` entry on any date, **First → Latest → Change** summary strip, auto-scaled Canvas line trend chart (≥ 2 entries), expandable entry history with delete.
  - Empty state card (`progress_empty_state_card`: `"No progress recorded yet"`, `"Build workout"` and `"New routine"` actions).
  - `"Recent sessions"` list.
  - **`Time progression`** card with selectable exercise pills (`timed_pill_$exName`) and chart.
  - **`Rep progression · Strength`** card with selectable exercise pills (`rep_pill_$exName`), volume, and set×rep goal display.
  - **Solo Activity adherence** card (count/weeklyGoal + total minutes across assigned days).
  - **`Daily constraints`** card showing overall **7-day adherence** percentage.
  - **`Routine milestone`** card (active routine: start label, weeks active, **Enable end date** switch `end_date_toggle`, clickable **Target end date**, **Complete routine** button `complete_routine_btn`, **Moved to Treasure vault** / **View vault** link `view_vault_link`; or `progress_no_routine_milestone_card` when no active routine exists).
  - Dialogs: `VelonDatePickerDialog` (routine target end date + entry date picker inside `TrackYourValuesCard`), plus metric/entry create, edit, and delete `AlertDialog`s inside `TrackYourValuesCard`.
- **State & Data Flows:**
  - **Reads:** `sessionLogs`, `progressEntries`, `soloActivities`, `currentRoutine`, `routineNotes`, `noteDailyLogs` (over `recentDaysIso(7)`), `trackedValues`, `trackedValueEntries`, `prefs` (`weeklySessionsDone`, `weeklySessionsGoal`, `streakDays`).
  - **Writes via `VelonViewModel`:** `adjustWeeklyGoalProgress(delta)`, `createWorkout` / `createRoutineAndOpen` (from empty state CTAs), `addTrackedValue`, `updateTrackedValue`, `deleteTrackedValue`, `addTrackedValueEntry`, `deleteTrackedValueEntry`, `updateRoutineEndDate`, `completeCurrentRoutine` (archives to Treasure Vault).
- **User Actions & Navigation:**
  - Switch timeframe (`4W`, `3M`, `All`).
  - Adjust Weekly Goal manually (`−`/`+`).
  - Create/edit/delete custom trackers, log values on any date, delete individual entries.
  - Switch exercise pills on timed/rep progression cards.
  - Toggle **Enable end date**, pick **Target end date**, or **Complete routine** to archive into Treasure Vault.
  - Tap **View vault** → `settings`.
  - From empty state: **Build workout** → `builder_edit`; **New routine** → `routine_setup`.
- **Empty, Edge & Special States:**
  - Zero hardcoded exercise names anywhere: timed & rep charts appear **only** for exercises recorded in `progress_entries` from real completed or marked-done workouts.
  - `progress_empty_state_card` renders when no logs, progress entries, featured solos, constraints, or custom trackers exist.
  - 7-day constraint adherence excludes `text` daily notes from the percentage calculation.
  - When no active routine exists, renders `progress_no_routine_milestone_card` (`"No active routine"`).

---

### Screen 14: Settings (`settings`)
- **File / Shell:** `ui/screens/SettingsScreen.kt` · Bottom bar: **Hidden**.
- **UI Components & Dialogs:**
  - Header with `VelonCircleIconButton` (Back) and `"Settings"` title.
  - **`About the name`** gradient hero card (`settings_about_name_card`) explaining *Velon* (*Spanish velón*, steady candle/oil lamp, from Latin *vigilāre*).
  - **`Appearance`** `VelonCard`: Calm **Light / Dark** segmented toggle (`isDarkMode`, defaults to Light).
  - **`Player preferences`** `VelonCard`: 3 switches — `Sound & voice cues` (`sound_cues`), `Auto-rotate player` (`auto_rotate`), `Keep screen awake` (`keep_awake`).
  - **`Treasure vault`** `VelonCard`: archived completed routines summary and real total session count (`state.sessionLogs.size`).
  - **`Data`** `VelonCard`:
    - **Backup workouts & progress** (`data_backup_btn` via `ActivityResultContracts.CreateDocument`).
    - **Upload progress** (`data_upload_btn` via `ActivityResultContracts.OpenDocument`).
    - **Reset Progress** (`data_reset_btn`, rendered via reusable `SettingsActionRow`).
    - **Clean slate** (`data_clean_slate_btn`, rendered via reusable `SettingsActionRow`).
  - Dialogs:
    - `AlertDialog`: **Reset Progress?**.
    - `AlertDialog`: **Start with a clean slate?**.
- **State & Data Flows:**
  - **Reads:** `prefs` (`isDarkMode`, `soundCuesEnabled`, `autoRotateEnabled`, `keepScreenAwakeEnabled`), `archivedRoutines`, `sessionLogs`.
  - **Writes via `VelonViewModel` / `VelonBackupHelper`:** `setDarkMode` (updates DataStore + `velon_startup_prefs` cache), `setSoundCues`, `setAutoRotate`, `setKeepAwake`, `exportBackupJson` (file I/O & serialization on `Dispatchers.IO`, writes all 13 Room tables), `importBackupJson` (`BackupImportResult`, 10 MB limit, full in-memory validation before atomic transaction restore, resets stale selection state, reconciles solo daily flags & streak), `resetProgress` (transactional wipe of `session_logs`, `progress_entries`, `routine_note_daily_logs`, `tracked_value_entries`, plus bulk SQL `resetSoloProgress()` / `resetNoteProgress()` and `prefs.resetProgressStats()`—keeps routines, workouts, solos, quotes, and tracker definitions), `cleanSlate` (clears 13 tables, zeroes stats, keeps 4 built-in quotes, cancels/reschedules alarms).
- **User Actions & Navigation:**
  - Back → pops back to `routine` or `progress`.
  - Toggle Calm Light / Dark theme (live update across app & system bar icons).
  - Toggle Sound cues, Auto-rotate player, and Keep screen awake.
  - Export JSON backup via system document creator or import JSON backup via system document picker.
  - **Reset Progress** or **Clean slate** → confirmation dialog → executes action (Clean slate navigates to `routine` clearing the back stack).
- **Empty, Edge & Special States:**
  - Treasure vault displays `0` archived routines / `0` sessions honestly when empty.
  - **Clean slate** preserves/re-seeds the **4 built-in motivation quotes**; **Reset Progress** keeps all routines, workouts, solos, quotes, and tracker definitions untouched.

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

### 4.2 DataStore Preferences (`velon_prefs` / `VelonPreferences`) & Startup Cache (`velon_startup_prefs`)
- `velon_startup_prefs` (`SharedPreferences`, `MODE_PRIVATE`): mirrors `cached_is_dark_mode` for synchronous cold-start reads before DataStore emits its first value.
- `is_dark_mode` (default `false` — Light mode)
- `sound_cues` (`true`), `auto_rotate` (`true`), `keep_awake` (`true`)
- `quote_mode` (`"shuffle"`), `active_quote_id` (`0L`)
- `streak_days` (`0`), `weekly_done` (`0`), `weekly_goal` (`5`), `weekly_minutes` (`0`)
- `focus_timer_duration_sec` (default `420` = 7 min), `focus_timer_music_json` (`"[]"`), `focus_timer_loop_music` (`true`)
- One-time migration/initialization flags: `has_initialized`, `progress_seed_cleanup_v1`, `default_quotes_seeded_v1`, `clean_slate_default_v1`, `default_workouts_seeded_v2`.

### 4.3 In-Memory State Models (`VelonViewModel`)
- **`VelonUiState`:** Eagerly shared (`SharingStarted.Eagerly`) reactive `StateFlow` combining `isSeedReady` (`isLoaded`), all 13 Room tables + `VelonPreferences` + selection state (`selectedRoutineId`, `selectedDay` defaulting to today's weekday via `todayWeekdayShort()`, `activeBuilderWorkoutId`, `activePlayerWorkoutId`, `activeFlow`, `activeSoloId`, `targetAddRoundId`, `targetSoloRoutineId`, `lastSessionSummary`). Effective `streakDays` is always derived from `sessionLogs` (all activity types, deduplicated by calendar day), and each solo's `isCompletedToday` is derived live from today's `sessionLogs` via `isDoneInLogs(...)`.
- **`FocusMode` (`Stopwatch` \| `Timer`), `FocusStopwatchState`, `FocusLap`, `FocusTimerState`, `SoloAudioState`.**
- **`ActiveFlowSession` (includes `breakBetweenWorkoutsSec`), `PlayerStep`, `LastSessionSummary`, `SoloMusicTrack`.**

---

## 5. Core Data Flows & Business Rules

1. **Startup, Cold-Start Splash & Default Seeding:**
   - `MainActivity` reads `readCachedDarkMode()` synchronously, sets the window background & system bars to match, and renders centered `ic_velon_logo` on `VelonAmbientBackdrop` until `state.isLoaded == true` (skipping the initial theme crossfade via `VelonTheme(animateChanges = state.isLoaded)` so there is zero white/empty-data or light-to-dark flash).
   - `seedIfEmpty()` runs once when `has_initialized == false`: seeds the **4 built-in quotes**, **4 ordered default standalone workouts** (**1. `Full Body Activation`** Warm Up, **2. `Full Body Strength`** Main, **3. `Isometric Holds`** Main, **4. `Cool Down`** Cool Down — with last exercise break set to `0s` per round where rounds have inter-round breaks), and **1 default solo activity** (`LISS Cardio`, 40 min, `Tue,Thu,Sat`). Upgrading installs run one-time helpers (`cleanupLegacySeededProgressEntries()`, `removeLegacySeededSampleData()`, `ensureDefaultQuotesPresent()`, and `seedDefaultWorkoutsAndSolo(skipIfExisting = true)`).
   - `repo.reconcileDailySoloFlags()` runs immediately after seeding before `isSeedReady.value = true`.
2. **Clean Slate vs. Reset Progress:**
   - **Clean slate:** Clears all **13** Room tables, zeroes DataStore stats (`streakDays = 0`, `weeklySessionsDone = 0`, `weeklyActiveMinutes = 0`), sets `has_initialized = true`, re-seeds the 4 built-in quotes, cancels/reschedules reminders.
   - **Reset Progress:** Runs in a transaction clearing `session_logs`, `progress_entries`, `routine_note_daily_logs`, and `tracked_value_entries`, executing bulk SQL `resetSoloProgress()` and `resetNoteProgress()`, and clearing `STREAK_DAYS` / `WEEKLY_DONE` / `WEEKLY_MINUTES` via `prefs.resetProgressStats()`. Routines, workouts, rounds, exercises, flows, solo definitions, notes definitions, quotes, and tracker definitions are preserved.
3. **Streak Counting Rule:** `computeStreakDays(logs)` counts **any** logged activity per calendar day (`yyyy-MM-dd`) regardless of tag (`Warm Up`, `Main`, `Cool Down`, `Endurance`, Solo, Focus). Multiple activities on the same day are deduplicated into a single `HashSet` entry so 3 activities on one day add **1** streak day (not 3). Yesterday-only logs keep the streak alive until the day ends; missing both today and yesterday returns `0`.
4. **Solo Daily Completion (Single Source of Truth):** `SessionLogEntity.matchesSoloActivity(soloName, dayStartMs, dayEndMs)` and `SoloActivityEntity.isDoneInLogs(logs, dayStartMs, dayEndMs)` treat `session_logs` (`!isManualEntry && workoutId == 0L && title matches case-insensitively`) as the single source of truth. This powers `hasTodaySoloSessionLog`, `removeTodaySoloSessionLogs`, `reconcileDailySoloFlags()` (on startup and backup restore), and live derivation inside `VelonUiState`. `toggleSoloLogged` checks `hasTodaySoloSessionLog` fresh at tap time so toggling works cleanly across midnight.
5. **Future-Start Routine Rule:** `RoutineEntity.isFutureStart(todayIso)` returns `true` when `startDateIso > todayIso`. Future-start routines are excluded from Home's **Today** section and **Today's Constraints**, labeled `Starts MMM d` on Home and Routine Details, previewed on Home's **Next** card (without any redundant **Upcoming routine** section) using a 366-day routine-scoped lookup, and shown with a schedule-preview banner and preview-only daily check-in card on Routine Details.
6. **Cascades & Atomicity:**
   - **Delete Routine:** Runs inside `runInTransaction`; unassigns its workouts and solo activities to `routineId = 0L` (preserving them as Standalone in Builder); deletes its notes via `deleteNote(n.id)` (also clearing `routine_note_daily_logs` with no orphans) and deletes its workout flows; reschedules reminders.
   - **Delete Workout:** Deletes owned rounds & exercises; removes workout ID from all flows; reschedules reminders.
   - **Delete Note / Constraint:** Deletes all owned `routine_note_daily_logs` (note updates reuse `upsertTodayNoteLog` helper in `VelonViewModel`).
   - **Delete Tracked Value:** Deletes all owned `tracked_value_entries`.
7. **Auto Exercise Progress Recording:** `recordWorkoutExerciseProgress(workout)` deduplicates exercises by `(lowercase name, type)` inside the completed/marked-done workout and inserts only those exercises into `progress_entries`.
8. **Daily Constraint Adherence:** Computed over `recentDaysIso(7)` from `routine_note_daily_logs`. Only `counter` (capped at `dailyTarget`) and `yesno` (`yesNoState == 1`) contribute to the 7-day percentage; `text` daily notes are never penalized.
9. **Weekly Goal vs. Active Time:** Only workouts tagged **`Main`** and manual `+` entries increment `weeklySessionsDone`. Non-`Main` workouts (`Warm Up`, `Cool Down`, `Endurance`), Solo Activities, and Focus sessions still add active minutes (`durationSec / 60`, min `1` min when `durationSec > 0`) with `countedForGoal = false`. *(Note: Weekly Goal counts `Main` sessions, whereas Streak counts any daily activity.)*
10. **Reminders (`VelonReminderScheduler`):** Schedules the single earliest upcoming alarm across active routines' workouts, routine-assigned solos, and standalone solos (`routineId = 0L`), using strict `VelonDateUtils` parsing, pre-grouped routine lookups, guarded `AlarmManager` calls, and rescheduling via `goAsync()` (rethrowing `CancellationException`).
11. **Backup Export/Import (`VelonBackupHelper`):** JSON (`app: "Velon"`, `version: 1`) containing all **13** Room table arrays (including `breakBetweenWorkoutsSec` on `workout_flows`). Returns `BackupImportResult.Success` / `Error`, enforces `MAX_BACKUP_BYTES = 10 MB`, validates the entire payload in memory before touching the DB, commits atomically via `runInTransaction`, executes on `Dispatchers.IO`, resets stale `SelectionState`, reconciles solo daily flags, and syncs `STREAK_DAYS` in DataStore.


---

## 6. Reusable UI Components (`ui/components/`)

| Component File | Key Composable(s) / Helper(s) | Used On | Purpose |
|---|---|---|---|
| `VelonStyles.kt` | `Modifier.velonTopInset`, `velonElevation`, `velonOptionalBorder`, `velonCardSurface`, `velonHeroSurface`, `velonInputColors`, `velonPrimaryButtonColors`, `velonDestructiveButtonColors`, `velonTonalButtonColors`, `velonSwitchColors`, `velonDialogShape`, `velonDialogContainerColor` | All screens & components | Reusable CSS-class-equivalent style helpers consuming `VelonTokens` |
| `VelonComponents.kt` | `VelonBrandHeader`, `VelonBottomNavBar`, `VelonCard`, `VelonCircleIconButton`, `VelonSegmentedControl`, `formatTimeMmSs`, `formatTime12Hour` | `VelonBrandHeader`: Builder, Focus, Progress · `VelonBottomNavBar`: Home, Routine Details, Builder, Focus, Progress · others: All screens | Shared brand header, 4-tab bottom nav, Calm soft-shadow cards, circular icon buttons, uniform-padding segmented pills, time formatting |
| `VelonBackdrop.kt` | `VelonAmbientBackdrop`, `velonScreenBackgroundColor` | App root & screens | Clean Calm solid background layer |
| `StylizedTimerRing.kt` | `StylizedTimerRing`, `TimerAmbientGlow` | Active Workout Player, Solo Player, Focus (Stopwatch & Timer) | Ambient phase aura, rotating dashed orbital ring, dial ticks, expanding pulse halo, glowing progress arc + leading dot, animated digits |
| `TrackYourValuesSection.kt` | `TrackYourValuesCard` | Progress Tracker | Custom numeric metric CRUD (`My trackers`), freeform-date entry logging, Canvas trend chart, expandable entry history |
| `DailyConstraintsSection.kt` | `DailyConstraintsCard` | Home, Routine Details | Daily counter stepper, tri-state Yes/No pills, tap-to-edit daily note dialog (backed by `routine_note_daily_logs`) |
| `BuilderSoloCard.kt` | `BuilderSoloCard`, `SoloRoutineAssignDialog` | Builder (`Solo Activities` tab) | Tap-to-edit card for standalone & assigned solo activities with play, log, assign-routine picker dialog, and delete |
| `UpNextHeroCard.kt` | `UpNextHeroCard` | Home | Hero card for next scheduled Flow, Workout, or Solo Activity |
| `FlowEditorDialog.kt` | `FlowEditorDialog`, `FlowSequenceStrip` | Routine Setup, Routine Details | Create/edit ordered Workout Flows (with inter-workout break) and compact flow sequence strips |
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
| **Root Theme Provider (`:root` / `ThemeProvider`)** | `ui/theme/Theme.kt` | `VelonTheme(isDark, themePair, designSystem, fontFamily, animateChanges)` provides all `CompositionLocal` tokens and exposes them via `VelonTokens`; `animateChanges = state.isLoaded` skips cold-start crossfade while animating manual toggles |
| **Reusable CSS Classes (`.card`, `.hero`, `.btn-primary`, `.input`, `.dialog`)** | `ui/components/VelonStyles.kt` | Composable modifiers and Material 3 color/shape helpers (`velonCardSurface`, `velonHeroSurface`, `velonElevation`, `velonGradientBrush`, `velonInputColors`, `velonPrimaryButtonColors`, `velonDestructiveButtonColors`, `velonTonalButtonColors`, `velonSwitchColors`, `velonDialogShape`, `velonDialogContainerColor`) |

To plug in a future custom theme or theme builder, pass a customized `VelonThemePair`, `VelonDesignSystem`, and/or `FontFamily` into `VelonTheme(...)` in `MainActivity.kt`—shared components and screens update automatically without per-screen edits.

---

## 8. Core Utility, Domain, Audio & Test Modules

| File | Responsibility |
|---|---|
| `util/VelonDateUtils.kt` | Single home for all `SimpleDateFormat` and `Calendar` operations: strict (`isLenient = false`) ISO parsing, `todayBoundsMillis()`, `todayIso()`, `todayWeekdayShort()`, display formatting, `recentDaysIso()`, `isoDaysAgo()`, and `isFutureDate()`. |
| `domain/WorkoutPlanning.kt` | Pure, unit-testable `buildPlayerSteps(...)` and `estimateWorkoutMinutes(...)` using pre-grouped round/exercise lookups. |
| `audio/SoundCueHelper.kt` | Centralized `SoundCuePlayer` and `playOneShot(...)` helper replacing duplicated `ToneGenerator` boilerplate across player/timer screens and ViewModel. |
| `audio/SoloAudioController.kt` | Async `MediaPlayer` controller (`prepareAsync()`, `playbackGeneration` guard, `isPrepared` guard, lowercase local URI scheme allowlist `content`/`file`/`android.resource`, safe error release). |
| `app/src/test/java/com/example/VelonLogicTest.kt` | Pure JVM unit tests covering `computeStreakDays`, `SoloActivityEntity.isDoneInLogs`, `VelonDateUtils` strict ISO validation & `todayBoundsMillis()`, `WorkoutPlanning` step ordering/breaks/estimation, and `RoutineEntity.isFutureStart`. |

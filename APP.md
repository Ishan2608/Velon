# Velon — Functional Specification & Architecture Reference

> **Purpose:** This document defines the complete functional behavior, screen inventory, components, user actions, navigation flows, data models, and core business logic of **Velon** (a structured workout, routine, and flow tracker Android app). It intentionally omits visual design details (colors, typography, themes, layout styling, borders, spacing) so the application can be rebuilt from scratch with a completely new design.

---

## 1. App Overview

**Velon** allows users to:
- Organize training into **Routines** (with active routines and archived completed routines in a **Treasure Vault**).
- Build **Workouts** composed of nested **Rounds** and **Exercises** (either **timed** intervals or **rep-based** sets), with configurable workout-level loops, round-level loops, breaks, and **Tags** (`Main`, `Warm-up`, `Activation`, `Cooldown`, `Relaxed`, `Accessory`).
- Chain multiple workouts in a routine into ordered **Workout Flows** that play sequentially from first to last with automatic transitions.
- Schedule **Workouts**, **Workout Flows**, and **Solo Activities** (e.g., walks, runs, cycling) on weekdays (`Mon`–`Sun`) with per-item reminder times.
- Attach **local device audio playlists** to Solo Activities with optional looping and playback controls.
- Track daily **Routine Notes & Constraints** (daily counters, yes/no habits, or text reminders) and monitor weekly adherence.
- Run workouts in an interactive **Active Workout Player** (with a 5-second prepare countdown, timed countdowns, rep/set tracking, breaks, sound cues, keep-screen-awake, and portrait/landscape layout modes).
- Monitor **Today's Progress**, **Weekly Session Goal** (counting only `Main` workouts or manual increments), **Weekly Active Minutes**, **Streak**, and **Exercise Progression** charts.
- Manage **Motivation Quotes** (shuffle or pinned mode, plus full CRUD).
- Export and import backups as JSON, reset to default sample data, or wipe everything to a clean slate.

### System Capabilities & Permissions
- **Local persistence:** Room SQLite database (`velon.db`, schema v6) + Jetpack DataStore (`velon_prefs`). No backend server or user accounts.
- **Reminders:** `AlarmManager` (`RTC_WAKEUP`) + `BroadcastReceiver` (`ReminderReceiver`, `exported="false"`) + notification channel (`velon_reminders`).
- **Permissions:** `POST_NOTIFICATIONS` (runtime permission on Android 13+ for reminder notifications).
- **Local audio access:** Uses Android Storage Access Framework (`ActivityResultContracts.OpenMultipleDocuments()` with `audio/*`) and persists read URI permissions where supported by the document provider. No broad storage permissions are requested.
- **Backup I/O:** Uses document picker / file sharing for JSON export and import.
- **Screen control:** Optional `FLAG_KEEP_SCREEN_ON` during active Workout and Solo playback; edge-to-edge system bar handling.

---

## 2. Navigation Map & Screen Inventory

Velon has **13 active screens** wired into Navigation Compose (`NavHost`), starting at `routine` (Home). A bottom navigation bar with 5 top-level tabs (**Home**, **Builder**, **Focus**, **Progress**, **Settings**) is displayed only on specific routes.

| # | Screen Name | Route | Bottom Bar | Role |
|---|---|---|---|---|
| 1 | **Home** | `routine` | Yes (Home tab) | Daily hub: streak, quote, Up Next launcher, Today's Progress, routine list, quick-create actions |
| 2 | **Routine Details** | `routine_details` | Yes (nested under Home) | Full routine switcher, weekday schedule view, flows/workouts/solos for a chosen day, daily notes |
| 3 | **Routine Setup** | `routine_setup` | No | Edit routine metadata, start/end dates, manage assigned workouts, build/edit Workout Flows, add solos & notes, delete routine |
| 4 | **Motivation Quotes** | `quotes` | No | Manage quotes library, switch Shuffle vs. Pinned mode, add/edit/delete/pin quotes |
| 5 | **Workouts Library (Builder)** | `builder` | Yes (Builder tab) | Top segmented tabs for **Workouts** and **Solo Activities** (standalone & routine-assigned) |
| 6 | **Workout Builder (Editor)** | `builder_edit` | No | Edit workout title, description, tag, workout loop count, rounds, exercises, and ordering |
| 7 | **Add Exercise / Solo Activity** | `add_exercise/{mode}` | No | Creation screen for Timed exercises, Rep-based exercises, or Solo activities (`mode`: `timed`, `reps`, `solo`) |
| 8 | **Active Workout Player** | `player` | No | Interactive playback engine for single workouts and multi-workout Flows |
| 9 | **Solo Activity Player** | `solo_player/{playMusic}/{loopMusic}` | No | Elapsed/countdown solo session timer with optional local music playlist controls |
| 10 | **Workout / Flow Complete Summary** | `summary` | No | Post-session completion summary with duration, reps, tag/goal status, and highlights |
| 11 | **Focus Time (Stopwatch)** | `focus` | Yes (Focus tab) | Full-featured stopwatch with centiseconds, laps, split analytics, and save-to-log |
| 12 | **Progress Tracker** | `progress` | Yes (Progress tab) | Weekly goal (with manual `−`/`+`), active minutes, exercise charts, note adherence, routine milestone & archive |
| 13 | **Settings** | `settings` | Yes (Settings tab) | Appearance toggles/selectors, playback preferences, Treasure Vault archive, backup/import, reset/clean slate |

### Bottom Navigation Behavior
- Tabs: `Home` (`routine`), `Builder` (`builder`), `Focus` (`focus`), `Progress` (`progress`), `Settings` (`settings`).
- Switching tabs navigates with `popUpTo("routine") { saveState = true }`, `launchSingleTop = true`, and `restoreState = true`.
- Bottom bar is shown on routes: `routine`, `routine_details`, `builder`, `focus`, `progress`, `settings`. Hidden on all creation, editing, player, summary, and quotes screens.

---

## 3. Screen-by-Screen Breakdown

### Screen 1: Home (`routine`)
- **Purpose:** Primary daily landing screen showing what is scheduled today, progress so far, the next session to start, all active routines, and quick creation shortcuts.
- **Components:**
  - **Brand Header:** App logo/title and current **streak days** indicator (`{streakDays}d`).
  - **Title & Date:** Current formatted date (`EEE, MMM d`).
  - **Motivation Quote Card:** Displays active quote (or pinned quote); the entire card is clickable to open the Motivation Quotes screen.
  - **Up Next Section:** Header shows active routine badge and **Full Routine** link. Card dynamically picks the highest-priority next item (see Section 5.5):
    - **Flow:** Shows reminder time, part count, flow name, completion/duration summary, **Start Flow** play button, and ordered workout sequence strip.
    - **Workout:** Shows reminder time, tag pill, workout title, round/loop/estimated-minutes summary, **Play** button, and a full-width **Mark Done** button. *(Does not display workout notes/description or an "After this today" row.)*
    - **Solo Activity:** Shows duration, solo name, subtitle, optional attached track count/loop label, **Play** button, and a full-width **Mark Done** / **Done** toggle button.
    - Fallbacks: **"All done for today"** card or **"Rest Day"** card previewing the next upcoming weekday (`Tomorrow` or weekday name), or a **"Start from scratch"** empty-state card (`New Routine` / `Add Workout`) when no active routine exists.
  - **Today's Progress Card:** Counts scheduled workouts + solo activities for today (`done / total`), remaining count, completion progress bar, and interactive checklist rows for each workout and solo (highlighting the next item and showing done/remaining status).
  - **Routines Section:** List of all active (non-completed) routines showing routine name, Active/Scheduled status, active weekday summary (`Mon – Sun` or `Mon · Wed · Fri`), and workout/solo counts. Includes `+ New Routine` link.
  - **Create Quick Actions Row:** Three shortcut tiles: **Routine**, **Workout**, **Solo**.
  - **Solo Music Prompt Dialog:** Shown when launching a solo activity that has saved audio tracks (choose `Play Music` or `No, Just Timer`, with a `Loop playlist` switch).
- **User Actions & Transitions:**
  - Tap quote card → navigates to **Motivation Quotes** (`quotes`).
  - Tap **Full Routine** link or a routine card → selects routine (`selectedRoutineId`) and navigates to **Routine Details** (`routine_details`).
  - Tap **Play** on Flow / Workout in Up Next (or a workout row in Today's Progress) → initializes `activeFlow` (or clears it for single workout) and navigates to **Active Workout Player** (`player`).
  - Tap **Mark Done** on Workout in Up Next → calls `markWorkoutDoneToday`, inserting a `SessionLogEntity` with estimated duration, counting toward `weeklySessionsDone` if tagged `Main`, adding active minutes, and advancing Up Next.
  - Tap **Play** on Solo in Up Next (or a solo row in Today's Progress) → opens Music Prompt dialog (if tracks attached) or immediately navigates to **Solo Activity Player** (`solo_player/{playMusic}/{loopMusic}`).
  - Tap **Mark Done** / **Done** on Solo in Up Next → toggles `isCompletedToday` and updates `loggedCount`.
  - Tap `+ New Routine` or `Routine` quick action → creates a new routine (`"New Routine"`), selects it, and navigates to **Routine Setup** (`routine_setup`).
  - Tap `Workout` quick action → creates an unassigned workout (`"New Circuit"`, `routineId = 0L`), opens it in builder state, and navigates to **Workout Builder** (`builder_edit`).
  - Tap `Solo` quick action → clears `targetAddRoundId` and navigates to **Add Exercise / Solo Activity** (`add_exercise/solo`).

### Screen 2: Routine Details (`routine_details`)
- **Purpose:** Inspect and run a specific routine's full weekday schedule, including Flows, Workouts, Solo Activities, and daily Routine Notes/Constraints.
- **Components:**
  - **Header:** Back button, routine title, **Edit Routine** action button.
  - **Routine Switcher:** Selector to switch between active routines, plus action to create a new routine.
  - **Motivation Quote Card:** Same clickable quote display as Home (opens **Motivation Quotes**).
  - **Weekday Selector:** 7-day strip (`Mon`–`Sun`) bound to `selectedDay`.
  - **Scheduled Flows for Selected Day:** Cards showing flow name, ordered workout sequence strip, scheduled days, reminder time, and **Start Flow** action.
  - **Scheduled Workouts for Selected Day:** Cards showing workout title, tag, estimated minutes, exercise count, reminder time, **Edit** action, and **Play** action.
  - **Scheduled Solo Activities for Selected Day:** Cards showing name, duration, subtitle, logged count vs. weekly goal, completion toggle, and **Start** button (triggers Solo Music Prompt if tracks are attached).
  - **Routine Notes & Constraints Section:** Interactive daily trackers:
    - `counter` notes: increment/decrement controls against `dailyTarget` (also updates weekly adherence).
    - `yesno` notes: Yes/No toggle (also updates weekly adherence).
    - `text` notes: static informational display.
  - **Solo Music Prompt Dialog:** Same dialog as Home when starting a solo activity with saved audio.
- **User Actions & Transitions:**
  - Back → pops to Home (`routine`).
  - Edit Routine → navigates to **Routine Setup** (`routine_setup`).
  - Create New Routine → creates routine and navigates to **Routine Setup** (`routine_setup`).
  - Switch Routine / Day → updates `selectedRoutineId` / `selectedDay` in place.
  - Play Flow / Play Workout → navigates to **Active Workout Player** (`player`).
  - Edit Workout → sets `activeBuilderWorkoutId` and navigates to **Workout Builder** (`builder_edit`).
  - Start Solo → navigates to **Solo Activity Player** (`solo_player/{playMusic}/{loopMusic}`).
  - Open Quotes → navigates to **Motivation Quotes** (`quotes`).

### Screen 3: Routine Setup (`routine_setup`)
- **Purpose:** Full configuration screen for creating/editing a routine, its schedule dates, its assigned workouts, its ordered Workout Flows, solo activities, and daily notes/constraints.
- **Components:**
  - **Header:** Back button and Delete Routine button (with confirmation dialog).
  - **Routine Metadata Section:** Editable routine name input, Start Date selector (opens date picker), End Date enabled toggle + Target End Date selector (opens date picker, constrained to `>= startDateIso`).
  - **Assigned Workouts Section:** Ordered list of workouts belonging to this routine with:
    - Move up / move down reordering controls (`routineSortOrder`).
    - Inline schedule controls per workout: weekday toggles (`Mon`–`Sun`), reminder time picker (`VelonTimePickerDialog`), workout tag display/picker.
    - Remove from routine action (sets `routineId = 0L`, does **not** delete workout).
    - Actions to **Create New Workout** (assigned to this routine) or **Assign Existing Workout** (picks from workouts not in this routine).
  - **Workout Flows Section:**
    - List of flows belonging to this routine showing flow name, ordered workout sequence strip, scheduled weekdays, reminder time, Edit button, and Delete button.
    - **+ Create Flow** button opening **Flow Editor Dialog** (`FlowEditorDialog`): configure flow name, select/deselect workouts from this routine, reorder selected workouts (move up/down), assign weekdays (`Mon`–`Sun`), and pick reminder time.
    - Empty/hint message if the routine has fewer than 2 workouts (flows require workouts from the routine; ideally 2+ to chain).
  - **Solo Activities Section:** Action to add a new solo activity to the routine (opens `add_exercise/solo`).
  - **Routine Notes & Constraints Section:** List of notes for this routine with add, edit, and delete actions (`counter` with `dailyTarget` 1–30, `yesno`, or `text`).
  - **Dialogs:** Delete Routine confirmation, Assign Existing Workout picker, Flow Editor Dialog, Add/Edit Note dialog, Date Picker Dialog, Time Picker Dialog.
- **User Actions & Transitions:**
  - Back → pops back to previous screen (Home or Routine Details).
  - Delete Routine → deletes routine, unassigns its workouts to `routineId = 0L`, deletes its solos, notes, and flows, reschedules reminders, and pops back to `routine`.
  - Add New Workout → creates workout with `routineId = currentRoutine.id` and navigates to **Workout Builder** (`builder_edit`).
  - Add Solo → clears `targetAddRoundId` and navigates to **Add Exercise / Solo Activity** (`add_exercise/solo`).
  - Note: Assigning/unassigning a workout or creating/editing/deleting a routine/workout/flow persists immediately to Room and reschedules reminders where applicable.

### Screen 4: Motivation Quotes (`quotes`)
- **Purpose:** Manage the motivational quotes shown on Home and Routine Details and control whether quotes rotate or stay pinned.
- **Components:**
  - **Header:** Back button and screen title.
  - **Mode Toggle:** Switch between **Shuffle** (`"shuffle"`) and **Pinned / Select** (`"select"`).
  - **Add Quote Control:** Input field + add button (or dialog) to append a custom quote.
  - **Quotes List:** Each quote row shows quote text, active/pinned state indicator, **Pin/Select** action, **Edit** action (dialog/inline edit), and **Delete** action (with protection/fallback if active quote is deleted).
- **User Actions & Transitions:**
  - Back → pops back to Home or Routine Details.
  - Adding a quote automatically pins it (`quoteMode = "select"`, `activeQuoteId = newId`).
  - Deleting the currently active quote moves `activeQuoteId` to the first remaining quote.

### Screen 5: Workouts Library / Builder (`builder`)
- **Purpose:** Central library of all workouts across all routines plus unassigned workouts (`routineId = 0L`).
- **Components:**
  - **Header:** Title and **Create Workout** action button.
  - **Workouts List:** Ordered by `sortOrder` then `id`. Each workout card shows:
    - Workout title, description, **Tag** (`Main`, `Warm-up`, etc.), assigned routine name (or Unassigned), assigned weekdays, estimated duration in minutes, exercise count, workout loop count.
    - Reorder controls (move up/down, updating `sortOrder`).
    - Actions: **Play**, **Edit**, **Delete** (with confirmation).
  - **Empty State:** Prompt with Create Workout button when no workouts exist.
- **User Actions & Transitions:**
  - Create Workout → creates `"New Circuit"` with `routineId = 0L`, sets `activeBuilderWorkoutId`, and navigates to **Workout Builder** (`builder_edit`).
  - Edit Workout → sets `activeBuilderWorkoutId` and navigates to **Workout Builder** (`builder_edit`).
  - Play Workout → clears `activeFlow`, sets `activePlayerWorkoutId`, and navigates to **Active Workout Player** (`player`).
  - Delete Workout → cascades deletion of its rounds, exercises, and removes its ID from any Workout Flows; reschedules reminders.

### Screen 6: Workout Builder / Editor (`builder_edit`)
- **Purpose:** Build and edit a single workout's metadata, tag, overall loop count, rounds, and ordered exercises.
- **Components:**
  - **Header:** Back button, workout title header, **Play** button (saves current workout metadata including selected tag and launches player).
  - **Workout Metadata Form:**
    - Editable **Title** and **Description**.
    - **Tag Selector:** Single-select chips for `WORKOUT_TAGS`: `Main`, `Warm-up`, `Activation`, `Cooldown`, `Relaxed`, `Accessory`. Selecting a tag persists it immediately.
    - **Workout Loop Count** stepper (number of times all rounds repeat).
  - **Rounds List:** Ordered by `sortOrder` then `id`. Each round card includes:
    - Editable round **Title**, **Round Loop Count** (1–10), **Break Between Loops** in seconds (0–600).
    - Move up / move down round reordering controls.
    - **Exercises List** within the round: ordered by `sortOrder` then `id`, showing exercise name, type (`timed` or `reps`), parameters (`workSec`/`breakSec` or `sets × targetReps` + `breakSec`), reorder up/down controls, **Edit Exercise** dialog, and **Delete Exercise**.
    - **Add Timed** and **Add Reps** buttons scoped to that round.
  - **Add Round Button/Dialog:** Creates a new round with title, loop count, and break duration.
  - **Sticky Bottom Bar:** Shows live **Estimated Duration** (`{estMin} min · {exCount} exercises`) and **Save Workout** button (persists `title`, `description`, `loopCount`, and `tag`).
  - **Empty State:** If no workout exists in builder state, provides a button to create `"New Circuit"`.
- **User Actions & Transitions:**
  - Back or Save Workout → pops back to previous screen.
  - Play → saves workout and navigates to **Active Workout Player** (`player`).
  - Add Timed / Add Reps → sets `targetAddRoundId` and navigates to **Add Exercise / Solo Activity** (`add_exercise/timed` or `add_exercise/reps`).

### Screen 7: Add Exercise / Solo Activity (`add_exercise/{mode}`)
- **Purpose:** Unified creation form for adding either a timed exercise to a workout round, a rep-based exercise to a workout round, or a solo activity to the current routine.
- **Route Argument:** `mode` = `"timed"`, `"reps"`, or `"solo"`.
- **Components:**
  - **Header:** Close/back button and context title (round name for exercises, or Solo Activity).
  - **Mode Switcher:** Allows switching between `Timed`, `Reps`, and `Solo` tabs/modes.
  - **Timed Exercise Form:**
    - Exercise Name (fallback: `"Interval Hold"`).
    - Work Duration in seconds (clamped `>= 5`).
    - Break Duration in seconds (clamped `>= 0`).
  - **Rep-Based Exercise Form:**
    - Exercise Name (fallback: `"Bodyweight Exercise"`).
    - Sets count (clamped `>= 1`).
    - Target Reps per set (clamped `>= 1`).
    - Rest Between Sets in seconds (clamped `>= 0`).
  - **Solo Activity Form:**
    - Activity Name (fallback: `"Brisk Walk"`).
    - Duration in minutes (clamped `>= 1`).
    - Assigned Weekdays multi-select (`Mon`–`Sun`; weekly goal is initialized to the count of selected days, min 1).
    - Reminder Time selector (`VelonTimePickerDialog`, default `"07:30"`).
    - **Local Audio Playlist Picker:** Multi-file picker (`OpenMultipleDocuments("audio/*")`), displays selected tracks with names and remove actions, plus **Loop playlist** toggle. Persists read URI permissions when granted.
  - **Submit Button:** Validates/normalizes inputs, saves entity, and closes the screen.
- **User Actions & Transitions:**
  - Close / Cancel / Save → pops back to caller (`builder_edit`, `routine`, or `routine_setup`).
  - **Solo Activity** supports optional assignment to **Standalone** (`routineId = 0L`) or any active routine (defaults to Standalone when opened from Home/Builder, or the active routine when opened from Routine Setup) and reschedules reminders.

### Screen 8: Active Workout Player (`player`)
- **Purpose:** Guided, real-time execution player for a single workout or an automatic multi-workout **Workout Flow**.
- **Orientation & Layout Adaptation:**
  - Supports **portrait** (vertically scrollable single-column layout) and **landscape/wide** (non-scrolling 4-zone layout: vertical progress indicator | mode toggle icons & exercise info | timer/reps display | transport controls & Up Next card).
  - Optional manual wide/rotate toggle hint; respects `keepScreenAwake` preference via `FLAG_KEEP_SCREEN_ON`.
  - When running a **Flow**, the composable is keyed by `(workout.id, activeFlow?.flowId, activeFlow?.currentIndex)` so player state cleanly resets for each workout in the sequence while maintaining flow progress.
- **Components:**
  - **Top Bar:** Exit button (calls `exitPlayer()`, clearing `activeFlow`), Workout title, optional **Flow badge** (`"{flowName} · {current}/{total}"`), overall step/progress indicator.
  - **Mode Switcher Icons:** Allows switching between `timed` timer view and `reps` tracker view where appropriate.
  - **Phase Indicator & Countdown Display (Timed / Prepare / Break states):**
    - Shows current phase label (`PREPARE`, `WORK`, `BREAK`, `SET BREAK`, `ROUND BREAK`).
    - Countdown readout (integer seconds during `PREPARE`; `MM:SS` for all other timed phases).
    - Circular progress ring driven by elapsed/remaining phase time.
    - Headline below timer: during `WORK`, shows current exercise name; during **any break phase**, shows `"NEXT: {next exercise name}"` (or next workout title when transitioning to the next workout in a Flow).
    - Subtitle with round/loop/step context.
  - **Transport Controls:** Previous step, Play/Pause, Next/Skip step.
  - **Rep-Based Tracker (Reps view):**
    - Shows current set (`SET X OF N` or `ALL N SETS DONE`), exercise name, rest-between-sets note.
    - Reps counter stepper (`−` / `+`, initialized to `targetReps`).
    - Grid of set completion chips (`Set 1`..`Set N`, 4 per row) — tapping toggles completion/uncompletion and updates `totalRepsLogged`.
    - Primary action button dynamically labeled: `"Complete Set X · Rest (Ys)"`, `"Complete Set X"`, `"Complete Final Set & Next"`, `"Final Set · Round Break (Ys)"`, or `"Finish Workout"`.
  - **Up Next Card:** Previews the upcoming exercise/step, or on the final step of a non-final Flow workout, previews the next workout in the Flow.
  - **Empty State:** If the workout has 0 steps, displays `"Add exercises to start playing."` with a Back button.
- **User Actions & Transitions:**
  - Back gesture or Exit button → clears `activeFlow` and pops back.
  - Optional audio cues when `soundCuesEnabled = true`: soft tick each second (`TONE_PROP_BEEP`, 45ms) while `remainingSeconds > 5`, distinct countdown cue during the last 5 seconds (`TONE_PROP_ACK`, 140ms), and transition/end chime when a timer completes (`TONE_PROP_BEEP2`, 260ms).
  - Completing the final step of a **single workout** → logs session, updates stats, builds `LastSessionSummary`, and navigates to **Workout Complete Summary** (`summary`) with `popUpTo("player") { inclusive = true }`.
  - Completing the final step of a **non-final Flow workout** → logs that workout individually (counting toward weekly goal only if `tag == "Main"`), accumulates totals into `ActiveFlowSession`, shows toast `"Flow X/Y: {Next Title}"`, and automatically stays on `player` loading the next workout (starting with a fresh 5-second `PREPARE` countdown).
  - Completing the final step of the **final Flow workout** → logs it, clears `activeFlow`, builds combined `LastSessionSummary` (`workoutTag = "Flow"`, `workoutTitle = flow.flowName`), and navigates to `summary`.

### Screen 9: Solo Activity Player (`solo_player/{playMusic}/{loopMusic}`)
- **Purpose:** Session timer and optional local audio player for standalone activities (e.g., walking, jogging, mobility).
- **Route Arguments:** `playMusic: Boolean`, `loopMusic: Boolean`.
- **Components:**
  - **Header:** Exit button, activity name, subtitle, target duration.
  - **Session Timer:** Tracks elapsed time / target duration with Play/Pause toggle and Finish/Complete button. Keeps screen awake if `keepScreenAwake = true`.
  - **Local Audio Player Controls:** Displayed when tracks exist (or allows managing/selecting tracks):
    - Current track title & index.
    - Play/Pause, Previous Track, Next Track controls.
    - Loop Playlist toggle (persists `loopMusic` to `SoloActivityEntity`).
    - Inline error message if a saved audio URI is missing or unplayable.
- **User Actions & Transitions:**
  - Exit → stops/releases `MediaPlayer` and pops back without logging completion.
  - Finish → marks `isCompletedToday = true` (if not already) and increments `loggedCount`, inserts `SessionLogEntity(workoutId = 0L, countedForGoal = false, durationSec = elapsedSec.coerceAtLeast(60))`, adds active minutes (does **not** increment `weeklySessionsDone`), stops/releases `MediaPlayer`, shows toast, and pops back.

### Screen 10: Workout / Flow Complete Summary (`summary`)
- **Purpose:** Displays post-session metrics immediately after completing a workout or Flow.
- **Components:**
  - Completion title showing `workoutTitle` (or `flowName` for Flows).
  - Badge indicating `workoutTag` (e.g., `Main`, `Warm-up`, `Flow`) and whether the session counted toward the weekly goal (`countedForGoal`).
  - Summary metrics: **Duration**, **Rounds / Workouts count**, **Loops completed** (`loopsCompleted / totalLoops`), **Total Reps Logged**.
  - **Highlights List:** For Flows, lists each completed workout and its tag (`workout.title to workout.tag`); for single workouts, lists up to 4 real exercises from the workout (`workSec` for timed, `sets×targetReps reps` for rep-based).
  - Action buttons: **View Progress** and **Back to Routine (Home)**.
- **User Actions & Transitions:**
  - View Progress → navigates to `progress` tab (`popUpTo("routine") { saveState = true }`, `launchSingleTop = true`).
  - Back to Routine → navigates to `routine` tab (`popUpTo("routine") { inclusive = true }`, `launchSingleTop = true`).
  - Fallback: If `lastSessionSummary` is null, displays a neutral fallback summary (`"Session Complete"`, `durationSec = 0`, `repsLogged = 0`, empty highlights).

### Screen 11: Progress Tracker (`progress`)
- **Purpose:** Long-term analytics, weekly goal tracking with manual override, exercise progression charts, note adherence, and routine completion/archiving.
- **Components:**
  - **Header & Brand Bar:** Screen title and streak display.
  - **Weekly Goal Card:** Displays `weeklySessionsDone / weeklySessionsGoal`, progress indicator, **Weekly Active Minutes**, and manual `−` / `+` adjustment controls (for counting equivalent off-app work or correcting counts).
  - **Timeframe Selector:** Filters `ProgressEntryEntity` charts (`4W`, `3M`, `All`).
  - **Exercise Progression Charts:**
    - Timed progression line chart (plotted against `targetValue` dashed goal line with week labels).
    - Rep-based progression chart/bars.
    - Empty-state CTAs to **Build Workout** or **Create Routine** if no data exists.
  - **Routine Notes & Constraints Weekly Adherence Card:** Overall adherence percentage plus per-note progress bars (`adherenceLogged / adherenceTotal`, labeled `"X / Y Yes"` for `yesno` notes or `"X / Y"` for `counter` notes). Hidden when no notes exist for the active routine.
  - **Routine Milestone & Complete Card:** Shows active routine name, start label, weeks active, **Enable End Date** switch, clickable **Target End Date** row (opens `VelonDatePickerDialog`, constrained `>= startDateIso`), and **Complete Routine** button. After completing, shows `"Moved to Treasure Vault!"` banner with **View Vault** link. Displays a `"No active routine"` card when none is active.
- **User Actions & Transitions:**
  - Manual `−` / `+` on weekly goal → calls `adjustWeeklyGoalProgress(delta)`. Incrementing logs a manual `SessionLogEntity` (`isManualEntry = true`, `countedForGoal = true`, `durationSec = 0`). Decrementing reduces `weeklySessionsDone` (clamped `>= 0`).
  - Complete Routine → marks `isCompleted = true`, records completion label and summary metadata, reschedules reminders, moves routine to Treasure Vault.
  - View Vault → navigates to **Settings** (`settings`).
  - Build Workout / Create Routine (from empty states) → creates entity and navigates to `builder_edit` or `routine_setup`.

### Screen 12: Settings (`settings`)
- **Purpose:** App configuration, appearance preferences, completed routine archive (**Treasure Vault**), and data backup/reset tools.
- **Components:**
  - **Header:** Back button to Home and Settings title.
  - **Appearance Preferences:**
    - Dark / Light mode toggle (`isDarkMode`).
    - Color scheme selector (`selectedThemeId`).
    *(The design theme is fixed to Minimal Flat; visual styling is intentionally unspecified in this document.)*
  - **Playback & Behavior Toggles:**
    - **Sound Cues** (`soundCuesEnabled`) — toggles countdown/transition beeps in Active Player.
    - **Auto-Rotate** (`autoRotateEnabled`).
    - **Keep Screen Awake** (`keepScreenAwakeEnabled`) — prevents display sleep during Workout and Solo players.
  - **Treasure Vault Section:** Lists all completed/archived routines (`vaultRoutines`) with routine name, completion date label, and summary metadata (`completedSummaryMeta`). Shows empty state if none are archived.
  - **Data Management Section:**
    - **Export Backup (JSON):** Generates JSON snapshot via `VelonBackupHelper.exportJson(dao)` and lets user save/share it.
    - **Import Backup (JSON):** Lets user pick a JSON file and restores it via `VelonBackupHelper.importJson(dao, json)`, reporting success/failure via snackbar/toast.
    - **Reset Routine Schedule:** Confirmation dialog → wipes all 10 tables, resets DataStore stats to defaults, and re-seeds sample data.
    - **Clean Slate:** Confirmation dialog → wipes all 10 tables and zeroes out stats **without** re-seeding.
- **User Actions & Transitions:**
  - Back → navigates to Home (`routine`).
  - Import/Reset/Clean Slate automatically call `rescheduleReminders()`.

### Screen 13: Focus Time (`focus`)
- **Purpose:** Precision stopwatch for timing ad-hoc holds, rests, cardio intervals, or focused sessions with persistent background running across tab switches.
- **Components:**
  - **Brand Header & Status Badge:** Displays current state (`READY`, `LIVE`, `PAUSED`).
  - **Chrono Dial:** 60-tick analog sweep ring (one rotation per minute), tabular `MM:SS.cc` / `HH:MM:SS.cc` readout, and live **current lap** delta pill once laps exist.
  - **Transport Controls:** **Reset** (when paused with elapsed time), **Start / Pause / Resume**, **Lap** (while running), and **Save to Activity Log** (when paused with ≥1 second elapsed).
  - **Lap Analytics Strip:** Shows **Fastest**, **Average**, and **Slowest** splits once ≥2 laps are recorded.
  - **Laps List:** Newest lap first showing lap number, split delta, cumulative total, and `BEST` / `SLOW` badges.
- **User Actions & Transitions:**
  - Timer state lives in `VelonViewModel` using `SystemClock.elapsedRealtime()` so switching tabs does not reset or drift the stopwatch.
  - Respects `keepScreenAwakeEnabled` while running and `soundCuesEnabled` for subtle start/lap tones.
  - **Save to Activity Log** inserts a non-goal `SessionLogEntity` (`workoutId = 0L`, `countedForGoal = false`, minimum 60s duration) contributing to active minutes and resets the stopwatch.

---

## 4. Data Models & Storage Schema

### 4.1 Room Database (`velon.db`, Version 6)

#### Table: `routines` (`RoutineEntity`)
| Field | Type | Default | Notes |
|---|---|---|---|
| `id` | `Long` (PK, auto) | `0` | Unique ID |
| `name` | `String` | — | Display name |
| `startedLabel` | `String` | `"Dec 22"` | Human-readable start label |
| `startDateIso` | `String` | `""` | ISO date `yyyy-MM-dd` used by reminder scheduler & end-date picker min |
| `weeksActive` | `Int` | `1` | Active duration counter |
| `endDateEnabled` | `Boolean` | `false` | Whether target end date is enforced |
| `endDateIso` | `String` | `"2026-12-31"` | Target end date `yyyy-MM-dd` |
| `isCompleted` | `Boolean` | `false` | `false` = active routine; `true` = Treasure Vault archive |
| `completedDateLabel` | `String` | `""` | e.g., `"Completed Nov 8"` |
| `completedSummaryMeta` | `String` | `""` | e.g., `"12 sessions · 92% notes"` (omits `% notes` if routine has no notes) |
| `sortOrder` | `Int` | `0` | Display ordering |

#### Table: `workouts` (`WorkoutEntity`)
| Field | Type | Default | Notes |
|---|---|---|---|
| `id` | `Long` (PK, auto) | `0` | Unique ID |
| `routineId` | `Long` | — | FK-like link to `routines.id`; `0L` = unassigned |
| `title` | `String` | — | Workout name |
| `description` | `String` | `""` | Optional description |
| `loopCount` | `Int` | `1` | Number of times all rounds repeat |
| `assignedDaysCsv` | `String` | `"Mon,Wed,Fri"` | Comma-separated weekday keys (`Mon`..`Sun`) |
| `reminderTime` | `String` | `"07:30"` | 24-hour `HH:mm` |
| `notes` | `String` | `""` | Optional workout notes (persisted in Room; not shown on Home Up Next card) |
| `sortOrder` | `Int` | `0` | Global Builder library order |
| `routineSortOrder` | `Int` | `0` | Order within assigned routine |
| `tag` | `String` | `"Main"` | One of `WORKOUT_TAGS`: `Main`, `Warm-up`, `Activation`, `Cooldown`, `Relaxed`, `Accessory` |

Helper: `WorkoutEntity.isMainWorkout()` returns `tag.equals("Main", ignoreCase = true)`.

#### Table: `workout_flows` (`WorkoutFlowEntity`)
| Field | Type | Default | Notes |
|---|---|---|---|
| `id` | `Long` (PK, auto) | `0` | Unique ID |
| `routineId` | `Long` | — | Owning routine ID |
| `name` | `String` | — | Flow name |
| `workoutIdsCsv` | `String` | `""` | Ordered comma-separated `WorkoutEntity.id` values |
| `assignedDaysCsv` | `String` | `"Mon,Wed,Fri"` | Scheduled weekday keys |
| `reminderTime` | `String` | `"07:30"` | 24-hour `HH:mm` (scheduled by `VelonReminderScheduler` when flow has ≥1 valid workout) |
| `sortOrder` | `Int` | `0` | Display order inside routine |

Helpers: `orderedWorkoutIds()`, `assignedDaysList()`, `isScheduledOn(dayShort)`.

#### Table: `rounds` (`RoundEntity`)
| Field | Type | Default | Notes |
|---|---|---|---|
| `id` | `Long` (PK, auto) | `0` | Unique ID |
| `workoutId` | `Long` | — | Owning workout ID |
| `title` | `String` | — | Round name |
| `loopCount` | `Int` | `1` | Round repetitions (`1..10`) |
| `breakSec` | `Int` | `60` | Rest after each round loop (`0..600` sec) |
| `sortOrder` | `Int` | `0` | Order within workout |

#### Table: `exercises` (`ExerciseEntity`)
| Field | Type | Default | Notes |
|---|---|---|---|
| `id` | `Long` (PK, auto) | `0` | Unique ID |
| `roundId` | `Long` | — | Owning round ID |
| `name` | `String` | — | Exercise name |
| `type` | `String` | — | `"timed"` or `"reps"` |
| `workSec` | `Int` | `45` | Timed work duration (`>= 5` sec) |
| `breakSec` | `Int` | `10` | Rest after timed exercise or between rep sets (`>= 0` sec) |
| `sets` | `Int` | `3` | Rep sets (`>= 1`) |
| `targetReps` | `Int` | `12` | Target reps per set (`>= 1`) |
| `sortOrder` | `Int` | `0` | Order within round |

#### Table: `solo_activities` (`SoloActivityEntity`)
| Field | Type | Default | Notes |
|---|---|---|---|
| `id` | `Long` (PK, auto) | `0` | Unique ID |
| `routineId` | `Long` | — | Owning routine ID |
| `name` | `String` | — | Activity name |
| `durationMin` | `Int` | `30` | Target duration in minutes (`>= 1`) |
| `subtitle` | `String` | `"Zone 2 recovery"` | Short descriptor |
| `assignedDaysCsv` | `String` | `"Mon,Wed,Fri"` | Scheduled weekday keys |
| `isCompletedToday` | `Boolean` | `false` | Daily toggle state |
| `loggedCount` | `Int` | `0` | Cumulative logged count |
| `weeklyGoal` | `Int` | `3` | Target sessions/week |
| `sortOrder` | `Int` | `0` | Display order |
| `musicTracksJson` | `String` | `"[]"` | JSON array of `{ "uri": "...", "name": "..." }` (`SoloMusicTrack`) |
| `loopMusic` | `Boolean` | `true` | Loop playlist toggle |
| `reminderTime` | `String` | `"07:30"` | 24-hour `HH:mm` |

#### Table: `routine_notes` (`RoutineNoteEntity`)
| Field | Type | Default | Notes |
|---|---|---|---|
| `id` | `Long` (PK, auto) | `0` | Unique ID |
| `routineId` | `Long` | — | Owning routine ID |
| `prompt` | `String` | — | Habit/constraint label |
| `type` | `String` | — | `"counter"`, `"yesno"`, or `"text"` |
| `dailyTarget` | `Int` | `3` | Daily target for `counter` (`1..30`) |
| `currentCount` | `Int` | `0` | Today's count for `counter` |
| `yesNoValue` | `Boolean` | `true` | Today's toggle for `yesno` |
| `adherenceLogged` | `Int` | `0` | Weekly adherence numerator |
| `adherenceTotal` | `Int` | `7` | Weekly adherence denominator (`dailyTarget * 7` for `counter`, `7` otherwise) |
| `sortOrder` | `Int` | `0` | Display order |

#### Table: `quotes` (`MotivationQuoteEntity`)
| Field | Type | Default | Notes |
|---|---|---|---|
| `id` | `Long` (PK, auto) | `0` | Unique ID |
| `text` | `String` | — | Quote body |
| `sortOrder` | `Int` | `0` | Display order |

#### Table: `progress_entries` (`ProgressEntryEntity`)
| Field | Type | Default | Notes |
|---|---|---|---|
| `id` | `Long` (PK, auto) | `0` | Unique ID |
| `exerciseName` | `String` | — | Exercise label |
| `type` | `String` | — | `"timed"` or `"reps"` |
| `weekLabel` | `String` | — | Chart X-axis label |
| `value` | `Int` | — | Recorded metric value |
| `targetValue` | `Int` | — | Goal/target line value |
| `barLabel` | `String` | `""` | Optional bar label |
| `timeframe` | `String` | `"4W"` | `"4W"`, `"3M"`, or `"All"` |
| `sortOrder` | `Int` | `0` | Chronological ordering |

#### Table: `session_logs` (`SessionLogEntity`)
| Field | Type | Default | Notes |
|---|---|---|---|
| `id` | `Long` (PK, auto) | `0` | Unique ID |
| `routineId` | `Long` | — | Routine context (`0L` if unassigned) |
| `workoutTitle` | `String` | — | Workout name, solo name, or manual label |
| `durationSec` | `Int` | — | Duration in seconds (`0` for manual goal adjustments) |
| `loopsCompleted` | `Int` | — | Completed loops |
| `repsLogged` | `Int` | — | Total reps logged |
| `completedAtMillis` | `Long` | `System.currentTimeMillis()` | Completion timestamp |
| `workoutId` | `Long` | `0L` | Linked workout ID (`0L` for solo or manual entries) |
| `isManualEntry` | `Boolean` | `false` | `true` for manual weekly goal `+` entries |
| `countedForGoal` | `Boolean` | `true` | `true` for `Main` workouts and manual entries; `false` for non-Main workouts & solo activities |

#### Database Migrations
- `1 → 2`: Added `musicTracksJson`, `loopMusic` to `solo_activities`.
- `2 → 3`: Added `reminderTime` to `solo_activities`.
- `3 → 4`: Added `startDateIso` to `routines`; added `routineSortOrder` to `workouts` (backfilled from `sortOrder`).
- `4 → 5`: Added `tag` to `workouts` (default `'Main'`); added `workoutId`, `isManualEntry`, `countedForGoal` to `session_logs`.
- `5 → 6`: Created `workout_flows` table.

### 4.2 DataStore Preferences (`velon_prefs` / `VelonPreferences`)
| Key | Type | Default | Notes |
|---|---|---|---|
| `theme_id` | `String` | `"soft_steel"` | Selected appearance preset ID |
| `is_dark_mode` | `Boolean` | `true` | Dark vs. light mode flag |
| `sound_cues` | `Boolean` | `true` | Enable player beep cues |
| `auto_rotate` | `Boolean` | `true` | Auto-rotate preference |
| `keep_awake` | `Boolean` | `true` | Keep screen awake in players |
| `quote_mode` | `String` | `"shuffle"` | `"shuffle"` or `"select"` |
| `active_quote_id` | `Long` | `0L` | Currently displayed/pinned quote ID |
| `streak_days` | `Int` | `5` | Current streak days (`0` after Clean Slate) |
| `weekly_done` | `Int` | `4` | Completed Main/manual sessions this week (`0` after Clean Slate) |
| `weekly_goal` | `Int` | `5` | Weekly target session count |
| `weekly_minutes` | `Int` | `168` | Total weekly active minutes (`0` after Clean Slate) |
| `has_initialized` | `Boolean` | `false` | Tracks whether first-launch seeding has run |

### 4.3 In-Memory State & Domain Helper Models
- **`VelonUiState`:** Combines reactive Flows for all 10 Room tables + `VelonPreferences` + transient selection state (`selectedRoutineId`, `selectedDay`, `activeBuilderWorkoutId`, `activePlayerWorkoutId`, `activeFlow`, `activeSoloId`, `targetAddRoundId`, `lastSessionSummary`). Computed helpers: `activeRoutines`, `vaultRoutines`, `currentRoutine`, `currentBuilderWorkout`, `currentPlayerWorkout`, `currentActiveSolo`.
- **`ActiveFlowSession`:** Tracks an in-progress Flow playback (`flowId`, `flowName`, `workoutIds`, `currentIndex`, `accumulatedDurationSec`, `accumulatedReps`, `accumulatedRounds`, `countedAnyMainForGoal`, `completedStepsSummary`).
- **`PlayerStep`:** Flattened executable step generated for `ActivePlayerScreen` (`stepIndex`, `roundIndex`, `roundTitle`, `roundLoopCurrent`, `roundLoopTotal`, `workoutLoopCurrent`, `workoutLoopTotal`, `exercise`, `exerciseIndexInRound`, `exercisesInRound`, `roundBreakAfterSec`).
- **`LastSessionSummary`:** Summary passed to `WorkoutCompleteScreen` (`workoutTitle`, `roundsCount`, `loopsCompleted`, `totalLoops`, `durationSec`, `repsLogged`, `highlights`, `workoutTag`, `countedForGoal`).
- **`SoloMusicTrack`:** `{ uri: String, name: String }` serialized as JSON inside `solo_activities.musicTracksJson`.
- **`SoloAudioState`:** `{ tracks, currentIndex, isPlaying, isLooping, errorMessage }`.

---

## 5. Core Data Flows & Business Rules

### 5.1 App Startup & Seeding
1. `VelonViewModel.init` calls `repo.seedIfEmpty()` and then `rescheduleReminders()`.
2. If `has_initialized` is `false` and `routines` table is empty, `seedDefaultData()` populates sample active routines (`Strength & Mobility`, `Morning Cut`), archived vault routines (`4-Week Foundation`, `Couch to 5K Walk`), workouts/rounds/exercises, solo activities, notes, quotes, and progress entries.
3. Sets `has_initialized = true` so a user who executes **Clean Slate** will not have defaults re-inserted on next launch.

### 5.2 Clean Slate vs. Reset Routine Schedule
- **Clean Slate:** Clears all 10 Room tables, sets DataStore stats to zero (`streakDays=0`, `weeklySessionsDone=0`, `weeklySessionsGoal=5`, `weeklyActiveMinutes=0`, `quoteMode="shuffle"`, `activeQuoteId=0L`, `has_initialized=true`), resets in-memory selection state, reschedules (cancels) reminders. Does **not** re-seed.
- **Reset Routine Schedule:** Clears all 10 Room tables, resets DataStore stats to defaults (`streakDays=5`, `weeklySessionsDone=4`, `weeklySessionsGoal=5`, `weeklyActiveMinutes=168`, `has_initialized=true`), calls `seedDefaultData()`, resets selection state, reschedules reminders.

### 5.3 Routine, Workout & Flow Cascade Rules
- **Delete Routine:** Unassigns all workouts and solo activities belonging to that routine (`routineId = 0L`, preserving them as standalone in the Builder library); deletes that routine's **notes** and **workout flows**; clears `selectedRoutineId` if it matched; reschedules reminders.
- **Delete Workout:** Deletes all owned rounds and exercises; strips the workout ID from every `WorkoutFlowEntity.workoutIdsCsv`; clears `activeBuilderWorkoutId` if it matched; reschedules reminders.
- **Unassign Workout from Routine (`routineId = 0L`):** Updates workout's `routineId` to `0L` and strips its ID from flows in the old routine; reschedules reminders.
- **Complete Routine (Move to Treasure Vault):** Sets `isCompleted = true`, records completion date label and summary meta, reschedules reminders (archived routines are excluded from reminders).

### 5.4 Workout Builder Estimation Formula
`estimateWorkoutMinutes(workout)` calculates estimated minutes and total exercise count:
- Per round:
  - Timed exercise: `workSec + breakSec`
  - Rep exercise: `(sets * 30) + ((sets - 1).coerceAtLeast(0) * breakSec)`
  - Multiplied by `round.loopCount`, plus `round.breakSec`
- Summed across all rounds, multiplied by `workout.loopCount`.
- Converted to minutes via `(totalSec / 60).coerceAtLeast(1)`.

### 5.5 Home Screen: Today's Progress & Up Next Priority
- Evaluates today's weekday key (`Mon`..`Sun`) and midnight-to-midnight timestamp window.
- **Completion detection for today** ignores `SessionLogEntity.isManualEntry == true`:
  - Workout done today: matching `workoutId` (or matching title when `workoutId == 0L`).
  - Solo done today: `solo.isCompletedToday` OR matching log title (`workoutId == 0L`).
  - Flow done today: **all** valid workouts referenced in the flow are done today.
- **Today's Progress counter:** `todayWorkouts.size + todaySolos.size` total items; counts completed vs. remaining.
- **Up Next selection priority:**
  1. Empty state if no active routine exists.
  2. First incomplete **Flow** scheduled today (with at least one valid workout in the routine).
  3. First incomplete **Workout** scheduled today.
  4. First incomplete **Solo Activity** scheduled today.
  5. **"All done for today"** card (previews the next upcoming weekday's first workout/solo over the next 1..7 days).
  6. **"Rest Day"** card (when nothing is scheduled today; previews next upcoming weekday).
  7. Empty routine prompt if nothing is scheduled on any day.

### 5.6 Player Step Expansion & Phase State Machine
**Step Expansion (`buildPlayerSteps`):**
- Loops `workoutLoop = 1..workout.loopCount`:
  - Iterates rounds sorted by `(sortOrder, id)`:
    - Loops `roundLoop = 1..round.loopCount`:
      - Iterates exercises sorted by `(sortOrder, id)`:
        - Emits a `PlayerStep`.
        - Sets `roundBreakAfterSec = round.breakSec` only on the last exercise of a round loop, **except** on the very last step of the entire workout.

**Phase State Machine (`ActivePlayerScreen`):**
1. Starts in `PREPARE` phase (`5` seconds, timed countdown) before the first exercise begins.
2. Enters `WORK` phase:
   - Timed exercise: counts down `workSec` to 0 → transitions to `BREAK` (if `exercise.breakSec > 0`) or advances.
   - Rep exercise: displays rep counter (`currentReps` initialized to `targetReps`) and set chips (`1..sets`). Completing a non-final set with `breakSec > 0` enters `SET BREAK` countdown, then returns to rep tracker for the next set.
3. Completing the last exercise of a round loop (when not the very final step) with `roundBreakAfterSec > 0` enters `ROUND BREAK` countdown before advancing to the next step.
4. During `PREPARE`, `BREAK`, `SET BREAK`, and `ROUND BREAK`, break headline displays `"NEXT: {exercise}"` (or next Flow workout title when transitioning out of a non-final Flow workout).
5. On completion of the final step, duration is clamped to `>= 60` seconds and passed to `finishWorkoutSession(...)`.

### 5.7 Workout Flows Auto-Progression
1. Launching a flow (`startFlowPlayer`) validates `orderedWorkoutIds()` against workouts currently belonging to the routine; if empty, shows a toast and aborts.
2. Creates `ActiveFlowSession` starting at `currentIndex = 0` and opens `player` with `workoutIds[0]`.
3. When each workout finishes:
   - Records an individual `SessionLogEntity` for that workout (`countedForGoal = workout.isMainWorkout()`).
   - Updates `weeklySessionsDone` if `tag == "Main"`; always adds active minutes (`durationSec / 60`).
   - Accumulates `durationSec`, `repsLogged`, `roundsCount`, `countedAnyMainForGoal`, and `(workout.title to workout.tag)` into `ActiveFlowSession`.
   - If more workouts remain in `workoutIds`, increments `currentIndex` and updates `activePlayerWorkoutId`; the `player` composable key changes, resetting state cleanly and beginning the next workout with a 5-second `PREPARE` countdown.
   - After the final workout finishes, clears `activeFlow`, creates a combined `LastSessionSummary` with `workoutTag = "Flow"`, and navigates to `summary`.
4. Exiting the player early clears `activeFlow` (already completed workouts in the flow remain logged).

### 5.8 Weekly Goal Counting vs. Active Minutes
- Only workouts tagged **`"Main"`** (case-insensitive) and **manual `+` entries** on the Progress Tracker increment `weeklySessionsDone`.
- Non-`Main` workouts (`Warm-up`, `Activation`, `Cooldown`, `Relaxed`, `Accessory`) and **Solo Activities** still create `SessionLogEntity` records (with `countedForGoal = false`), still update **Today's Progress**, and still contribute to **Weekly Active Minutes**.
- Using **Mark Done** on the Home Up Next Workout card (`markWorkoutDoneToday`) follows the same rule using the workout's estimated duration (`estimateWorkoutMinutes(workout) * 60`).
- Manual `−`/`+` adjusts `weeklySessionsDone` directly (clamped `>= 0`). Positive deltas also insert `SessionLogEntity(isManualEntry = true, countedForGoal = true, durationSec = 0)`.

### 5.9 Solo Activities & Local Audio Controller
- `SoloAudioController` manages a single `MediaPlayer` instance with `USAGE_MEDIA` / `CONTENT_TYPE_MUSIC` attributes and exposes `SoloAudioState` via `StateFlow`.
- Single-track playlists use `MediaPlayer.isLooping`; multi-track playlists advance sequentially on completion and wrap to index `0` when `isLooping = true`.
- `resolveAudioDisplayName` queries `OpenableColumns.DISPLAY_NAME`, falling back to URI path segment or `"Audio track"`.
- `persistAudioReadPermission` calls `takePersistableUriPermission(uri, FLAG_GRANT_READ_URI_PERMISSION)` and gracefully ignores `SecurityException` (temporary read permission still works for the active session).
- Missing or corrupt files surface a user-readable `errorMessage` without crashing.

### 5.10 Reminder Scheduling (`VelonReminderScheduler`)
- Scans all **active (non-completed)** routines, their **workouts**, their **workout flows** (with at least 1 valid workout in the routine), and their **solo activities**.
- For each candidate, searches up to **366 days ahead** starting from `max(today, routine.startDateIso)`, skipping dates before `startDateIso`, stopping after `routine.endDateIso` (when `endDateEnabled = true`), matching weekday keys (`Mon`..`Sun`), and requiring trigger time `> now + 5s`.
- Schedules **only the single earliest upcoming alarm** via `AlarmManager.set(AlarmManager.RTC_WAKEUP, bestMillis, pendingIntent)` (request code `4401`). Cancels the alarm if no valid candidate exists.
- When `ReminderReceiver` fires:
  1. Checks `POST_NOTIFICATIONS` permission on Android 13+ before posting.
  2. Shows notification on channel `velon_reminders` tapping through to `MainActivity`.
  3. Uses `goAsync()` to query Room on `Dispatchers.IO` (including flows) and immediately schedules the next upcoming alarm.
- Re-triggered automatically on app start and after routine, workout, flow, solo, completion, import, reset, or clean slate mutations.

### 5.11 JSON Backup Export & Import (`VelonBackupHelper`)
- Export format: JSON object with metadata (`app: "Velon"`, `version: 1`, `exportedAt: <epoch millis>`) and 10 arrays:
  - `routines`
  - `workouts`
  - `rounds`
  - `exercises`
  - `soloActivities`
  - `notes`
  - `quotes`
  - `flows`
  - `progressEntries`
  - `sessionLogs`
- Import validation: Checks `root.optString("app") == "Velon"`. Clears the 8 core tables (plus `progressEntries` / `sessionLogs` only when those arrays are present in the JSON for backward compatibility with older backups) and inserts parsed rows preserving IDs and defaults for newly added fields (e.g., `tag` defaults to `"Main"`).
- **Note:** Backup export/import covers all Room tables but does **not** include DataStore `VelonPreferences` (stats, streak, appearance, player toggles).

---

## 6. Reusable Dialogs & Pickers

| Component | Used On | Purpose |
|---|---|---|
| **`FlowEditorDialog`** | Routine Setup | Create/edit a `WorkoutFlowEntity` (name, multi-select routine workouts, reorder sequence up/down, weekday toggles, reminder time). |
| **`FlowSequenceStrip`** | Home, Routine Details, Routine Setup | Read-only ordered display of workout names belonging to a flow. |
| **`VelonTimePickerDialog`** | Routine Setup, Add Exercise (Solo) | Select 24-hour `HH:mm` reminder time (clock dial or keyboard input; respects device 12h/24h format). |
| **`VelonDatePickerDialog`** | Routine Setup, Progress Tracker | Select `yyyy-MM-dd` ISO date with optional `minDateIso` constraint (used for routine start/end dates). |
| **`SoloMusicPromptDialog`** | Home, Routine Details | Shared `AlertDialog` shown before launching a solo activity that has attached audio tracks: `Play Music` vs. `No, Just Timer` + `Loop playlist` switch. |
| **`MotivationQuoteCard`** | Home, Routine Details | Displays current quote; entire card is clickable to open the Motivation Quotes screen. |

# Velon Calm UI Spec

Calm is Velon’s default UI: airy, soft and comforting, in light and dark. Build it in the existing Jetpack Compose app using `velon-calm-app.html` as the visual reference.

## 1. Rules

- Keep existing business logic and data unless this spec changes it. This spec wins on navigation and appearance.
- Names and numbers in the reference are sample data. Bind real state and design true empty states.
- One primary action per view. No card outlines, left accent borders, tick-mark dials, uppercase labels or technical wording.
- No pink with yellow. No emojis.

## 2. Navigation

- Bottom bar has four tabs: **Home, Builder, Focus, Progress**.
- Settings is not a tab. A round gear button at the top right of Home opens it. Settings has a back button and no bottom bar.
- The bar shows on Home, Routine Details, Builder, Focus and Progress only.
- “View Vault” on Progress opens Settings.

## 3. Theme

Add theme ID `calm` as the default for new installs and Reset. It follows the dark mode setting; light is the default. Existing users keep their saved choice. Match system bar icons to the variant and crossfade in 400 ms.

| Token | Light | Dark | Use |
| --- | --- | --- | --- |
| screen | #F7F6FA | #1D1B23 | Background |
| surface | #FFFFFF | #292632 | Cards, bar |
| surface2 | #E8E4F6 | #37324D | Chips, tracks |
| text | #38344A | #EEEBF6 | Primary text |
| muted | #6F6A82 | #ADA7BF | Secondary text |
| accent | #6C639F | #B7AEE3 | Actions, selection, Work |
| onAccent | #FFFFFF | #251F40 | Text on accent |
| success | #4F8A76 | #9CC9B6 | Done, Break |
| prepare | #8A7FC0 | #CFC6F0 | Prepare |
| gradientStart | #E8E4F6 | #37324D | Soft fills |
| gradientEnd | #E2F0EA | #2E3A35 | Soft fills |

## 4. Type, shape, spacing

Font: Figtree, bundled. Screen title 21 to 30 sp / 400 to 500, section title 15 sp / 500, body 13 to 14 sp, caption 11 to 12 sp muted, large numbers 46 to 50 sp light with tabular figures.

- Screen padding 16 to 24 dp; block gap 12 to 20 dp.
- Cards 26 dp corners, soft shadow in light (blur 30, y 10, about 7% alpha), none in dark.
- Buttons are full pills, at least 48 dp tall. Secondary buttons use surface2.
- Inputs and list tiles 18 dp corners, no border.

## 5. Components

- **Segmented control:** full width, equal segments, surface2 track, selected segment surface with accent text.
- **Bottom bar:** surface, 30 dp top corners, 22 dp line icons (1.6 stroke), 11 sp labels; selected is accent and semibold.
- **Hero and quote cards:** 150° gradient. Hero has two faint overlapping circles in the top right. The quote card is clickable.
- **Icons:** edit and delete are always icons, with content descriptions. Players use previous, play/pause and next icons.
- **Dial:** thin accent progress ring, inner gradient disc (84%), light time and caption. No ticks or glow.
- **Dialogs:** surface cards, 26 dp corners.

## 6. Screens

### Home

Date with streak, greeting by time of day, gear button. Then quote card, “Today, X of Y done”, a soft vertical timeline, routines and quick-create actions. The next item expands into the hero card inside the timeline. Keep Play, Mark Done, music prompt, All done, Rest Day and empty states.

### Routines

- **Details:** back, edit icon, routine chips, quote, weekday circles, then Flows, Workouts, Solos, Notes.
- **Setup:** labeled fields, dates, end date switch, workouts with reorder and weekdays, flows, solos, notes.
- **Quotes:** Shuffle/Pinned control, add field, quote cards with pin, edit and delete.

### Builder

- **Library:** Create button, Workouts/Solo control, cards with tag, metadata, reorder, icons and play.
- **Editor:** fields, tag chips, loop stepper, round cards, Add Round, estimate, Save.
- **Round card:** title and caption, Edit order button, two equal tiles (Loops, Break) with steppers, one tappable row per exercise, Add Timed and Add Reps side by side. Exercise edit and delete live on the exercise page.
- **Add exercise / solo:** full width Timed, Reps, Solo control, fields, one primary button.

### Player, portrait

Close, title, Flow badge, progress bar, Timed/Reps switch, phase label, dial, exercise name, round controls, Up Next card. Screen tint is the phase color at 8%. **Prepare runs only before the first exercise of a workout**, never between exercises, rounds or loops. Breaks show “NEXT: {name}”. Reps view has set counter, reps stepper, set chips and the existing dynamic action labels.

### Player, landscape

Both views share a vertical progress bar and a stacked column of timer and reps icon buttons; the selected one is filled accent. Tapping switches view without resetting the session.

| View | Center | Right |
| --- | --- | --- |
| Timed | Dial with exercise name below | Context, close, transport icons, Up Next |
| Reps | Set counter, exercise name, large rep count, minus and plus, rest note | Context, close, set chips (done in success), Complete Set button, Up Next |

### Focus

Title, then a Timer/Stopwatch control. Switching mode stops and resets the current one after confirmation if time has elapsed.

- **Timer:** dial counting down, presets 1, 5, 10, 15 min, Reset, start/pause, +1 min.
- **Stopwatch:** dial counting up with a one-minute sweep, Reset, start/pause, Lap, lap list newest first with fastest, average and slowest once there are two laps. Show centiseconds.
- Both offer Save to Activity Log after at least 1 s, logged as a non-goal session of at least 60 s. State survives tab switches using elapsed realtime. A finished timer plays a cue if sound is on.

### Progress

1. Range control: 4 weeks, 3 months, All time.
2. Weekly goal ring with minus and plus.
3. Minutes, Sessions and Best streak tiles with sparklines.
4. Five-week consistency calendar and training mix donut.
5. Exercise trend with a dropdown of logged exercises only.
6. My trackers: user-named values with units, logged any time, no goal or schedule.
7. Habit adherence rings and routine completion card.

### Other

- **Solo player:** dial, pause and Finish, music controls and loop.
- **Summary:** hero with duration, three stats, highlights, View Progress and Back.
- **Settings:** Appearance (Calm, dark mode), Playback switches, Treasure Vault, backup, reset and Clean Slate.

## 7. Data changes

- Add `trackers(id, name, unit, sortOrder)` and `tracker_entries(id, trackerId, value, loggedAtMillis)` with cascade delete. Migrate Room 6 to 7 and include both in backup, Reset and Clean Slate.
- Persist Focus mode and last timer duration in DataStore.
- Derive calendar, mix, streak and tile values from session logs. Exclude zero-duration manual entries from minutes.

## 8. Reference snippets

```css
:root{--screen:#f7f6fa;--surface:#fff;--surface2:#e8e4f6;--text:#38344a;--muted:#6f6a82;--accent:#6c639f}
.dark{--screen:#1d1b23;--surface:#292632;--surface2:#37324d;--text:#eeebf6;--muted:#ada7bf;--accent:#b7aee3}
.card{background:var(--surface);border-radius:26px;box-shadow:0 10px 30px #5a508012}
.dark .card{box-shadow:none}
.hero{background:linear-gradient(150deg,#e8e4f6,#e2f0ea)}
/* dial: thin ring, --v is percent */
.dial::after{content:"";position:absolute;inset:0;border-radius:50%;
  background:conic-gradient(var(--accent) var(--v),var(--surface2) 0);
  mask:radial-gradient(closest-side,#0000 92%,#000 93%)}
```

```js
function nextPhase(phase, hasBreak) {   // PREPARE is set only when a workout loads
  if (phase === 'PREPARE') return 'WORK';
  if (phase === 'WORK' && hasBreak) return 'BREAK';
  return 'WORK';
}
```

## 9. Acceptance checklist

- Four tabs; Settings opens only from the Home gear and View Vault.
- Every screen is correct in light and dark.
- Landscape switches between Timed and Reps without losing progress.
- Timer and Stopwatch both work, survive tab switches and save to the log.
- Prepare appears once per workout.
- Trackers can be created, logged, backed up and restored.
- Reduce motion is respected and touch targets are at least 48 dp.

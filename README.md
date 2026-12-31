# Velon

**Velon** (*Spanish velón*, steady candle or oil lamp, rooted in Latin *vigilāre*, "to keep watch") is a local-first Android workout, routine, and flow tracker built with **Kotlin** and **Jetpack Compose**. Organize structured training into routines, build nested round-based workouts, chain workouts into back-to-back **Flows**, track daily constraints and custom metrics, time sessions with a built-in **Focus** Stopwatch & Countdown Timer (with optional local music), and enjoy a calm, soft low-glare interface in Light or Dark mode.

For a complete functional specification (screens, components, data models, and business rules), see [`APP.md`](./APP.md).

---

## Features

- **Clean Slate by Default** — Fresh installs start with zero sample routines, workouts, solo activities, logs, streaks, or progress entries. Only the **4 built-in motivation quotes** are pre-populated so your dashboard feels calm and ready to build from scratch.
- **Routines & Treasure Vault** — Manage active training routines with start dates (future-start routines are excluded from Today's checklist and Up Next), optional target end dates, weekday schedules (`Mon`–`Sun`), daily notes/constraints (`counter`, `yesno`, or `text`), and an archive (**Treasure Vault**) for completed routines.
- **Workout Builder** — Create workouts with 4 focused tags (`Warm Up`, `Main`, `Cool Down`, `Endurance`), workout-level loop counts, nested rounds (with icon-based delete), round loops/breaks, and **timed** or **rep-based** exercises with live duration estimates.
- **Workout Flows** — Chain multiple workouts inside a routine into an ordered **Flow** with a configurable break between workouts (`breakBetweenWorkoutsSec`) that runs automatically back-to-back in the player.
- **Active Workout Player** — Guided portrait and landscape player with a 5-second prepare countdown, ambient phase glow, chronograph progress ring, rep/set tracker chips, breaks, keep-screen-awake support, and audio cues (per-second ticks, last-5-second countdown cue, and phase-end chime).
- **Solo Activities & Local Music** — Create, edit, and assign standalone or routine-linked solo activities (walks, runs, mobility) with weekday schedules, reminders, and optional local audio playlists via Android's document picker (no broad storage permissions required).
- **Swipeable Builder Library** — Top segmented tabs (**Workouts** | **Solo Activities**) synchronized with a horizontal swipe pager and independent scroll positions. Tap any Workout or Solo Activity card to edit it.
- **Focus (Stopwatch & Timer)** — Dedicated **Focus** tab offering both:
  - **Stopwatch** mode with a 60-tick analog chrono dial, centisecond readout, laps with **Fastest / Average / Slowest** split analytics, background persistence, and save-to-log.
  - **Timer** mode with custom countdown durations, quick **+1m** extension, optional local audio playlists (**Loop** or **Play once**), completion cue, and save-to-log.
- **Progress, Custom Trackers & Weekly Goals** — Track weekly `Main` session goals (with manual `−`/`+` overrides), active time, dynamic **My trackers** custom numeric metrics with trend charts on any date, auto-recorded exercise progression charts (`4W`, `3M`, `All`), and 7-day constraint adherence.
- **Next Card, Today Section & Motivation Quotes** — Separate **Next** card (actionable Flow, Workout, Solo, rest-day preview, or future-start routine card) and **Today** section (progress bar, remaining pill, and session timeline—or a clean empty state when nothing is scheduled), plus a flat editorial quote card (regular italic **Tinos** serif, overlapping top-left quote badge, subtle lavender border, sage accent rule, and watermark) leading to full quote CRUD with Shuffle and Pinned modes.
- **Smart Reminders** — Local `AlarmManager` notifications for active routines' scheduled workouts and assigned/standalone solo activities.
- **Calm Theme (Light & Dark)** — A single **Calm** visual language built around **Figtree** UI typography (**Tinos** serif for quotes), airy lavender & sage tonal palettes, soft shadows, and mostly borderless elevated cards. Switch freely between **Light** *(default)* and **Dark** mode in Settings, where you can also find an **About the name** card explaining *Velon*.
- **Backup & Restore** — Export and import backups as JSON covering all **13 Room tables**, plus **Reset routine schedule** (clears user data, restores Light mode & the 4 built-in quotes) and **Clean slate** (wipes all user data while keeping the 4 built-in quotes).

---

## Navigation

Bottom navigation provides **4 top-level tabs**, with **Settings** accessible from the gear icon next to the streak badge on **Home** (and from **Progress → View Vault**):

| Tab | Route | Screen |
|---|---|---|
| **Home** | `routine` | Daily hub: streak, Settings icon, quote, **Next** card, **Today** progress & timeline, Today's Constraints, active routines, quick create actions |
| **Builder** | `builder` | Swipeable **Workouts** \| **Solo Activities** library (create, reorder, play, edit, delete) |
| **Focus** | `focus` | **Stopwatch** and **Timer** (with optional local music playlists) |
| **Progress** | `progress` | Weekly goal, active time, My trackers, dynamic exercise charts, 7-day constraint adherence, routine milestone |

Additional nested/modal routes include `routine_details`, `routine_setup`, `quotes`, `builder_edit`, `add_exercise/{mode}`, `edit_solo/{soloId}`, `player`, `solo_player/{playMusic}/{loopMusic}`, `summary`, and `settings`.

---

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose + Material 3 (Edge-to-Edge, `WindowInsets` handling, adaptive max-width layouts, Figtree + Tinos serif typography)
- **Navigation:** Navigation Compose
- **Architecture:** MVVM (`VelonViewModel` + `StateFlow` + `VelonRepository`)
- **Local Persistence:** Room SQLite (`velon.db`, **schema v9**, **13 tables**, migrations `1→9`) + Jetpack DataStore (`velon_prefs`)
- **Background & Media:** `AlarmManager` + `BroadcastReceiver` (`ReminderReceiver`), `MediaPlayer` (`SoloAudioController`), `ToneGenerator`
- **Build System:** Gradle (Kotlin DSL) with Version Catalog (`gradle/libs.versions.toml`) and KSP

---

## Project Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt                  # App entry point, NavHost, system bar styling
├── audio/
│   └── SoloAudioController.kt       # Local playlist MediaPlayer wrapper
├── data/
│   ├── Entities.kt                  # Room entities, WORKOUT_TAGS, weekday & future-start helpers
│   ├── PreferencesManager.kt        # DataStore preferences, stats & focus timer settings
│   ├── VelonBackupHelper.kt         # JSON export/import across all 13 tables
│   ├── VelonDao.kt                  # Room DAO queries & clear/insert helpers
│   ├── VelonDatabase.kt             # Room database (v9) & migrations 1→9
│   └── VelonRepository.kt           # Data layer, cascades, clean-slate seeding & quotes
├── reminders/
│   └── VelonReminderScheduler.kt    # AlarmManager scheduler & ReminderReceiver
└── ui/
    ├── VelonViewModel.kt            # Shared UI state, flows, stopwatch, timer & music state
    ├── components/                  # 11 reusable components + VelonStyles.kt style helpers
    ├── screens/                     # 14 Jetpack Compose screen files (13 screens + FocusTimerContent)
    └── theme/                       # 4 files: Material 3 Theme, Type, VelonDesignTokens, VelonPalette
```

---

## Build the APK from the Command Line (No Android Studio Required)

You do **not** need Android Studio or an emulator to build and install Velon. The repository is ready for **ZIP-to-APK**, **GitHub Actions cloud builds**, and **local CLI builds** on Windows, macOS, or Linux.

> **No backend, API keys, or `local.properties` needed:** All user data stays locally on the device, `google-services.json` is optional (passthrough enabled), and `.env.example` requires no edits. Both `./gradlew` and `gradlew.bat` are included, and `debug.keystore.base64` is committed so `debug.keystore` can always be restored automatically when a ZIP/clone omits ignored files.

### Quickest Ways to Turn This Code into an APK

- **Cloud build (zero local installs — best for low-spec PCs):** Push/upload this repository to GitHub and the included [`.github/workflows/build-apk.yml`](./.github/workflows/build-apk.yml) workflow automatically builds and uploads `app-debug.apk` as a downloadable artifact under the **Actions** tab (you can also trigger it manually via **Run workflow**).
- **One-command local build** (once JDK 17 + Android SDK are installed below):
  - **Linux / macOS:** `./build-apk.sh` *(add `--low-ram` for 4–8 GB machines, or `--release` with `KEYSTORE_PATH` / `STORE_PASSWORD` / `KEY_PASSWORD`)*
  - **Windows (PowerShell):** `.\build-apk.ps1` *(add `-LowRam` or `-Release`)*

---

### Step 1: Install Java (JDK 17)

Gradle 9 / Android Gradle Plugin 9 requires **JDK 17 or 21** to run the build tools (even though the app code targets Java 11).

- **Recommended:** Download **Eclipse Temurin JDK 17** from [adoptium.net](https://adoptium.net/).
- **Linux (Ubuntu/Debian):**
  ```bash
  sudo apt update && sudo apt install -y openjdk-17-jdk unzip curl
  ```
- **macOS (Homebrew):**
  ```bash
  brew install openjdk@17
  ```
- **Windows (winget):**
  ```powershell
  winget install EclipseAdoptium.Temurin.17.JDK
  ```

Verify Java is installed (you should see version `17.x.x` or `21.x.x`):
```bash
java -version
```

---

### Step 2: Install Android Command-Line Tools Only

Download only the **Command line tools only** ZIP (~150 MB) from [developer.android.com/studio#command-tools](https://developer.android.com/studio#command-tools) — scroll down past the big Android Studio download button to the **Command line tools only** section and grab the ZIP for your OS.

Unzip it into the exact `cmdline-tools/latest/` folder structure expected by Android's `sdkmanager`:

**Linux / macOS:**
```bash
mkdir -p "$HOME/Android/Sdk/cmdline-tools"
unzip commandlinetools-*.zip -d "$HOME/Android/Sdk/cmdline-tools"
mv "$HOME/Android/Sdk/cmdline-tools/cmdline-tools" "$HOME/Android/Sdk/cmdline-tools/latest"
```

**Windows (PowerShell):**
```powershell
New-Item -ItemType Directory -Force -Path "$env:LOCALAPPDATA\Android\Sdk\cmdline-tools"
Expand-Archive -Path "$HOME\Downloads\commandlinetools-win-*.zip" -DestinationPath "$env:LOCALAPPDATA\Android\Sdk\cmdline-tools"
Rename-Item "$env:LOCALAPPDATA\Android\Sdk\cmdline-tools\cmdline-tools" "latest"
```

> **Important:** Make sure the file `sdkmanager` (or `sdkmanager.bat`) ends up at `.../Android/Sdk/cmdline-tools/latest/bin/sdkmanager` — **not** `cmdline-tools/cmdline-tools/bin/`.

---

### Step 3: Set Environment Variables

Add `ANDROID_HOME` and update `PATH` so Gradle and your terminal can find the SDK and `adb`.

**Linux / macOS** (add to `~/.bashrc` or `~/.zshrc`, then run `source ~/.bashrc` or reopen your terminal):
```bash
export ANDROID_HOME="$HOME/Android/Sdk"
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH"
```

**Windows (PowerShell — run once for your user account, then reopen PowerShell):**
```powershell
[Environment]::SetEnvironmentVariable("ANDROID_HOME", "$env:LOCALAPPDATA\Android\Sdk", "User")
$oldPath = [Environment]::GetEnvironmentVariable("Path", "User")
[Environment]::SetEnvironmentVariable("Path", "$env:LOCALAPPDATA\Android\Sdk\cmdline-tools\latest\bin;$env:LOCALAPPDATA\Android\Sdk\platform-tools;$oldPath", "User")
```

Verify `sdkmanager` works:
```bash
sdkmanager --version
```

---

### Step 4: Accept Licenses & Install the Required SDK

This project uses `minSdk = 24`, `compileSdk = 37`, and `targetSdk = 37`. Run these two commands to accept Android licenses and download the SDK platform and `adb`:

```bash
sdkmanager --licenses
sdkmanager "platform-tools" "platforms;android-37.0" "build-tools;37.0.0"
```

*(Type `y` and press Enter when prompted to accept licenses.)*

> If `"platforms;android-37.0"` isn't listed yet in your channel, check available IDs with `sdkmanager --list | grep "platforms;android-"`.

---

### Step 5: Ensure `debug.keystore` Exists in the Project Root

This project's debug build signs APKs with `debug.keystore` in the repository root (password `android`, alias `androiddebugkey`). If `debug.keystore` is not already present (some clones only include `debug.keystore.base64`):

**Linux / macOS:**
```bash
base64 -d debug.keystore.base64 > debug.keystore
```

**Windows (PowerShell):**
```powershell
[IO.File]::WriteAllBytes("debug.keystore", [Convert]::FromBase64String((Get-Content debug.keystore.base64 -Raw)))
```

*(If `debug.keystore.base64` is missing or empty, you can generate your own debug keystore with `keytool` — it comes included with JDK 17:)*
```bash
keytool -genkeypair -v -keystore debug.keystore -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
```

---

### Step 6: Build the APK

From the repository root folder:

**Linux / macOS:**
```bash
chmod +x gradlew
./gradlew :app:assembleDebug
```

**Windows (PowerShell / Command Prompt):**
```powershell
.\gradlew.bat :app:assembleDebug
```

- **First build takes several minutes:** Gradle automatically downloads **Gradle 9.3.1** and all dependencies into your user cache. Subsequent builds are much faster.
- **Output APK location:**
  ```text
  app/build/outputs/apk/debug/app-debug.apk
  ```

#### Low-RAM Machines
If your computer has limited memory (e.g., 4–8 GB RAM) and the build runs out of memory or slows down your system, pass a smaller memory cap and turn off the background daemon:
```bash
./gradlew :app:assembleDebug --no-daemon -Dorg.gradle.jvmargs="-Xmx1536m"
```
*(On Windows, use `.\gradlew.bat` instead of `./gradlew`.)*

---

### Step 7: Install the APK on Your Android Phone

You don't need an emulator — install directly on any Android 7.0+ (API 24+) phone:

- **Option A — Simple copy:** Copy `app/build/outputs/apk/debug/app-debug.apk` to your phone (USB file transfer, Drive, etc.), tap it in your phone's file manager, and allow "Install unknown apps" if prompted.
- **Option B — Via USB & `adb`:**
  1. On your phone, go to **Settings → About phone** and tap **Build number** 7 times to enable Developer options.
  2. Go to **Settings → System → Developer options** and enable **USB debugging**.
  3. Plug your phone in via USB, approve the prompt on the phone, and run:
     ```bash
     adb devices
     adb install -r app/build/outputs/apk/debug/app-debug.apk
     ```

---

### Optional: Run Unit Tests
```bash
./gradlew :app:testDebugUnitTest
```

---

### Common CLI Troubleshooting

| Error | Fix |
|---|---|
| `SDK location not found` | Confirm `ANDROID_HOME` is set (`echo $ANDROID_HOME` / `echo $env:ANDROID_HOME`) and points to the folder containing `platforms/` and `platform-tools/`, then reopen your terminal. |
| `You have not accepted the license agreements` | Run `sdkmanager --licenses` and press `y` for all prompts. |
| `Android Gradle plugin requires Java 17` / class version error | Check `java -version` and point `JAVA_HOME` to your JDK 17/21 installation. |
| `Keystore file '.../debug.keystore' not found` | Run `./build-apk.sh` / `.\build-apk.ps1`, or complete **Step 5** above to decode `debug.keystore.base64` (or generate `debug.keystore` with `keytool`). |
| `Permission denied: ./gradlew` (Linux/macOS) | Run `chmod +x gradlew build-apk.sh` once from the repository root. |
| Build fails with `OutOfMemoryError` | Run with `./build-apk.sh --low-ram` (or `--no-daemon -Dorg.gradle.jvmargs="-Xmx1536m"`) and close heavy apps while building. |

---

## Permissions

- **`POST_NOTIFICATIONS`** — Runtime permission requested on Android 13+ for workout and solo activity reminder notifications.
- **Local Audio & Backups** — Accessed exclusively via the Android Storage Access Framework (`OpenMultipleDocuments` / `CreateDocument` / `OpenDocument`), avoiding broad storage permissions.

---

## Documentation

- [`APP.md`](./APP.md) — Complete functional specification, screen-by-screen breakdown, Room **v9** schema, DataStore keys, and core business logic.

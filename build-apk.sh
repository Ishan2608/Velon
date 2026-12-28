#!/usr/bin/env bash
set -euo pipefail

# Velon one-command CLI APK builder (Linux / macOS)
# Usage:
#   ./build-apk.sh             # Build signed debug APK
#   ./build-apk.sh --low-ram   # Build debug APK with capped memory (no daemon)
#   ./build-apk.sh --release   # Build release APK (requires keystore env vars)

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$ROOT_DIR"

BUILD_VARIANT="debug"
LOW_RAM=false

for arg in "$@"; do
  case "$arg" in
    --low-ram) LOW_RAM=true ;;
    --release) BUILD_VARIANT="release" ;;
    --debug)   BUILD_VARIANT="debug" ;;
    -h|--help)
      echo "Usage: ./build-apk.sh [--debug|--release] [--low-ram]"
      exit 0
      ;;
    *)
      echo "Unknown option: $arg" >&2
      echo "Usage: ./build-apk.sh [--debug|--release] [--low-ram]" >&2
      exit 1
      ;;
  esac
done

# 1. Verify Java 17+
if ! command -v java >/dev/null 2>&1; then
  echo "ERROR: Java is not installed. Install JDK 17 (or 21) and try again." >&2
  exit 1
fi

JAVA_MAJOR="$(java -version 2>&1 | awk -F '"' '/version/ {print $2}' | awk -F '.' '{print ($1 == "1" ? $2 : $1)}')"
if [[ -z "$JAVA_MAJOR" || "$JAVA_MAJOR" -lt 17 ]]; then
  echo "ERROR: JDK 17 or newer is required to run Gradle 9 / AGP 9 (found Java ${JAVA_MAJOR:-unknown})." >&2
  exit 1
fi

# 2. Locate Android SDK
if [[ -z "${ANDROID_HOME:-}" && -z "${ANDROID_SDK_ROOT:-}" ]]; then
  for candidate in "$HOME/Android/Sdk" "$HOME/Library/Android/sdk" "/opt/android/sdk"; do
    if [[ -d "$candidate" ]]; then
      export ANDROID_HOME="$candidate"
      export ANDROID_SDK_ROOT="$candidate"
      break
    fi
  done
fi

if [[ -z "${ANDROID_HOME:-}" && -n "${ANDROID_SDK_ROOT:-}" ]]; then
  export ANDROID_HOME="$ANDROID_SDK_ROOT"
fi
if [[ -z "${ANDROID_SDK_ROOT:-}" && -n "${ANDROID_HOME:-}" ]]; then
  export ANDROID_SDK_ROOT="$ANDROID_HOME"
fi

if [[ -z "${ANDROID_HOME:-}" || ! -d "$ANDROID_HOME" ]]; then
  echo "ERROR: Android SDK not found. Set ANDROID_HOME to your Android SDK directory." >&2
  echo "See README.md for CLI-only setup instructions." >&2
  exit 1
fi

# 3. Ensure signing keystore exists
if [[ "$BUILD_VARIANT" == "debug" ]]; then
  if [[ ! -f "$ROOT_DIR/debug.keystore" ]]; then
    if [[ -f "$ROOT_DIR/debug.keystore.base64" ]]; then
      echo "Restoring debug.keystore from debug.keystore.base64..."
      if base64 --help 2>&1 | grep -q -- '-d'; then
        base64 -d "$ROOT_DIR/debug.keystore.base64" > "$ROOT_DIR/debug.keystore"
      else
        base64 -D -i "$ROOT_DIR/debug.keystore.base64" -o "$ROOT_DIR/debug.keystore"
      fi
    elif command -v keytool >/dev/null 2>&1; then
      echo "Generating a fresh debug.keystore..."
      keytool -genkeypair -noprompt \
        -keystore "$ROOT_DIR/debug.keystore" \
        -storepass android \
        -alias androiddebugkey \
        -keypass android \
        -keyalg RSA -keysize 2048 -validity 10000 \
        -dname "CN=Android Debug,O=Android,C=US"
    else
      echo "ERROR: debug.keystore is missing and neither debug.keystore.base64 nor keytool is available." >&2
      exit 1
    fi
  fi
  GRADLE_TASK=":app:assembleDebug"
  OUTPUT_APK="app/build/outputs/apk/debug/app-debug.apk"
else
  KEYSTORE_FILE="${KEYSTORE_PATH:-$ROOT_DIR/my-upload-key.jks}"
  if [[ ! -f "$KEYSTORE_FILE" || -z "${STORE_PASSWORD:-}" || -z "${KEY_PASSWORD:-}" ]]; then
    echo "ERROR: Release build requires a keystore file at KEYSTORE_PATH (default: ./my-upload-key.jks) plus STORE_PASSWORD and KEY_PASSWORD env vars." >&2
    exit 1
  fi
  GRADLE_TASK=":app:assembleRelease"
  OUTPUT_APK="app/build/outputs/apk/release/app-release.apk"
fi

# 4. Build APK with Gradle wrapper
chmod +x "$ROOT_DIR/gradlew"
GRADLE_ARGS=("$GRADLE_TASK")
if [[ "$LOW_RAM" == true ]]; then
  echo "Building in low-RAM mode (--no-daemon, -Xmx1536m)..."
  GRADLE_ARGS+=("--no-daemon" "-Dorg.gradle.jvmargs=-Xmx1536m -Dfile.encoding=UTF-8")
fi

"$ROOT_DIR/gradlew" "${GRADLE_ARGS[@]}"

if [[ -f "$ROOT_DIR/$OUTPUT_APK" ]]; then
  APK_SIZE="$(du -h "$ROOT_DIR/$OUTPUT_APK" | awk '{print $1}')"
  echo ""
  echo "APK built successfully: $OUTPUT_APK ($APK_SIZE)"
else
  echo "Build completed, but expected APK was not found at $OUTPUT_APK." >&2
  exit 1
fi

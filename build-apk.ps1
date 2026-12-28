<#
Velon one-command CLI APK builder (Windows PowerShell)
Usage:
  .\build-apk.ps1             # Build signed debug APK
  .\build-apk.ps1 -LowRam     # Build debug APK with capped memory (no daemon)
  .\build-apk.ps1 -Release    # Build release APK (requires keystore env vars)
#>
param(
    [switch]$LowRam,
    [switch]$Release
)

$ErrorActionPreference = "Stop"
$RootDir = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $RootDir

# 1. Verify Java 17+
$JavaCmd = Get-Command java -ErrorAction SilentlyContinue
if (-not $JavaCmd) {
    Write-Error "Java is not installed. Install JDK 17 (or 21) and try again."
    exit 1
}

$JavaVersionLine = (& java -version 2>&1 | Select-Object -First 1).ToString()
if ($JavaVersionLine -match '"(\d+)(?:\.(\d+))?') {
    $Major = if ($Matches[1] -eq "1" -and $Matches[2]) { [int]$Matches[2] } else { [int]$Matches[1] }
    if ($Major -lt 17) {
        Write-Error "JDK 17 or newer is required to run Gradle 9 / AGP 9 (found Java $Major)."
        exit 1
    }
}

# 2. Locate Android SDK
if (-not $env:ANDROID_HOME -and -not $env:ANDROID_SDK_ROOT) {
    $DefaultSdk = Join-Path $env:LOCALAPPDATA "Android\Sdk"
    if (Test-Path $DefaultSdk) {
        $env:ANDROID_HOME = $DefaultSdk
        $env:ANDROID_SDK_ROOT = $DefaultSdk
    }
}
if (-not $env:ANDROID_HOME -and $env:ANDROID_SDK_ROOT) { $env:ANDROID_HOME = $env:ANDROID_SDK_ROOT }
if (-not $env:ANDROID_SDK_ROOT -and $env:ANDROID_HOME) { $env:ANDROID_SDK_ROOT = $env:ANDROID_HOME }

if (-not $env:ANDROID_HOME -or -not (Test-Path $env:ANDROID_HOME)) {
    Write-Error "Android SDK not found. Set ANDROID_HOME to your Android SDK directory. See README.md for CLI-only setup instructions."
    exit 1
}

# 3. Ensure signing keystore exists
if (-not $Release) {
    $DebugKeystore = Join-Path $RootDir "debug.keystore"
    $DebugKeystoreB64 = Join-Path $RootDir "debug.keystore.base64"
    if (-not (Test-Path $DebugKeystore)) {
        if (Test-Path $DebugKeystoreB64) {
            Write-Host "Restoring debug.keystore from debug.keystore.base64..."
            $B64 = (Get-Content $DebugKeystoreB64 -Raw).Trim()
            [IO.File]::WriteAllBytes($DebugKeystore, [Convert]::FromBase64String($B64))
        } elseif (Get-Command keytool -ErrorAction SilentlyContinue) {
            Write-Host "Generating a fresh debug.keystore..."
            & keytool -genkeypair -noprompt `
                -keystore $DebugKeystore `
                -storepass android `
                -alias androiddebugkey `
                -keypass android `
                -keyalg RSA -keysize 2048 -validity 10000 `
                -dname "CN=Android Debug,O=Android,C=US"
        } else {
            Write-Error "debug.keystore is missing and neither debug.keystore.base64 nor keytool is available."
            exit 1
        }
    }
    $GradleTask = ":app:assembleDebug"
    $OutputApk = Join-Path $RootDir "app\build\outputs\apk\debug\app-debug.apk"
} else {
    $KeystorePath = if ($env:KEYSTORE_PATH) { $env:KEYSTORE_PATH } else { Join-Path $RootDir "my-upload-key.jks" }
    if (-not (Test-Path $KeystorePath) -or -not $env:STORE_PASSWORD -or -not $env:KEY_PASSWORD) {
        Write-Error "Release build requires a keystore file at KEYSTORE_PATH (default: .\my-upload-key.jks) plus STORE_PASSWORD and KEY_PASSWORD env vars."
        exit 1
    }
    $GradleTask = ":app:assembleRelease"
    $OutputApk = Join-Path $RootDir "app\build\outputs\apk\release\app-release.apk"
}

# 4. Build APK with Gradle wrapper
$GradleArgs = @($GradleTask)
if ($LowRam) {
    Write-Host "Building in low-RAM mode (--no-daemon, -Xmx1536m)..."
    $GradleArgs += @("--no-daemon", "-Dorg.gradle.jvmargs=-Xmx1536m -Dfile.encoding=UTF-8")
}

& (Join-Path $RootDir "gradlew.bat") @GradleArgs
if ($LASTEXITCODE -ne 0) {
    exit $LASTEXITCODE
}

if (Test-Path $OutputApk) {
    $SizeMB = [math]::Round((Get-Item $OutputApk).Length / 1MB, 2)
    Write-Host ""
    Write-Host "APK built successfully: $OutputApk ($SizeMB MB)"
} else {
    Write-Error "Build completed, but expected APK was not found at $OutputApk."
    exit 1
}

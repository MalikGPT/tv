# Build the APK
**Option A: GitHub Actions.** Actions → "Build Fire TV APK" → Run workflow → download the `apple-tv-experience-apk` artifact (debug-signed, sideloadable).

**Option B: Android Studio.** Open `fire-tv-app/`, let Studio sync, then Build → Build APK(s).

**Sideload:** TV Settings → My Fire TV → Developer Options → enable ADB debugging and "Install unknown apps". Then use the Downloader app or `adb connect <tv-ip>` + `adb install app-debug.apk`.

Targets Fire OS 6+ (Android 7.1+, minSdk 25).

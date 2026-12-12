# Warden TV (Phase 0/1: standalone TV app)

Locks apps on an Android TV behind an admin PIN, with timed unlocks.

## Get the APK (no Android Studio)
1. Create a **public** GitHub repo and upload the contents of this folder (keep the `.github` folder).
2. Open the **Actions** tab -> "Build APK" runs automatically (or press *Run workflow*).
3. When green: open the run -> **Artifacts -> wardentv-apk**, or use the rolling release:
   `https://github.com/<user>/<repo>/releases/download/latest/wardentv.apk`

## Install on the TV box
- TV: Settings -> Device Preferences -> About -> tap "Build" 7 times -> Developer options.
- Allow "Unknown sources" for the Downloader app, install **Downloader** from the Play Store,
  and enter the release URL above. Or use `adb install wardentv.apk`.

## First run
1. Open **Warden TV**, create a PIN (remote number keys or on-screen pad).
2. Press **Enable guard service** and switch on "Warden TV Guard" in Accessibility.
   If the TV has no Accessibility screen, enable it with adb:
   ```
   adb shell settings put secure enabled_accessibility_services app.wardentv/app.wardentv.GuardService
   adb shell settings put secure accessibility_enabled 1
   ```
3. Toggle apps to LOCKED. Settings and the package installer are locked by default.
4. Open a locked app -> PIN screen -> choose 15 min / 30 min / 1 h / 2 h.

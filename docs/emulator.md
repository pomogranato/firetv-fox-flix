# Emulator testing

CI (`.github/workflows/ci.yml`) boots a headless **Android TV (API 30, x86)** emulator on
GitHub Actions, installs the APK, drives the D-pad via `adb shell input keyevent`, and
asserts logcat markers (`ADBLOCK_ENABLED`, `UPDATER_CHECK`, `PAGE_STARTED`, `NAV_MODE`)
plus absence of `FATAL EXCEPTION`. Screenshots and logcat are uploaded as artifacts.

## Reproduce locally

Requires: Android SDK with emulator + platform-tools, JDK 17, Gradle 8.7+.

```bash
# 1. Install the Android TV system image
yes | sdkmanager "system-images;android-30;android-tv;x86"

# 2. Create an AVD (Fire TV-like: 1080p TV profile)
echo no | avdmanager create avd -n ffx \
  -k "system-images;android-30;android-tv;x86" -d tv_1080p --force

# 3. Build the APK
gradle :app:assembleDebug

# 4. Boot and install
emulator -avd ffx -gpu swiftshader_indirect &
adb wait-for-device
adb shell 'while [ "$(getprop sys.boot_completed)" != "1" ]; do sleep 2; done'
adb install app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.pomogranato.firetvfox/.MainActivity

# 5. Drive the remote
adb shell input keyevent 22   # DPAD_RIGHT
adb shell input keyevent 23   # DPAD_CENTER (click at cursor)
adb shell input keyevent 1    # MENU (toggle cursor/scroll mode)

# 6. Inspect
adb logcat -d | grep FFX
adb exec-out screencap -p > screenshot.png
```

## Fire TV parity notes

- The Android TV image is the closest freely-available stand-in for a Fire TV Stick:
  same D-pad/remote interaction model, no touchscreen, leanback launcher.
- Amazon also publishes Fire TV emulator images with their Appstore SDK add-ons; if a
  test depends on Fire-OS-specific behavior (e.g. Widevine L3 quirks on older Fire OS 5
  sticks), install Amazon's image the same way and repeat the steps above.
- DRM caveat: emulator Widevine is L3/limited and some DRM content refuses to play in
  emulators at all. Playback verification belongs on the real stick (see
  [m1-spike.md](m1-spike.md)); the emulator smoke test verifies app behavior, navigation,
  the blocker, and the updater — not video playback.

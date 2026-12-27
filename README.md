# Han Launcher

[![Android CI](https://github.com/hangxn/han-launcher/actions/workflows/android.yml/badge.svg)](https://github.com/hangxn/han-launcher/actions/workflows/android.yml)
[![license](https://img.shields.io/badge/license-Apache%20License%202.0-blue.svg?style=flat)](https://www.apache.org/licenses/LICENSE-2.0)

Han Launcher is an Android home-screen launcher based on the AOSP
[Launcher3](https://android.googlesource.com/platform/packages/apps/Launcher3)
codebase (synced to `android-14.0.0_r1`), via the
[LauncherC](https://github.com/liu-wanshun/LauncherC) Gradle port that makes
Launcher3 buildable with Android Studio / Gradle outside a full AOSP tree.

This fork rebrands the app as **Han Launcher** (applicationId
`com.hangxn.hanlauncher`, black-and-white HX icon) and ships a single
universal APK:

- **Android 9.0 (API 28) and up** — one APK, no per-version variants
- No root required; install it like a normal app and set it as the
  default home app
- Without QuickStep: recents and system gesture navigation stay with
  your phone's system, the home screen and app drawer are Han Launcher

## Install

1. Download the APK from the
   [latest GitHub Actions run](https://github.com/hangxn/han-launcher/actions)
   (artifact "Release APK") or from
   [Releases](https://github.com/hangxn/han-launcher/releases) when available.
2. Open the APK on your phone and allow installation from your browser /
   file manager if Android asks.
3. Press Home, choose **Han Launcher**, and tap **Always** — or set it in
   Settings → Apps → Default apps → Home app.

To go back, pick your previous launcher in the same Default apps screen,
or uninstall Han Launcher.

## Build

Requires JDK 17 and the Android SDK (compileSdk 34).

```bash
./gradlew assembleChairWithoutQuickstepRelease
```

The APK is written to
`build/outputs/apk/chairWithoutQuickstep/release/`.
Without a `keystore.properties` file the release build is signed with the
debug key, which is fine for personal use; create your own keystore before
distributing builds you want to update in place.

CI builds the same variant on every push to the `c14` branch and uploads
the APK as the "Release APK" workflow artifact.

## Credits and license

Han Launcher is a fork. The launcher code is AOSP Launcher3 by The Android
Open Source Project; the Gradle build structure comes from
[liu-wanshun/LauncherC](https://github.com/liu-wanshun/LauncherC). See
[NOTICE](NOTICE) for attribution details.

Licensed under the Apache License, Version 2.0. See [LICENSE](LICENSE).

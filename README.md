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

## What's new in v2.6.0

- **Smart sidebar (edge panel)**: a thin handle on the screen edge
  (right by default) — tap it or swipe it inward and a liquid-glass
  panel slides in with your pinned apps (tap to launch, long-press to
  unpin, "+" to pin more, up to 12, order kept) plus quick actions:
  flashlight, Han settings, all apps, wallpaper. Settings under
  Gerakan & Animasi: on/off, left/right side, vertical handle
  position, and a pinned-app picker. The panel also opens from the
  long-press home menu ("Sidebar tepi") even with the handle off.
  Honest limit: the sidebar lives inside the launcher window only
  (no overlay permission), so it does not float over other apps;
  pinned icons are the apps' original icons.

## What's new in v2.5.0

- **Enlarged folders**: long-press any folder → Ukuran 1×1 / 2×1 /
  1×2 / 2×2. Enlarged folders show their contents as real tappable
  icons inside a liquid-glass card (tap an icon to launch it, tap
  empty space or the "+N" cell to open the full folder). Span is
  stored in the layout DB, so it survives restart, backup/restore,
  and per-grid layouts. Growing checks real grid occupancy and
  moves to the first vacant area on the same screen if needed.
- **Smart folder auto-name**: the same long-press menu can name a
  folder after its majority app category (Sosial / Game /
  Produktivitas), plus rename and move (drag) entries.

## What's new in v2.4.0

- **iOS-style grid**: new 4×6 home grid (4 columns, 6 rows, 4-icon
  dock, larger icons, labels on) plus 4×5 and 5×6. The grid picker is
  now a glass sheet with a visual mini-preview per option and a check
  on the active grid. Each grid keeps its own layout database, so
  switching grids never destroys another grid's layout.
- **Drawer auto-categories**: Semua / Sosial / Game / Produktivitas /
  Lainnya chips at the bottom of the drawer (toggleable), classified
  from `ApplicationInfo.category` plus package/label heuristics.
- **Separate drawer grid**: drawer columns Otomatis/3/4/5/6,
  independent of the home grid (applies on launcher restart).
- **Icon corner-radius slider**: system shape, or 0–50% of icon size
  (square → circle), applied via a clip wrapper on icon drawables.
- **Widget transparency slider**: 10–100% opacity for home widgets.

## What's new in v2.3.0

- **Real liquid glass** via [QWEA0/Liquid-Glass-Android](https://github.com/QWEA0/Liquid-Glass-Android)
  (MIT, see NOTICE): SDF refraction + dispersion on API 33+, native
  backdrop blur below, on the dock pill, Google search pill, info pill,
  long-press sheet, and settings preview. Existing glass sliders map to
  tint/blur, dispersion/highlight, and radius, plus a new refraction
  slider and optional sensor highlight. Honest limit: the library
  samples views behind it, so workspace icons refract; the system
  wallpaper (separate window) does not — adaptive tint keeps surfaces
  glassy over any wallpaper. Glass off / B/W saver falls back to the
  previous Han glass drawable.
- **Settings redesign**: category hub with large B/W glass cards
  (Ikon, Layar Utama, Dock & Kaca, Laci Aplikasi, Gerakan & Animasi,
  Lainnya); every existing setting remains reachable.
- **Long-press home menu**: glass sheet with wallpaper thumbnails
  (current + built-in B/W gradients), Wallpaper & gaya, Pengaturan Han,
  Efek Atmosfer, Widget, Edit Layar Utama, Daftar Aplikasi.
- **Efek Atmosfer**: Mati/Redup/Vignette/Cahaya/Kabut ambient overlay
  over the wallpaper under the icons, with intensity slider.
- Fixed flavor resource override that could shadow the Google search
  pill with the AOSP QSB stub.

## What's new in v2.2.0

- **Dock/search geometry fixed**: the base `qsb_widget_height` was 0dp,
  so the Google search pill measured 0px (invisible) and the dock pill
  clipped the dock icons. Hotseat now uses explicit geometry: Google
  search pill above an iPhone-style dock pill that hugs the real icon
  container bounds; icons fully visible and centered.
- **Adjustable liquid glass**: opacity, border intensity, and corner
  radius sliders with live preview, applied to dock, search, folder,
  drawer search, and info pill.
- **iOS dock border toggle**: turn the floating dock pill on/off.
- **Standard mode auto-populate**: switching to Mode Standar places all
  installed apps on home screens; switching back removes only the
  auto-added items, manual layout is preserved.
- **Page scroll effects**: Klasik, Kubus, Kartu, Lipatan, Zoom, Putar,
  Pudar + speed slider, 1:1 finger tracking, reduced-motion aware.

## What's new in v2.1.0

- **iPhone-style floating dock**: the glass pill now hugs the icon row
  (side margins, icons centered) instead of covering the whole hotseat
  area with a tall empty block.
- **Google search bar is back**: the base QSB was an empty stub view, so
  no search bar ever rendered. Han Launcher now ships its own glass
  search pill by the dock (tap = Google search, mic = voice search),
  toggleable in settings, on by default.
- **Liquid glass you can actually see**: much more translucent veil +
  brighter specular edge + top highlight on dock, search, folders, and
  drawer, so the wallpaper shows through.
- **HX app icon everywhere**: the chair flavor's blue-gradient house
  icon no longer overrides the black-and-white HX monogram.
- **Info sekilas** (opt-in): date, next alarm, battery in a glass pill.
- **Optional landscape home layout** toggle.

## What's new in v2.0.0

- **Fixed app-drawer search bar**: the oversized pill and the mismatched
  light-gray band above it in dark mode are gone. The search bar is now a
  normal 52dp pill that follows the theme.
- **Liquid glass**: translucent gradient + specular highlight edge on the
  search bar, dock, folders, and app drawer, with real window backdrop
  blur on Android 12+ while the drawer is open. Toggleable.
- **Smoother motion**: faster, spring-like drawer/folder/page animations.
- **Switchable home-screen models** (own implementation, inspired by the
  mode switchers in OEM launchers):
  - **Standar** — no app drawer (swipe-up disabled), new installs are
    added to the home screen.
  - **Laci** — classic home screen + app drawer.
  - **Sederhana** — 3x3 grid with large icons and labels for readability.
  - Style presets: Han (black-and-white), Kaca cair, Minimal (no home
    labels), Warna dinamis.
- **Icon pack support**: install any ADW/Nova/GO-style icon pack app,
  then pick it in Han settings. `appfilter.xml` mappings plus
  iconback/iconmask/iconupon compositing are supported; unmapped apps
  keep their own icons.
- **Material You**: accent colors follow the wallpaper on Android 12+,
  plus a themed (monochrome) icons toggle.
- **Customization**: grid size (3x3 / 4x4 / 5x5 / 6x5), hide apps,
  show/hide home labels, black-and-white power-saver material.
- **Gestures**: swipe down on the home screen for notifications,
  double-tap to sleep (via an optional accessibility service that only
  locks the screen, or via root).
- **Local backup/restore**: export layout + settings to a zip file and
  restore it later.
- **Optional root features** (off by default, clearly labeled, every
  action asks for confirmation): freeze/unfreeze apps
  (`pm disable-user`, reversible — never uninstalls system apps),
  force-stop, clear cache, decimal system animation scale, restart
  SystemUI, advanced reboot menu (normal/recovery/bootloader).

Settings live under long-press home → Settings → **Han Launcher**.

> Root features need a rooted phone. They are disabled until you
> explicitly turn them on in Han settings and grant the root prompt.
> Freezing system apps can break phone functions — unfreeze them from
> the same menu if something misbehaves. Reboot options restart the
> phone immediately after confirmation.

Planned features and honest status for the full wishlist live in
[ROADMAP.md](ROADMAP.md).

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

# Han Launcher — Roadmap

Honest status for the full feature wishlist. Features are added
gradually per release ("secara berkala"), own implementations only —
no copied OEM code, assets, or branding. Note: Pixel Launcher is
explicitly **not** used as a design reference; where a generic
function overlaps (info widget, themed icons, search), only the
function is implemented, in Han Launcher's own style.

Status key: ✅ done · 🗓 planned (with target) · 🔬 needs research ·
🚫 won't do (with reason; revisit only with explicit per-feature
discussion).

## Shipped in v2.6.0
- Smart sidebar / edge panel: thin edge handle (tap or swipe inward),
  liquid-glass panel with pinned apps (max 12, order kept, long-press
  to unpin, "+" picker) + quick actions (flashlight, settings, all
  apps, wallpaper); side/position/on-off in settings; also opens from
  the long-press home menu. Launcher-window only (no overlay
  permission), so it does not float over other apps

## Shipped in v2.5.0
- Enlarged folders 2×2 / 2×1 / 1×2 with directly tappable contents
  (long-press folder → Ukuran; span persisted in layout DB, occupancy-
  checked resize, glass card, +N overflow cell opens full folder)
- Smart folder auto-name by majority category + rename/move in the
  same long-press folder menu
- Daily upgrade note: this batch was shipped early on request; the
  next daily batch takes the NEXT roadmap item, not enlarged folders

## Shipped in v2.4.0
- iOS-style 4×6 grid (+4×5, 5×6) with visual glass grid picker; per-grid layout DBs
- Drawer auto-category chips (Semua/Sosial/Game/Produktivitas/Lainnya, toggle)
- Separate drawer grid columns (Otomatis/3/4/5/6)
- Icon corner-radius slider (system shape or 0–50%)
- Widget transparency slider (10–100%)
- Enlarged folders deferred to its own batch (shipped in v2.5.0)

## Shipped in v2.3.0
- Real liquid glass (QWEA0/Liquid-Glass-Android, MIT) on dock/search/info/menu/preview
- Settings category-card hub; long-press glass sheet with wallpaper thumbnails
- Efek Atmosfer ambient overlay presets + intensity

## Shipped in v2.2.0
- Dock/search geometry root-cause fix (qsb_widget_height was 0dp)
- Adjustable liquid glass sliders + live preview; iOS dock border toggle
- Standard mode auto-populate (auto-added tracked, manual layout safe)
- Workspace page scroll effects (cube/card/fold/zoom/rotate/fade) + speed

## Shipped in v2.1.0

- Floating iPhone-style glass dock pill (fixes tall empty dock)
- Google search bar restored (own glass QSB pill, toggle, default on)
- Liquid glass rework: real translucency + specular highlight
- HX B/W app icon on every surface (flavor override fixed)
- Info sekilas pill (date/next alarm/battery, opt-in)
- Optional landscape home layout toggle

## Shipped in v2.0.0

- App-drawer search-bar bug fix (52dp pill, theme-correct header)
- Liquid glass material (search, dock, folders, drawer) + real window
  backdrop blur on Android 12+ while the drawer is open
- Smoother spring-like animations (drawer, folder, page settle)
- Switchable models: Standar (no drawer) / Laci (drawer) /
  Sederhana (3×3 large icons) + style presets
- Icon pack support (ADW/Nova/GO `appfilter.xml`, iconback/mask/upon)
- Material You accents (Android 12+) + themed monochrome icons toggle
- Grid size picker, hide apps, home label toggle, B/W saver material
- Gestures: swipe-down notifications, double-tap to sleep
  (accessibility or root)
- Local backup/restore (zip)
- Root (optional, off by default, confirmed per action): freeze/
  unfreeze, force-stop, clear cache, decimal animation scale,
  restart SystemUI, advanced reboot menu
- Notification badges/dots (already in the AOSP base, verified)

## 40-item wishlist status

### Non-root

| # | Feature | Status |
|---|---------|--------|
| 1 | Multi-mode layout (grid/text-list/tile hub/landscape) | ✅ landscape toggle v2.1; 🗓 v3 text-list/tile |
| 2 | Adaptive color / Material You | ✅ v2 |
| 3 | Free grid customization home+drawer separately | ✅ v2 home grid, v2.4 separate drawer grid + iOS 4×6 |
| 4 | Icon pack + shape editor per-app | ✅ v2 icon pack, v2.4 corner-radius slider; per-app later |
| 5 | Dynamic wallpaper / parallax / time-based | 🗓 v3 (parallax first) |
| 6 | Scrollable multi-page dock | 🗓 v3 |
| 7 | Transition effects (cube/card/fold/zoom + speed) | 🗓 v3 |
| 8 | Universal search (apps/contacts/files/calc/…) | 🗓 v2.1 app search improvements, v3 universal |
| 9 | Smart categories / auto app library | ✅ v2.4 drawer category chips |
| 10 | Smart stack widgets | 🗓 v3 |
| 11 | Smart folder (tap = main app, swipe = open) | ✅ v2.5 auto-name + enlarged tappable folders; swipe-open later |
| 12 | Deep gestures (pinch/double-tap/two-finger/per-icon) | ✅ v2 partial (double-tap, swipe-down); 🗓 v3 rest |
| 13 | Edge sidebar panel | ✅ v2.6 (launcher-window only, no overlay) |
| 14 | Left dashboard/feed page | 🗓 v3 |
| 15 | Digital wellbeing timers / Pomodoro | 🗓 v3 |
| 16 | App lock + hidden space (biometric/PIN) | ✅ v2 partial (hide apps); 🗓 v3 lock |
| 17 | Notification badges/preview | ✅ already in base (dots); 🗓 v3 preview |
| 18 | Backup/restore local + Drive | ✅ v2 local zip; 🗓 v3 Drive |
| 19 | Ultra power saver B/W mode | ✅ v2 B/W material (blur off); true system saver needs OEM APIs |
| 20 | Work/personal profile tabs | 🗓 v3 |

### Root

| # | Feature | Status |
|---|---------|--------|
| 21 | App freezer | ✅ v2 (`pm disable-user`, reversible) |
| 22 | Bloatware uninstaller (system-app deletion) | 🚫 deleting system apps is irreversible and can brick updates; freeze/disable (21) is the safe equivalent |
| 23 | Root activity launcher | 🗓 v3 |
| 24 | Full backup APK+data | 🗓 v3 |
| 25 | Mass cache clear / force-stop | ✅ v2 per-app with confirmation; mass mode later if wanted |
| 26 | App ops manager | 🗓 v3 |
| 27 | Per-app CPU/GPU performance profiles | 🚫 device-specific clock control, thermal risk |
| 28 | Per-app refresh rate | 🗓 v3 research per device |
| 29 | Charging limit toggle | 🚫 device-specific sysfs nodes, battery-safety risk |
| 30 | Resolution/DPI switcher | 🗓 v3 (`wm density`, reversible) |
| 31 | QuickSwitch / recents provider | 🗓 v3 research (needs QuickStep priv-app path) |
| 32 | Advanced reboot menu | ✅ v2 |
| 33 | Status/nav bar modification | 🚫 ROM-dependent, breaks per OEM update |
| 34 | Font / boot animation changer | 🚫 system partition replacement, bootloop risk |
| 35 | System animation scale decimals | ✅ v2 (root; also possible via WRITE_SECURE_SETTINGS) |
| 36 | Per-app firewall | 🚫 iptables rules are fragile and can silently break connectivity |
| 37 | Hosts ad-blocker toggle | 🚫 edits system hosts; use a DNS-based blocker instead |
| 38 | Fake location / device spoofing | 🚫 spoofing tooling, out of scope for a launcher |
| 39 | Arbitrary root shell shortcuts | 🚫 unrestricted root shell from home screen is a security hole |
| 40 | System log/junk cleaner | 🚫 deleting system logs/tombstones hides crash evidence, no real benefit |

## 5-OS feature list (phased)

Own implementations only; no copied OS assets or branding.

### v2.1 candidates

- ✅ Info sekilas pill v2.1 (date/alarm/battery; weather/calendar later)
- ✅ Auto app-library categories in the drawer v2.4
- ✅ Enlarged folders (2×2 / 2×1 / 1×2, tappable icons inside) v2.5
- ✅ Icon corner-radius slider v2.4 (label-size later)
- ✅ Widget transparency slider v2.4 (10–100%)
- ✅ Auto landscape home layout toggle v2.1
- ✅ Separate drawer grid size v2.4

### v3 candidates

- Smart stack interactive widgets / widget stack
- Icon pull-down one-hand gesture
- Super folders/icons (1×2 / 2×1 / 2×2 cards)
- Modular bento widget/control center
- Pop-up / split-screen shortcuts from icon long-press
- Bottom-focused reachability layout option
- Frosted-glass refinements + spring overscroll physics tuning
- Adaptive app open/close animation from icon position

### Research / won't do

- 🔬 Wallpaper depth effect — needs subject segmentation of the
  wallpaper image; research on-device ML cost first.
- 🚫 Dynamic/live icons for third-party apps — apps don't expose
  live icon content to launchers; only own-widget approximations.
- 🚫 System blur radius / status bar / instant font mods —
  ROM-dependent system modifications, break per OEM update.
- ✅ Already in v2 from this list: frosted glass, themed icons,
  spring-like motion, decimal animation scale (root).

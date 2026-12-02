# Sidekick

<p align="center">
  <strong>A 100% offline, Material 3 floating assistive touch dock &amp; radial Quick Ball for Android.</strong>
</p>

<p align="center">
  <a href="https://github.com/labibrafat/Sidekick/actions/workflows/android.yml">
    <img src="https://github.com/labibrafat/Sidekick/actions/workflows/android.yml/badge.svg" alt="Android CI">
  </a>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?logo=android&logoColor=white" alt="Android 8.0+">
  <img src="https://img.shields.io/badge/Network-100%25%20Offline-0EA5E9" alt="100% Offline">
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/License-MIT-blue.svg" alt="MIT License">
  </a>
  <a href="https://github.com/labibrafat/Sidekick/releases/latest">
    <img src="https://img.shields.io/github/v/release/labibrafat/Sidekick?label=Download%20Latest%20APK&logo=android&color=3DDC84" alt="Download Latest APK">
  </a>
</p>

**Sidekick** puts one-handed system shortcuts, global navigation actions, and app launchers right at your thumb along the screen edge, rendered above any app via Android's Accessibility Overlay with **zero network permissions**.

---

## Screenshots

| Pitch Black AMOLED Hub | Light + Wallpaper Accent |
| :---: | :---: |
| <img src="docs/screenshots/hub-pitch-black.png" width="280" alt="Pitch Black AMOLED Hub"> | <img src="docs/screenshots/hub-light-dynamic.png" width="280" alt="Light Wallpaper Accent Hub"> |

| Gestures, Pill & Haptics | Live Flick-to-Select Radial Menu |
| :---: | :---: |
| <img src="docs/screenshots/gestures-settings.png" width="280" alt="Gestures and Pill Settings"> | <img src="docs/screenshots/live-flick-overlay.png" width="280" alt="Live Radial Quick Ball Overlay"> |

---

## Key Features

### One-Handed Pill & Radial Quick Ball
- **Dual Interaction Modes**: Choose between **Click-to-Select** (tap pill to expand the ball + radial shortcut arc, tap to trigger, tap center `X` ball to collapse/stash) or **Flick-to-Select** (swipe outward in one continuous gesture and release on a shortcut).
- **Up to 9 Reorderable Shortcuts**: Assign system navigation (`Back`, `Home`, `Recents`, `Lock Screen`, `Screenshot`, `Split Screen`, `Notifications`, `Quick Settings`, `Power Dialog`), utilities (`Flashlight`, `On`/`Off`, `Camera`, `Video Camera`, `AI Assistant`), audio & display (`Sound Modes`, `Mute`, `Vibrate`, `Do Not Disturb`, `Media Volume`, `Media Controls`, `Auto-Brightness`), or launch any installed app.
- **Controlled Drag & Edge Snapping**: Optional **Hold to Drag & Reposition** toggle (disabled by default to prevent accidental drags), separate **Edge Distance** visual offset slider and **Touch Target Width** slider, plus independent Portrait/Landscape edge memory.

### Material 3 & Pitch Black Styling
- **Full App Appearance Controls**: Switch between **System**, **Light**, and **Dark**, toggle **Material You Wallpaper Accent**, or enable true **`#000000` Pitch Black AMOLED** surfaces.
- **Overlay Theming**: Auto-sync with Material You dynamic colors, pick from **85 preset themes**, or use the custom **HSV color picker** with hex input to dial in any accent, plus an independent **Edge Pill Color** mode (`Match Theme`, `High Contrast`, or `Custom`) with live wallpaper visibility checks.
- **Shape & Connector Library**: Customize **11 Pill Styles**, **10 Ball Shapes**, **8 Shortcut Display Styles**, **5 System Icon Packs**, Borders, and **20 Connector Styles**, previewed live in visual style grids and a centered, edge-mirrored radial preview.

### Haptics & Motion
- **Distinct Haptic Levels**: Noticeably differentiated `Light`, `Medium`, and `Strong` waveform amplitudes/durations.
- **Detent & Launch Feedback**: Subtle hover ticks while dragging across radial shortcuts in Flick mode, bouncy `OvershootInterpolator` popup reveal, and configurable `None` / `Single` / `Double` shortcut launch confirmation haptics.

---

## 100% Offline & Private by Design

Sidekick has **no `INTERNET` permission**, **no `REQUEST_INSTALL_PACKAGES` permission**, no analytics, no telemetry, and no network calls anywhere in its manifest or code.

- Everything runs locally on your device.
- Inside **About Sidekick** (top bar info icon), **Check GitHub Releases** simply opens [`github.com/labibrafat/Sidekick/releases/latest`](https://github.com/labibrafat/Sidekick/releases/latest) in your system browser so you decide if and when to download an update.
- Want automatic release notifications without adding network code to Sidekick? Track `https://github.com/labibrafat/Sidekick` with **[Obtainium](https://github.com/ImranR98/Obtainium)**.

---

## Permissions Explained

Sidekick requests only the Android permissions required for local assistive shortcuts:

- **Accessibility Service (`SidekickService`)**: Required to display the non-modal Quick Ball overlay across apps and perform global actions (Back, Home, Recents, Screenshot, Lock Screen, Split Screen).
  - **`canRetrieveWindowContent`**: Used strictly locally to detect the active foreground app package (for per-app auto-hide rules) and read soft-keyboard (`TYPE_INPUT_METHOD`) screen bounds so the edge pill lifts above an open keyboard and restores afterward. Window text/input contents are never read, stored, or transmitted.
  - Use the built-in **Accessibility Menu** card inside Sidekick to jump straight to Sidekick inside Android Accessibility settings.
- **Sideloaded APK on Android 13–15+?**: First tap **Sidekick** inside Android Accessibility settings to trigger the *Restricted setting* prompt (otherwise the `⋮` three-dot menu in App Info will not appear). Then tap **Allow Restricted Settings (App Info)** inside Sidekick -> tap the `⋮` top-right menu -> **Allow restricted settings**, and enable Sidekick in Accessibility.
- **`QUERY_ALL_PACKAGES`**: Used strictly locally to list installed apps inside the Shortcut Slot App Picker and Per-App Auto-Hide selector.
- **Do Not Disturb (`ACCESS_NOTIFICATION_POLICY`), Modify System Settings (`WRITE_SETTINGS`), & Vibration**: Used strictly locally for DND/silent sound mode shortcuts, auto-brightness toggles, and vibration feedback (no `CAMERA` permission is requested; the flashlight shortcut uses `CameraManager.setTorchMode` directly).

---

## Installation

1. Download the latest APK from [**Releases**](https://github.com/labibrafat/Sidekick/releases/latest) (or track this repository in **Obtainium**).
2. Install the APK on Android 8.0+ (API 26+).
3. Open **Sidekick** -> tap **Accessibility Menu** -> enable **Sidekick** -> toggle **Enable Quick Ball**.

---

## Building from Source

```bash
git clone https://github.com/labibrafat/Sidekick.git
cd Sidekick

# Run unit tests
./gradlew testDebugUnitTest

# Build Debug APK (JDK 21 required)
./gradlew assembleDebug
```

Built APKs are written to `app/build/outputs/apk/debug/`.

---

## Credits & License

- **Upstream Foundation**: Built upon the Accessibility / Quick Ball framework from [**sameerasw/essentials**](https://github.com/sameerasw/essentials) (Copyright © 2025 Sameera Sandakelum, MIT License).
- **Original Inspiration**: Concept and floating radial edge-pill ergonomics inspired by [**chayanforyou/QuickBall**](https://github.com/chayanforyou/QuickBall).
- **License**: Released under the [MIT License](LICENSE).

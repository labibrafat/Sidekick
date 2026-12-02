# Contributing to Sidekick

Thanks for your interest in contributing to **Sidekick**!

## Core Principles

1. **100% Offline Privacy**: Never introduce `INTERNET`, `ACCESS_NETWORK_STATE`, telemetry, analytics, or silent update downloaders (`REQUEST_INSTALL_PACKAGES`).
2. **Material 3 Craftsmanship**: New controls should reuse existing components (`FeatureCard`, `RoundedCardContainer`, `SegmentedPicker`, `IconToggleItem`, `SidekickBottomSheet`) and respect Light, Dark, Wallpaper Accent, and Pitch Black AMOLED (`#000000`) modes.
3. **Resilient Accessibility**: Overlay views and edge triggers live inside an `AccessibilityService` (`SidekickService`). Always guard WindowManager operations cleanly against rapid configuration changes, process restarts, and system-UI transitions.

## Local Development Setup

### Prerequisites
- **JDK 21**
- **Android SDK** with Platform API 37 (`compileSdk = 37`, `compileSdkMinor = 1`) and minimum runtime target Android 8.0+ (API 26+)

### Build & Test Commands

```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build Debug APK
./gradlew assembleDebug

# Install onto a connected device
./gradlew installDebug
```

## Pull Request Checklist
- `./gradlew testDebugUnitTest assembleDebug` succeeds cleanly.
- No hardcoded user-facing strings (use `app/src/main/res/values/strings.xml`).
- No unused permissions or third-party trackers added.
- Changes verified in both Light + Wallpaper Accent and Pitch Black AMOLED themes where UI is affected.

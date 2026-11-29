<div align="center">

# Dynamic Island for Android

**Live Activities, smart notification stack, media player, and iOS-inspired system kinetics — built natively with Jetpack Compose.**

[![Kotlin](https://img.shields.io/badge/Kotlin-2.x-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Android API](https://img.shields.io/badge/Android-7.0%2B%20(API%2024--36)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com)
[![Architecture](https://img.shields.io/badge/Architecture-MVVM%20%2B%20StateFlow-0A84FF?style=for-the-badge)](#project-architecture)

<br/>

<img src="docs/images/slide_1_hero_island.jpg" alt="Dynamic Island Hero Presentation" width="100%" />

</div>

---

## Overview

**Dynamic Island** is a next-generation system overlay for Android that turns the front camera cutout into an interactive Live Activities hub. Built natively with **Jetpack Compose**, **Kotlin Coroutines/Flow**, and iOS-inspired spring physics, the island smoothly expands out of the compact pill, runs two simultaneous activities in **Split Mode**, renders above all apps and the lock screen, and responds instantly to fluid touch gestures.

- **Bilingual Onboarding & Instant Switching** — Choose **English** or **Russian** on first launch, or switch anytime in Customization with instant updates across menus, overlays, Test Lab, and the Quick Settings tile.

---

## Key Features

### 1. Media Player, Calls & Split Dual Mode

<img src="docs/images/slide_2_media_calls.jpg" alt="Media Player and Calls Showcase" width="100%" />

- **Live Media Player** — Album artwork with blurred backdrop, real-time spectral equalizer waveform, wavy track scrubber, audio output device badge, and playback controls.
- **Incoming & Active Calls** — Quick Accept / Decline buttons, live call duration timer, and animated voice waveform.
- **Split Mode (Dual Activity)** — Simultaneously displays a primary activity and a detached secondary bubble (e.g., music + timer or screen recording) with instant swipe-to-swap.
- **All Events Overlay (`AllEventsOverlay`)** — A unified full-screen list of every active background event when multiple activities are running at once.

---

### 2. Smart Notification Stack & Inline Quick Reply

<img src="docs/images/slide_3_notifications_stack.jpg" alt="Smart Notification Stack Showcase" width="100%" />

- **Swipeable Notification Stack** — Browse stacked notifications with vertical up/down swipes right inside the island, complete with iOS-style dot pagination.
- **Inline Quick Reply (`RemoteInput`)** — Reply directly to messaging apps from the expanded island card without leaving your current app.
- **Notification Privacy Mode** — Choose between full banner previews with text and actions or a discreet compact pill showing only the app icon and name.
- **Live Download Progress** — Real-time circular ring and percentage bar for active downloads.

---

### 3. 30+ Live Indicators & Custom Icon Kinetics

<img src="docs/images/slide_4_system_kinetics.jpg" alt="30+ Live System Indicators Showcase" width="100%" />

Every system event triggers its own custom vector icon animation right after the spring expansion of the pill:

| Category | Events & Indicators |
| :--- | :--- |
| **Navigation & Timers** | **Google Maps / Yandex Maps / Waze** turn maneuvers, **Timer** with countdown ring, **Stopwatch** with laps, **Alarm** |
| **Connectivity & Sharing** | **Wi-Fi / No Network** (radiating wave arcs), **VPN** (shield & lock draw-in), **Hotspot**, **Airplane Mode**, **Quick Share**, **Screen Cast** |
| **Devices & Power** | **Bluetooth Headphones / AirPods** with battery ring, **Charging** capsule, **Low Battery**, **Battery Saver** |
| **Camera, Audio & Recording** | **Flashlight** (with variable brightness slider), **Screen Recording**, **Voice Memo**, **Silent / Vibrate / Ring**, **Do Not Disturb (DND)** |
| **Privacy & System** | **Camera & Microphone** privacy dots (iOS-style), **Screen Unlock (Padlock)**, **Find My Device**, **Action Confirmed** |

---

### 4. Pixel-Accurate Calibration, Filters & Test Lab

<img src="docs/images/slide_5_customization_lab.jpg" alt="Customization and Test Lab Showcase" width="100%" />

- **Pixel-Precision Geometry** — Adjust `X/Y` offset, pill width, height, corner radius, springiness, and individual horizontal expansion widths for all **30 event keys**.
- **Dynamic Event Outline** — Border glow automatically matched to the active event accent color or your custom color swatch, with adjustable stroke width.
- **Blacklist & VIP Priority Apps** — Mute noisy apps or pin priority apps to the top of the notification stack.
- **Smart Auto-Hide** — Automatically hides in fullscreen games/videos, landscape orientation, or when idle.
- **Quick Settings Tile** — Toggle Dynamic Island on or off in one tap straight from the Android Quick Settings shade.
- **Built-in Test Lab (`TestLabScreen`)** — Preview and test all 29 live scenarios and gestures instantly without waiting for real system events.

---

## Gesture Controls

| Gesture | Action |
| :--- | :--- |
| **Short Tap** | Open active app *(or expand card if tap/long-press swap is enabled)* |
| **Long Press** | Expand the island into an interactive detail card |
| **Swipe Left / Right** | Smoothly hide or dismiss the active banner/event |
| **Swipe Up / Down (on Notification)** | Cycle through notifications in the stack |
| **Secondary Bubble (Tap / Swipe)** | Tap to expand, swipe left to swap with primary, swipe down to open All Events |

---

## Project Architecture

```text
app/src/main/java/com/example/
├── DynamicIslandApp.kt                 # Application & system monitor lifecycle
├── MainActivity.kt                     # First-launch language gate & navigation (Home / Test Lab / Customize)
├── island/
│   ├── localization/AppStrings.kt      # Complete EN / RU localization strings & CompositionLocal
│   ├── model/IslandModels.kt           # UI states, 30 event width keys, settings & language enum
│   ├── engine/IslandStateEngine.kt     # Priority engine, queue, Split Mode & notification stack
│   ├── data/
│   │   ├── SettingsRepository.kt       # DataStore persistence for settings, language & app filters
│   │   ├── PermissionHelper.kt         # System permission checks & intent helpers
│   │   ├── InstalledAppsHelper.kt      # Installed & observed apps loader for Blacklist / VIP
│   │   └── BitmapUtils.kt              # App icon & album art accent color extraction
│   ├── service/
│   │   ├── DynamicIslandOverlayService.kt      # Foreground overlay service above apps
│   │   ├── IslandAccessibilityService.kt       # Lock screen, shade overlay & fullscreen detection
│   │   ├── IslandNotificationListenerService.kt# Notifications, RemoteInput, media & downloads
│   │   ├── IslandQuickSettingsTileService.kt   # Android Quick Settings tile
│   │   └── IslandOverlayWindowHost.kt          # WindowManager ComposeView host
│   ├── system/SystemEventsMonitor.kt   # Battery, BT, Wi-Fi, VPN, DND, flashlight & call receivers
│   └── ui/
│       ├── DynamicIslandComposable.kt  # Spring physics, gesture handling & pill rendering
│       ├── IslandComponents.kt         # Media scrubber, waveform, battery capsule & lock graphics
│       ├── IslandIconAnimations.kt     # Bespoke vector icon kinetics
│       └── AllEventsOverlay.kt         # Full-screen active events switcher
└── ui/
    ├── screens/                        # LanguageSelectionScreen, HomeScreen, CustomizationScreen, TestLabScreen
    ├── theme/                          # Material 3 dark theme, colors & local fonts
    └── viewmodel/MainViewModel.kt      # Bridges UI, state engine & services
```

---

## Build & Setup

### Requirements
- **Android Studio** Ladybug / Meerkat or newer
- **JDK 11+**
- Device or emulator running **Android 7.0+ (API 24+)** *(Android 12–16 recommended)*

### Build Commands

```bash
# Build Debug APK
./gradlew assembleDebug

# Run local unit & Robolectric tests
./gradlew :app:testDebugUnitTest
```

### Initial Device Permissions
1. **Display Over Other Apps** (`SYSTEM_ALERT_WINDOW`) — Required to draw the island above other apps.
2. **Notification Access** (`NotificationListenerService`) — Required for notifications, inline quick reply, downloads, and live media controls.
3. **Accessibility Service** (`AccessibilityService`) — Required for lock screen display, notification shade overlay, and fullscreen game/video auto-hide.
4. *(Optional)* Service notifications (`POST_NOTIFICATIONS`), Bluetooth devices, phone call state, and unrestricted battery optimization.

---

<div align="center">
  <sub>Built with Kotlin & Jetpack Compose • Material Design 3</sub>
</div>

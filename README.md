<div align="center">

# Dynamic Island for Android

**Interactive Live Activities, smart notification stack, media player, and 30+ system indicators around your punch-hole camera.**

[![Download APK](https://img.shields.io/badge/Download-Latest%20APK-30D158?style=for-the-badge&logo=android&logoColor=white)](../../releases/latest)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.x-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-0A84FF?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Android API](https://img.shields.io/badge/Android-7.0%2B%20(API%2024--36)-1F2937?style=for-the-badge)](https://developer.android.com)

<br/>

<img src="docs/images/slide_1_hero_island.jpg" alt="Dynamic Island for Android Overview" width="100%" />

</div>

---

## Highlights

- **Bilingual UI (English & Russian)** — Language selector on first launch plus instant switching in Customization across all screens, overlays, Test Lab, and the Quick Settings tile.
- **Spring Physics & Split Mode** — Smooth iOS-inspired expansion out of the pill and dual-activity Split Mode with a detached secondary bubble.
- **Lock Screen & Shade Overlay** — Works cleanly over apps, the notification shade, and the lock screen via `AccessibilityService`.

---

## Showcase

### Media Player, Calls & Split Mode

<img src="docs/images/slide_2_media_calls.jpg" alt="Media Player and Incoming Call Cards" width="100%" />

- **Live Media Controls** — Album artwork with dynamic accent glow, live equalizer bars, wavy progress scrubber, output device badge, and playback buttons.
- **Calls** — Incoming call Accept/Decline actions, active call timer, and live voice waveform.
- **Split Mode & All Events** — Run two live activities simultaneously and swipe the secondary bubble to swap or open the full active-events list.

### Smart Notification Stack & Inline Reply

<img src="docs/images/slide_3_notifications_stack.jpg" alt="Smart Notification Stack and Inline Reply" width="100%" />

- **Swipeable Stack** — Cycle through active notifications with vertical swipes and dot indicators.
- **Inline Quick Reply (`RemoteInput`)** — Reply directly inside the expanded card without switching apps.
- **Privacy Mode & Downloads** — Hide sensitive message text behind a compact pill or track live download percentages.

### 30+ System Indicators & Custom Kinetics

<img src="docs/images/slide_4_system_kinetics.jpg" alt="30+ Live System Indicators" width="100%" />

| Category | Supported Events |
| :--- | :--- |
| **Navigation & Time** | Turn-by-turn navigation (`Google Maps`, `Yandex Maps`, `Waze`), `Timer`, `Stopwatch` with laps, `Alarm` |
| **Connectivity** | `Wi-Fi / No Network`, `VPN`, `Hotspot`, `Airplane Mode`, `Quick Share`, `Screen Cast` |
| **Devices & Power** | `Bluetooth / Earbuds` battery ring, `Charging`, `Low Battery`, `Battery Saver` |
| **Audio & Privacy** | `Flashlight` brightness control, `Screen Recording`, `Voice Memo`, `DND`, `Silent / Ring`, `Camera & Mic` privacy dots |

### Precision Calibration, Filters & Test Lab

<img src="docs/images/slide_5_customization_lab.jpg" alt="Customization and Calibration Screen" width="100%" />

- **Exact Geometry** — Calibrate `X/Y` offset, pill dimensions, corner radius, springiness, and per-event expansion widths for all 30 event keys.
- **Dynamic Outlines** — Match border glow automatically to the active event color or pick a custom accent.
- **App Rules & Auto-Hide** — Configure Blacklist / VIP priority apps and auto-hide in fullscreen games, videos, or landscape mode.
- **Test Lab & QS Tile** — Preview 29 scenarios instantly inside the app and toggle the island from Android Quick Settings.

---

## Gesture Controls

| Gesture | Action |
| :--- | :--- |
| **Tap** | Open active app *(or expand card when tap/long-press swap is enabled)* |
| **Long Press** | Expand interactive detail card |
| **Swipe Left / Right** | Dismiss or hide the active banner |
| **Swipe Up / Down** | Switch between stacked notifications |
| **Secondary Bubble** | Tap to expand, swipe left to swap, swipe down for All Events |

---

## Installation & Permissions

1. Download the latest APK from **[Releases](../../releases/latest)** *(or build from source with `./gradlew assembleDebug` / `gradle assembleDebug`)*.
2. Choose **English** or **Russian** on first launch.
3. Grant the core permissions on the Home screen:
   - **Display Over Other Apps** (`SYSTEM_ALERT_WINDOW`)
   - **Notification Access** (`NotificationListenerService`)
   - **Accessibility Service** (`AccessibilityService`, for lock screen & fullscreen auto-hide)

---

## Project Structure

```text
app/src/main/java/com/example/
├── DynamicIslandApp.kt                 # Application & system monitor lifecycle
├── MainActivity.kt                     # Language onboarding & Navigation Compose host
├── island/
│   ├── localization/AppStrings.kt      # Full EN / RU localization & CompositionLocal
│   ├── model/IslandModels.kt           # UI state, 30 event keys & settings models
│   ├── engine/IslandStateEngine.kt     # Priority queue, Split Mode & notification stack
│   ├── data/                           # DataStore settings, permissions, installed apps, colors
│   ├── service/                        # Overlay, Accessibility, NotificationListener & QS Tile
│   ├── system/SystemEventsMonitor.kt   # Battery, BT, Wi-Fi, VPN, DND, torch & call listeners
│   └── ui/                             # Spring physics, cards, custom icon kinetics & All Events
└── ui/
    ├── screens/                        # LanguageSelection, Home, Customization & TestLab
    ├── theme/                          # Material 3 dark Obsidian theme & bundled fonts
    └── viewmodel/MainViewModel.kt      # State & service orchestration
```

---

<div align="center">
  <sub>Built with Kotlin, Jetpack Compose & Material Design 3</sub>
</div>

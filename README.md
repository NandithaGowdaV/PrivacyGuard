# PrivacyGuard

**AI-Assisted Mobile Surveillance Detection and Privacy Protection System**

A fully software-based Android application that helps users identify potentially
suspicious surveillance-related activity in hotel rooms, rentals, offices, and other
spaces — using only the sensors and APIs a normal smartphone already exposes. No
external hardware, ESP32, RF detector modules, IR LEDs, photodiodes, or buzzers are
used anywhere in this project.

---

## 1. Project Overview

PrivacyGuard combines three smartphone-accessible detection techniques into one
privacy-protection platform:

- **Bluetooth / BLE scanning** — finds and scores nearby BLE devices
- **Wireless environment analysis** — reads Wi-Fi networks the OS exposes (this is
  explicitly *not* claimed to be an RF spectrum analyzer — see §18 "Known Android
  Limitations")
- **Camera-based optical analysis** — looks for small, bright, lens-like reflections
  using the phone's own camera and a lightweight on-device image-analysis heuristic

All three feed into a deterministic, explainable **Threat Analysis Engine** that
produces a 0–100 risk score, a LOW / SUSPICIOUS / HIGH classification, and a bullet
list of exactly why that score was given.

The app is defensive and documentation-only in nature. It does not intercept traffic,
crack passwords, run deauthentication attacks, or interact with anyone else's device.

---

## 2. Features

| Module | What it does |
|---|---|
| Dashboard / Home | Live protection status, last scan summary, quick actions |
| Security Scan | Multi-stage scan pipeline with real progress tied to real module execution |
| Bluetooth / BLE Detection | Real BLE scanning + deterministic suspicion scoring |
| Wi-Fi / Wireless Environment Analysis | Real `WifiManager`-based network observation |
| Camera / Optical Analysis | Live CameraX preview + custom brightness/contrast heuristic, with on-screen candidate boxes |
| Threat Analysis Engine | Weighted, explainable 0–100 risk scoring |
| Real-Time Alerts | In-app banners + Android notifications |
| Guided Safety | Step-by-step response wizard |
| Privacy Shield | Flashlight, bright-screen tool, physical-covering guidance |
| Incident Report Generator | Real PDF generation (Android's built-in `PdfDocument`, no external library) |
| Scan History | Room-backed persistent history |
| Settings | Permission status, sensitivity, notifications, clear history |
| Demo Mode | Clearly labeled synthetic data for demonstrations without real hardware/conditions |

---

## 3. Architecture

MVVM, organized by feature/module rather than by layer-only, so each detection domain
is self-contained:

```
app/src/main/java/com/privacyguard/app/
├── data/
│   ├── database/         Room entities + DAO + AppDatabase
│   └── repository/       ScanRepository — single source of truth
├── detection/
│   ├── bluetooth/        BleScanner, BleSuspicionCalculator
│   ├── wifi/             WifiAnalyzer
│   ├── camera/           OpticalAnalyzer
│   └── Models.kt, DemoDataProvider.kt
├── threat/               ThreatEngine (rule-based scoring)
├── permissions/          PermissionManager
├── reports/              ReportGenerator, PdfExporter
├── util/                 AppPreferences, AlertNotifier
├── ui/
│   ├── theme/            Colors, typography, dark cybersecurity theme
│   ├── navigation/       NavGraph routes
│   ├── components/       Reusable Compose UI (RiskBadge, ScoreGauge, SectionCard...)
│   └── screens/          One package per screen (home, scan, camera, results, ...)
├── MainActivity.kt
└── PrivacyGuardApp.kt    Application class, DB/notification-channel init
```

**ML extension point:** `ThreatEngine.assess(...)` has a stable input/output contract
(`BleDeviceResult` / `WifiObservationResult` / `OpticalFindingResult` in,
`ThreatAssessmentResult` out). Today it's pure rule-based scoring; a future ML model
could implement the same function signature without touching any caller. No ML model
is included or falsely claimed to exist.

---

## 4. Tech Stack

- Kotlin, Jetpack Compose, Material 3
- CameraX (`camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view`)
- Android BLE APIs (`BluetoothLeScanner`) and Wi-Fi APIs (`WifiManager`)
- Room (KSP) for local persistence
- Kotlin Coroutines + Flow
- Navigation Compose
- Accompanist Permissions
- Android's built-in `android.graphics.pdf.PdfDocument` for PDF export (no external
  PDF library)
- No OpenCV / native dependencies — the optical analyzer is a dependency-free Kotlin
  heuristic built directly on CameraX's YUV image buffers, which keeps the project
  reliably buildable without native toolchain setup (see §18)
- No Firebase / cloud backend — fully offline-first, all data stored locally via Room

---

## 5. Folder Structure

```
PrivacyGuard/
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/privacyguard/app/...
│       │   └── res/
│       └── test/java/com/privacyguard/app/...   (unit tests)
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── gradlew / gradlew.bat
├── gradle/wrapper/gradle-wrapper.properties
└── README.md
```

---

## 6. Installation & How to Run in VS Code

### Requirements

- **JDK 17** (Temurin/OpenJDK recommended)
- **Android SDK** — API 34 platform + build tools (install via Android Studio's SDK
  Manager, or `sdkmanager` command-line tools)
- **Gradle 8.7** (via the wrapper — see note below)
- VS Code extensions: **Extension Pack for Java**, **Kotlin Language** (fwcd.kotlin),
  and optionally the **Android** extension for device/emulator management

### Steps

1. Extract the ZIP and open the `PrivacyGuard` folder directly in VS Code
   (`File > Open Folder...`).
2. Set `ANDROID_HOME` / `ANDROID_SDK_ROOT` to your Android SDK path, e.g.:
   ```
   export ANDROID_HOME=$HOME/Android/Sdk
   export PATH=$PATH:$ANDROID_HOME/platform-tools
   ```
3. **Gradle wrapper jar note:** this project includes `gradlew`, `gradlew.bat`, and
   `gradle/wrapper/gradle-wrapper.properties`, but not the binary
   `gradle-wrapper.jar` (it can't be fetched from this offline packaging
   environment). Before your first build, regenerate it once with either:
   - Open the folder in **Android Studio** — it will detect the project and
     regenerate the wrapper jar automatically, **or**
   - If you have any Gradle installed locally, run once from the project root:
     ```
     gradle wrapper --gradle-version 8.7
     ```
4. Connect an Android phone (USB debugging enabled) or start an emulator (API 26+).
5. Build and install from the terminal:
   ```
   ./gradlew assembleDebug
   ./gradlew installDebug
   ```
   On Windows: `gradlew.bat assembleDebug`
6. Or launch `MainActivity` directly from Android Studio / VS Code's Android tooling.

---

## 7. Required Permissions

| Permission | Why it's needed |
|---|---|
| `BLUETOOTH_SCAN` / `BLUETOOTH_CONNECT` (API 31+) or `ACCESS_FINE_LOCATION` (API <31) | Required by Android to return BLE scan results |
| `ACCESS_WIFI_STATE`, `CHANGE_WIFI_STATE`, `ACCESS_NETWORK_STATE` | Read nearby Wi-Fi networks and current connection |
| `NEARBY_WIFI_DEVICES` (API 33+) / `ACCESS_FINE_LOCATION` (API <33) | Required by Android to return SSID/BSSID in scan results |
| `CAMERA` | Live optical scan (CameraX preview + frame analysis) |
| `POST_NOTIFICATIONS` (API 33+) | Real-time alert notifications |

The app **requests each permission only when the relevant module needs it** (see
`PermissionManager.kt`), explains why before requesting, and degrades gracefully —
never crashing — if a permission is denied.

---

## 8. How Bluetooth Scanning Works

`BleScanner` starts a real `BluetoothLeScanner` scan for a fixed window, tracks every
distinct MAC address seen (first/last seen time, detection count, latest RSSI,
manufacturer-specific data if advertised), then hands each device to
`BleSuspicionCalculator`, which computes a deterministic 0–100 suspicion score from:

- Whether the device is unnamed/unknown
- Whether it matches a known consumer-accessory name pattern (earbuds, watch, etc.)
- Signal strength (RSSI)
- Presence duration across the scan window
- Repeated detection count
- Presence/absence of advertised manufacturer data

No device is ever automatically labeled "spy device" — only NORMAL / REVIEW /
SUSPICIOUS status bands.

---

## 9. How Wi-Fi Analysis Works

`WifiAnalyzer` reads what `WifiManager` legitimately exposes: nearby scan results
(SSID/BSSID/signal/frequency/security, where the OS permits) and the current
connection. It flags "unusual" observations (hidden SSID, open/no security,
unusually strong signal) without ever claiming these are confirmed threats.

**This module does not and cannot perform general RF spectrum analysis** — Android
does not expose that capability to apps. The UI is explicit about this limitation.

---

## 10. How Camera Analysis Works

`OpticalAnalyzer` runs on every CameraX `ImageAnalysis` frame:

1. Downsamples the luminance (Y) plane into a coarse grid.
2. Computes each cell's brightness and compares it to its local neighborhood.
3. Flags cells that are both very bright and a strong local contrast spike — the
   classic signature of a small lens catching light ("glint").
4. Flood-fills adjacent flagged cells into candidate regions.
5. Scores each region by peak brightness, contrast, and compactness (small, round
   regions score higher than large diffuse bright patches).
6. Draws bounding boxes over live candidates and reports a confidence score.

Findings are always reported as "possible reflective lens" candidates with an
explicit confidence percentage — never as a confirmed hidden camera. Glass, jewelry,
smoke detectors, and other reflective objects can and will trigger the same
signature; this is disclosed in the UI and in the About/Disclaimer section.

---

## 11. Threat Scoring Algorithm

`ThreatEngine.assess(...)` combines four deterministic sub-scores:

- **Bluetooth (35% weight):** points per suspicious device, points per device
  flagged for review, points for any persistent (≥3 min) unknown device
- **Wi-Fi (20% weight):** points per unusual network observation, weighted by
  reason (open security > hidden SSID > other)
- **Optical (30% weight):** points scaled from each finding's own confidence score
- **Persistence (15% weight):** cross-module signal — rewards devices that keep
  reappearing across signals

The overall score and every contributing `RiskFactor` (e.g. *"+20 Suspicious BLE
device"*) are stored with the scan session so the Results screen can show the user
**why** a score was assigned — no black-box numbers.

Classification: 0–30 = LOW RISK · 31–60 = SUSPICIOUS · 61–100 = HIGH RISK.

No random numbers are used anywhere in scoring — identical inputs always produce
identical output (see `ThreatEngineTest.kt`).

---

## 12. Database Structure

Room database `privacyguard.db`, version 1:

- `scan_sessions` — one row per completed scan (scores, risk level, explanation JSON)
- `bluetooth_devices` — BLE findings linked to a session
- `wifi_observations` — Wi-Fi findings linked to a session
- `optical_findings` — camera findings linked to a session
- `incident_reports` — saved PDF report metadata linked to a session

All four detail tables carry a foreign-key-style `scanSessionId` column back to
`scan_sessions`. Everything survives app restart; "Clear Scan History" in Settings
wipes all five tables in one transaction.

---

## 13. Demo Mode

Toggle "Demo Mode" on the Scan screen (or set the default in Settings). When enabled:

- BLE, Wi-Fi, and optical findings all come from `DemoDataProvider`
- Every demo record carries `isDemoDevice` / `isDemoNetwork` / `isDemoFinding = true`
- The UI shows an explicit **"DEMO MODE"** badge everywhere demo data is displayed
- Demo Mode never silently mixes with or masks a Real Scan result

This lets the full app flow (scan → results → guided safety → report) be
demonstrated without needing a real suspicious device present.

---

## 14. Known Android Limitations

- **No general RF spectrum analyzer exists on Android.** The Wi-Fi module only reads
  what `WifiManager` exposes; it is intentionally *not* named "RF Detector."
- **Wi-Fi scan throttling:** Android 8.1+ limits foreground apps to a few Wi-Fi scans
  per 2-minute window system-wide. `WifiAnalyzer` requests a scan and falls back to
  the most recent cached results, which is the standard approach for this API.
- **Location permission for Wi-Fi/BLE results (API < 33):** this is a platform
  requirement, not something this app uses for user tracking — no location data is
  read or stored by this app beyond what's needed to satisfy the OS permission check.
- **Camera optical analysis is a heuristic, not a certified detector.** It cannot
  distinguish a hidden camera lens from other small reflective/bright objects with
  certainty; all findings are reported as probabilistic candidates.
- **Emulators without a working camera/Bluetooth radio** will show "unavailable"
  states gracefully rather than crashing — test hardware-dependent modules on a
  physical device where possible.

---

## 15. How to Build an APK

```
./gradlew assembleDebug
```
Output: `app/build/outputs/apk/debug/app-debug.apk`

For a release build you would additionally need to configure signing (a debug
`keystore` is used automatically for `assembleDebug`; this project does not include
a release signing config since that requires user-provided keys):
```
./gradlew assembleRelease
```

---

## 16. Troubleshooting

| Problem | Fix |
|---|---|
| `gradle-wrapper.jar` missing / wrapper fails to launch | See §6 step 3 — regenerate via Android Studio or `gradle wrapper` |
| `SDK location not found` | Create `local.properties` in the project root with `sdk.dir=/path/to/Android/Sdk`, or set `ANDROID_HOME` |
| BLE scan returns nothing | Ensure Bluetooth is enabled and permissions are granted (Settings screen shows live permission status) |
| Wi-Fi scan returns nothing | Android may be throttling scans — wait ~2 minutes between scans, or check Wi-Fi is enabled |
| Camera preview is black on emulator | Most emulators don't provide a real camera feed by default — configure the AVD's camera to "Webcam0" or test on a physical device |
| KSP/Room compiler errors | Ensure JDK 17 is selected (`org.gradle.java.home` or `JAVA_HOME`) — Room's KSP processor requires it |
| Notifications never appear | On API 33+, the app must be granted the runtime `POST_NOTIFICATIONS` permission — check Settings screen |

---

## 17. Static Consistency Check (performed during generation)

Since this environment cannot run an Android SDK / Gradle build, the following was
verified by hand instead:

- Every Kotlin file's `package` declaration matches its directory path
  (`com.privacyguard.app...`)
- Cross-file references (ViewModels ↔ Repository ↔ DAO ↔ Entities ↔ detection
  modules ↔ ThreatEngine) use consistent class/property names
- `AndroidManifest.xml` permissions match everything referenced by
  `PermissionManager`, `BleScanner`, `WifiAnalyzer`, and `CameraScreen`
- Compose Navigation routes and their arguments (`sessionId: Long`,
  `forPipeline: Bool`) match between declaration in `NavGraph.kt` and usage in
  `MainActivity.kt`
- Gradle dependency versions (Compose BOM 2024.06.00, CameraX 1.3.4, Room 2.6.1,
  Navigation Compose 2.7.7, Kotlin 1.9.24, AGP 8.5.2) are a known-compatible set for
  `compileSdk = 34` / JDK 17
- No file contains a `TODO` placeholder for any of the 12 modules described in the
  project brief — every button in the UI is wired to a real function, ViewModel
  action, or navigation event

This is a thorough static review, not a substitute for actually running
`./gradlew assembleDebug` on your machine, which is the one step that could not be
performed in this text-based environment.

---

## 18. Disclaimer

*"This application provides surveillance detection assistance based on
smartphone-accessible signals and visual analysis. Results are indicators and
should not be treated as definitive proof of surveillance."*

This text is shown in the app's Settings → About section and is repeated at the
bottom of every generated incident report PDF.

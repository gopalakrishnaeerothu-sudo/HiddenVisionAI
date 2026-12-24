# HiddenVision AI

An offline-first Android camera-based object scanning, 6-sided dice recognition, and 3D visualization application built with **Kotlin**, **Jetpack Compose**, **Material 3**, **CameraX**, **Room**, **Hilt**, **DataStore**, **ML Kit**, and **OpenGL ES 2.0**.

> **Important Physical Limitation:** An ordinary smartphone camera cannot see through completely opaque cardboard, wood, plastic, or metal. HiddenVision AI **never** fabricates internal objects, hidden dice values, or X-ray/terahertz reconstructions.

## Capability States
Every scan explicitly reports one of five evidence-based states:
- `VISIBLE_OBJECT_DETECTED`
- `INSUFFICIENT_VISUAL_EVIDENCE`
- `TRANSPARENT_OBJECT_ANALYSIS`
- `LOW_IMAGE_QUALITY`
- `UNSUPPORTED_SCANNING_METHOD`

## Screens Implemented
1. **Splash Screen** — Animated scanning line, logo, camera & permission check.
2. **Onboarding** — 5-page walkthrough explaining camera scanning, object/dice detection, physical limitations, experimental modes, and camera permission request.
3. **Home Dashboard** — Real Room database telemetry (total scans, objects, dice read, successful scans) and quick access to all modules.
4. **Live Camera Scanner** — CameraX preview, front/back switch, flashlight toggle, tap-to-focus, zoom slider, throttled live CV overlay, capture, and gallery import.
5. **AI Object Scanner** — Replaceable object detection (`MLKit-ObjectDetection` + pure-Kotlin `HV-RegionSalience` offline fallback) with selectable bounding-box details.
6. **Dice Scanner** — Dedicated 6-sided dice & pip localization supporting light and dark dice; returns `"Unable to determine dice value."` when ambiguous.
7. **Transparent Object Analysis** — Experimental clear-container glare, edge distortion, and transparency telemetry separating confirmed vs uncertain detections.
8. **Closed-Box Research Mode** — Logs exterior container material, thickness, lighting, distance, and known ground-truth notes without fabricating interior contents.
9. **3D Visualization** — Interactive OpenGL ES 2.0 point cloud & wireframe viewport with rotate, pan, zoom, reset, layer toggles, and object selection.
10. **Scan Results** — Annotated image overlay, quality breakdown, warnings, rescan, 3D launch, and report export/share via `FileProvider`.
11. **Scan History** — Searchable, filterable, sortable Room history with delete and bulk export.
12. **Device Diagnostics** — Real camera, resolution, autofocus, flash, RAM, storage, CPU, GPU/OpenGL ES, ARCore, and model status.
13. **Settings** — Dark/Light/System theme, language, quality preset, live frame throttle, preprocessing toggle, privacy controls, storage usage, and delete-all-data.

## Build Instructions

### Prerequisites
- Android Studio Ladybug / Meerkat or newer
- JDK 17+
- Android SDK Platform 35 (`compileSdk = 35`, `minSdk = 26`)

### Build & Test Commands
```bash
# Compile debug APK
./gradlew assembleDebug

# Run JVM unit tests (CV, preprocessing, dice recognition, closed-box safety)
./gradlew testDebugUnitTest

# Run instrumentation & Compose UI tests (device/emulator required)
./gradlew connectedDebugAndroidTest
```

## Architecture & Safety Documentation
- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)
- [docs/ROADMAP.md](docs/ROADMAP.md)
- [docs/SAFETY.md](docs/SAFETY.md)

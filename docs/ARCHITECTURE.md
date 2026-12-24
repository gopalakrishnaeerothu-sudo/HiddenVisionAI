# System Architecture — HiddenVision AI

## Overview
HiddenVision AI is structured as a clean MVVM Android application with strict separation between **visible-light computer vision** (implemented and active on-device) and **future external penetrating-sensor interfaces** (CT / terahertz research hardware, isolated and unbacked on ordinary smartphones).

## Critical Physical Constraint
A phone camera, flash, microphone, IMU, or ML model cannot directly observe the interior of an opaque closed container. Software cannot recover photons or depth that the sensor never captured. Every pipeline enforces explicit `CapabilityState` outputs and returns `UNSUPPORTED_SCANNING_METHOD` for closed-box research logs.

## Package Structure
```
com.hiddenvision.ai
├── HiddenVisionApp.kt              # @HiltAndroidApp entry point
├── MainActivity.kt                 # Theme binding + Navigation Compose host
├── core/
│   ├── model/DomainModels.kt       # CapabilityState, ScanRecord, DiceResult, Scene3DData, etc.
│   └── theme/                      # Deep Navy / Ice themes & reusable GlassCard/Banner components
├── cv/
│   ├── FrameTypes.kt               # Pure-Kotlin RgbFrame / GrayImage + BitmapFrameAdapter
│   ├── ImagePreprocessor.kt        # Scaling, grayscale, 3x3 smoothing, percentile contrast, Sobel edges
│   ├── ImageQualityAnalyzer.kt     # Laplacian variance sharpness, exposure, contrast, noise gate
│   ├── DiceDetectionEngine.kt      # Connected components + DicePipClassifier (light & dark dice)
│   ├── ObjectDetectionEngine.kt    # Replaceable ObjectDetector interface (ML Kit + HV-RegionSalience)
│   ├── TransparentObjectAnalyzer.kt# Glare / edge distortion / transparency heuristics
│   ├── MultiViewReconstructionEngine.kt # Honest single-view / multi-view point cloud builder
│   ├── ScanResultProcessor.kt      # Orchestrator enforcing quality & closed-box gates
│   ├── CameraAnalyzer.kt           # Throttled CameraX ImageAnalysis.Analyzer
│   └── ExternalImagingInterfaces.kt# Isolated future CT/THz ImagingDevice interfaces
├── data/
│   ├── local/                      # Room entities, ScanDao, HiddenVisionDatabase, DataStore, ImageStorageManager
│   └── repository/                 # ScanMappers, ScanRepository, DeviceDiagnosticsProvider
├── di/AppModule.kt                 # Hilt singleton bindings
├── threed/                         # OpenGL ES 2.0 Scene3DRenderer + Interactive3DViewport
└── ui/
    ├── navigation/Screen.kt        # Typed routes for all 13 screens
    └── screens/                    # AppViewModel + all 13 Compose screens
```

## Privacy & Offline Design
- Core scanning, preprocessing, dice recognition, and Room persistence work **fully offline**.
- Captured images are deduplicated via SHA-256 and stored inside app-private internal storage.
- Reports are exported only when the user explicitly taps Export or Share via `FileProvider`.
- Users can permanently wipe all local scans, database records, and files from Settings.

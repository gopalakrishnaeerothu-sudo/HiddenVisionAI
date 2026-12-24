package com.hiddenvision.ai.core.model

/**
 * Explicit capability and certainty states enforced across every scanning pipeline.
 * Ordinary smartphone cameras can NEVER claim visibility through completely opaque containers.
 */
enum class CapabilityState(val label: String, val description: String) {
    VISIBLE_OBJECT_DETECTED(
        label = "Visible Object Detected",
        description = "Objects or dice faces were directly visible to the camera with sufficient quality."
    ),
    INSUFFICIENT_VISUAL_EVIDENCE(
        label = "Insufficient Visual Evidence",
        description = "Visual data could not reliably confirm objects, faces, or hidden geometry."
    ),
    TRANSPARENT_OBJECT_ANALYSIS(
        label = "Transparent Object Analysis",
        description = "Experimental analysis of a transparent or reflective surface; results may be distorted."
    ),
    LOW_IMAGE_QUALITY(
        label = "Low Image Quality",
        description = "Image blur, noise, exposure, or resolution prevented reliable analysis."
    ),
    UNSUPPORTED_SCANNING_METHOD(
        label = "Unsupported Scanning Method",
        description = "An ordinary smartphone camera cannot image objects through an opaque closed box."
    )
}

enum class ImagingMode(val title: String, val subtitle: String, val isExperimental: Boolean = false) {
    LIVE_CAMERA("Live Camera", "Real-time visible object analysis"),
    OBJECT_SCAN("Object Scanner", "AI detection & positioning"),
    DICE_SCAN("Dice Scanner", "Visible 6-sided dice pip recognition"),
    TRANSPARENT_ANALYSIS("Transparent Analysis", "Experimental clear-container scan", true),
    CLOSED_BOX_RESEARCH("Closed-Box Research", "Document opaque container observations", true)
}

enum class CameraQualityPreset(val label: String, val targetMaxDimension: Int) {
    BALANCED("Balanced (1080p)", 1280),
    HIGH("High Detail (1600p)", 1600),
    FAST("Fast (720p)", 720)
}

enum class AppThemeMode(val label: String) {
    DARK("Deep Navy (Dark)"),
    LIGHT("Clean Ice (Light)"),
    SYSTEM("Follow System")
}

data class BoundingBoxNorm(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = (right - left).coerceAtLeast(0f)
    val height: Float get() = (bottom - top).coerceAtLeast(0f)
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f
    val area: Float get() = width * height
}

data class Point2DNorm(
    val x: Float,
    val y: Float
)

data class Point3D(
    val x: Float,
    val y: Float,
    val z: Float,
    val r: Float = 0f,
    val g: Float = 0.9f,
    val b: Float = 1f
)

data class DetectedObject(
    val id: String = "",
    val label: String,
    val confidence: Float,
    val box: BoundingBoxNorm,
    val positionDescription: String,
    val estimatedWidthMm: Float? = null,
    val estimatedHeightMm: Float? = null,
    val isUncertain: Boolean = false,
    val source: String = "CV-RegionAnalyzer",
    val timestampMs: Long = System.currentTimeMillis()
)

data class DiceResult(
    val id: String = "",
    val value: Int?,
    val statusMessage: String,
    val confidence: Float,
    val box: BoundingBoxNorm,
    val pipPoints: List<Point2DNorm> = emptyList(),
    val isLightDie: Boolean = true,
    val isAmbiguous: Boolean = value == null,
    val timestampMs: Long = System.currentTimeMillis()
)

data class ImageQualityReport(
    val width: Int,
    val height: Int,
    val sharpnessScore: Float,      // 0..1 normalized Laplacian variance
    val brightnessScore: Float,     // 0..1 mean luminance
    val contrastScore: Float,       // 0..1 normalized std dev
    val noiseEstimate: Float,       // 0..1 lower is cleaner
    val overallScore: Float,        // 0..1 composite
    val isAcceptable: Boolean,
    val issues: List<String> = emptyList()
)

data class TransparentAnalysisMetrics(
    val specularHighlightRatio: Float,
    val edgeDistortionScore: Float,
    val estimatedTransparency: Float,
    val confirmedDetections: Int,
    val uncertainDetections: Int,
    val notes: List<String>
)

data class ClosedBoxObservation(
    val material: String = "Cardboard",
    val thicknessMm: Float = 3f,
    val lightingCondition: String = "Indoor LED",
    val cameraDistanceCm: Float = 25f,
    val contentsIndependentlyKnown: Boolean = false,
    val knownContentsNote: String = "",
    val observerNotes: String = ""
)

enum class ReconstructionType(val label: String) {
    NONE("No 3D Data"),
    INSUFFICIENT_VIEWS("Insufficient Views"),
    ESTIMATED_SINGLE_VIEW("Estimated Single-View Surface"),
    MULTI_VIEW_POINT_CLOUD("Multi-View Point Cloud")
}

data class Scene3DObject(
    val id: String,
    val label: String,
    val centerX: Float,
    val centerY: Float,
    val centerZ: Float,
    val width: Float,
    val height: Float,
    val depth: Float,
    val confidence: Float,
    val isEstimated: Boolean = true,
    val isDice: Boolean = false,
    val diceValue: Int? = null
)

data class Scene3DData(
    val type: ReconstructionType,
    val points: List<Point3D>,
    val objects: List<Scene3DObject>,
    val note: String
)

data class CapturedImageInfo(
    val id: String,
    val filePath: String,
    val width: Int,
    val height: Int,
    val capturedAtMs: Long,
    val isProcessedOverlay: Boolean = false
)

data class ScanRecord(
    val id: String,
    val title: String,
    val mode: ImagingMode,
    val capabilityState: CapabilityState,
    val timestampMs: Long,
    val processingTimeMs: Long,
    val quality: ImageQualityReport,
    val objects: List<DetectedObject>,
    val diceResults: List<DiceResult>,
    val images: List<CapturedImageInfo>,
    val warnings: List<String>,
    val summary: String,
    val has3DData: Boolean,
    val reconstructionType: ReconstructionType,
    val transparentMetrics: TransparentAnalysisMetrics? = null,
    val closedBoxObservation: ClosedBoxObservation? = null
)

data class DashboardMetrics(
    val totalScans: Int = 0,
    val objectsDetected: Int = 0,
    val diceRecognized: Int = 0,
    val successfulScans: Int = 0
)

data class DeviceDiagnosticsInfo(
    val hasCamera: Boolean,
    val cameraFacingSummary: String,
    val maxCameraResolution: String,
    val hasAutofocus: Boolean,
    val hasFlash: Boolean,
    val totalRamMb: Long,
    val availableRamMb: Long,
    val availableStorageMb: Long,
    val cpuAbi: String,
    val cpuCores: Int,
    val gpuInfo: String,
    val glEsVersion: String,
    val arCoreAvailable: Boolean,
    val modelStatusSummary: String
)

data class AppSettings(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val languageCode: String = "en",
    val cameraQuality: CameraQualityPreset = CameraQualityPreset.BALANCED,
    val inferenceThrottleMs: Long = 650L,
    val enablePreprocessing: Boolean = true,
    val keepLocalOnly: Boolean = true,
    val autoSaveScans: Boolean = true,
    val includeRawImagesInExport: Boolean = false,
    val onboardingCompleted: Boolean = false
)

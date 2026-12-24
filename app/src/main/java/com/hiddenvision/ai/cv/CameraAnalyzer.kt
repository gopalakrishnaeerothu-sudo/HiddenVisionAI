package com.hiddenvision.ai.cv

import android.graphics.Bitmap
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.hiddenvision.ai.core.model.CapabilityState
import com.hiddenvision.ai.core.model.DetectedObject
import com.hiddenvision.ai.core.model.DiceResult
import com.hiddenvision.ai.core.model.ImageQualityReport
import com.hiddenvision.ai.core.model.ImagingMode

data class LiveAnalysisSnapshot(
    val quality: ImageQualityReport,
    val objects: List<DetectedObject>,
    val diceResults: List<DiceResult>,
    val capabilityState: CapabilityState,
    val processingTimeMs: Long
)

/**
 * Throttled CameraX ImageAnalysis.Analyzer so live preview remains smooth
 * even on mid-range Android devices.
 */
class CameraAnalyzer(
    private val qualityAnalyzer: ImageQualityAnalyzer = ImageQualityAnalyzer(),
    private val objectDetector: CvRegionObjectDetector = CvRegionObjectDetector(),
    private val diceEngine: DiceDetectionEngine = DiceDetectionEngine(),
    private val throttleMsProvider: () -> Long = { 650L },
    private val modeProvider: () -> ImagingMode = { ImagingMode.LIVE_CAMERA },
    private val onResult: (LiveAnalysisSnapshot) -> Unit
) : ImageAnalysis.Analyzer {

    private var lastAnalyzedMs = 0L

    override fun analyze(imageProxy: ImageProxy) {
        val now = System.currentTimeMillis()
        if (now - lastAnalyzedMs < throttleMsProvider()) {
            imageProxy.close()
            return
        }
        lastAnalyzedMs = now

        try {
            val bitmap: Bitmap = imageProxy.toBitmap()
            val frame = BitmapFrameAdapter.fromBitmap(bitmap, maxDimension = 320)
            bitmap.recycle()

            val start = System.currentTimeMillis()
            val quality = qualityAnalyzer.analyze(frame)
            val mode = modeProvider()

            val objects = if (quality.isAcceptable && mode != ImagingMode.CLOSED_BOX_RESEARCH) {
                kotlinx.coroutines.runBlocking { objectDetector.detect(frame) }
            } else {
                emptyList()
            }
            val dice = if (quality.isAcceptable && (mode == ImagingMode.DICE_SCAN || mode == ImagingMode.LIVE_CAMERA)) {
                diceEngine.detectDice(frame)
            } else {
                emptyList()
            }

            val state = when {
                mode == ImagingMode.CLOSED_BOX_RESEARCH -> CapabilityState.UNSUPPORTED_SCANNING_METHOD
                !quality.isAcceptable -> CapabilityState.LOW_IMAGE_QUALITY
                mode == ImagingMode.TRANSPARENT_ANALYSIS -> CapabilityState.TRANSPARENT_OBJECT_ANALYSIS
                objects.isNotEmpty() || dice.any { it.value != null } -> CapabilityState.VISIBLE_OBJECT_DETECTED
                else -> CapabilityState.INSUFFICIENT_VISUAL_EVIDENCE
            }

            onResult(
                LiveAnalysisSnapshot(
                    quality = quality,
                    objects = objects,
                    diceResults = dice,
                    capabilityState = state,
                    processingTimeMs = (System.currentTimeMillis() - start).coerceAtLeast(1L)
                )
            )
        } catch (_: Throwable) {
            // Never crash live camera feed on a single bad frame.
        } finally {
            imageProxy.close()
        }
    }
}

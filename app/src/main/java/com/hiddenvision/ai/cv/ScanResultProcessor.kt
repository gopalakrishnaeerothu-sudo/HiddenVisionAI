package com.hiddenvision.ai.cv

import android.graphics.Bitmap
import com.hiddenvision.ai.core.model.CapabilityState
import com.hiddenvision.ai.core.model.ClosedBoxObservation
import com.hiddenvision.ai.core.model.ImagingMode
import com.hiddenvision.ai.core.model.ReconstructionType
import com.hiddenvision.ai.core.model.ScanRecord
import java.util.UUID

/**
 * Orchestrates preprocessing, quality gating, object detection, dice recognition,
 * transparent surface heuristics, and strict closed-box honesty enforcement.
 */
class ScanResultProcessor(
    private val qualityAnalyzer: ImageQualityAnalyzer = ImageQualityAnalyzer(),
    private val objectDetectionEngine: ObjectDetectionEngine = ObjectDetectionEngine(),
    private val diceDetectionEngine: DiceDetectionEngine = DiceDetectionEngine(),
    private val transparentObjectAnalyzer: TransparentObjectAnalyzer = TransparentObjectAnalyzer(),
    private val reconstructionEngine: MultiViewReconstructionEngine = MultiViewReconstructionEngine()
) {
    companion object {
        const val CLOSED_BOX_LIMITATION =
            "An ordinary smartphone camera cannot image objects through an opaque closed box."
    }

    suspend fun processScan(
        mode: ImagingMode,
        frame: RgbFrame,
        bitmapHint: Bitmap? = null,
        title: String? = null,
        closedBoxObservation: ClosedBoxObservation? = null
    ): ScanRecord {
        val startMs = System.currentTimeMillis()
        val quality = qualityAnalyzer.analyze(frame)
        val warnings = mutableListOf<String>()

        // STRICT SAFETY & HONESTY GATE: Closed-box mode NEVER fabricates internal contents or dice.
        if (mode == ImagingMode.CLOSED_BOX_RESEARCH) {
            warnings.add(CLOSED_BOX_LIMITATION)
            warnings.add("Recorded exterior observation metadata only; no internal reconstruction or dice detection performed.")
            val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            return ScanRecord(
                id = UUID.randomUUID().toString(),
                title = title ?: "Closed-Box Research Log",
                mode = mode,
                capabilityState = CapabilityState.UNSUPPORTED_SCANNING_METHOD,
                timestampMs = startMs,
                processingTimeMs = elapsed,
                quality = quality,
                objects = emptyList(),
                diceResults = emptyList(),
                images = emptyList(),
                warnings = warnings,
                summary = CLOSED_BOX_LIMITATION,
                has3DData = false,
                reconstructionType = ReconstructionType.NONE,
                closedBoxObservation = closedBoxObservation ?: ClosedBoxObservation()
            )
        }

        // Low-quality gate
        if (!quality.isAcceptable) {
            warnings.addAll(quality.issues)
            warnings.add("Improve lighting, focus, and camera stability before rescanning.")
            val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            return ScanRecord(
                id = UUID.randomUUID().toString(),
                title = title ?: "${mode.title} (Low Quality)",
                mode = mode,
                capabilityState = CapabilityState.LOW_IMAGE_QUALITY,
                timestampMs = startMs,
                processingTimeMs = elapsed,
                quality = quality,
                objects = emptyList(),
                diceResults = emptyList(),
                images = emptyList(),
                warnings = warnings,
                summary = "Image quality was too low for reliable computer-vision analysis.",
                has3DData = false,
                reconstructionType = ReconstructionType.NONE
            )
        }

        val objects = objectDetectionEngine.detectObjects(frame, bitmapHint)
        val diceResults = if (mode == ImagingMode.DICE_SCAN || mode == ImagingMode.LIVE_CAMERA || mode == ImagingMode.TRANSPARENT_ANALYSIS) {
            diceDetectionEngine.detectDice(frame)
        } else {
            emptyList()
        }

        val transparentMetrics = if (mode == ImagingMode.TRANSPARENT_ANALYSIS) {
            val tm = transparentObjectAnalyzer.analyze(frame, objects)
            warnings.addAll(tm.notes)
            tm
        } else {
            null
        }

        val recognizedDiceCount = diceResults.count { it.value != null }
        val ambiguousDiceCount = diceResults.count { it.value == null }
        if (ambiguousDiceCount > 0) {
            warnings.add("$ambiguousDiceCount candidate die face(s) could not be read unambiguously.")
        }

        val capabilityState = when {
            mode == ImagingMode.TRANSPARENT_ANALYSIS -> CapabilityState.TRANSPARENT_OBJECT_ANALYSIS
            objects.isNotEmpty() || recognizedDiceCount > 0 -> CapabilityState.VISIBLE_OBJECT_DETECTED
            else -> CapabilityState.INSUFFICIENT_VISUAL_EVIDENCE
        }

        val scene = reconstructionEngine.buildScene(listOf(frame), objects, diceResults)
        val summary = when (capabilityState) {
            CapabilityState.VISIBLE_OBJECT_DETECTED -> {
                val parts = mutableListOf<String>()
                if (objects.isNotEmpty()) parts.add("${objects.size} visible object region(s)")
                if (recognizedDiceCount > 0) parts.add("$recognizedDiceCount die face(s) recognized")
                if (ambiguousDiceCount > 0) parts.add("$ambiguousDiceCount unreadable die face(s)")
                "Detected ${parts.joinToString(", ")}."
            }
            CapabilityState.TRANSPARENT_OBJECT_ANALYSIS -> {
                "Experimental transparent-container pass completed: ${transparentMetrics?.confirmedDetections ?: 0} confirmed, ${transparentMetrics?.uncertainDetections ?: 0} uncertain."
            }
            CapabilityState.INSUFFICIENT_VISUAL_EVIDENCE -> {
                "Not enough visual evidence to confirm specific objects or dice faces."
            }
            else -> capabilityState.description
        }

        val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
        return ScanRecord(
            id = UUID.randomUUID().toString(),
            title = title ?: "${mode.title} Scan",
            mode = mode,
            capabilityState = capabilityState,
            timestampMs = startMs,
            processingTimeMs = elapsed,
            quality = quality,
            objects = objects,
            diceResults = diceResults,
            images = emptyList(),
            warnings = warnings,
            summary = summary,
            has3DData = scene.points.isNotEmpty(),
            reconstructionType = scene.type,
            transparentMetrics = transparentMetrics
        )
    }
}

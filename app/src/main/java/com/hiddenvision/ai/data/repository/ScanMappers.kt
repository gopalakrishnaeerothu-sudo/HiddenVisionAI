package com.hiddenvision.ai.data.repository

import com.hiddenvision.ai.core.model.BoundingBoxNorm
import com.hiddenvision.ai.core.model.CapabilityState
import com.hiddenvision.ai.core.model.CapturedImageInfo
import com.hiddenvision.ai.core.model.ClosedBoxObservation
import com.hiddenvision.ai.core.model.DetectedObject
import com.hiddenvision.ai.core.model.DiceResult
import com.hiddenvision.ai.core.model.ImageQualityReport
import com.hiddenvision.ai.core.model.ImagingMode
import com.hiddenvision.ai.core.model.Point2DNorm
import com.hiddenvision.ai.core.model.ReconstructionType
import com.hiddenvision.ai.core.model.ScanRecord
import com.hiddenvision.ai.core.model.TransparentAnalysisMetrics
import com.hiddenvision.ai.data.local.CapturedImageEntity
import com.hiddenvision.ai.data.local.DetectedObjectEntity
import com.hiddenvision.ai.data.local.DiceResultEntity
import com.hiddenvision.ai.data.local.ScanEntity
import com.hiddenvision.ai.data.local.ScanMetadataEntity
import com.hiddenvision.ai.data.local.ScanWithDetails

object ScanMappers {
    private const val PIPE = "|||"

    fun ScanWithDetails.toDomain(): ScanRecord {
        val mode = runCatching { ImagingMode.valueOf(scan.modeName) }.getOrDefault(ImagingMode.LIVE_CAMERA)
        val capability = runCatching { CapabilityState.valueOf(scan.capabilityStateName) }
            .getOrDefault(CapabilityState.INSUFFICIENT_VISUAL_EVIDENCE)
        val recon = runCatching { ReconstructionType.valueOf(scan.reconstructionTypeName) }
            .getOrDefault(ReconstructionType.NONE)

        val quality = metadata?.let {
            ImageQualityReport(
                width = it.width,
                height = it.height,
                sharpnessScore = it.sharpnessScore,
                brightnessScore = it.brightnessScore,
                contrastScore = it.contrastScore,
                noiseEstimate = it.noiseEstimate,
                overallScore = it.overallScore,
                isAcceptable = it.isAcceptable,
                issues = it.qualityIssuesPipe.splitPipe()
            )
        } ?: ImageQualityReport(
            width = 0,
            height = 0,
            sharpnessScore = 0f,
            brightnessScore = 0f,
            contrastScore = 0f,
            noiseEstimate = 1f,
            overallScore = scan.qualityOverall,
            isAcceptable = scan.qualityOverall >= 0.45f
        )

        val transparent = metadata?.let {
            if (it.specularHighlightRatio != null && it.edgeDistortionScore != null && it.estimatedTransparency != null) {
                TransparentAnalysisMetrics(
                    specularHighlightRatio = it.specularHighlightRatio,
                    edgeDistortionScore = it.edgeDistortionScore,
                    estimatedTransparency = it.estimatedTransparency,
                    confirmedDetections = it.transparentConfirmed ?: 0,
                    uncertainDetections = it.transparentUncertain ?: 0,
                    notes = it.transparentNotesPipe.orEmpty().splitPipe()
                )
            } else null
        }

        val closedBox = metadata?.let {
            if (it.boxMaterial != null) {
                ClosedBoxObservation(
                    material = it.boxMaterial,
                    thicknessMm = it.boxThicknessMm ?: 0f,
                    lightingCondition = it.boxLighting.orEmpty(),
                    cameraDistanceCm = it.boxDistanceCm ?: 0f,
                    contentsIndependentlyKnown = it.boxContentsKnown ?: false,
                    knownContentsNote = it.boxKnownContentsNote.orEmpty(),
                    observerNotes = it.boxObserverNotes.orEmpty()
                )
            } else null
        }

        return ScanRecord(
            id = scan.id,
            title = scan.title,
            mode = mode,
            capabilityState = capability,
            timestampMs = scan.timestampMs,
            processingTimeMs = scan.processingTimeMs,
            quality = quality,
            objects = objects.map {
                DetectedObject(
                    id = it.id,
                    label = it.label,
                    confidence = it.confidence,
                    box = BoundingBoxNorm(it.left, it.top, it.right, it.bottom),
                    positionDescription = it.positionDescription,
                    estimatedWidthMm = it.estimatedWidthMm,
                    estimatedHeightMm = it.estimatedHeightMm,
                    isUncertain = it.isUncertain,
                    source = it.source,
                    timestampMs = it.timestampMs
                )
            },
            diceResults = diceResults.map {
                DiceResult(
                    id = it.id,
                    value = it.value,
                    statusMessage = it.statusMessage,
                    confidence = it.confidence,
                    box = BoundingBoxNorm(it.left, it.top, it.right, it.bottom),
                    pipPoints = decodePoints(it.pipPointsEncoded),
                    isLightDie = it.isLightDie,
                    isAmbiguous = it.isAmbiguous,
                    timestampMs = it.timestampMs
                )
            },
            images = images.map {
                CapturedImageInfo(
                    id = it.id,
                    filePath = it.filePath,
                    width = it.width,
                    height = it.height,
                    capturedAtMs = it.capturedAtMs,
                    isProcessedOverlay = it.isProcessedOverlay
                )
            },
            warnings = scan.warningsPipe.splitPipe(),
            summary = scan.summary,
            has3DData = scan.has3DData,
            reconstructionType = recon,
            transparentMetrics = transparent,
            closedBoxObservation = closedBox
        )
    }

    fun ScanRecord.toEntity(): ScanEntity = ScanEntity(
        id = id,
        title = title,
        modeName = mode.name,
        capabilityStateName = capabilityState.name,
        timestampMs = timestampMs,
        processingTimeMs = processingTimeMs,
        summary = summary,
        warningsPipe = warnings.joinToString(PIPE),
        has3DData = has3DData,
        reconstructionTypeName = reconstructionType.name,
        qualityOverall = quality.overallScore,
        isSuccessful = capabilityState == CapabilityState.VISIBLE_OBJECT_DETECTED ||
            capabilityState == CapabilityState.TRANSPARENT_OBJECT_ANALYSIS
    )

    fun DetectedObject.toEntity(scanId: String): DetectedObjectEntity = DetectedObjectEntity(
        id = id,
        scanId = scanId,
        label = label,
        confidence = confidence,
        left = box.left,
        top = box.top,
        right = box.right,
        bottom = box.bottom,
        positionDescription = positionDescription,
        estimatedWidthMm = estimatedWidthMm,
        estimatedHeightMm = estimatedHeightMm,
        isUncertain = isUncertain,
        source = source,
        timestampMs = timestampMs
    )

    fun DiceResult.toEntity(scanId: String): DiceResultEntity = DiceResultEntity(
        id = id,
        scanId = scanId,
        value = value,
        statusMessage = statusMessage,
        confidence = confidence,
        left = box.left,
        top = box.top,
        right = box.right,
        bottom = box.bottom,
        pipPointsEncoded = encodePoints(pipPoints),
        isLightDie = isLightDie,
        isAmbiguous = isAmbiguous,
        timestampMs = timestampMs
    )

    fun CapturedImageInfo.toEntity(scanId: String, sha256Hash: String): CapturedImageEntity =
        CapturedImageEntity(
            id = id,
            scanId = scanId,
            filePath = filePath,
            width = width,
            height = height,
            capturedAtMs = capturedAtMs,
            isProcessedOverlay = isProcessedOverlay,
            sha256Hash = sha256Hash
        )

    fun ScanRecord.toMetadataEntity(): ScanMetadataEntity = ScanMetadataEntity(
        scanId = id,
        width = quality.width,
        height = quality.height,
        sharpnessScore = quality.sharpnessScore,
        brightnessScore = quality.brightnessScore,
        contrastScore = quality.contrastScore,
        noiseEstimate = quality.noiseEstimate,
        overallScore = quality.overallScore,
        isAcceptable = quality.isAcceptable,
        qualityIssuesPipe = quality.issues.joinToString(PIPE),
        specularHighlightRatio = transparentMetrics?.specularHighlightRatio,
        edgeDistortionScore = transparentMetrics?.edgeDistortionScore,
        estimatedTransparency = transparentMetrics?.estimatedTransparency,
        transparentConfirmed = transparentMetrics?.confirmedDetections,
        transparentUncertain = transparentMetrics?.uncertainDetections,
        transparentNotesPipe = transparentMetrics?.notes?.joinToString(PIPE),
        boxMaterial = closedBoxObservation?.material,
        boxThicknessMm = closedBoxObservation?.thicknessMm,
        boxLighting = closedBoxObservation?.lightingCondition,
        boxDistanceCm = closedBoxObservation?.cameraDistanceCm,
        boxContentsKnown = closedBoxObservation?.contentsIndependentlyKnown,
        boxKnownContentsNote = closedBoxObservation?.knownContentsNote,
        boxObserverNotes = closedBoxObservation?.observerNotes
    )

    private fun String.splitPipe(): List<String> =
        if (isBlank()) emptyList() else split(PIPE).filter { it.isNotBlank() }

    private fun encodePoints(points: List<Point2DNorm>): String =
        points.joinToString(";") { "${it.x},${it.y}" }

    private fun decodePoints(encoded: String): List<Point2DNorm> {
        if (encoded.isBlank()) return emptyList()
        return encoded.split(";").mapNotNull { token ->
            val parts = token.split(",")
            if (parts.size == 2) {
                val x = parts[0].toFloatOrNull()
                val y = parts[1].toFloatOrNull()
                if (x != null && y != null) Point2DNorm(x, y) else null
            } else null
        }
    }
}

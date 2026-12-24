package com.hiddenvision.ai.cv

import com.hiddenvision.ai.core.model.DetectedObject
import com.hiddenvision.ai.core.model.TransparentAnalysisMetrics

/**
 * Experimental analyzer for transparent/reflective containers.
 * Estimates specular glare, edge distortion, and clearly distinguishes
 * confirmed detections from uncertain interpretations.
 */
class TransparentObjectAnalyzer(
    private val preprocessor: ImagePreprocessor = ImagePreprocessor()
) {
    fun analyze(frame: RgbFrame, objects: List<DetectedObject>): TransparentAnalysisMetrics {
        val pre = preprocessor.preprocess(frame, maxDimension = 320)
        val total = pre.gray.luma.size.coerceAtLeast(1)

        var brightCount = 0
        var highEdgeCount = 0
        var midToneCount = 0
        for (i in 0 until total) {
            val l = pre.gray.luma[i]
            val e = pre.edgeMagnitude.luma[i]
            if (l > 235f) brightCount++
            if (e > 85f) highEdgeCount++
            if (l in 70f..210f) midToneCount++
        }

        val specularRatio = (brightCount.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        val edgeDistortion = (highEdgeCount.toFloat() / (total * 0.22f)).coerceIn(0f, 1f)
        val transparencyProxy = ((midToneCount.toFloat() / total.toFloat()) * (1f - specularRatio * 0.45f)).coerceIn(0f, 1f)

        val confirmed = objects.count { !it.isUncertain && it.confidence >= 0.65f }
        val uncertain = objects.size - confirmed

        val notes = mutableListOf<String>()
        if (specularRatio > 0.08f) {
            notes.add("Strong specular reflections detected (${(specularRatio * 100).toInt()}%) — glare may mask interior features.")
        } else {
            notes.add("Minimal glare detected on visible surface.")
        }
        if (edgeDistortion > 0.55f) {
            notes.add("High edge density / possible refraction distortion detected.")
        }
        notes.add("Transparent analysis is experimental and cannot guarantee accurate imaging through curved, frosted, or heavily reflective containers.")

        return TransparentAnalysisMetrics(
            specularHighlightRatio = specularRatio,
            edgeDistortionScore = edgeDistortion,
            estimatedTransparency = transparencyProxy,
            confirmedDetections = confirmed,
            uncertainDetections = uncertain,
            notes = notes
        )
    }
}

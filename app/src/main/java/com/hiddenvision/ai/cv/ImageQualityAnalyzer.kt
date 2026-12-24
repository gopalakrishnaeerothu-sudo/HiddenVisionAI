package com.hiddenvision.ai.cv

import com.hiddenvision.ai.core.model.ImageQualityReport
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Evaluates image sharpness (Laplacian variance), exposure/brightness,
 * contrast (standard deviation), noise proxy, and resolution.
 */
class ImageQualityAnalyzer(
    private val preprocessor: ImagePreprocessor = ImagePreprocessor()
) {
    fun analyze(frame: RgbFrame): ImageQualityReport {
        val gray = preprocessor.toGrayscale(frame)
        val smoothed = preprocessor.smooth3x3(gray)

        val n = gray.luma.size.coerceAtLeast(1)
        var sum = 0.0
        for (v in gray.luma) sum += v
        val mean = (sum / n).toFloat()

        var varSum = 0.0
        for (v in gray.luma) {
            val d = v - mean
            varSum += d * d
        }
        val stdDev = sqrt(varSum / n).toFloat()

        // Laplacian variance for sharpness
        var lapSum = 0.0
        var lapSqSum = 0.0
        var lapCount = 0
        val w = gray.width
        val h = gray.height
        if (w >= 3 && h >= 3) {
            for (y in 1 until h - 1) {
                for (x in 1 until w - 1) {
                    val lap = 4f * gray.at(x, y) -
                        gray.at(x - 1, y) - gray.at(x + 1, y) -
                        gray.at(x, y - 1) - gray.at(x, y + 1)
                    lapSum += lap
                    lapSqSum += lap * lap
                    lapCount++
                }
            }
        }
        val lapVariance = if (lapCount > 0) {
            val lMean = lapSum / lapCount
            ((lapSqSum / lapCount) - (lMean * lMean)).toFloat().coerceAtLeast(0f)
        } else 0f

        val sharpness = (lapVariance / 420f).coerceIn(0f, 1f)
        val brightness = (mean / 255f).coerceIn(0f, 1f)
        val contrast = (stdDev / 72f).coerceIn(0f, 1f)
        val noise = preprocessor.estimateNoise(gray, smoothed)

        // Penalize extreme dark or blown-out frames
        val exposureQuality = (1f - abs(brightness - 0.5f) * 2.1f).coerceIn(0f, 1f)
        val resolutionOk = frame.width >= 160 && frame.height >= 160
        val resFactor = if (resolutionOk) 1f else 0.4f

        val overall = ((sharpness * 0.40f) + (contrast * 0.25f) + (exposureQuality * 0.20f) + ((1f - noise) * 0.15f)) * resFactor

        val issues = mutableListOf<String>()
        if (!resolutionOk) issues.add("Low resolution (${frame.width}x${frame.height}).")
        if (sharpness < 0.22f) issues.add("Image appears blurry or out of focus.")
        if (brightness < 0.18f) issues.add("Too dark — increase lighting or use flashlight.")
        if (brightness > 0.88f) issues.add("Overexposed — reduce glare or brightness.")
        if (contrast < 0.18f) issues.add("Low contrast between foreground and background.")
        if (noise > 0.65f) issues.add("High image noise detected.")

        val acceptable = resolutionOk && sharpness >= 0.14f && brightness in 0.10f..0.94f && overall >= 0.30f

        return ImageQualityReport(
            width = frame.width,
            height = frame.height,
            sharpnessScore = sharpness,
            brightnessScore = brightness,
            contrastScore = contrast,
            noiseEstimate = noise,
            overallScore = overall.coerceIn(0f, 1f),
            isAcceptable = acceptable,
            issues = issues
        )
    }
}

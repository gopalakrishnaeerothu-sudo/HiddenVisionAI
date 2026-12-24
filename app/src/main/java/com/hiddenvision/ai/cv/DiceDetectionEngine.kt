package com.hiddenvision.ai.cv

import com.hiddenvision.ai.core.model.BoundingBoxNorm
import com.hiddenvision.ai.core.model.DiceResult
import com.hiddenvision.ai.core.model.Point2DNorm
import java.util.ArrayDeque
import java.util.UUID
import kotlin.math.abs

private data class Blob(
    val minX: Int,
    val minY: Int,
    val maxX: Int,
    val maxY: Int,
    val area: Int,
    val sumX: Double,
    val sumY: Double
) {
    val width: Int get() = maxX - minX + 1
    val height: Int get() = maxY - minY + 1
    val centerX: Float get() = (sumX / area.coerceAtLeast(1)).toFloat()
    val centerY: Float get() = (sumY / area.coerceAtLeast(1)).toFloat()
    val aspectRatio: Float get() = width.toFloat() / height.coerceAtLeast(1).toFloat()
    val fillRatio: Float get() = area.toFloat() / (width * height).coerceAtLeast(1).toFloat()
}

/**
 * Classifies pips inside a single candidate visible die face region.
 * Never infers hidden opposite faces — if pip count is outside 1..6 or geometry is ambiguous,
 * returns value = null with "Unable to determine dice value."
 */
class DicePipClassifier {

    companion object {
        const val UNKNOWN_MESSAGE = "Unable to determine dice value."
    }

    data class Classification(
        val value: Int?,
        val confidence: Float,
        val pipPoints: List<Point2DNorm>,
        val statusMessage: String
    )

    fun classifyFace(
        gray: GrayImage,
        x0: Int,
        y0: Int,
        x1: Int,
        y1: Int,
        isLightDie: Boolean
    ): Classification {
        val w = (x1 - x0 + 1).coerceAtLeast(1)
        val h = (y1 - y0 + 1).coerceAtLeast(1)
        if (w < 16 || h < 16) {
            return Classification(null, 0.1f, emptyList(), UNKNOWN_MESSAGE)
        }

        // Inset slightly to ignore outer die bevel/shadow border
        val marginX = (w * 0.12f).toInt().coerceAtLeast(2)
        val marginY = (h * 0.12f).toInt().coerceAtLeast(2)
        val ix0 = (x0 + marginX).coerceIn(0, gray.width - 1)
        val iy0 = (y0 + marginY).coerceIn(0, gray.height - 1)
        val ix1 = (x1 - marginX).coerceIn(ix0, gray.width - 1)
        val iy1 = (y1 - marginY).coerceIn(iy0, gray.height - 1)

        val innerW = ix1 - ix0 + 1
        val innerH = iy1 - iy0 + 1
        val innerArea = (innerW * innerH).coerceAtLeast(1)

        var meanSum = 0.0
        var minVal = 255f
        var maxVal = 0f
        for (y in iy0..iy1) {
            for (x in ix0..ix1) {
                val v = gray.at(x, y)
                meanSum += v
                if (v < minVal) minVal = v
                if (v > maxVal) maxVal = v
            }
        }
        val contrastRange = maxVal - minVal
        if (contrastRange < 35f) {
            return Classification(null, 0.15f, emptyList(), UNKNOWN_MESSAGE)
        }

        val mean = (meanSum / innerArea).toFloat()
        val threshold = if (isLightDie) {
            (mean - contrastRange * 0.28f).coerceIn(minVal + 5f, maxVal - 5f)
        } else {
            (mean + contrastRange * 0.28f).coerceIn(minVal + 5f, maxVal - 5f)
        }

        val mask = BooleanArray(innerW * innerH)
        for (y in 0 until innerH) {
            for (x in 0 until innerW) {
                val v = gray.at(ix0 + x, iy0 + y)
                mask[y * innerW + x] = if (isLightDie) v < threshold else v > threshold
            }
        }

        val minPipArea = (innerArea * 0.008f).toInt().coerceAtLeast(4)
        val maxPipArea = (innerArea * 0.16f).toInt().coerceAtLeast(minPipArea + 1)

        val rawBlobs = ConnectedComponents.findBlobs(mask, innerW, innerH, minPipArea)
        val pipBlobs = rawBlobs.filter { blob ->
            blob.area in minPipArea..maxPipArea &&
                blob.aspectRatio in 0.48f..2.1f &&
                blob.fillRatio >= 0.42f
        }

        val pipPoints = pipBlobs.map { blob ->
            Point2DNorm(
                x = ((ix0 + blob.centerX) / gray.width.toFloat()).coerceIn(0f, 1f),
                y = ((iy0 + blob.centerY) / gray.height.toFloat()).coerceIn(0f, 1f)
            )
        }

        val count = pipBlobs.size
        if (count in 1..6) {
            val avgRoundness = pipBlobs.map { b ->
                val arScore = 1f - abs(1f - b.aspectRatio).coerceAtMost(0.8f)
                (arScore * 0.6f + b.fillRatio.coerceIn(0f, 1f) * 0.4f)
            }.average().toFloat()
            val contrastScore = (contrastRange / 180f).coerceIn(0.3f, 1f)
            val confidence = (0.45f + avgRoundness * 0.30f + contrastScore * 0.25f).coerceIn(0.35f, 0.96f)
            if (confidence < 0.50f) {
                return Classification(null, confidence, pipPoints, UNKNOWN_MESSAGE)
            }
            return Classification(
                value = count,
                confidence = confidence,
                pipPoints = pipPoints,
                statusMessage = "Visible face shows $count pip${if (count == 1) "" else "s"}."
            )
        }

        return Classification(
            value = null,
            confidence = 0.2f,
            pipPoints = pipPoints,
            statusMessage = UNKNOWN_MESSAGE
        )
    }
}

/**
 * Detects visible dice candidates in an image using contrast-aware connected components
 * supporting both light dice (dark pips) and dark dice (light pips).
 */
class DiceDetectionEngine(
    private val preprocessor: ImagePreprocessor = ImagePreprocessor(),
    private val pipClassifier: DicePipClassifier = DicePipClassifier()
) {
    fun detectDice(frame: RgbFrame): List<DiceResult> {
        val pre = preprocessor.preprocess(frame, maxDimension = 420)
        val gray = pre.smoothed
        val w = gray.width
        val h = gray.height
        val total = w * h

        val mean = gray.luma.average().toFloat()
        val results = mutableListOf<DiceResult>()

        // Pass 1: Bright dice candidates against darker surface
        val brightMask = BooleanArray(total) { i -> gray.luma[i] > (mean + 22f).coerceAtMost(215f) }
        val brightCandidates = extractCandidateDice(brightMask, w, h, isLightDie = true, gray = gray)
        results.addAll(brightCandidates)

        // Pass 2: Dark dice candidates against lighter surface
        val darkMask = BooleanArray(total) { i -> gray.luma[i] < (mean - 22f).coerceAtLeast(40f) }
        val darkCandidates = extractCandidateDice(darkMask, w, h, isLightDie = false, gray = gray)
        for (candidate in darkCandidates) {
            if (results.none { iou(it.box, candidate.box) > 0.35f }) {
                results.add(candidate)
            }
        }

        // Fallback: If image is tightly cropped around a single die face, inspect central face region directly
        if (results.isEmpty() && w >= 60 && h >= 60) {
            val lightCheck = pipClassifier.classifyFace(gray, w / 8, h / 8, w * 7 / 8, h * 7 / 8, true)
            val darkCheck = pipClassifier.classifyFace(gray, w / 8, h / 8, w * 7 / 8, h * 7 / 8, false)
            val best = listOf(lightCheck to true, darkCheck to false)
                .filter { it.first.value != null }
                .maxByOrNull { it.first.confidence }
            if (best != null && best.first.confidence >= 0.62f) {
                results.add(
                    DiceResult(
                        id = UUID.randomUUID().toString(),
                        value = best.first.value,
                        statusMessage = best.first.statusMessage,
                        confidence = best.first.confidence,
                        box = BoundingBoxNorm(0.125f, 0.125f, 0.875f, 0.875f),
                        pipPoints = best.first.pipPoints,
                        isLightDie = best.second,
                        isAmbiguous = false
                    )
                )
            }
        }

        return results.sortedBy { it.box.left }
    }

    private fun extractCandidateDice(
        mask: BooleanArray,
        w: Int,
        h: Int,
        isLightDie: Boolean,
        gray: GrayImage
    ): List<DiceResult> {
        val total = w * h
        val minDieArea = (total * 0.012f).toInt().coerceAtLeast(220)
        val maxDieArea = (total * 0.65f).toInt().coerceAtLeast(minDieArea + 1)

        val blobs = ConnectedComponents.findBlobs(mask, w, h, minDieArea)
        return blobs.mapNotNull { blob ->
            if (blob.area !in minDieArea..maxDieArea) return@mapNotNull null
            if (blob.aspectRatio !in 0.55f..1.85f) return@mapNotNull null
            if (blob.fillRatio < 0.58f) return@mapNotNull null

            val cls = pipClassifier.classifyFace(
                gray = gray,
                x0 = blob.minX,
                y0 = blob.minY,
                x1 = blob.maxX,
                y1 = blob.maxY,
                isLightDie = isLightDie
            )

            // Only keep regions that either have a recognized 1..6 face or strong square die geometry
            if (cls.value == null && blob.aspectRatio !in 0.72f..1.38f) {
                return@mapNotNull null
            }

            DiceResult(
                id = UUID.randomUUID().toString(),
                value = cls.value,
                statusMessage = cls.statusMessage,
                confidence = cls.confidence,
                box = BoundingBoxNorm(
                    left = (blob.minX / w.toFloat()).coerceIn(0f, 1f),
                    top = (blob.minY / h.toFloat()).coerceIn(0f, 1f),
                    right = ((blob.maxX + 1) / w.toFloat()).coerceIn(0f, 1f),
                    bottom = ((blob.maxY + 1) / h.toFloat()).coerceIn(0f, 1f)
                ),
                pipPoints = cls.pipPoints,
                isLightDie = isLightDie,
                isAmbiguous = cls.value == null
            )
        }
    }

    private fun iou(a: BoundingBoxNorm, b: BoundingBoxNorm): Float {
        val ix0 = maxOf(a.left, b.left)
        val iy0 = maxOf(a.top, b.top)
        val ix1 = minOf(a.right, b.right)
        val iy1 = minOf(a.bottom, b.bottom)
        val iw = (ix1 - ix0).coerceAtLeast(0f)
        val ih = (iy1 - iy0).coerceAtLeast(0f)
        val inter = iw * ih
        val union = a.area + b.area - inter
        return if (union > 0f) inter / union else 0f
    }
}

internal object ConnectedComponents {
    fun findBlobs(mask: BooleanArray, width: Int, height: Int, minArea: Int): List<Blob> {
        val visited = BooleanArray(mask.size)
        val blobs = mutableListOf<Blob>()
        val queue = ArrayDeque<Int>()

        for (y in 0 until height) {
            for (x in 0 until width) {
                val startIdx = y * width + x
                if (!mask[startIdx] || visited[startIdx]) continue

                visited[startIdx] = true
                queue.addLast(startIdx)
                var minX = x
                var maxX = x
                var minY = y
                var maxY = y
                var area = 0
                var sumX = 0.0
                var sumY = 0.0

                while (queue.isNotEmpty()) {
                    val idx = queue.removeFirst()
                    val cx = idx % width
                    val cy = idx / width
                    area++
                    sumX += cx
                    sumY += cy
                    if (cx < minX) minX = cx
                    if (cx > maxX) maxX = cx
                    if (cy < minY) minY = cy
                    if (cy > maxY) maxY = cy

                    // 4-connected neighbors
                    if (cx > 0) {
                        val n = idx - 1
                        if (mask[n] && !visited[n]) {
                            visited[n] = true; queue.addLast(n)
                        }
                    }
                    if (cx + 1 < width) {
                        val n = idx + 1
                        if (mask[n] && !visited[n]) {
                            visited[n] = true; queue.addLast(n)
                        }
                    }
                    if (cy > 0) {
                        val n = idx - width
                        if (mask[n] && !visited[n]) {
                            visited[n] = true; queue.addLast(n)
                        }
                    }
                    if (cy + 1 < height) {
                        val n = idx + width
                        if (mask[n] && !visited[n]) {
                            visited[n] = true; queue.addLast(n)
                        }
                    }
                }

                if (area >= minArea) {
                    blobs.add(Blob(minX, minY, maxX, maxY, area, sumX, sumY))
                }
            }
        }
        return blobs
    }
}

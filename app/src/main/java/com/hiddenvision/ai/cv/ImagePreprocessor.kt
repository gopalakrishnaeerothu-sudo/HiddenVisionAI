package com.hiddenvision.ai.cv

import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Performs real image preprocessing: resolution optimization, grayscale conversion,
 * Gaussian-like 3x3 smoothing, percentile contrast normalization, and Sobel edge magnitude.
 *
 * NOTE: Preprocessing improves visibility of already-captured pixels only.
 * It can NEVER reveal information behind an opaque surface.
 */
class ImagePreprocessor {

    fun preprocess(frame: RgbFrame, maxDimension: Int = 512): PreprocessedFrame {
        val scaled = resizeIfNeeded(frame, maxDimension)
        val gray = toGrayscale(scaled)
        val smoothed = smooth3x3(gray)
        val contrast = normalizeContrast(smoothed)
        val edges = sobelEdges(contrast)
        return PreprocessedFrame(
            source = scaled,
            gray = gray,
            smoothed = smoothed,
            contrastNormalized = contrast,
            edgeMagnitude = edges
        )
    }

    fun resizeIfNeeded(frame: RgbFrame, maxDimension: Int): RgbFrame {
        val maxSide = maxOf(frame.width, frame.height)
        if (maxSide <= maxDimension) return frame
        val ratio = maxDimension.toFloat() / maxSide.toFloat()
        val nw = (frame.width * ratio).toInt().coerceAtLeast(1)
        val nh = (frame.height * ratio).toInt().coerceAtLeast(1)
        val out = IntArray(nw * nh)
        for (y in 0 until nh) {
            val sy = (y / ratio).toInt().coerceIn(0, frame.height - 1)
            for (x in 0 until nw) {
                val sx = (x / ratio).toInt().coerceIn(0, frame.width - 1)
                out[y * nw + x] = frame.pixels[sy * frame.width + sx]
            }
        }
        return RgbFrame(nw, nh, out)
    }

    fun toGrayscale(frame: RgbFrame): GrayImage {
        val out = FloatArray(frame.pixels.size)
        for (i in frame.pixels.indices) {
            val c = frame.pixels[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            out[i] = 0.299f * r + 0.587f * g + 0.114f * b
        }
        return GrayImage(frame.width, frame.height, out)
    }

    fun smooth3x3(gray: GrayImage): GrayImage {
        val w = gray.width
        val h = gray.height
        val out = FloatArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                var sum = 0f
                sum += gray.atClamped(x - 1, y - 1) * 1f
                sum += gray.atClamped(x, y - 1) * 2f
                sum += gray.atClamped(x + 1, y - 1) * 1f
                sum += gray.atClamped(x - 1, y) * 2f
                sum += gray.atClamped(x, y) * 4f
                sum += gray.atClamped(x + 1, y) * 2f
                sum += gray.atClamped(x - 1, y + 1) * 1f
                sum += gray.atClamped(x, y + 1) * 2f
                sum += gray.atClamped(x + 1, y + 1) * 1f
                out[y * w + x] = sum / 16f
            }
        }
        return GrayImage(w, h, out)
    }

    fun normalizeContrast(gray: GrayImage): GrayImage {
        val hist = IntArray(256)
        for (v in gray.luma) {
            hist[v.toInt().coerceIn(0, 255)]++
        }
        val total = gray.luma.size
        val lowCut = (total * 0.02f).toInt()
        val highCut = (total * 0.98f).toInt()
        var acc = 0
        var pLow = 0
        var pHigh = 255
        for (i in 0..255) {
            acc += hist[i]
            if (acc >= lowCut) {
                pLow = i
                break
            }
        }
        acc = 0
        for (i in 0..255) {
            acc += hist[i]
            if (acc >= highCut) {
                pHigh = i
                break
            }
        }
        val span = (pHigh - pLow).coerceAtLeast(1).toFloat()
        val out = FloatArray(gray.luma.size) { idx ->
            (((gray.luma[idx] - pLow) / span) * 255f).coerceIn(0f, 255f)
        }
        return GrayImage(gray.width, gray.height, out)
    }

    fun sobelEdges(gray: GrayImage): GrayImage {
        val w = gray.width
        val h = gray.height
        val out = FloatArray(w * h)
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val gx =
                    -gray.at(x - 1, y - 1) + gray.at(x + 1, y - 1) -
                        2f * gray.at(x - 1, y) + 2f * gray.at(x + 1, y) -
                        gray.at(x - 1, y + 1) + gray.at(x + 1, y + 1)
                val gy =
                    -gray.at(x - 1, y - 1) - 2f * gray.at(x, y - 1) - gray.at(x + 1, y - 1) +
                        gray.at(x - 1, y + 1) + 2f * gray.at(x, y + 1) + gray.at(x + 1, y + 1)
                out[y * w + x] = sqrt(gx * gx + gy * gy).coerceIn(0f, 255f)
            }
        }
        return GrayImage(w, h, out)
    }

    /**
     * Mean absolute difference between original and smoothed image as a fast high-frequency noise proxy.
     */
    fun estimateNoise(raw: GrayImage, smoothed: GrayImage): Float {
        var diffSum = 0.0
        for (i in raw.luma.indices) {
            diffSum += abs(raw.luma[i] - smoothed.luma[i])
        }
        val meanDiff = (diffSum / raw.luma.size.coerceAtLeast(1)).toFloat()
        return (meanDiff / 25f).coerceIn(0f, 1f)
    }
}

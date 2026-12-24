package com.hiddenvision.ai.cv

import android.graphics.Bitmap
import android.graphics.Color

/**
 * Pure-Kotlin image representation so every CV algorithm is testable on the JVM
 * without Android Bitmap mocks.
 */
data class RgbFrame(
    val width: Int,
    val height: Int,
    val pixels: IntArray
) {
    init {
        require(width > 0 && height > 0) { "Frame dimensions must be positive" }
        require(pixels.size == width * height) { "Pixel array length must equal width * height" }
    }

    fun argbAt(x: Int, y: Int): Int = pixels[y * width + x]

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is RgbFrame) return false
        return width == other.width && height == other.height && pixels.contentEquals(other.pixels)
    }

    override fun hashCode(): Int {
        var result = width
        result = 31 * result + height
        result = 31 * result + pixels.contentHashCode()
        return result
    }
}

data class GrayImage(
    val width: Int,
    val height: Int,
    val luma: FloatArray // 0f..255f
) {
    fun at(x: Int, y: Int): Float = luma[y * width + x]

    fun atClamped(x: Int, y: Int): Float {
        val cx = x.coerceIn(0, width - 1)
        val cy = y.coerceIn(0, height - 1)
        return luma[cy * width + cx]
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is GrayImage) return false
        return width == other.width && height == other.height && luma.contentEquals(other.luma)
    }

    override fun hashCode(): Int {
        var result = width
        result = 31 * result + height
        result = 31 * result + luma.contentHashCode()
        return result
    }
}

data class PreprocessedFrame(
    val source: RgbFrame,
    val gray: GrayImage,
    val smoothed: GrayImage,
    val contrastNormalized: GrayImage,
    val edgeMagnitude: GrayImage
)

object BitmapFrameAdapter {
    fun fromBitmap(bitmap: Bitmap, maxDimension: Int = 640): RgbFrame {
        val scale = minOf(
            1f,
            maxDimension.toFloat() / maxOf(bitmap.width, bitmap.height).coerceAtLeast(1)
        )
        val targetW = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * scale).toInt().coerceAtLeast(1)
        val working = if (targetW != bitmap.width || targetH != bitmap.height) {
            Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        } else {
            bitmap
        }
        val pixels = IntArray(targetW * targetH)
        working.getPixels(pixels, 0, targetW, 0, 0, targetW, targetH)
        if (working !== bitmap) working.recycle()
        return RgbFrame(targetW, targetH, pixels)
    }

    fun toBitmap(frame: RgbFrame): Bitmap {
        return Bitmap.createBitmap(frame.pixels, frame.width, frame.height, Bitmap.Config.ARGB_8888)
    }

    fun red(argb: Int): Int = (argb shr 16) and 0xFF
    fun green(argb: Int): Int = (argb shr 8) and 0xFF
    fun blue(argb: Int): Int = argb and 0xFF
    fun packRgb(r: Int, g: Int, b: Int): Int =
        Color.rgb(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))
}

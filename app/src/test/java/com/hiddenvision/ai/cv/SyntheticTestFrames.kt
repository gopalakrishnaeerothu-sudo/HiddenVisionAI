package com.hiddenvision.ai.cv

import kotlin.math.hypot

object SyntheticTestFrames {

    private fun rgb(r: Int, g: Int, b: Int): Int =
        (0xFF shl 24) or ((r and 0xFF) shl 16) or ((g and 0xFF) shl 8) or (b and 0xFF)

    fun solid(width: Int, height: Int, r: Int, g: Int, b: Int): RgbFrame {
        val c = rgb(r, g, b)
        return RgbFrame(width, height, IntArray(width * height) { c })
    }

    fun checkerboard(width: Int, height: Int, cell: Int = 8): RgbFrame {
        val pixels = IntArray(width * height)
        for (y in 0 until height) {
            for (x in 0 until width) {
                val white = ((x / cell) + (y / cell)) % 2 == 0
                pixels[y * width + x] = if (white) rgb(240, 240, 240) else rgb(20, 20, 20)
            }
        }
        return RgbFrame(width, height, pixels)
    }

    fun drawDieFace(
        canvas: IntArray,
        imgW: Int,
        imgH: Int,
        cx: Int,
        cy: Int,
        size: Int,
        value: Int,
        lightDie: Boolean = true
    ) {
        val half = size / 2
        val bg = if (lightDie) rgb(245, 245, 245) else rgb(28, 32, 42)
        val pipColor = if (lightDie) rgb(18, 18, 22) else rgb(245, 245, 245)
        for (y in (cy - half).coerceAtLeast(0)..(cy + half).coerceAtMost(imgH - 1)) {
            for (x in (cx - half).coerceAtLeast(0)..(cx + half).coerceAtMost(imgW - 1)) {
                canvas[y * imgW + x] = bg
            }
        }
        val off = (size * 0.26f).toInt()
        val pipRadius = (size * 0.085f).coerceAtLeast(3f)
        val pipOffsets = when (value) {
            1 -> listOf(0 to 0)
            2 -> listOf(-off to -off, off to off)
            3 -> listOf(-off to -off, 0 to 0, off to off)
            4 -> listOf(-off to -off, off to -off, -off to off, off to off)
            5 -> listOf(-off to -off, off to -off, 0 to 0, -off to off, off to off)
            6 -> listOf(-off to -off, off to -off, -off to 0, off to 0, -off to off, off to off)
            else -> emptyList()
        }
        pipOffsets.forEach { (ox, oy) ->
            val px = cx + ox
            val py = cy + oy
            val rCeil = pipRadius.toInt() + 1
            for (y in (py - rCeil).coerceAtLeast(0)..(py + rCeil).coerceAtMost(imgH - 1)) {
                for (x in (px - rCeil).coerceAtLeast(0)..(px + rCeil).coerceAtMost(imgW - 1)) {
                    if (hypot((x - px).toDouble(), (y - py).toDouble()) <= pipRadius) {
                        canvas[y * imgW + x] = pipColor
                    }
                }
            }
        }
    }

    fun singleDieFrame(value: Int, lightDie: Boolean = true, width: Int = 240, height: Int = 240): RgbFrame {
        val bg = if (lightDie) rgb(40, 50, 65) else rgb(215, 222, 232)
        val pixels = IntArray(width * height) { bg }
        drawDieFace(pixels, width, height, width / 2, height / 2, 110, value, lightDie)
        return RgbFrame(width, height, pixels)
    }

    fun multipleDiceFrame(values: List<Int>): RgbFrame {
        val width = 360
        val height = 220
        val pixels = IntArray(width * height) { rgb(35, 42, 56) }
        val spacing = width / (values.size + 1)
        values.forEachIndexed { i, v ->
            drawDieFace(pixels, width, height, spacing * (i + 1), height / 2, 86, v, lightDie = true)
        }
        return RgbFrame(width, height, pixels)
    }
}

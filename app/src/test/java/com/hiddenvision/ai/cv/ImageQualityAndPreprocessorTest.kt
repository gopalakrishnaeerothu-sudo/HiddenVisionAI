package com.hiddenvision.ai.cv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageQualityAndPreprocessorTest {

    private val preprocessor = ImagePreprocessor()
    private val qualityAnalyzer = ImageQualityAnalyzer(preprocessor)

    @Test
    fun resizeScalesDownLargeFrames() {
        val large = SyntheticTestFrames.solid(600, 300, 120, 120, 120)
        val resized = preprocessor.resizeIfNeeded(large, 300)
        assertEquals(300, resized.width)
        assertEquals(150, resized.height)
    }

    @Test
    fun contrastNormalizedSpansRangeOnCheckerboard() {
        val frame = SyntheticTestFrames.checkerboard(180, 180, cell = 10)
        val pre = preprocessor.preprocess(frame, 180)
        val min = pre.contrastNormalized.luma.minOrNull() ?: 0f
        val max = pre.contrastNormalized.luma.maxOrNull() ?: 0f
        assertTrue("Expected normalized contrast near full span", max - min > 200f)
    }

    @Test
    fun solidDarkImageIsRejectedAsLowQuality() {
        val dark = SyntheticTestFrames.solid(220, 220, 5, 5, 5)
        val report = qualityAnalyzer.analyze(dark)
        assertFalse(report.isAcceptable)
        assertTrue(report.issues.isNotEmpty())
    }

    @Test
    fun lowResolutionFrameIsRejected() {
        val tiny = SyntheticTestFrames.checkerboard(64, 64, cell = 4)
        val report = qualityAnalyzer.analyze(tiny)
        assertFalse(report.isAcceptable)
    }

    @Test
    fun sharpHighContrastFrameIsAccepted() {
        val sharp = SyntheticTestFrames.checkerboard(240, 240, cell = 12)
        val report = qualityAnalyzer.analyze(sharp)
        assertTrue("Expected sharp checkerboard to pass quality gate", report.isAcceptable)
        assertTrue(report.sharpnessScore > 0.3f)
    }
}

package com.hiddenvision.ai.cv

import com.hiddenvision.ai.core.model.CapabilityState
import com.hiddenvision.ai.core.model.ClosedBoxObservation
import com.hiddenvision.ai.core.model.ImagingMode
import com.hiddenvision.ai.core.model.ReconstructionType
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanResultProcessorTest {

    private val processor = ScanResultProcessor()
    private val reconEngine = MultiViewReconstructionEngine()

    @Test
    fun closedBoxModeAlwaysReturnsUnsupportedAndNoFabricatedObjects() = runTest {
        val frame = SyntheticTestFrames.singleDieFrame(value = 6)
        val result = processor.processScan(
            mode = ImagingMode.CLOSED_BOX_RESEARCH,
            frame = frame,
            closedBoxObservation = ClosedBoxObservation(material = "Cardboard", thicknessMm = 4f)
        )
        assertEquals(CapabilityState.UNSUPPORTED_SCANNING_METHOD, result.capabilityState)
        assertTrue("Closed-box mode must never return detected objects", result.objects.isEmpty())
        assertTrue("Closed-box mode must never return dice values", result.diceResults.isEmpty())
        assertFalse(result.has3DData)
        assertEquals(ReconstructionType.NONE, result.reconstructionType)
        assertTrue(result.summary.contains("cannot image objects through an opaque closed box", ignoreCase = true))
    }

    @Test
    fun lowQualityImageTriggersLowImageQualityState() = runTest {
        val dark = SyntheticTestFrames.solid(200, 200, 4, 4, 4)
        val result = processor.processScan(ImagingMode.OBJECT_SCAN, dark)
        assertEquals(CapabilityState.LOW_IMAGE_QUALITY, result.capabilityState)
        assertTrue(result.objects.isEmpty())
        assertTrue(result.diceResults.isEmpty())
    }

    @Test
    fun transparentModeReturnsTransparentCapabilityAndMetrics() = runTest {
        val frame = SyntheticTestFrames.singleDieFrame(value = 4)
        val result = processor.processScan(ImagingMode.TRANSPARENT_ANALYSIS, frame)
        assertEquals(CapabilityState.TRANSPARENT_OBJECT_ANALYSIS, result.capabilityState)
        assertTrue(result.transparentMetrics != null)
    }

    @Test
    fun singleViewReconstructionIsExplicitlyLabeledEstimated() {
        val frame = SyntheticTestFrames.singleDieFrame(value = 3)
        val scene = reconEngine.buildScene(listOf(frame), emptyList(), emptyList())
        assertEquals(ReconstructionType.ESTIMATED_SINGLE_VIEW, scene.type)
        assertTrue(scene.points.isNotEmpty())
        assertTrue(scene.note.contains("single-view", ignoreCase = true))
    }

    @Test
    fun multiViewReconstructionUsesMultiViewLabel() {
        val f1 = SyntheticTestFrames.singleDieFrame(value = 3)
        val f2 = SyntheticTestFrames.singleDieFrame(value = 3)
        val scene = reconEngine.buildScene(listOf(f1, f2), emptyList(), emptyList())
        assertEquals(ReconstructionType.MULTI_VIEW_POINT_CLOUD, scene.type)
    }
}

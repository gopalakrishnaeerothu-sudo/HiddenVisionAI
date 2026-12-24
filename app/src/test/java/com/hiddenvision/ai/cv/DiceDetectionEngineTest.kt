package com.hiddenvision.ai.cv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DiceDetectionEngineTest {

    private val engine = DiceDetectionEngine()

    @Test
    fun recognizesAllSixLightDieFaces() {
        for (expected in 1..6) {
            val frame = SyntheticTestFrames.singleDieFrame(value = expected, lightDie = true)
            val results = engine.detectDice(frame)
            assertTrue("Expected die detection for value $expected", results.isNotEmpty())
            assertEquals("Misread light die face $expected", expected, results.first().value)
        }
    }

    @Test
    fun recognizesDarkDieWithLightPips() {
        val frame = SyntheticTestFrames.singleDieFrame(value = 5, lightDie = false)
        val results = engine.detectDice(frame)
        assertTrue("Expected dark die detection", results.isNotEmpty())
        assertEquals(5, results.first().value)
    }

    @Test
    fun recognizesMultipleDiceInSingleImage() {
        val frame = SyntheticTestFrames.multipleDiceFrame(listOf(2, 6))
        val results = engine.detectDice(frame).filter { it.value != null }.sortedBy { it.box.left }
        assertEquals(2, results.size)
        assertEquals(2, results[0].value)
        assertEquals(6, results[1].value)
    }

    @Test
    fun blankFaceReturnsNullValueAndNeverFabricates() {
        val blankDie = SyntheticTestFrames.singleDieFrame(value = 0, lightDie = true)
        val results = engine.detectDice(blankDie)
        results.forEach { die ->
            assertNull("Blank/ambiguous face must never fabricate a value", die.value)
            assertEquals(DicePipClassifier.UNKNOWN_MESSAGE, die.statusMessage)
        }
    }
}

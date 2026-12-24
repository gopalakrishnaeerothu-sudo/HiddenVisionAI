package com.hiddenvision.ai

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hiddenvision.ai.data.local.DiceResultEntity
import com.hiddenvision.ai.data.local.HiddenVisionDatabase
import com.hiddenvision.ai.data.local.ScanEntity
import com.hiddenvision.ai.data.local.ScanMetadataEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HiddenVisionDatabaseTest {

    private lateinit var db: HiddenVisionDatabase

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            HiddenVisionDatabase::class.java
        ).allowMainThreadQueries().build()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun insertAndCascadeDeleteScanRecord() = runBlocking {
        val dao = db.scanDao()
        val scan = ScanEntity(
            id = "scan-1",
            title = "Dice Test",
            modeName = "DICE_SCAN",
            capabilityStateName = "VISIBLE_OBJECT_DETECTED",
            timestampMs = 1000L,
            processingTimeMs = 45L,
            summary = "Recognized 1 die.",
            warningsPipe = "",
            has3DData = true,
            reconstructionTypeName = "ESTIMATED_SINGLE_VIEW",
            qualityOverall = 0.85f,
            isSuccessful = true
        )
        val die = DiceResultEntity(
            id = "die-1",
            scanId = "scan-1",
            value = 4,
            statusMessage = "Visible face shows 4 pips.",
            confidence = 0.91f,
            left = 0.2f, top = 0.2f, right = 0.8f, bottom = 0.8f,
            pipPointsEncoded = "",
            isLightDie = true,
            isAmbiguous = false,
            timestampMs = 1000L
        )
        val meta = ScanMetadataEntity(
            scanId = "scan-1",
            width = 640, height = 480,
            sharpnessScore = 0.8f, brightnessScore = 0.5f,
            contrastScore = 0.7f, noiseEstimate = 0.1f,
            overallScore = 0.85f, isAcceptable = true,
            qualityIssuesPipe = "",
            specularHighlightRatio = null, edgeDistortionScore = null,
            estimatedTransparency = null, transparentConfirmed = null,
            transparentUncertain = null, transparentNotesPipe = null,
            boxMaterial = null, boxThicknessMm = null, boxLighting = null,
            boxDistanceCm = null, boxContentsKnown = null,
            boxKnownContentsNote = null, boxObserverNotes = null
        )

        dao.insertFullScan(scan, emptyList(), listOf(die), emptyList(), meta)
        assertEquals(1, dao.observeTotalScans().first())
        assertEquals(1, dao.observeRecognizedDice().first())

        dao.deleteScanById("scan-1")
        assertNull(dao.getScanById("scan-1"))
        assertEquals(0, dao.observeTotalScans().first())
        assertEquals(0, dao.observeRecognizedDice().first())
    }
}

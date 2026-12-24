package com.hiddenvision.ai.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "scans")
data class ScanEntity(
    @PrimaryKey val id: String,
    val title: String,
    val modeName: String,
    val capabilityStateName: String,
    val timestampMs: Long,
    val processingTimeMs: Long,
    val summary: String,
    val warningsPipe: String,
    val has3DData: Boolean,
    val reconstructionTypeName: String,
    val qualityOverall: Float,
    val isSuccessful: Boolean
)

@Entity(
    tableName = "detected_objects",
    foreignKeys = [
        ForeignKey(
            entity = ScanEntity::class,
            parentColumns = ["id"],
            childColumns = ["scanId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("scanId")]
)
data class DetectedObjectEntity(
    @PrimaryKey val id: String,
    val scanId: String,
    val label: String,
    val confidence: Float,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val positionDescription: String,
    val estimatedWidthMm: Float?,
    val estimatedHeightMm: Float?,
    val isUncertain: Boolean,
    val source: String,
    val timestampMs: Long
)

@Entity(
    tableName = "dice_results",
    foreignKeys = [
        ForeignKey(
            entity = ScanEntity::class,
            parentColumns = ["id"],
            childColumns = ["scanId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("scanId")]
)
data class DiceResultEntity(
    @PrimaryKey val id: String,
    val scanId: String,
    val value: Int?,
    val statusMessage: String,
    val confidence: Float,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val pipPointsEncoded: String,
    val isLightDie: Boolean,
    val isAmbiguous: Boolean,
    val timestampMs: Long
)

@Entity(
    tableName = "captured_images",
    foreignKeys = [
        ForeignKey(
            entity = ScanEntity::class,
            parentColumns = ["id"],
            childColumns = ["scanId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("scanId")]
)
data class CapturedImageEntity(
    @PrimaryKey val id: String,
    val scanId: String,
    val filePath: String,
    val width: Int,
    val height: Int,
    val capturedAtMs: Long,
    val isProcessedOverlay: Boolean,
    val sha256Hash: String
)

@Entity(
    tableName = "scan_metadata",
    foreignKeys = [
        ForeignKey(
            entity = ScanEntity::class,
            parentColumns = ["id"],
            childColumns = ["scanId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("scanId")]
)
data class ScanMetadataEntity(
    @PrimaryKey val scanId: String,
    val width: Int,
    val height: Int,
    val sharpnessScore: Float,
    val brightnessScore: Float,
    val contrastScore: Float,
    val noiseEstimate: Float,
    val overallScore: Float,
    val isAcceptable: Boolean,
    val qualityIssuesPipe: String,
    val specularHighlightRatio: Float?,
    val edgeDistortionScore: Float?,
    val estimatedTransparency: Float?,
    val transparentConfirmed: Int?,
    val transparentUncertain: Int?,
    val transparentNotesPipe: String?,
    val boxMaterial: String?,
    val boxThicknessMm: Float?,
    val boxLighting: String?,
    val boxDistanceCm: Float?,
    val boxContentsKnown: Boolean?,
    val boxKnownContentsNote: String?,
    val boxObserverNotes: String?
)

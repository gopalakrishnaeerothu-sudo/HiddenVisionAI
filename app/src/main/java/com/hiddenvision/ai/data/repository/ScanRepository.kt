package com.hiddenvision.ai.data.repository

import android.graphics.Bitmap
import com.hiddenvision.ai.core.model.CapturedImageInfo
import com.hiddenvision.ai.core.model.DashboardMetrics
import com.hiddenvision.ai.core.model.ScanRecord
import com.hiddenvision.ai.data.local.ImageStorageManager
import com.hiddenvision.ai.data.local.ScanDao
import com.hiddenvision.ai.data.repository.ScanMappers.toDomain
import com.hiddenvision.ai.data.repository.ScanMappers.toEntity
import com.hiddenvision.ai.data.repository.ScanMappers.toMetadataEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ScanRepository @Inject constructor(
    private val scanDao: ScanDao,
    private val imageStorage: ImageStorageManager
) {
    fun observeAllScans(): Flow<List<ScanRecord>> =
        scanDao.observeAllScans().map { list -> list.map { it.toDomain() } }

    fun observeScanById(scanId: String): Flow<ScanRecord?> =
        scanDao.observeScanById(scanId).map { it?.toDomain() }

    suspend fun getScanById(scanId: String): ScanRecord? =
        scanDao.getScanById(scanId)?.toDomain()

    fun observeDashboardMetrics(): Flow<DashboardMetrics> = combine(
        scanDao.observeTotalScans(),
        scanDao.observeTotalObjects(),
        scanDao.observeRecognizedDice(),
        scanDao.observeSuccessfulScans()
    ) { total, objects, dice, success ->
        DashboardMetrics(
            totalScans = total,
            objectsDetected = objects,
            diceRecognized = dice,
            successfulScans = success
        )
    }

    suspend fun saveScanWithImage(record: ScanRecord, bitmap: Bitmap?): ScanRecord {
        val imageEntities = if (bitmap != null) {
            val saved = imageStorage.saveBitmapDeduplicated(
                bitmap = bitmap,
                nameHint = "scan_${record.id.take(8)}",
                existingLookup = { hash -> scanDao.findImagePathByHash(hash) }
            )
            val info = CapturedImageInfo(
                id = UUID.randomUUID().toString(),
                filePath = saved.filePath,
                width = bitmap.width,
                height = bitmap.height,
                capturedAtMs = record.timestampMs
            )
            listOf(info to saved.sha256Hash)
        } else {
            emptyList()
        }

        val updatedRecord = record.copy(
            images = if (imageEntities.isNotEmpty()) imageEntities.map { it.first } else record.images
        )

        scanDao.insertFullScan(
            scan = updatedRecord.toEntity(),
            objects = updatedRecord.objects.map { it.toEntity(updatedRecord.id) },
            dice = updatedRecord.diceResults.map { it.toEntity(updatedRecord.id) },
            images = imageEntities.map { (info, hash) -> info.toEntity(updatedRecord.id, hash) },
            metadata = updatedRecord.toMetadataEntity()
        )
        return updatedRecord
    }

    suspend fun deleteScan(scanId: String) {
        val existing = scanDao.getScanById(scanId)
        val pathsToCheck = existing?.images?.map { it.filePath }.orEmpty()
        scanDao.deleteScanById(scanId)
        val remaining = scanDao.getAllImagePaths().toSet()
        pathsToCheck.forEach { imageStorage.deleteFileIfOrphan(it, remaining) }
    }

    suspend fun deleteAllData() {
        scanDao.deleteAllScans()
        imageStorage.deleteAllScanFiles()
    }

    fun getStorageUsedBytes(): Long = imageStorage.getStorageUsedBytes()

    fun formatScanReportText(record: ScanRecord): String {
        val df = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        return buildString {
            appendLine("HiddenVision AI — Scan Report")
            appendLine("====================================")
            appendLine("Scan ID: ${record.id}")
            appendLine("Title: ${record.title}")
            appendLine("Mode: ${record.mode.title}")
            appendLine("Timestamp: ${df.format(Date(record.timestampMs))}")
            appendLine("Capability State: ${record.capabilityState.name}")
            appendLine("Processing Time: ${record.processingTimeMs} ms")
            appendLine("3D Availability: ${record.reconstructionType.label}")
            appendLine()
            appendLine("Summary: ${record.summary}")
            appendLine()
            appendLine("Image Quality:")
            appendLine("  Resolution: ${record.quality.width} x ${record.quality.height}")
            appendLine("  Overall Score: ${(record.quality.overallScore * 100).toInt()}%")
            appendLine("  Sharpness: ${(record.quality.sharpnessScore * 100).toInt()}%")
            appendLine("  Brightness: ${(record.quality.brightnessScore * 100).toInt()}%")
            appendLine("  Contrast: ${(record.quality.contrastScore * 100).toInt()}%")
            if (record.quality.issues.isNotEmpty()) {
                appendLine("  Issues: ${record.quality.issues.joinToString("; ")}")
            }
            appendLine()
            appendLine("Detected Visible Objects (${record.objects.size}):")
            if (record.objects.isEmpty()) {
                appendLine("  None confirmed.")
            } else {
                record.objects.forEachIndexed { idx, obj ->
                    val conf = (obj.confidence * 100).toInt()
                    val uncertainTag = if (obj.isUncertain) " [UNCERTAIN]" else ""
                    appendLine("  ${idx + 1}. ${obj.label} ($conf%)$uncertainTag — ${obj.positionDescription}")
                }
            }
            appendLine()
            appendLine("Dice Recognition Results (${record.diceResults.size}):")
            if (record.diceResults.isEmpty()) {
                appendLine("  No visible dice detected.")
            } else {
                record.diceResults.forEachIndexed { idx, die ->
                    val valText = die.value?.toString() ?: "Unable to determine dice value."
                    val conf = (die.confidence * 100).toInt()
                    appendLine("  ${idx + 1}. Value: $valText ($conf%) — ${die.statusMessage}")
                }
            }
            if (record.closedBoxObservation != null) {
                val obs = record.closedBoxObservation
                appendLine()
                appendLine("Closed-Box Research Observation:")
                appendLine("  Material: ${obs.material}, Thickness: ${obs.thicknessMm} mm")
                appendLine("  Lighting: ${obs.lightingCondition}, Distance: ${obs.cameraDistanceCm} cm")
                appendLine("  Independently Known Contents: ${obs.contentsIndependentlyKnown}")
                if (obs.knownContentsNote.isNotBlank()) {
                    appendLine("  Known Contents Note: ${obs.knownContentsNote}")
                }
                if (obs.observerNotes.isNotBlank()) {
                    appendLine("  Observer Notes: ${obs.observerNotes}")
                }
                appendLine("  LIMITATION: An ordinary smartphone camera cannot image objects through an opaque closed box.")
            }
            if (record.warnings.isNotEmpty()) {
                appendLine()
                appendLine("Warnings & Limitations:")
                record.warnings.forEach { appendLine("  - $it") }
            }
        }
    }

    suspend fun exportScanReportFile(record: ScanRecord): File {
        val text = formatScanReportText(record)
        return imageStorage.writeExportReport("hiddenvision_report_${record.id.take(8)}.txt", text)
    }

    suspend fun exportAllHistoryFile(records: List<ScanRecord>): File {
        val combined = buildString {
            appendLine("HiddenVision AI — Full Scan History Export (${records.size} scans)")
            appendLine("Generated: ${Date()}")
            appendLine()
            records.forEach { rec ->
                appendLine(formatScanReportText(rec))
                appendLine("------------------------------------")
                appendLine()
            }
        }
        return imageStorage.writeExportReport("hiddenvision_history_export.txt", combined)
    }
}

package com.hiddenvision.ai.data.local

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class ScanWithDetails(
    @Embedded val scan: ScanEntity,
    @Relation(parentColumn = "id", entityColumn = "scanId")
    val objects: List<DetectedObjectEntity>,
    @Relation(parentColumn = "id", entityColumn = "scanId")
    val diceResults: List<DiceResultEntity>,
    @Relation(parentColumn = "id", entityColumn = "scanId")
    val images: List<CapturedImageEntity>,
    @Relation(parentColumn = "id", entityColumn = "scanId")
    val metadata: ScanMetadataEntity?
)

@Dao
interface ScanDao {
    @Transaction
    @Query("SELECT * FROM scans ORDER BY timestampMs DESC")
    fun observeAllScans(): Flow<List<ScanWithDetails>>

    @Transaction
    @Query("SELECT * FROM scans WHERE id = :scanId LIMIT 1")
    fun observeScanById(scanId: String): Flow<ScanWithDetails?>

    @Transaction
    @Query("SELECT * FROM scans WHERE id = :scanId LIMIT 1")
    suspend fun getScanById(scanId: String): ScanWithDetails?

    @Query("SELECT COUNT(*) FROM scans")
    fun observeTotalScans(): Flow<Int>

    @Query("SELECT COUNT(*) FROM detected_objects")
    fun observeTotalObjects(): Flow<Int>

    @Query("SELECT COUNT(*) FROM dice_results WHERE value IS NOT NULL")
    fun observeRecognizedDice(): Flow<Int>

    @Query("SELECT COUNT(*) FROM scans WHERE isSuccessful = 1")
    fun observeSuccessfulScans(): Flow<Int>

    @Query("SELECT filePath FROM captured_images WHERE sha256Hash = :hash LIMIT 1")
    suspend fun findImagePathByHash(hash: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScan(scan: ScanEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertObjects(objects: List<DetectedObjectEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDice(dice: List<DiceResultEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertImages(images: List<CapturedImageEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMetadata(metadata: ScanMetadataEntity)

    @Transaction
    suspend fun insertFullScan(
        scan: ScanEntity,
        objects: List<DetectedObjectEntity>,
        dice: List<DiceResultEntity>,
        images: List<CapturedImageEntity>,
        metadata: ScanMetadataEntity
    ) {
        insertScan(scan)
        if (objects.isNotEmpty()) insertObjects(objects)
        if (dice.isNotEmpty()) insertDice(dice)
        if (images.isNotEmpty()) insertImages(images)
        insertMetadata(metadata)
    }

    @Query("DELETE FROM scans WHERE id = :scanId")
    suspend fun deleteScanById(scanId: String)

    @Query("DELETE FROM scans")
    suspend fun deleteAllScans()

    @Query("SELECT filePath FROM captured_images")
    suspend fun getAllImagePaths(): List<String>
}

package com.hiddenvision.ai.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ScanEntity::class,
        DetectedObjectEntity::class,
        DiceResultEntity::class,
        CapturedImageEntity::class,
        ScanMetadataEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class HiddenVisionDatabase : RoomDatabase() {
    abstract fun scanDao(): ScanDao

    companion object {
        const val DATABASE_NAME = "hiddenvision_ai.db"

        /**
         * Placeholder for future schema migrations (version 1 -> 2).
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Schema evolution hooks live here.
            }
        }
    }
}

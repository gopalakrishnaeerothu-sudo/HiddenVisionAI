package com.hiddenvision.ai.data.local

import android.content.Context
import android.graphics.Bitmap
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

data class SavedImageFile(
    val filePath: String,
    val sha256Hash: String,
    val sizeBytes: Long
)

@Singleton
class ImageStorageManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val scansDir: File
        get() = File(context.filesDir, "scans").apply { if (!exists()) mkdirs() }

    private val exportsDir: File
        get() = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }

    suspend fun saveBitmapDeduplicated(
        bitmap: Bitmap,
        nameHint: String,
        existingLookup: suspend (String) -> String?
    ): SavedImageFile = withContext(Dispatchers.IO) {
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 88, baos)
        val bytes = baos.toByteArray()
        val hash = sha256Hex(bytes)

        val existingPath = existingLookup(hash)
        if (existingPath != null && File(existingPath).exists()) {
            return@withContext SavedImageFile(
                filePath = existingPath,
                sha256Hash = hash,
                sizeBytes = File(existingPath).length()
            )
        }

        val file = File(scansDir, "${nameHint}_${hash.take(12)}.jpg")
        FileOutputStream(file).use { out ->
            out.write(bytes)
            out.flush()
        }
        SavedImageFile(
            filePath = file.absolutePath,
            sha256Hash = hash,
            sizeBytes = file.length()
        )
    }

    suspend fun writeExportReport(fileName: String, content: String): File = withContext(Dispatchers.IO) {
        val file = File(exportsDir, fileName)
        file.writeText(content)
        file
    }

    fun getStorageUsedBytes(): Long {
        return scansDir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    fun deleteFileIfOrphan(path: String, referencedPaths: Set<String>) {
        if (path !in referencedPaths) {
            runCatching { File(path).delete() }
        }
    }

    fun deleteAllScanFiles() {
        scansDir.listFiles()?.forEach { runCatching { it.delete() } }
        exportsDir.listFiles()?.forEach { runCatching { it.delete() } }
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }
}

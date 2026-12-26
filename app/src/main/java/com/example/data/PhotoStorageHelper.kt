package com.example.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

object PhotoStorageHelper {
    private const val PHOTOS_DIR = "photos"
    private const val CAMERA_TMP_DIR = "camera"

    fun getPhotosDir(context: Context): File {
        return File(context.filesDir, PHOTOS_DIR).apply { if (!exists()) mkdirs() }
    }

    /**
     * Creates a temp File + FileProvider Uri for ActivityResultContracts.TakePicture.
     */
    fun createTempCameraCapture(context: Context): Pair<File, Uri> {
        val dir = File(context.cacheDir, CAMERA_TMP_DIR).apply { if (!exists()) mkdirs() }
        val file = File(dir, "capture_${UUID.randomUUID().toString().take(10)}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        return file to uri
    }

    /**
     * Persists a captured camera file into permanent internal storage.
     */
    suspend fun persistCameraPhoto(context: Context, tempFile: File): String? =
        withContext(Dispatchers.IO) {
            try {
                if (!tempFile.exists() || tempFile.length() == 0L) return@withContext null
                val fileName = "profile_${UUID.randomUUID().toString().take(12)}.jpg"
                val destFile = File(getPhotosDir(context), fileName)
                tempFile.copyTo(destFile, overwrite = true)
                tempFile.delete()
                fileName
            } catch (_: Exception) {
                null
            }
        }

    /**
     * Copies a zero-permission Photo Picker Uri into app-internal storage
     * and returns the portable file name (e.g. "photo_xxx.jpg").
     */
    suspend fun copyPhotoToInternal(context: Context, sourceUri: Uri): String? =
        withContext(Dispatchers.IO) {
            try {
                val fileName = "photo_${UUID.randomUUID().toString().take(12)}.jpg"
                val destFile = File(getPhotosDir(context), fileName)
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    destFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext null
                fileName
            } catch (_: Exception) {
                null
            }
        }

    fun resolvePhotoFile(context: Context, storedPath: String?): File? {
        if (storedPath.isNullOrBlank()) return null
        val direct = File(storedPath)
        if (direct.isAbsolute && direct.exists()) return direct
        val internal = File(getPhotosDir(context), storedPath)
        return if (internal.exists()) internal else null
    }
}

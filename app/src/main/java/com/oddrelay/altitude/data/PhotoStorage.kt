package com.oddrelay.altitude.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PhotoStorage {
    fun createTempCameraUri(context: Context): Pair<Uri, File> {
        val cacheDir = File(context.cacheDir, "camera").apply { mkdirs() }
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(cacheDir, "souvenir_$timestamp.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return uri to file
    }

    fun persistUri(context: Context, sourceUri: Uri, projectId: Long): String? {
        return try {
            val souvenirsDir = File(context.filesDir, "souvenirs").apply { mkdirs() }
            val destFile = File(souvenirsDir, "camp_${projectId}_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            Uri.fromFile(destFile).toString()
        } catch (_: Exception) {
            null
        }
    }

    fun persistFile(context: Context, sourceFile: File, projectId: Long): String? {
        return try {
            if (!sourceFile.exists() || sourceFile.length() == 0L) return null
            val souvenirsDir = File(context.filesDir, "souvenirs").apply { mkdirs() }
            val destFile = File(souvenirsDir, "camp_${projectId}_${System.currentTimeMillis()}.jpg")
            sourceFile.copyTo(destFile, overwrite = true)
            sourceFile.delete()
            Uri.fromFile(destFile).toString()
        } catch (_: Exception) {
            null
        }
    }

    fun todayIsoDate(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    fun formatFrenchDate(isoDate: String?): String {
        if (isoDate.isNullOrBlank()) return "Date non définie"
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = parser.parse(isoDate) ?: return isoDate
            val formatter = SimpleDateFormat("d MMMM yyyy", Locale.FRENCH)
            formatter.format(date)
        } catch (_: Exception) {
            isoDate
        }
    }
}


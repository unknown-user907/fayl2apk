package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

data class PickedFileMeta(
    val uri: Uri,
    val displayName: String,
    val sizeBytes: Long,
)

/**
 * Zero-permission file utilities compliant with Google Play policies:
 * uses Android Storage Access Framework (SAF) and FileProvider exclusively.
 */
object FileShareHelper {

    fun queryFileMeta(context: Context, uri: Uri): PickedFileMeta {
        var name = uri.lastPathSegment?.substringAfterLast('/') ?: "fayl"
        var size = 0L
        try {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                        name = cursor.getString(nameIdx)
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        size = cursor.getLong(sizeIdx)
                    }
                }
            }
        } catch (_: Exception) {
        }
        if (size <= 0L && uri.scheme == "file") {
            size = uri.path?.let { File(it).length() } ?: 0L
        }
        return PickedFileMeta(uri = uri, displayName = name, sizeBytes = size)
    }

    suspend fun copyApkToDestination(
        context: Context,
        apkPath: String,
        destUri: Uri,
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val src = File(apkPath)
            if (!src.exists()) return@withContext false
            context.contentResolver.openOutputStream(destUri)?.use { out ->
                src.inputStream().use { input -> input.copyTo(out, 16384) }
                out.flush()
                true
            } ?: false
        } catch (_: Exception) {
            false
        }
    }

    fun shareApk(context: Context, apkPath: String, appName: String): Boolean {
        val file = File(apkPath)
        if (!file.exists()) return false
        return try {
            val authority = "${context.packageName}.fileprovider"
            val contentUri = FileProvider.getUriForFile(context, authority, file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.android.package-archive"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, "$appName.apk")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "$appName.apk ulashish").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        return String.format(Locale.US, "%.2f MB", mb)
    }

    fun inferAppNameFromFile(fileName: String): String {
        val base = fileName.substringBeforeLast('.')
            .replace(Regex("[_-]+"), " ")
            .trim()
        return base.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
            .take(28)
            .ifEmpty { "Mening Ilovam" }
    }
}

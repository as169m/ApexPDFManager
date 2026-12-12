package com.example.core.storage

import android.content.Context
import android.net.Uri
import android.os.StatFs
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.core.security.FilenameSanitizer
import java.io.File
import java.io.IOException
import java.util.UUID

data class StorageUsageSnapshot(
    val documentsBytes: Long,
    val exportsBytes: Long,
    val stagingCacheBytes: Long,
    val availableDeviceBytes: Long
) {
    val totalAppBytes: Long get() = documentsBytes + exportsBytes + stagingCacheBytes
}

/**
 * Enforces the safe staging lifecycle:
 * Validate -> Check Space -> Write to private staging -> Verify -> Commit to documents -> Clean staging.
 * Original documents are never overwritten in place.
 */
class SafeStagingStorageManager(private val context: Context) {

    val documentsDir: File
        get() = File(context.filesDir, "documents").apply { mkdirs() }

    val exportsDir: File
        get() = File(context.filesDir, "exports").apply { mkdirs() }

    val stagingDir: File
        get() = File(context.cacheDir, "staging").apply { mkdirs() }

    val sharesDir: File
        get() = File(context.cacheDir, "shares").apply { mkdirs() }

    fun availableSpaceBytes(): Long {
        val dir = context.filesDir.apply { mkdirs() }
        val statBytes = runCatching { StatFs(dir.absolutePath).availableBytes }.getOrDefault(0L)
        return if (statBytes > 0L) statBytes else dir.usableSpace
    }

    fun ensureSufficientStorage(requiredBytes: Long = 10L * 1024L * 1024L) {
        val available = availableSpaceBytes()
        if (available in 1L until requiredBytes) {
            throw IOException("Insufficient device storage available for PDF processing.")
        }
    }

    fun createStagingFile(prefix: String = "apex_stage", extension: String = "pdf"): File {
        ensureSufficientStorage()
        return File(stagingDir, "${prefix}_${UUID.randomUUID().toString().take(8)}.$extension")
    }

    fun commitStagingToDocuments(stagingFile: File, desiredFileName: String): File {
        val sanitized = FilenameSanitizer.sanitizePdfName(desiredFileName)
        val target = resolveUniqueFile(documentsDir, sanitized)
        stagingFile.copyTo(target, overwrite = false)
        stagingFile.delete()
        return target
    }

    fun createExportFile(fileName: String): File {
        ensureSufficientStorage()
        return resolveUniqueFile(exportsDir, fileName)
    }

    fun importUriToManagedFile(uri: Uri): Pair<File, String> {
        ensureSufficientStorage()
        val rawDisplayName = queryDisplayName(uri) ?: "Imported_${System.currentTimeMillis()}.pdf"
        val sanitized = FilenameSanitizer.sanitizePdfName(rawDisplayName)
        val staging = createStagingFile("import")
        context.contentResolver.openInputStream(uri)?.use { input ->
            staging.outputStream().use { output ->
                input.copyTo(output, bufferSize = 16 * 1024)
            }
        } ?: throw IOException("Unable to read selected PDF URI.")

        val committed = commitStagingToDocuments(staging, sanitized)
        return committed to FilenameSanitizer.sanitizeDisplayTitle(rawDisplayName)
    }

    fun queryDisplayName(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        } catch (_: Exception) {
            null
        }
    }

    fun getShareableUri(file: File): Uri {
        val authority = "${context.packageName}.fileprovider"
        val validParent = file.canonicalPath.startsWith(documentsDir.canonicalPath) ||
            file.canonicalPath.startsWith(exportsDir.canonicalPath) ||
            file.canonicalPath.startsWith(sharesDir.canonicalPath)
        val shareFile = if (validParent) {
            file
        } else {
            val copy = File(sharesDir, file.name)
            file.copyTo(copy, overwrite = true)
            copy
        }
        return FileProvider.getUriForFile(context, authority, shareFile)
    }

    fun clearTemporaryFiles(): Long {
        val freed = directorySize(stagingDir) + directorySize(sharesDir)
        stagingDir.listFiles()?.forEach { it.deleteRecursively() }
        sharesDir.listFiles()?.forEach { it.deleteRecursively() }
        return freed
    }

    fun getStorageUsage(): StorageUsageSnapshot {
        return StorageUsageSnapshot(
            documentsBytes = directorySize(documentsDir),
            exportsBytes = directorySize(exportsDir),
            stagingCacheBytes = directorySize(stagingDir) + directorySize(sharesDir),
            availableDeviceBytes = availableSpaceBytes()
        )
    }

    private fun resolveUniqueFile(dir: File, fileName: String): File {
        val base = fileName.substringBeforeLast('.')
        val ext = fileName.substringAfterLast('.', "pdf")
        var candidate = File(dir, "$base.$ext")
        var counter = 1
        while (candidate.exists()) {
            candidate = File(dir, "${base}_$counter.$ext")
            counter++
        }
        return candidate
    }

    private fun directorySize(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }
}

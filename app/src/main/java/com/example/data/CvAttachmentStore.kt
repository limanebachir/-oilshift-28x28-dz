package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File

data class SavedCvPdf(
    val fileName: String,
    val sizeBytes: Long,
    val savedAtMillis: Long
) {
    fun formattedSize(): String {
        return when {
            sizeBytes >= 1024L * 1024L -> String.format("%.1f MB", sizeBytes / (1024.0 * 1024.0))
            sizeBytes >= 1024L -> "${sizeBytes / 1024L} KB"
            else -> "$sizeBytes B"
        }
    }
}

/**
 * Zero-permission persistent storage for the user's CV PDF file.
 * Copies the picked PDF once into internal app storage (filesDir) so it stays readable
 * across app restarts without requesting storage permissions.
 */
object CvAttachmentStore {

    private const val PREFS_NAME = "oilshift_career_prefs"
    private const val KEY_CV_PDF_NAME = "oilshift_saved_cv_pdf_name_v1"
    private const val KEY_CV_PDF_SIZE = "oilshift_saved_cv_pdf_size_v1"
    private const val KEY_CV_PDF_SAVED_AT = "oilshift_saved_cv_pdf_saved_at_v1"
    private const val INTERNAL_PDF_NAME = "saved_cv_attachment.pdf"
    private const val MAX_PDF_BYTES = 10L * 1024L * 1024L // 10 MB limit for Gmail API base64 payload

    fun savePdfFromUri(context: Context, uri: Uri): Result<SavedCvPdf> = runCatching {
        val appContext = context.applicationContext
        val displayName = resolveFileName(appContext, uri)
        val rawBytes = appContext.contentResolver.openInputStream(uri)?.use { input ->
            input.readBytes()
        } ?: throw IllegalStateException("Unable to read selected PDF file")

        if (rawBytes.isEmpty()) {
            throw IllegalStateException("Selected PDF file is empty")
        }
        if (rawBytes.size.toLong() > MAX_PDF_BYTES) {
            throw IllegalStateException("PDF file is too large (max 10 MB)")
        }

        val targetFile = File(appContext.filesDir, INTERNAL_PDF_NAME)
        targetFile.writeBytes(rawBytes)

        val now = System.currentTimeMillis()
        val safeName = GmailApiClient.sanitizeFilename(displayName)
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_CV_PDF_NAME, safeName)
            .putLong(KEY_CV_PDF_SIZE, rawBytes.size.toLong())
            .putLong(KEY_CV_PDF_SAVED_AT, now)
            .apply()

        SavedCvPdf(
            fileName = safeName,
            sizeBytes = rawBytes.size.toLong(),
            savedAtMillis = now
        )
    }

    fun loadMetadata(context: Context): SavedCvPdf? {
        val appContext = context.applicationContext
        val file = File(appContext.filesDir, INTERNAL_PDF_NAME)
        if (!file.exists() || file.length() <= 0L) return null
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val name = prefs.getString(KEY_CV_PDF_NAME, "CV_Resume.pdf").orEmpty().ifBlank { "CV_Resume.pdf" }
        val savedAt = prefs.getLong(KEY_CV_PDF_SAVED_AT, file.lastModified())
        return SavedCvPdf(
            fileName = name,
            sizeBytes = file.length(),
            savedAtMillis = savedAt
        )
    }

    fun readBytes(context: Context): ByteArray? {
        val file = File(context.applicationContext.filesDir, INTERNAL_PDF_NAME)
        if (!file.exists() || file.length() <= 0L) return null
        return runCatching { file.readBytes() }.getOrNull()
    }

    fun clear(context: Context) {
        val appContext = context.applicationContext
        runCatching {
            val file = File(appContext.filesDir, INTERNAL_PDF_NAME)
            if (file.exists()) file.delete()
        }
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .remove(KEY_CV_PDF_NAME)
            .remove(KEY_CV_PDF_SIZE)
            .remove(KEY_CV_PDF_SAVED_AT)
            .apply()
    }

    private fun resolveFileName(context: Context, uri: Uri): String {
        val fromQuery = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull()
        if (!fromQuery.isNullOrBlank()) return fromQuery
        return uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: "CV_Resume.pdf"
    }
}

package org.adaway.system

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.annotation.RequiresApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Writes the files the user saves: to the document picked, or, for the devices without a file
 * picker, as some TVs, to the Downloads folder.
 */
class FileExport(context: Context) {
    private val contentResolver = context.contentResolver

    /** Returns whether it worked. */
    suspend fun write(uri: Uri, write: suspend (OutputStream) -> Unit): Boolean = withContext(Dispatchers.IO) {
        try {
            contentResolver.openOutputStream(uri)?.use { write(it) } != null
        } catch (_: IOException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    /** Returns the path of the file, or null if it failed. Before Android 10 it needs the storage permission. */
    suspend fun writeToDownloads(name: String, mimeType: String, write: suspend (OutputStream) -> Unit): String? = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) writeToMediaStore(name, mimeType, write) else writeToDownloadsFolder(name, write)
    }

    /** The name of the file of [uri]. */
    suspend fun displayName(uri: Uri): String = withContext(Dispatchers.IO) {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        } ?: uri.lastPathSegment.orEmpty()
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private suspend fun writeToMediaStore(name: String, mimeType: String, write: suspend (OutputStream) -> Unit): String? {
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, name)
            put(MediaStore.Downloads.MIME_TYPE, mimeType)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
        if (!write(uri, write)) {
            contentResolver.delete(uri, null, null)
            return null
        }
        contentResolver.update(uri, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null)
        return "${Environment.DIRECTORY_DOWNLOADS}/${displayName(uri)}"
    }

    /** Before Android 10, the public folders are reached by their path. A former file is kept. */
    @Suppress("DEPRECATION")
    private suspend fun writeToDownloadsFolder(name: String, write: suspend (OutputStream) -> Unit): String? {
        val folder = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (!folder.isDirectory && !folder.mkdirs()) return null
        val base = name.substringBeforeLast('.')
        val extension = name.substringAfterLast('.', "")
        val file = generateSequence(1) { it + 1 }
            .map { index -> File(folder, if (index == 1) name else "$base ($index).$extension") }
            .first { !it.exists() }
        return if (write(Uri.fromFile(file), write)) "${Environment.DIRECTORY_DOWNLOADS}/${file.name}" else null
    }

    companion object {
        const val TEXT_MIME_TYPE = "text/plain"

        /** Dated to the second, so that the files sort by date and do not replace each other. */
        fun datedName(prefix: String, extension: String): String = "$prefix-${LocalDateTime.now().format(FILE_DATE_FORMAT)}.$extension"

        private val FILE_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm-ss", Locale.ROOT)
    }
}

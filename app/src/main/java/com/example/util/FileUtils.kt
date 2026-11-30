package com.example.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

data class LoadedTextFile(
    val fileName: String,
    val content: String
)

object FileUtils {
    private const val MAX_FILE_CHARS = 150_000

    suspend fun readTextFileFromUri(context: Context, uri: Uri): LoadedTextFile =
        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val displayName = queryDisplayName(context, uri)
                ?: uri.lastPathSegment?.substringAfterLast('/')
                ?: "document.txt"

            val textBuilder = StringBuilder()
            resolver.openInputStream(uri)?.use { stream ->
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                    val buffer = CharArray(4096)
                    var totalRead = 0
                    while (totalRead < MAX_FILE_CHARS) {
                        val read = reader.read(
                            buffer,
                            0,
                            minOf(buffer.size, MAX_FILE_CHARS - totalRead)
                        )
                        if (read == -1) break
                        textBuilder.append(buffer, 0, read)
                        totalRead += read
                    }
                }
            } ?: throw IllegalStateException("Unable to open the selected file.")

            LoadedTextFile(
                fileName = displayName,
                content = textBuilder.toString()
            )
        }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else {
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }
}

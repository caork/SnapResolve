package com.example.vputranscoder.data

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

class SafFileRepository(private val context: Context) {

    private val resolver: ContentResolver get() = context.contentResolver

    suspend fun stageInput(uri: Uri): File = withContext(Dispatchers.IO) {
        val extension = guessExtension(uri) ?: "mp4"
        val tempFile = File.createTempFile("input_", ".$extension", context.cacheDir)
        resolver.openInputStream(uri)?.use { input ->
            tempFile.outputStream().use { output ->
                input.copyToChecked(output)
            }
        } ?: throw IOException("Unable to open input stream for $uri")
        tempFile
    }

    suspend fun createTempOutput(targetExtension: String): File = withContext(Dispatchers.IO) {
        File.createTempFile("output_", ".$targetExtension", context.cacheDir).apply {
            if (exists()) delete()
        }
    }

    suspend fun persistOutput(tempFile: File, targetUri: Uri) = withContext(Dispatchers.IO) {
        resolver.openOutputStream(targetUri, "wt")?.use { output ->
            tempFile.inputStream().use { input ->
                input.copyToChecked(output)
            }
        } ?: throw IOException("Unable to open output stream for $targetUri")
    }

    suspend fun cleanUp(vararg files: File) = withContext(Dispatchers.IO) {
        files.forEach { file ->
            if (file.exists()) {
                file.delete()
            }
        }
    }

    private fun InputStream.copyToChecked(out: OutputStream) {
        copyTo(out)
        out.flush()
    }

    private fun guessExtension(uri: Uri): String? {
        val type = resolver.getType(uri)
        if (type != null) {
            return when (type) {
                "video/avc", "video/mp4", "video/mpeg" -> "mp4"
                "video/hevc" -> "mp4"
                "video/x-matroska" -> "mkv"
                "video/webm" -> "webm"
                "video/av01" -> "mkv"
                else -> null
            }
        }
        val path = uri.lastPathSegment ?: return null
        val dot = path.lastIndexOf('.')
        if (dot >= 0 && dot < path.length - 1) {
            return path.substring(dot + 1)
        }
        return null
    }
}

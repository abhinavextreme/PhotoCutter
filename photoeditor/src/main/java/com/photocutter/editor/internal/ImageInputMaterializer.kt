package com.photocutter.editor.internal

import android.content.Context
import android.net.Uri
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/**
 * Copies content URIs from pickers into app cache so decoding always uses a readable local file.
 *
 * Picker URIs frequently fail with [android.content.ContentResolver.openInputStream] when read
 * permission is scoped to an activity or the URI requires [ParcelFileDescriptor] access.
 */
internal object ImageInputMaterializer {

    suspend fun materialize(context: Context, uri: Uri): File = withContext(Dispatchers.IO) {
        if (uri.scheme == "file") {
            val path = uri.path ?: throw IOException("Invalid file URI: $uri")
            val file = File(path)
            if (file.canRead()) return@withContext file
            throw IOException("Cannot read file: $path")
        }

        val dest = File(
            context.cacheDir,
            "photocutter_input_${System.currentTimeMillis()}.img"
        )

        val contexts = buildContextChain(context)
        var lastError: Exception? = null

        for (ctx in contexts) {
            try {
                copyUriToFile(ctx, uri, dest)
                if (dest.length() > 0L) return@withContext dest
            } catch (e: Exception) {
                lastError = e
                dest.delete()
            }
        }

        throw IOException(
            "Unable to open image: $uri",
            lastError
        )
    }

    private fun buildContextChain(context: Context): List<Context> {
        val activity = UriPermissionHelper.findActivity(context)
        return listOfNotNull(activity, context, context.applicationContext).distinct()
    }

    private fun copyUriToFile(context: Context, uri: Uri, dest: File) {
        val resolver = context.contentResolver

        try {
            resolver.openFileDescriptor(uri, "r")?.use { pfd ->
                copyFromDescriptor(pfd, dest)
                return
            }
        } catch (_: Exception) {
            // Try input stream next.
        }

        resolver.openInputStream(uri)?.use { input ->
            dest.outputStream().use { output -> input.copyTo(output) }
        } ?: throw IOException("ContentResolver returned null stream for $uri")
    }

    private fun copyFromDescriptor(pfd: ParcelFileDescriptor, dest: File) {
        ParcelFileDescriptor.AutoCloseInputStream(pfd).use { input ->
            dest.outputStream().use { output -> input.copyTo(output) }
        }
    }
}

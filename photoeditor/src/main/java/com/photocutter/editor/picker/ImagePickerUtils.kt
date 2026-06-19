package com.photocutter.editor.picker

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns

/** Utility for validating picked image URIs. */
internal object ImagePickerUtils {

    /**
     * Best-effort check before launching the Photo Picker. Failures are still handled via
     * try/catch when launching — do not use this to gate document/content pickers.
     */
    fun isPhotoPickerAvailable(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        return createPhotoPickerIntent().resolveActivity(context.packageManager) != null
    }

    fun createPhotoPickerIntent(): Intent =
        Intent(MediaStore.ACTION_PICK_IMAGES).apply { type = "image/*" }

    fun isImageUri(context: Context, uri: Uri): Boolean {
        val mime = context.contentResolver.getType(uri)
        if (mime?.startsWith("image/") == true) return true
        val name = queryDisplayName(context, uri)?.lowercase() ?: return false
        return name.endsWith(".jpg") || name.endsWith(".jpeg") ||
            name.endsWith(".png") || name.endsWith(".webp") || name.endsWith(".heic")
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && index >= 0) return cursor.getString(index)
            }
        return null
    }
}

package com.photocutter.editor.util

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * URI permission helpers for host apps integrating [com.photocutter.editor.view.ImageEditorView].
 */
object ImageEditorPermissions {

    /** Retains read access for document-picker URIs for the lifetime of the app process. */
    fun persistReadPermission(context: Context, uri: Uri) {
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: SecurityException) {
            // Photo picker / GET_CONTENT URIs may not support persistable permission.
        }
    }
}

package com.photocutter.editor.internal

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import com.photocutter.editor.util.ImageEditorPermissions

internal object UriPermissionHelper {

    fun persistReadPermission(context: Context, uri: Uri) {
        ImageEditorPermissions.persistReadPermission(context, uri)
    }

    fun grantReadOnIntent(intent: Intent, uri: Uri) {
        intent.apply {
            data = uri
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            clipData = android.content.ClipData.newRawUri("", uri)
        }
    }

    fun resolveContentContext(context: Context): Context {
        return findActivity(context) ?: context
    }

    fun findActivity(context: Context): ComponentActivity? {
        var current: Context? = context
        while (current is ContextWrapper) {
            if (current is ComponentActivity) return current
            current = current.baseContext
        }
        return null
    }
}

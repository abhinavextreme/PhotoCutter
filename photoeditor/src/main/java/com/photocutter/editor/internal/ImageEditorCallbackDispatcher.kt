package com.photocutter.editor.internal

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.photocutter.editor.ImageEditorActivity
import com.photocutter.editor.ImageEditorConfig
import com.photocutter.editor.ImageEditorFlowActivity
import com.photocutter.editor.ImageEditorResult
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Delivers results for [com.photocutter.editor.ImageEditor.launch] when started via [Context.startActivity].
 */
internal object ImageEditorCallbackDispatcher {

    private val callbacks = ConcurrentHashMap<String, (ImageEditorResult) -> Unit>()

    fun enqueue(callback: (ImageEditorResult) -> Unit): String {
        val id = UUID.randomUUID().toString()
        callbacks[id] = callback
        return id
    }

    fun dispatch(callbackId: String?, result: ImageEditorResult) {
        callbackId ?: return
        callbacks.remove(callbackId)?.invoke(result)
    }

    fun cancel(callbackId: String?) {
        callbackId ?: return
        callbacks.remove(callbackId)
    }

    fun hasCallback(callbackId: String?): Boolean {
        callbackId ?: return false
        return callbacks.containsKey(callbackId)
    }

    fun parseActivityResult(resultCode: Int, data: Intent?): ImageEditorResult {
        if (resultCode == Activity.RESULT_CANCELED) return ImageEditorResult.Cancelled
        return data?.getParcelableExtra(ImageEditorActivity.EXTRA_RESULT, ImageEditorResult::class.java)
            ?: ImageEditorResult.Cancelled
    }
}

internal object ImageEditorIntentFactory {

    fun flowIntent(context: Context, config: ImageEditorConfig, callbackId: String): Intent {
        return ImageEditorFlowActivity.createIntent(context, config, callbackId)
    }

    fun flowIntentWithUri(
        context: Context,
        uri: Uri,
        config: ImageEditorConfig,
        callbackId: String
    ): Intent {
        return ImageEditorFlowActivity.createIntentWithUri(context, uri, config, callbackId)
    }
}

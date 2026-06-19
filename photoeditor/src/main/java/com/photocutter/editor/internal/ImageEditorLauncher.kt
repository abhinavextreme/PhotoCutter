package com.photocutter.editor.internal

import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.fragment.app.Fragment
import com.photocutter.editor.ImageEditorConfig
import com.photocutter.editor.ImageEditorResult
import com.photocutter.editor.contract.ImageEditorContract

/**
 * Internal launcher orchestrating picker → editor → callback flow.
 */
internal object ImageEditorLauncher {

    fun launchFromActivity(
        activity: ComponentActivity,
        config: ImageEditorConfig,
        callback: (ImageEditorResult) -> Unit
    ) {
        val callbackId = ImageEditorCallbackDispatcher.enqueue(callback)
        val intent = ImageEditorIntentFactory.flowIntent(activity, config, callbackId)
        activity.startActivity(intent)
    }

    fun launchWithUri(
        activity: ComponentActivity,
        sourceUri: Uri,
        config: ImageEditorConfig,
        callback: (ImageEditorResult) -> Unit
    ) {
        val callbackId = ImageEditorCallbackDispatcher.enqueue(callback)
        val intent = ImageEditorIntentFactory.flowIntentWithUri(
            activity, sourceUri, config, callbackId
        )
        activity.startActivity(intent)
    }

    fun registerFragment(
        fragment: Fragment,
        config: ImageEditorConfig,
        callback: (ImageEditorResult) -> Unit
    ) = fragment.registerForActivityResult(ImageEditorContract(config), callback)
}

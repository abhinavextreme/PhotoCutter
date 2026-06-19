package com.photocutter.editor.contract

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.result.contract.ActivityResultContract
import com.photocutter.editor.ImageEditorActivity
import com.photocutter.editor.ImageEditorConfig
import com.photocutter.editor.ImageEditorFlowActivity
import com.photocutter.editor.ImageEditorResult

/**
 * Activity Result contract for the full pick-and-edit flow.
 *
 * Input [Unit] launches the photo picker; use [withSourceUri] for direct editing.
 */
class ImageEditorContract(
    private val config: ImageEditorConfig = ImageEditorConfig()
) : ActivityResultContract<Unit, ImageEditorResult>() {

    private var pendingSourceUri: Uri? = null

    /** Configure the contract to skip picking and edit the given URI directly. */
    fun withSourceUri(uri: Uri): ImageEditorContract = apply {
        pendingSourceUri = uri
    }

    override fun createIntent(context: Context, input: Unit): Intent {
        pendingSourceUri?.let { uri ->
            pendingSourceUri = null
            return ImageEditorFlowActivity.createIntentWithUri(context, uri, config)
        }
        return ImageEditorFlowActivity.createIntent(context, config)
    }

    override fun parseResult(resultCode: Int, intent: Intent?): ImageEditorResult {
        if (resultCode != Activity.RESULT_OK) {
            return if (resultCode == Activity.RESULT_CANCELED) {
                ImageEditorResult.Cancelled
            } else {
                ImageEditorResult.Error("Unknown result code: $resultCode")
            }
        }
        return intent?.getParcelableExtra(ImageEditorActivity.EXTRA_RESULT, ImageEditorResult::class.java)
            ?: ImageEditorResult.Cancelled
    }
}

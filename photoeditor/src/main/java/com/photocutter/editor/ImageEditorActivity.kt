package com.photocutter.editor

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import com.photocutter.editor.picker.ImagePickerUtils
import com.photocutter.editor.ui.compose.ImageEditorScreen
import com.photocutter.editor.ui.theme.PhotoCutterTheme
import com.photocutter.editor.viewmodel.ImageEditorViewModel
import com.photocutter.editor.viewmodel.ImageEditorViewModelFactory

/**
 * Host activity for the image editor. Typically launched by [ImageEditorContract] or [ImageEditorFlowActivity].
 */
class ImageEditorActivity : ComponentActivity() {

    companion object {
        const val EXTRA_SOURCE_URI = "extra_source_uri"
        const val EXTRA_CONFIG = "extra_config"
        const val EXTRA_RESULT = "extra_result"

        fun createIntent(context: Context, sourceUri: Uri, config: ImageEditorConfig): Intent {
            return Intent(context, ImageEditorActivity::class.java).apply {
                putExtra(EXTRA_SOURCE_URI, sourceUri)
                putExtra(EXTRA_CONFIG, config)
                com.photocutter.editor.internal.UriPermissionHelper.grantReadOnIntent(this, sourceUri)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val sourceUri = intent.getParcelableExtra(EXTRA_SOURCE_URI, Uri::class.java)
            ?: run {
                finishWithError("Missing source image URI")
                return
            }
        val config = intent.getParcelableExtra(EXTRA_CONFIG, ImageEditorConfig::class.java)
            ?: ImageEditorConfig()

        setContent {
            val darkTheme = resolveDarkTheme(config)
            PhotoCutterTheme(darkTheme = darkTheme) {
                val factory = ImageEditorViewModelFactory(
                    application = application,
                    contentContext = this@ImageEditorActivity,
                    sourceUri = sourceUri,
                    config = config
                )
                val viewModel: ImageEditorViewModel = viewModel(factory = factory)
                ImageEditorScreen(
                    viewModel = viewModel,
                    onDone = { result -> finishWithResult(result) },
                    onCancel = { finishWithCancelled() }
                )
            }
        }
    }

    @Composable
    private fun resolveDarkTheme(config: ImageEditorConfig): Boolean = when (config.theme) {
        ImageEditorConfig.EditorTheme.DARK -> true
        ImageEditorConfig.EditorTheme.LIGHT -> false
        ImageEditorConfig.EditorTheme.SYSTEM -> isSystemInDarkTheme()
    }

    private fun finishWithResult(result: ImageEditorResult.Success) {
        setResult(RESULT_OK, Intent().putExtra(EXTRA_RESULT, result))
        finish()
    }

    private fun finishWithCancelled() {
        setResult(RESULT_CANCELED)
        finish()
    }

    private fun finishWithError(message: String) {
        setResult(
            RESULT_OK,
            Intent().putExtra(
                EXTRA_RESULT,
                ImageEditorResult.Error(message)
            )
        )
        finish()
    }
}

/**
 * Transparent coordinator for pick → edit flow used by [ImageEditor.launch].
 */
class ImageEditorFlowActivity : ComponentActivity() {

    companion object {
        const val EXTRA_CONFIG = "extra_config"
        const val EXTRA_SOURCE_URI = "extra_source_uri"
        const val EXTRA_CALLBACK_ID = "extra_callback_id"

        fun createIntent(
            context: Context,
            config: ImageEditorConfig,
            callbackId: String? = null
        ): Intent {
            return Intent(context, ImageEditorFlowActivity::class.java).apply {
                putExtra(EXTRA_CONFIG, config)
                callbackId?.let { putExtra(EXTRA_CALLBACK_ID, it) }
            }
        }

        fun createIntentWithUri(
            context: Context,
            uri: Uri,
            config: ImageEditorConfig,
            callbackId: String? = null
        ): Intent {
            return Intent(context, ImageEditorFlowActivity::class.java).apply {
                putExtra(EXTRA_CONFIG, config)
                putExtra(EXTRA_SOURCE_URI, uri)
                callbackId?.let { putExtra(EXTRA_CALLBACK_ID, it) }
            }
        }
    }

    private lateinit var config: ImageEditorConfig
    private var callbackId: String? = null

    private val photoPicker = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> onImagePicked(uri) }

    private val documentPicker = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> onImagePicked(uri) }

    private val getContentPicker = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri -> onImagePicked(uri) }

    private val editorLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val parsed = com.photocutter.editor.internal.ImageEditorCallbackDispatcher
            .parseActivityResult(result.resultCode, result.data)
        callbackId?.let { id ->
            com.photocutter.editor.internal.ImageEditorCallbackDispatcher.dispatch(id, parsed)
            setResult(RESULT_CANCELED)
        } ?: run {
            setResult(result.resultCode, result.data)
        }
        finish()
    }

    override fun onDestroy() {
        if (callbackId != null && com.photocutter.editor.internal.ImageEditorCallbackDispatcher.hasCallback(callbackId)) {
            com.photocutter.editor.internal.ImageEditorCallbackDispatcher.cancel(callbackId)
        }
        super.onDestroy()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        config = intent.getParcelableExtra(EXTRA_CONFIG, ImageEditorConfig::class.java)
            ?: ImageEditorConfig()
        callbackId = intent.getStringExtra(EXTRA_CALLBACK_ID)

        if (savedInstanceState != null) return

        intent.getParcelableExtra(EXTRA_SOURCE_URI, Uri::class.java)?.let { uri ->
            openEditor(uri)
            return
        }

        launchPicker()
    }

    private fun launchPicker() {
        if (tryLaunchPhotoPicker()) return
        if (tryLaunchDocumentPicker()) return
        if (tryLaunchGetContentPicker()) return
        deliverAndFinish(
            ImageEditorResult.Error("No gallery or file picker available on this device")
        )
    }

    private fun tryLaunchPhotoPicker(): Boolean {
        return try {
            if (!ImagePickerUtils.isPhotoPickerAvailable(this)) return false
            photoPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
            true
        } catch (_: android.content.ActivityNotFoundException) {
            false
        }
    }

    private fun tryLaunchDocumentPicker(): Boolean {
        return try {
            documentPicker.launch(arrayOf("image/*"))
            true
        } catch (_: android.content.ActivityNotFoundException) {
            false
        }
    }

    private fun tryLaunchGetContentPicker(): Boolean {
        return try {
            getContentPicker.launch("image/*")
            true
        } catch (_: android.content.ActivityNotFoundException) {
            false
        }
    }

    private fun onImagePicked(uri: Uri?) {
        if (uri == null) {
            deliverAndFinish(ImageEditorResult.Cancelled)
            return
        }
        if (!ImagePickerUtils.isImageUri(this, uri)) {
            deliverAndFinish(ImageEditorResult.Error("Selected file is not a supported image"))
            return
        }
        com.photocutter.editor.internal.UriPermissionHelper.persistReadPermission(this, uri)
        openEditor(uri)
    }

    private fun openEditor(uri: Uri) {
        editorLauncher.launch(ImageEditorActivity.createIntent(this, uri, config))
    }

    private fun deliverAndFinish(result: ImageEditorResult) {
        callbackId?.let { id ->
            com.photocutter.editor.internal.ImageEditorCallbackDispatcher.dispatch(id, result)
            finish()
        } ?: run {
            if (result is ImageEditorResult.Cancelled) {
                setResult(RESULT_CANCELED)
            } else {
                setResult(
                    RESULT_OK,
                    Intent().putExtra(ImageEditorActivity.EXTRA_RESULT, result)
                )
            }
            finish()
        }
    }
}

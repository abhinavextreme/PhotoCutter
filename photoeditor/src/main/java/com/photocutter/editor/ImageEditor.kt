package com.photocutter.editor

import android.content.Context
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.fragment.app.Fragment
import com.photocutter.editor.contract.ImageEditorContract
import com.photocutter.editor.internal.ImageEditorLauncher

/**
 * Main entry point for the PhotoCutter image editor library.
 *
 * Launches the system photo picker (when available) and navigates to the built-in editor.
 *
 * ```
 * ImageEditor.launch(
 *     context = this,
 *     config = ImageEditorConfig(
 *         enableCrop = true,
 *         enableRotate = true,
 *         enableFlip = true,
 *         enableZoom = true
 *     )
 * ) { result ->
 *     when (result) {
 *         is ImageEditorResult.Success -> {
 *             val sourceUri = result.sourceUri
 *             val editedUri = result.uri
 *         }
 *         is ImageEditorResult.Error -> { /* handle */ }
 *         is ImageEditorResult.Cancelled -> { /* user dismissed */ }
 *     }
 * }
 * ```
 */
object ImageEditor {

    /**
     * Launches image selection followed by the editor from an [ComponentActivity].
     */
    @JvmStatic
    fun launch(
        context: Context,
        config: ImageEditorConfig = ImageEditorConfig(),
        callback: (ImageEditorResult) -> Unit
    ) {
        require(context is ComponentActivity) {
            "ImageEditor.launch(context) requires a ComponentActivity. " +
                "Use registerForActivityResult with ImageEditorContract for Fragments."
        }
        ImageEditorLauncher.launchFromActivity(context, config, callback)
    }

    /**
     * Creates an Activity Result launcher for use with Compose, Fragments, or custom flows.
     *
     * ```
     * val editorLauncher = rememberLauncherForActivityResult(
     *     contract = ImageEditor.createContract(config),
     *     onResult = { result -> /* ... */ }
     * )
     * editorLauncher.launch(Unit)
     * ```
     */
    @JvmStatic
    fun createContract(config: ImageEditorConfig = ImageEditorConfig()): ImageEditorContract {
        return ImageEditorContract(config)
    }

    /**
     * Registers an Activity Result launcher on a [Fragment].
     */
    @JvmStatic
    fun registerForResult(
        fragment: Fragment,
        config: ImageEditorConfig = ImageEditorConfig(),
        callback: (ImageEditorResult) -> Unit
    ) = ImageEditorLauncher.registerFragment(fragment, config, callback)

    /**
     * Opens the editor directly with a pre-selected image URI, skipping the picker.
     */
    @JvmStatic
    fun launchWithUri(
        context: Context,
        sourceUri: Uri,
        config: ImageEditorConfig = ImageEditorConfig(),
        callback: (ImageEditorResult) -> Unit
    ) {
        require(context is ComponentActivity) {
            "ImageEditor.launchWithUri requires a ComponentActivity."
        }
        ImageEditorLauncher.launchWithUri(context, sourceUri, config, callback)
    }
}

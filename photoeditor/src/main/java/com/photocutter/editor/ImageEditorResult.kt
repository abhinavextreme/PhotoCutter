package com.photocutter.editor

import android.net.Uri
import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/**
 * Result of an image editor session.
 */
sealed class ImageEditorResult : Parcelable {

    /**
     * Editing completed successfully.
     *
     * @property sourceUri Original image URI selected from the gallery.
     * @property uri Edited image output URI saved to app cache.
     */
    @Parcelize
    data class Success(
        val sourceUri: Uri,
        val uri: Uri
    ) : ImageEditorResult()

    /** User cancelled picker or editor. */
    @Parcelize
    data object Cancelled : ImageEditorResult()

    /**
     * An error occurred during picking or editing.
     *
     * @property message Human-readable error description.
     * @property cause Optional underlying exception message.
     */
    @Parcelize
    data class Error(
        val message: String,
        val cause: String? = null
    ) : ImageEditorResult()
}

/** Type alias matching the example API naming convention. */
typealias Success = ImageEditorResult.Success

/** Type alias matching the example API naming convention. */
typealias Error = ImageEditorResult.Error

/** Type alias matching the example API naming convention. */
typealias Cancelled = ImageEditorResult.Cancelled

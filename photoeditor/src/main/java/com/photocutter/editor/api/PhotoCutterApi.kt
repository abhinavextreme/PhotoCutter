package com.photocutter.editor.api

/**
 * Public API surface for PhotoCutter Image Editor.
 *
 * Primary entry points:
 * - [com.photocutter.editor.ImageEditor]
 * - [com.photocutter.editor.ImageEditorConfig]
 * - [com.photocutter.editor.ImageEditorResult]
 * - [com.photocutter.editor.contract.ImageEditorContract]
 * - [com.photocutter.editor.view.ImageEditorView]
 */

/** Marker annotation for public API types. */
@RequiresOptIn(
    message = "This API is experimental and may change in future releases.",
    level = RequiresOptIn.Level.WARNING
)
@Retention(AnnotationRetention.BINARY)
annotation class ExperimentalPhotoCutterApi

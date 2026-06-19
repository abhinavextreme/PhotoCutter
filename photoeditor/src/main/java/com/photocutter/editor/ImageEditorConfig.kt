package com.photocutter.editor

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/**
 * Configuration for the image editor session.
 *
 * @property enableCrop Enable crop tool with aspect ratio options.
 * @property enableRotate Enable 90° rotation and free rotation gestures.
 * @property enableFlip Enable horizontal and vertical flip.
 * @property enableZoom Enable pinch-to-zoom and pan gestures.
 * @property maxOutputDimension Maximum dimension (width or height) of the saved output image.
 * @property outputFormat Output image format for saved files.
 * @property defaultCropAspectRatio Initial crop aspect ratio when entering crop mode.
 * @property customCropAspectRatio Custom aspect ratio (width:height) when [defaultCropAspectRatio] is [CropAspectRatio.CUSTOM].
 * @property theme Editor theme configuration.
 */
@Parcelize
data class ImageEditorConfig(
    val enableCrop: Boolean = true,
    val enableRotate: Boolean = true,
    val enableFlip: Boolean = true,
    val enableZoom: Boolean = true,
    val maxOutputDimension: Int = 4096,
    val outputFormat: OutputFormat = OutputFormat.JPEG,
    val defaultCropAspectRatio: CropAspectRatio = CropAspectRatio.FREE,
    val customCropAspectRatio: Float? = null,
    val theme: EditorTheme = EditorTheme.SYSTEM
) : Parcelable {

    /** Supported output image formats. */
    enum class OutputFormat {
        JPEG,
        PNG,
        WEBP
    }

    /** Editor color theme. */
    enum class EditorTheme {
        SYSTEM,
        LIGHT,
        DARK
    }

    init {
        require(maxOutputDimension in 512..8192) {
            "maxOutputDimension must be between 512 and 8192"
        }
        if (defaultCropAspectRatio == CropAspectRatio.CUSTOM) {
            require(customCropAspectRatio != null && customCropAspectRatio > 0f) {
                "customCropAspectRatio must be provided when defaultCropAspectRatio is CUSTOM"
            }
        }
    }
}

/**
 * Crop aspect ratio presets supported by the editor.
 */
enum class CropAspectRatio {
    /** Unconstrained crop. */
    FREE,
    /** 1:1 square. */
    SQUARE,
    /** 4:3 landscape. */
    RATIO_4_3,
    /** 16:9 widescreen. */
    RATIO_16_9,
    /** User-defined ratio via [ImageEditorConfig.customCropAspectRatio]. */
    CUSTOM;

    /** Returns width/height ratio, or null for free crop. */
    fun toRatio(customRatio: Float? = null): Float? = when (this) {
        FREE -> null
        SQUARE -> 1f
        RATIO_4_3 -> 4f / 3f
        RATIO_16_9 -> 16f / 9f
        CUSTOM -> customRatio
    }
}

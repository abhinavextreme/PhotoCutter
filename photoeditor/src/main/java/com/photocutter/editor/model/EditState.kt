package com.photocutter.editor.model

import android.graphics.RectF
import com.photocutter.editor.CropAspectRatio

/**
 * Immutable snapshot of all editable image transforms.
 * Designed for undo/redo and future tool extensions (filters, text, stickers, etc.).
 */
data class EditState(
    val scale: Float = 1f,
    val translationX: Float = 0f,
    val translationY: Float = 0f,
    val rotationDegrees: Float = 0f,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val cropRect: RectF? = null,
    val cropAspectRatio: CropAspectRatio = CropAspectRatio.FREE,
    val isCropMode: Boolean = false
) {
    fun reset(): EditState = EditState()

    fun withRotation(deltaDegrees: Float): EditState =
        copy(rotationDegrees = normalizeRotation(rotationDegrees + deltaDegrees))

    fun withRotation90(clockwise: Boolean): EditState =
        withRotation(if (clockwise) 90f else -90f)

    fun withFlipHorizontal(): EditState = copy(flipHorizontal = !flipHorizontal)

    fun withFlipVertical(): EditState = copy(flipVertical = !flipVertical)

    fun withScale(newScale: Float): EditState =
        copy(scale = newScale.coerceIn(MIN_SCALE, MAX_SCALE))

    fun withTranslation(dx: Float, dy: Float): EditState =
        copy(translationX = translationX + dx, translationY = translationY + dy)

    companion object {
        const val MIN_SCALE = 0.5f
        const val MAX_SCALE = 8f

        fun normalizeRotation(degrees: Float): Float {
            var normalized = degrees % 360f
            if (normalized > 180f) normalized -= 360f
            if (normalized <= -180f) normalized += 360f
            return normalized
        }
    }
}

/** Editor tool modes — extensible for future tools. */
enum class EditorTool {
    NONE,
    CROP,
    ROTATE,
    /** Reserved for future: DRAW, TEXT, STICKER, FILTER, ADJUST */
}

/** Marker interface for future editor tool plugins. */
interface EditorToolPlugin {
    val toolId: String
    val displayName: String
    fun isEnabled(config: com.photocutter.editor.ImageEditorConfig): Boolean
}

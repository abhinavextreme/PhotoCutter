package com.photocutter.editor.internal

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.RectF
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.photocutter.editor.ImageEditorConfig
import com.photocutter.editor.model.EditState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import kotlin.math.max

/**
 * Memory-efficient bitmap loading with sampling and EXIF orientation handling.
 */
internal object BitmapLoader {

    data class LoadedBitmap(
        val bitmap: Bitmap,
        val originalWidth: Int,
        val originalHeight: Int
    )

    suspend fun load(
        context: Context,
        uri: Uri,
        maxDimension: Int
    ): LoadedBitmap = withContext(Dispatchers.IO) {
        val localFile = ImageInputMaterializer.materialize(context, uri)
        try {
            return@withContext loadFromFile(localFile, maxDimension)
        } finally {
            if (localFile.name.startsWith("photocutter_input_")) {
                localFile.delete()
            }
        }
    }

    private fun loadFromFile(file: File, maxDimension: Int): LoadedBitmap {
        if (!file.exists() || file.length() == 0L) {
            throw IOException("Image file is empty or missing: ${file.absolutePath}")
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IOException("Unsupported or corrupt image format")
        }

        val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }

        val bitmap = BitmapFactory.decodeFile(file.absolutePath, options)
            ?: throw IOException("Failed to decode image")

        val oriented = applyExifFromFile(file, bitmap)
        return LoadedBitmap(
            bitmap = oriented,
            originalWidth = bounds.outWidth,
            originalHeight = bounds.outHeight
        )
    }

    private fun applyExifFromFile(file: File, bitmap: Bitmap): Bitmap {
        val orientation = try {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
        return ExifUtils.applyOrientation(bitmap, orientation)
    }

    fun calculateInSampleSize(width: Int, height: Int, maxDimension: Int): Int {
        var inSampleSize = 1
        val maxSide = max(width, height)
        if (maxSide > maxDimension) {
            var half = maxSide / 2
            while (half / inSampleSize >= maxDimension) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }
}

/**
 * Applies edit transforms to bitmaps on a background thread.
 */
internal object ImageTransformEngine {

    suspend fun renderFinalBitmap(
        source: Bitmap,
        editState: EditState,
        maxOutputDimension: Int
    ): Bitmap = withContext(Dispatchers.Default) {
        var working = source.copy(source.config ?: Bitmap.Config.ARGB_8888, true)

        val cropRect = editState.cropRect
        if (cropRect != null && !cropRect.isEmpty) {
            working = cropBitmap(working, cropRect)
        }

        working = applyMatrixTransform(working, editState)
        downscaleIfNeeded(working, maxOutputDimension)
    }

    fun applyMatrixTransform(bitmap: Bitmap, state: EditState): Bitmap {
        if (state.rotationDegrees == 0f && !state.flipHorizontal && !state.flipVertical &&
            state.scale == 1f && state.translationX == 0f && state.translationY == 0f
        ) {
            return bitmap
        }

        val matrix = Matrix()
        val cx = bitmap.width / 2f
        val cy = bitmap.height / 2f

        matrix.postTranslate(-cx, -cy)
        if (state.flipHorizontal) matrix.postScale(-1f, 1f)
        if (state.flipVertical) matrix.postScale(1f, -1f)
        if (state.rotationDegrees != 0f) matrix.postRotate(state.rotationDegrees)
        if (state.scale != 1f) matrix.postScale(state.scale, state.scale)
        matrix.postTranslate(cx + state.translationX, cy + state.translationY)

        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    fun cropBitmap(bitmap: Bitmap, cropRect: RectF): Bitmap {
        val left = cropRect.left.coerceIn(0f, bitmap.width.toFloat())
        val top = cropRect.top.coerceIn(0f, bitmap.height.toFloat())
        val right = cropRect.right.coerceIn(left, bitmap.width.toFloat())
        val bottom = cropRect.bottom.coerceIn(top, bitmap.height.toFloat())

        val width = (right - left).toInt().coerceAtLeast(1)
        val height = (bottom - top).toInt().coerceAtLeast(1)

        return Bitmap.createBitmap(bitmap, left.toInt(), top.toInt(), width, height)
    }

    fun computeCropRectForAspectRatio(
        imageWidth: Float,
        imageHeight: Float,
        aspectRatio: Float?
    ): RectF {
        if (aspectRatio == null) {
            return RectF(0f, 0f, imageWidth, imageHeight)
        }

        val imageRatio = imageWidth / imageHeight
        val (cropW, cropH) = if (imageRatio > aspectRatio) {
            val h = imageHeight
            val w = h * aspectRatio
            w to h
        } else {
            val w = imageWidth
            val h = w / aspectRatio
            w to h
        }

        val left = (imageWidth - cropW) / 2f
        val top = (imageHeight - cropH) / 2f
        return RectF(left, top, left + cropW, top + cropH)
    }

    private fun downscaleIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val maxSide = max(bitmap.width, bitmap.height)
        if (maxSide <= maxDimension) return bitmap

        val scale = maxDimension.toFloat() / maxSide
        val newW = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val newH = (bitmap.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}

/** Persists edited bitmaps to cache and returns content URI. */
internal object ImageSaver {

    suspend fun save(
        context: Context,
        bitmap: Bitmap,
        format: ImageEditorConfig.OutputFormat
    ): Uri = withContext(Dispatchers.IO) {
        val extension = when (format) {
            ImageEditorConfig.OutputFormat.JPEG -> "jpg"
            ImageEditorConfig.OutputFormat.PNG -> "png"
            ImageEditorConfig.OutputFormat.WEBP -> "webp"
        }
        val compressFormat = when (format) {
            ImageEditorConfig.OutputFormat.JPEG -> Bitmap.CompressFormat.JPEG
            ImageEditorConfig.OutputFormat.PNG -> Bitmap.CompressFormat.PNG
            ImageEditorConfig.OutputFormat.WEBP -> {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
        }

        val file = File(context.cacheDir, "photocutter_${System.currentTimeMillis()}.$extension")
        file.outputStream().use { out ->
            val quality = if (format == ImageEditorConfig.OutputFormat.PNG) 100 else 92
            bitmap.compress(compressFormat, quality, out)
        }
        androidx.core.content.FileProvider.getUriForFile(
            context,
            "${context.applicationContext.packageName}.photocutter.fileprovider",
            file
        )
    }
}

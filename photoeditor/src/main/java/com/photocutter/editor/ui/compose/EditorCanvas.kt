package com.photocutter.editor.ui.compose

import android.graphics.Bitmap
import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import com.photocutter.editor.model.EditState
import kotlin.math.min

@Composable
fun EditorCanvas(
    bitmap: Bitmap,
    editState: EditState,
    enableZoom: Boolean,
    enableRotate: Boolean,
    isCropMode: Boolean,
    onScaleChange: (Float) -> Unit,
    onPanChange: (Float, Float) -> Unit,
    onRotationChange: (Float) -> Unit,
    onCropRectChange: (RectF) -> Unit,
    modifier: Modifier = Modifier
) {
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var gestureScale by remember { mutableFloatStateOf(editState.scale) }
    var gestureRotation by remember { mutableFloatStateOf(editState.rotationDegrees) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { canvasSize = it }
            .pointerInput(enableZoom, enableRotate, isCropMode) {
                if (isCropMode) return@pointerInput
                detectTransformGestures { _, pan, zoom, rotation ->
                    if (enableZoom) {
                        gestureScale = (gestureScale * zoom).coerceIn(EditState.MIN_SCALE, EditState.MAX_SCALE)
                        onScaleChange(gestureScale)
                        onPanChange(pan.x, pan.y)
                    }
                    if (enableRotate && rotation != 0f) {
                        gestureRotation = EditState.normalizeRotation(
                            gestureRotation + Math.toDegrees(rotation.toDouble()).toFloat()
                        )
                        onRotationChange(gestureRotation)
                    }
                }
            }
    ) {
        val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (canvasSize == IntSize.Zero) return@Canvas

            val scale = min(
                size.width / bitmap.width,
                size.height / bitmap.height
            ) * editState.scale

            val drawWidth = bitmap.width * scale
            val drawHeight = bitmap.height * scale
            val offsetX = (size.width - drawWidth) / 2f + editState.translationX
            val offsetY = (size.height - drawHeight) / 2f + editState.translationY

            withTransform({
                translate(offsetX, offsetY)
                rotate(editState.rotationDegrees, Offset(drawWidth / 2f, drawHeight / 2f))
                val sx = if (editState.flipHorizontal) -1f else 1f
                val sy = if (editState.flipVertical) -1f else 1f
                scale(sx, sy, Offset(drawWidth / 2f, drawHeight / 2f))
            }) {
                drawImage(
                    image = imageBitmap,
                    dstSize = IntSize(drawWidth.toInt(), drawHeight.toInt())
                )
            }

            if (isCropMode) {
                val cropRect = editState.cropRect ?: RectF(0f, 0f, bitmap.width.toFloat(), bitmap.height.toFloat())
                val mapped = mapCropToCanvas(cropRect, bitmap.width, bitmap.height, scale, offsetX, offsetY)

                drawRect(Color.Black.copy(alpha = 0.45f), topLeft = Offset.Zero, size = size)
                drawContext.canvas.nativeCanvas.apply {
                    val clearPaint = android.graphics.Paint().apply {
                        xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR)
                    }
                }
                drawRect(
                    color = Color.Transparent,
                    topLeft = Offset(mapped.left, mapped.top),
                    size = Size(mapped.width(), mapped.height())
                )
                drawRect(
                    color = Color.White,
                    topLeft = Offset(mapped.left, mapped.top),
                    size = Size(mapped.width(), mapped.height()),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f)
                )
            }
        }
    }
}

private fun mapCropToCanvas(
    cropRect: RectF,
    bitmapWidth: Int,
    bitmapHeight: Int,
    scale: Float,
    offsetX: Float,
    offsetY: Float
): RectF {
    return RectF(
        offsetX + cropRect.left * scale,
        offsetY + cropRect.top * scale,
        offsetX + cropRect.right * scale,
        offsetY + cropRect.bottom * scale
    )
}

package com.photocutter.editor.ui.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import com.photocutter.editor.CropAspectRatio
import com.photocutter.editor.ImageEditorConfig

@Composable
fun EditorToolbar(
    config: ImageEditorConfig,
    canUndo: Boolean,
    canRedo: Boolean,
    isCropMode: Boolean,
    selectedCropRatio: CropAspectRatio,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onRotateLeft: () -> Unit,
    onRotateRight: () -> Unit,
    onFlipHorizontal: () -> Unit,
    onFlipVertical: () -> Unit,
    onReset: () -> Unit,
    onCropToggle: () -> Unit,
    onCropRatioSelected: (CropAspectRatio) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        tonalElevation = 3.dp,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ToolbarTextButton(label = "Undo", enabled = canUndo, onClick = onUndo)
                ToolbarTextButton(label = "Redo", enabled = canRedo, onClick = onRedo)
                if (config.enableRotate) {
                    IconButton(onClick = onRotateLeft) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "Rotate left",
                            modifier = Modifier.rotate(90f)
                        )
                    }
                    IconButton(onClick = onRotateRight) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "Rotate right",
                            modifier = Modifier.rotate(-90f)
                        )
                    }
                }
                if (config.enableFlip) {
                    ToolbarTextButton(label = "Flip H", onClick = onFlipHorizontal)
                    ToolbarTextButton(label = "Flip V", onClick = onFlipVertical)
                }
                if (config.enableCrop) {
                    ToolbarTextButton(
                        label = if (isCropMode) "Done" else "Crop",
                        onClick = onCropToggle
                    )
                }
                IconButton(onClick = onReset) {
                    Icon(Icons.Default.Refresh, contentDescription = "Reset")
                }
            }

            if (config.enableCrop && isCropMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(top = 4.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CropAspectRatio.entries.forEach { ratio ->
                        FilterChip(
                            selected = selectedCropRatio == ratio,
                            onClick = { onCropRatioSelected(ratio) },
                            label = {
                                Text(
                                    when (ratio) {
                                        CropAspectRatio.FREE -> "Free"
                                        CropAspectRatio.SQUARE -> "1:1"
                                        CropAspectRatio.RATIO_4_3 -> "4:3"
                                        CropAspectRatio.RATIO_16_9 -> "16:9"
                                        CropAspectRatio.CUSTOM -> "Custom"
                                    }
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolbarTextButton(
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    IconButton(onClick = onClick, enabled = enabled) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium
        )
    }
}

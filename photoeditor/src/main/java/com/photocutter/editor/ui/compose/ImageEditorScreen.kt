package com.photocutter.editor.ui.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.photocutter.editor.ImageEditorResult
import com.photocutter.editor.ui.theme.PhotoCutterTheme
import com.photocutter.editor.viewmodel.ImageEditorEvent
import com.photocutter.editor.viewmodel.ImageEditorUiState
import com.photocutter.editor.viewmodel.ImageEditorViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageEditorScreen(
    viewModel: ImageEditorViewModel,
    onDone: (ImageEditorResult.Success) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ImageEditorEvent.SaveSuccess -> onDone(event.result)
                is ImageEditorEvent.ShowError -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    ImageEditorContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onCancel = onCancel,
        onSave = viewModel::save,
        onUndo = viewModel::undo,
        onRedo = viewModel::redo,
        onRotateLeft = viewModel::rotateLeft,
        onRotateRight = viewModel::rotateRight,
        onFlipHorizontal = viewModel::flipHorizontal,
        onFlipVertical = viewModel::flipVertical,
        onReset = viewModel::resetEdits,
        onCropToggle = {
            if (uiState.editState.isCropMode) viewModel.commitCrop() else viewModel.setCropMode(true)
        },
        onCropRatioSelected = viewModel::setCropAspectRatio,
        onScaleChange = viewModel::onZoomChange,
        onPanChange = viewModel::onPanChange,
        onRotationChange = viewModel::onRotationChange,
        onCropRectChange = viewModel::updateCropRect,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageEditorContent(
    uiState: ImageEditorUiState,
    snackbarHostState: SnackbarHostState,
    onCancel: () -> Unit,
    onSave: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onRotateLeft: () -> Unit,
    onRotateRight: () -> Unit,
    onFlipHorizontal: () -> Unit,
    onFlipVertical: () -> Unit,
    onReset: () -> Unit,
    onCropToggle: () -> Unit,
    onCropRatioSelected: (com.photocutter.editor.CropAspectRatio) -> Unit,
    onScaleChange: (Float) -> Unit,
    onPanChange: (Float, Float) -> Unit,
    onRotationChange: (Float) -> Unit,
    onCropRectChange: (android.graphics.RectF) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.safeDrawingPadding(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Edit Image") },
                navigationIcon = {
                    TextButton(onClick = onCancel) { Text("Cancel") }
                },
                actions = {
                    Button(
                        onClick = onSave,
                        enabled = !uiState.isLoading && !uiState.isSaving && uiState.bitmap != null,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text(if (uiState.isSaving) "Saving…" else "Save")
                    }
                }
            )
        },
        bottomBar = {
            if (!uiState.isLoading && uiState.bitmap != null) {
                EditorToolbar(
                    config = uiState.config,
                    canUndo = uiState.canUndo,
                    canRedo = uiState.canRedo,
                    isCropMode = uiState.editState.isCropMode,
                    selectedCropRatio = uiState.editState.cropAspectRatio,
                    onUndo = onUndo,
                    onRedo = onRedo,
                    onRotateLeft = onRotateLeft,
                    onRotateRight = onRotateRight,
                    onFlipHorizontal = onFlipHorizontal,
                    onFlipVertical = onFlipVertical,
                    onReset = onReset,
                    onCropToggle = onCropToggle,
                    onCropRatioSelected = onCropRatioSelected
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.Center
        ) {
            when {
                uiState.isLoading -> CircularProgressIndicator()
                uiState.errorMessage != null -> Text(uiState.errorMessage!!)
                uiState.bitmap != null -> EditorCanvas(
                    bitmap = uiState.bitmap!!,
                    editState = uiState.editState,
                    enableZoom = uiState.config.enableZoom,
                    enableRotate = uiState.config.enableRotate,
                    isCropMode = uiState.editState.isCropMode,
                    onScaleChange = onScaleChange,
                    onPanChange = onPanChange,
                    onRotationChange = onRotationChange,
                    onCropRectChange = onCropRectChange,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 400, heightDp = 700)
@Composable
private fun ImageEditorContentPreview() {
    PhotoCutterTheme {
        ImageEditorContent(
            uiState = ImageEditorUiState(isLoading = false),
            snackbarHostState = remember { SnackbarHostState() },
            onCancel = {},
            onSave = {},
            onUndo = {},
            onRedo = {},
            onRotateLeft = {},
            onRotateRight = {},
            onFlipHorizontal = {},
            onFlipVertical = {},
            onReset = {},
            onCropToggle = {},
            onCropRatioSelected = {},
            onScaleChange = {},
            onPanChange = { _, _ -> },
            onRotationChange = {},
            onCropRectChange = {}
        )
    }
}

package com.photocutter.editor.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.RectF
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.photocutter.editor.CropAspectRatio
import com.photocutter.editor.ImageEditorConfig
import com.photocutter.editor.ImageEditorResult
import com.photocutter.editor.internal.BitmapLoader
import com.photocutter.editor.internal.ImageSaver
import com.photocutter.editor.internal.ImageTransformEngine
import com.photocutter.editor.model.EditHistory
import com.photocutter.editor.model.EditState
import com.photocutter.editor.model.EditorTool
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** UI state for the image editor screen. */
data class ImageEditorUiState(
    val isLoading: Boolean = true,
    val sourceUri: Uri? = null,
    val bitmap: Bitmap? = null,
    val editState: EditState = EditState(),
    val activeTool: EditorTool = EditorTool.NONE,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val config: ImageEditorConfig = ImageEditorConfig()
)

/** One-shot UI events. */
sealed class ImageEditorEvent {
    data class SaveSuccess(val result: ImageEditorResult.Success) : ImageEditorEvent()
    data class ShowError(val message: String) : ImageEditorEvent()
}

class ImageEditorViewModel(
    application: Application,
    private val contentContext: Context,
    private val sourceUri: Uri,
    private val config: ImageEditorConfig
) : AndroidViewModel(application) {

    private val editHistory = EditHistory()
    private val _uiState = MutableStateFlow(ImageEditorUiState(sourceUri = sourceUri, config = config))
    val uiState: StateFlow<ImageEditorUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<ImageEditorEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<ImageEditorEvent> = _events.asSharedFlow()

    init {
        loadImage()
    }

    private fun loadImage() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val loaded = BitmapLoader.load(
                    context = contentContext,
                    uri = sourceUri,
                    maxDimension = config.maxOutputDimension
                )
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        bitmap = loaded.bitmap,
                        editState = EditState(
                            cropAspectRatio = config.defaultCropAspectRatio,
                            cropRect = ImageTransformEngine.computeCropRectForAspectRatio(
                                loaded.bitmap.width.toFloat(),
                                loaded.bitmap.height.toFloat(),
                                config.defaultCropAspectRatio.toRatio(config.customCropAspectRatio)
                            )
                        )
                    )
                }
                editHistory.reset(_uiState.value.editState)
                syncHistoryFlags()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = e.message ?: "Failed to load image")
                }
            }
        }
    }

    fun onZoomChange(scale: Float) {
        if (!config.enableZoom) return
        updateEditState(editHistory.state.withScale(scale))
    }

    fun onPanChange(dx: Float, dy: Float) {
        if (!config.enableZoom) return
        updateEditState(editHistory.state.withTranslation(dx, dy))
    }

    fun onRotationChange(degrees: Float) {
        if (!config.enableRotate) return
        updateEditState(editHistory.state.copy(rotationDegrees = EditState.normalizeRotation(degrees)))
    }

    fun rotateLeft() {
        if (!config.enableRotate) return
        updateEditState(editHistory.state.withRotation90(clockwise = false))
    }

    fun rotateRight() {
        if (!config.enableRotate) return
        updateEditState(editHistory.state.withRotation90(clockwise = true))
    }

    fun flipHorizontal() {
        if (!config.enableFlip) return
        updateEditState(editHistory.state.withFlipHorizontal())
    }

    fun flipVertical() {
        if (!config.enableFlip) return
        updateEditState(editHistory.state.withFlipVertical())
    }

    fun resetEdits() {
        val reset = EditState(cropAspectRatio = config.defaultCropAspectRatio)
        editHistory.reset(reset)
        syncEditState(reset)
    }

    fun undo() {
        editHistory.undo()?.let { syncEditState(it) }
    }

    fun redo() {
        editHistory.redo()?.let { syncEditState(it) }
    }

    fun setCropMode(enabled: Boolean) {
        if (!config.enableCrop) return
        val state = editHistory.state.copy(isCropMode = enabled)
        updateEditState(state, pushHistory = false)
        _uiState.update { it.copy(activeTool = if (enabled) EditorTool.CROP else EditorTool.NONE) }
    }

    fun setCropAspectRatio(ratio: CropAspectRatio) {
        if (!config.enableCrop) return
        val bitmap = _uiState.value.bitmap ?: return
        val aspect = ratio.toRatio(config.customCropAspectRatio)
        val cropRect = ImageTransformEngine.computeCropRectForAspectRatio(
            bitmap.width.toFloat(),
            bitmap.height.toFloat(),
            aspect
        )
        updateEditState(
            editHistory.state.copy(cropAspectRatio = ratio, cropRect = cropRect, isCropMode = true)
        )
    }

    fun updateCropRect(rect: RectF) {
        if (!config.enableCrop) return
        updateEditState(editHistory.state.copy(cropRect = rect), pushHistory = false)
    }

    fun commitCrop() {
        setCropMode(false)
        updateEditState(editHistory.state.copy(isCropMode = false))
    }

    fun save() {
        val bitmap = _uiState.value.bitmap ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                val output = ImageTransformEngine.renderFinalBitmap(
                    source = bitmap,
                    editState = editHistory.state,
                    maxOutputDimension = config.maxOutputDimension
                )
                val outputUri = ImageSaver.save(contentContext, output, config.outputFormat)
                if (output !== bitmap) output.recycle()
                val result = ImageEditorResult.Success(sourceUri = sourceUri, uri = outputUri)
                _events.emit(ImageEditorEvent.SaveSuccess(result))
            } catch (e: Exception) {
                _events.emit(ImageEditorEvent.ShowError(e.message ?: "Save failed"))
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    private fun updateEditState(newState: EditState, pushHistory: Boolean = true) {
        if (pushHistory) {
            editHistory.push(newState)
        } else {
            editHistory.replace(newState)
        }
        syncEditState(editHistory.state)
    }

    private fun syncEditState(state: EditState) {
        _uiState.update {
            it.copy(
                editState = state,
                activeTool = if (state.isCropMode) EditorTool.CROP else EditorTool.NONE
            )
        }
        syncHistoryFlags()
    }

    private fun syncHistoryFlags() {
        _uiState.update {
            it.copy(canUndo = editHistory.canUndo, canRedo = editHistory.canRedo)
        }
    }

    override fun onCleared() {
        _uiState.value.bitmap?.recycle()
        super.onCleared()
    }
}

class ImageEditorViewModelFactory(
    private val application: Application,
    private val contentContext: Context,
    private val sourceUri: Uri,
    private val config: ImageEditorConfig
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ImageEditorViewModel::class.java)) {
            return ImageEditorViewModel(application, contentContext, sourceUri, config) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}

/** DI-ready factory interface for custom dependency injection frameworks. */
interface ImageEditorViewModelFactoryProvider {
    fun create(contentContext: Context, sourceUri: Uri, config: ImageEditorConfig): ViewModelProvider.Factory
}

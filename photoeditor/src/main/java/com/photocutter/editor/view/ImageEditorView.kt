package com.photocutter.editor.view

import android.content.Context
import android.net.Uri
import android.util.AttributeSet
import android.widget.FrameLayout
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.photocutter.editor.ImageEditorConfig
import com.photocutter.editor.ImageEditorResult
import com.photocutter.editor.internal.UriPermissionHelper
import com.photocutter.editor.util.ImageEditorPermissions
import com.photocutter.editor.ui.compose.ImageEditorContent
import com.photocutter.editor.ui.theme.PhotoCutterTheme
import com.photocutter.editor.viewmodel.ImageEditorEvent
import com.photocutter.editor.viewmodel.ImageEditorViewModel
import com.photocutter.editor.viewmodel.ImageEditorViewModelFactory

/**
 * View-based image editor for XML layouts.
 */
class ImageEditorView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr), LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    private val lifecycleRegistry = androidx.lifecycle.LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)
    override val viewModelStore = ViewModelStore()
    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    private var viewModel by mutableStateOf<ImageEditorViewModel?>(null)
    private var resultListener: ((ImageEditorResult) -> Unit)? = null
    private var config by mutableStateOf(ImageEditorConfig())
    private var sourceUri by mutableStateOf<Uri?>(null)

    private val composeView = ComposeView(context).also { view ->
        view.setViewTreeLifecycleOwner(this)
        view.setViewTreeViewModelStoreOwner(this)
        view.setViewTreeSavedStateRegistryOwner(this)
        view.setContent {
            val uri = sourceUri
            val vm = viewModel
            if (uri == null || vm == null) return@setContent

            val uiState by vm.uiState.collectAsStateWithLifecycle()
            val snackbarHostState = androidx.compose.runtime.remember {
                androidx.compose.material3.SnackbarHostState()
            }

            androidx.compose.runtime.LaunchedEffect(vm) {
                vm.events.collect { event ->
                    when (event) {
                        is ImageEditorEvent.SaveSuccess -> resultListener?.invoke(event.result)
                        is ImageEditorEvent.ShowError -> snackbarHostState.showSnackbar(event.message)
                    }
                }
            }

            PhotoCutterTheme {
                ImageEditorContent(
                    uiState = uiState,
                    snackbarHostState = snackbarHostState,
                    onCancel = { resultListener?.invoke(ImageEditorResult.Cancelled) },
                    onSave = vm::save,
                    onUndo = vm::undo,
                    onRedo = vm::redo,
                    onRotateLeft = vm::rotateLeft,
                    onRotateRight = vm::rotateRight,
                    onFlipHorizontal = vm::flipHorizontal,
                    onFlipVertical = vm::flipVertical,
                    onReset = vm::resetEdits,
                    onCropToggle = {
                        if (uiState.editState.isCropMode) vm.commitCrop() else vm.setCropMode(true)
                    },
                    onCropRatioSelected = vm::setCropAspectRatio,
                    onScaleChange = vm::onZoomChange,
                    onPanChange = vm::onPanChange,
                    onRotationChange = vm::onRotationChange,
                    onCropRectChange = vm::updateCropRect
                )
            }
        }
        addView(view, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    }

    init {
        savedStateController.performRestore(null)
        lifecycleRegistry.currentState = Lifecycle.State.INITIALIZED
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (lifecycleRegistry.currentState == Lifecycle.State.INITIALIZED) {
            lifecycleRegistry.currentState = Lifecycle.State.CREATED
        }
        lifecycleRegistry.currentState = Lifecycle.State.STARTED
        lifecycleRegistry.currentState = Lifecycle.State.RESUMED
    }

    override fun onDetachedFromWindow() {
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        viewModelStore.clear()
        super.onDetachedFromWindow()
    }

    /** Sets the image to edit and optional configuration. */
    fun setSourceUri(uri: Uri, editorConfig: ImageEditorConfig = ImageEditorConfig()) {
        val hostActivity = UriPermissionHelper.findActivity(context)
            ?: error("ImageEditorView must be attached to an Activity to load images")
        ImageEditorPermissions.persistReadPermission(hostActivity, uri)
        val app = context.applicationContext as android.app.Application
        config = editorConfig
        sourceUri = uri
        viewModel = ViewModelProvider(
            this,
            ImageEditorViewModelFactory(
                application = app,
                contentContext = hostActivity,
                sourceUri = uri,
                config = editorConfig
            )
        )[ImageEditorViewModel::class.java]
    }

    /** Registers a listener for save, cancel, and error outcomes. */
    fun setOnResultListener(listener: (ImageEditorResult) -> Unit) {
        resultListener = listener
    }
}

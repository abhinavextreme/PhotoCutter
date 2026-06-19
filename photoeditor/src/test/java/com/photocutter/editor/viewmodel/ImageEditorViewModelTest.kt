package com.photocutter.editor.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import com.photocutter.editor.ImageEditorConfig
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ImageEditorViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var application: Application
    private val testUri: Uri = Uri.parse("content://test/image.jpg")

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        application = RuntimeEnvironment.getApplication()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun rotateRight_updates_canUndo() = runTest {
        val viewModel = ImageEditorViewModel(
            application = application,
            contentContext = application,
            sourceUri = testUri,
            config = ImageEditorConfig(enableRotate = true)
        )

        // Inject bitmap directly for unit test without loading URI
        val field = ImageEditorViewModel::class.java.getDeclaredField("_uiState")
        field.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val stateFlow = field.get(viewModel) as kotlinx.coroutines.flow.MutableStateFlow<ImageEditorUiState>
        val bitmap = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)
        stateFlow.value = stateFlow.value.copy(isLoading = false, bitmap = bitmap)

        viewModel.rotateRight()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.canUndo)
        assertEquals(90f, viewModel.uiState.value.editState.rotationDegrees, 0.01f)
    }

    @Test
    fun undo_disabled_initially() = runTest {
        val viewModel = ImageEditorViewModel(
            application = application,
            contentContext = application,
            sourceUri = testUri,
            config = ImageEditorConfig()
        )
        assertFalse(viewModel.uiState.value.canUndo)
    }
}

private fun assertEquals(expected: Float, actual: Float, delta: Float) {
    org.junit.Assert.assertEquals(expected, actual, delta)
}

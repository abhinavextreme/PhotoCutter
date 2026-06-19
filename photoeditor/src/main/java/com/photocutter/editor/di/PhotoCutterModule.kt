package com.photocutter.editor.di

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModelProvider
import com.photocutter.editor.ImageEditorConfig
import com.photocutter.editor.viewmodel.ImageEditorViewModelFactory
import com.photocutter.editor.viewmodel.ImageEditorViewModelFactoryProvider

/**
 * Default factory provider for dependency injection frameworks (Hilt, Koin, etc.).
 *
 * ```
 * // Hilt example
 * @Module
 * @InstallIn(SingletonComponent::class)
 * object PhotoCutterModule {
 *     @Provides
 *     fun provideImageEditorFactory(app: Application): ImageEditorViewModelFactoryProvider =
 *         DefaultImageEditorViewModelFactoryProvider(app)
 * }
 * ```
 */
class DefaultImageEditorViewModelFactoryProvider(
    private val application: Application
) : ImageEditorViewModelFactoryProvider {

    override fun create(contentContext: Context, sourceUri: Uri, config: ImageEditorConfig): ViewModelProvider.Factory {
        return ImageEditorViewModelFactory(application, contentContext, sourceUri, config)
    }
}

/** Registry for future editor tool plugins (draw, text, filters, etc.). */
object EditorToolRegistry {
    private val plugins = mutableListOf<com.photocutter.editor.model.EditorToolPlugin>()

    fun register(plugin: com.photocutter.editor.model.EditorToolPlugin) {
        plugins.add(plugin)
    }

    fun getPlugins(config: ImageEditorConfig): List<com.photocutter.editor.model.EditorToolPlugin> {
        return plugins.filter { it.isEnabled(config) }
    }
}

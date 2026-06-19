package com.photocutter.editor.internal

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File

@RunWith(RobolectricTestRunner::class)
class ImageInputMaterializerTest {

    @Test
    fun materialize_readsFileUriDirectly() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val file = File(context.cacheDir, "test_source.png")
        val bitmap = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        file.outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }

        val result = ImageInputMaterializer.materialize(context, Uri.fromFile(file))
        assertEquals(file.absolutePath, result.absolutePath)
    }

    @Test
    fun loadFromMaterializedFile_decodesBitmap() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val file = File(context.cacheDir, "test_decode.jpg")
        val bitmap = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
        file.outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it)
        }

        val loaded = BitmapLoader.load(context, Uri.fromFile(file), maxDimension = 4096)
        assertTrue(loaded.bitmap.width > 0)
        assertTrue(loaded.bitmap.height > 0)
        loaded.bitmap.recycle()
    }
}

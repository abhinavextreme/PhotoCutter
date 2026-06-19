package com.photocutter.editor.internal

import org.junit.Assert.assertEquals
import org.junit.Test

class BitmapLoaderTest {

    @Test
    fun calculateInSampleSize_downscales_large_images() {
        assertEquals(1, BitmapLoader.calculateInSampleSize(1024, 768, 4096))
        assertEquals(2, BitmapLoader.calculateInSampleSize(8000, 6000, 4096))
        assertEquals(4, BitmapLoader.calculateInSampleSize(16000, 12000, 4096))
    }

    @Test
    fun computeCropRectForAspectRatio_square() {
        val rect = ImageTransformEngine.computeCropRectForAspectRatio(1000f, 500f, 1f)
        assertEquals(500f, rect.width(), 0.01f)
        assertEquals(500f, rect.height(), 0.01f)
        assertEquals(250f, rect.left, 0.01f)
    }
}

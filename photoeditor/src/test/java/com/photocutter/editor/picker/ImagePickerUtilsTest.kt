package com.photocutter.editor.picker

import android.content.Context
import android.os.Build
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows

@RunWith(RobolectricTestRunner::class)
class ImagePickerUtilsTest {

    private val context: Context = RuntimeEnvironment.getApplication()

    @Test
    fun isPhotoPickerAvailable_falseWhenNoResolveActivity() {
        assertFalse(ImagePickerUtils.isPhotoPickerAvailable(context))
    }

    @Test
    fun isPhotoPickerAvailable_trueWhenHandlerRegistered() {
        val resolveInfo = android.content.pm.ResolveInfo().apply {
            activityInfo = android.content.pm.ActivityInfo()
        }
        Shadows.shadowOf(context.packageManager).addResolveInfoForIntent(
            ImagePickerUtils.createPhotoPickerIntent(),
            resolveInfo
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            org.junit.Assert.assertTrue(ImagePickerUtils.isPhotoPickerAvailable(context))
        }
    }
}

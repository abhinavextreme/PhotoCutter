package com.photocutter.editor.model

import com.photocutter.editor.CropAspectRatio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditHistoryTest {

    @Test
    fun push_undo_redo_works() {
        val history = EditHistory(EditState())
        history.push(EditState(scale = 2f))
        history.push(EditState(scale = 3f))

        assertTrue(history.canUndo)
        assertFalse(history.canRedo)

        val undone = history.undo()
        assertEquals(2f, undone?.scale)

        assertTrue(history.canRedo)
        val redone = history.redo()
        assertEquals(3f, redone?.scale)
    }

    @Test
    fun reset_clears_stacks() {
        val history = EditHistory(EditState())
        history.push(EditState(rotationDegrees = 90f))
        history.reset(EditState())

        assertFalse(history.canUndo)
        assertFalse(history.canRedo)
        assertEquals(0f, history.state.rotationDegrees)
    }
}

class EditStateTest {

    @Test
    fun normalizeRotation_wraps_correctly() {
        assertEquals(-90f, EditState.normalizeRotation(270f), 0.01f)
        assertEquals(90f, EditState.normalizeRotation(90f), 0.01f)
    }

    @Test
    fun cropAspectRatio_toRatio() {
        assertEquals(1f, CropAspectRatio.SQUARE.toRatio())
        assertEquals(null, CropAspectRatio.FREE.toRatio())
        assertEquals(1.5f, CropAspectRatio.RATIO_4_3.toRatio()!!, 0.01f)
    }
}

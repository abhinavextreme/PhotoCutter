package com.photocutter.editor.model

/**
 * Undo/redo stack for [EditState] snapshots.
 */
internal class EditHistory(initial: EditState = EditState()) {

    private val undoStack = ArrayDeque<EditState>()
    private val redoStack = ArrayDeque<EditState>()
    private var current = initial

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
    val state: EditState get() = current

    fun push(newState: EditState) {
        if (newState == current) return
        undoStack.addLast(current)
        redoStack.clear()
        current = newState
    }

    fun undo(): EditState? {
        if (!canUndo) return null
        redoStack.addLast(current)
        current = undoStack.removeLast()
        return current
    }

    fun redo(): EditState? {
        if (!canRedo) return null
        undoStack.addLast(current)
        current = redoStack.removeLast()
        return current
    }

    fun reset(initial: EditState = EditState()) {
        undoStack.clear()
        redoStack.clear()
        current = initial
    }

    /** Updates current state without affecting undo/redo stacks. */
    fun replace(newState: EditState) {
        current = newState
    }
}

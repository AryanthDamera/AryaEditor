package com.arya.videoeditor

/**
 * Bounded immutable project history. Call record only after a real edit has been applied.
 * A new edit after undo discards the redo branch, matching standard editor behaviour.
 */
class ProjectHistory(
    initial: EditorProject,
    private val capacity: Int = 50
) {
    init { require(capacity >= 1) }

    private val snapshots = mutableListOf(initial)
    private var cursor = 0

    val current: EditorProject get() = snapshots[cursor]
    val canUndo: Boolean get() = cursor > 0
    val canRedo: Boolean get() = cursor < snapshots.lastIndex

    fun record(project: EditorProject) {
        if (project == current) return
        while (snapshots.lastIndex > cursor) snapshots.removeAt(snapshots.lastIndex)
        snapshots.add(project)
        if (snapshots.size > capacity + 1) snapshots.removeAt(0)
        cursor = snapshots.lastIndex
    }

    fun undo(): EditorProject? {
        if (!canUndo) return null
        cursor--
        return current
    }

    fun redo(): EditorProject? {
        if (!canRedo) return null
        cursor++
        return current
    }

    fun reset(project: EditorProject) {
        snapshots.clear()
        snapshots.add(project)
        cursor = 0
    }
}

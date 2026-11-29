package com.arya.videoeditor

import org.junit.Assert.*
import org.junit.Test

class EditorProjectModelTest {
    private fun clip(
        id: String,
        duration: Long = 10_000L,
        speed: Float = 1f,
        start: Long = 0L,
        end: Long = duration
    ) = ClipSegment(
        id = id,
        sourceUri = "content://media/$id",
        sourceDurationMs = duration,
        trimStartMs = start,
        trimEndMs = end,
        speed = speed
    )

    @Test fun timelinePositionsAccountForPlaybackSpeed() {
        val clips = listOf(clip("a", speed = 2f), clip("b", speed = 0.5f))
        assertEquals(listOf(0L to 5_000L, 5_000L to 25_000L),
            TimelineMath.positions(clips).map { it.startMs to it.endMs })
        assertEquals(25_000L, TimelineMath.totalDuration(clips))
    }

    @Test fun timelinePositionMapsBackToTrimmedSourceTime() {
        val source = clip("a", start = 2_000L, end = 8_000L, speed = 2f)
        val result = TimelineMath.sourcePositionAt(listOf(source), 1_500L)
        assertEquals(SourcePosition("a", 5_000L), result)
    }

    @Test fun reorderMovesClipWithoutLosingItems() {
        val result = TimelineMath.reorder(listOf(clip("a"), clip("b"), clip("c")), 0, 2)
        assertEquals(listOf("b", "c", "a"), result.map { it.id })
    }

    @Test fun splitCreatesAdjacentRangesAndUniqueIdentity() {
        val original = clip("a", duration = 10_000L)
        val split = requireNotNull(TimelineMath.split(original, 4_000L))
        assertEquals(4_000L, split.first.trimEndMs)
        assertEquals(4_000L, split.second.trimStartMs)
        assertNotEquals(split.first.id, split.second.id)
    }

    @Test fun invalidClipRangesAreRejected() {
        val invalid = clip("bad", start = 8_000L, end = 2_000L)
        assertTrue(invalid.validationErrors().isNotEmpty())
    }

    @Test fun emptyProjectCannotBeExported() {
        assertTrue(EditorProject().validationErrors().contains("Add at least one video clip"))
    }
}


class ProjectHistoryTest {
    private fun project(name: String) = EditorProject(name = name)

    @Test fun undoAndRedoRestorePreviousSnapshots() {
        val history = ProjectHistory(project("A"))
        history.record(project("B"))
        history.record(project("C"))
        assertEquals("B", history.undo()?.name)
        assertEquals("C", history.redo()?.name)
    }

    @Test fun newEditAfterUndoDiscardsRedoBranch() {
        val history = ProjectHistory(project("A"))
        history.record(project("B"))
        history.record(project("C"))
        history.undo()
        history.record(project("D"))
        assertFalse(history.canRedo)
        assertEquals("D", history.current.name)
    }

    @Test fun historyDoesNotRecordDuplicateSnapshots() {
        val initial = project("A")
        val history = ProjectHistory(initial)
        history.record(initial)
        assertFalse(history.canUndo)
    }

    @Test fun historyCapacityRemainsBounded() {
        val history = ProjectHistory(project("0"), capacity = 2)
        history.record(project("1"))
        history.record(project("2"))
        history.record(project("3"))
        assertEquals("2", history.undo()?.name)
        assertEquals("1", history.undo()?.name)
        assertNull(history.undo())
    }
}

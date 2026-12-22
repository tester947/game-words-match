package com.wordhunt.englishmaster

import com.wordhunt.englishmaster.model.Cell
import com.wordhunt.englishmaster.model.Direction
import com.wordhunt.englishmaster.model.Level
import com.wordhunt.englishmaster.model.Target
import com.wordhunt.englishmaster.puzzle.HintStage
import com.wordhunt.englishmaster.puzzle.PuzzleState
import com.wordhunt.englishmaster.puzzle.Selection
import com.wordhunt.englishmaster.puzzle.SelectionResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class SelectionTest {
    private val level = Level(
        levelId = "test", worldId = "test", levelNumber = 1, gridSize = 5, difficulty = 1,
        letters = listOf("CATXX", "XXXOX", "XXDXW", "XOXXX", "GXXXX"),
        targets = listOf(Target("cat", "CAT", Cell(0, 0), Cell(0, 2)), Target("dog", "DOG", Cell(2, 2), Cell(4, 0))),
        directions = Direction.ALL, hintsAllowed = 3,
    )

    @Test fun `resolves all eight directions from the centre`() {
        for (dir in Direction.entries) {
            val end = Cell(5 + dir.dRow * 3, 5 + dir.dCol * 3)
            assertEquals(dir, Selection.directionBetween(Cell(5, 5), end))
            val path = Selection.path(Cell(5, 5), end)!!
            assertEquals(4, path.size)
            assertEquals(end, path.last())
        }
    }

    @Test fun `rejects slopes that are not 45 degrees, and single cells`() {
        assertNull(Selection.path(Cell(0, 0), Cell(1, 2)))
        assertNull(Selection.path(Cell(4, 4), Cell(1, 3)))
        assertNull(Selection.path(Cell(2, 2), Cell(2, 2)))
    }

    @Test fun `snaps a finger on any cell centre to that cell in every direction`() {
        for (dir in Direction.entries) for (steps in 1..6) {
            val end = Cell(6 + dir.dRow * steps, 6 + dir.dCol * steps)
            assertEquals(end, Selection.snapEnd(Cell(6, 6), end.row + 0.5f, end.col + 0.5f, 13))
        }
    }

    @Test fun `forgives a crooked drag and stays inside the grid`() {
        assertEquals(Cell(0, 4), Selection.snapEnd(Cell(0, 0), 1.2f, 4.6f, 5))
        assertEquals(Cell(4, 4), Selection.snapEnd(Cell(0, 0), 4.4f, 4.9f, 5))
        assertEquals(Cell(2, 4), Selection.snapEnd(Cell(2, 2), 2.5f, 40f, 5))
        assertEquals(Cell(2, 2), Selection.snapEnd(Cell(2, 2), 2.7f, 2.6f, 5))
    }

    @Test fun `finds a word forwards and backwards`() {
        for ((a, b) in listOf(Cell(0, 0) to Cell(0, 2), Cell(0, 2) to Cell(0, 0))) {
            val (next, result) = PuzzleState(level).select(a, b)
            assertEquals(SelectionResult.Correct(level.targets[0]), result)
            assertTrue(next.isFound("cat"))
        }
        // DOG is written down-left but the grid holds it as D-O-G on the diagonal.
        assertTrue(PuzzleState(level).select(Cell(4, 0), Cell(2, 2)).second is SelectionResult.Correct)
    }

    @Test fun `a found word cannot be counted twice`() {
        val once = PuzzleState(level).select(Cell(0, 0), Cell(0, 2)).first
        val (twice, result) = once.select(Cell(0, 2), Cell(0, 0))
        assertEquals(SelectionResult.AlreadyFound, result)
        assertSame(once, twice)
    }

    @Test fun `only a full-length wrong line counts as a mistake`() {
        val start = PuzzleState(level)
        assertEquals(SelectionResult.Ignored, start.select(Cell(0, 0), Cell(0, 0)).second)
        assertEquals(SelectionResult.Ignored, start.select(Cell(0, 0), Cell(0, 1)).second)
        assertEquals(SelectionResult.Ignored, start.select(Cell(0, 0), Cell(1, 2)).second)
        assertEquals(SelectionResult.Ignored, start.select(Cell(0, 0), Cell(0, 5)).second)
        val (next, result) = start.select(Cell(0, 0), Cell(0, 3))
        assertEquals(SelectionResult.Incorrect, result)
        assertEquals(1, next.mistakes)
    }

    @Test fun `hints open one word fully before moving on, then run out`() {
        var state = PuzzleState(level).useHint()!!
        assertEquals(mapOf("cat" to HintStage.START), state.hints)
        assertEquals(setOf(Cell(0, 0)), state.revealedCells)
        state = state.useHint()!!
        assertEquals(HintStage.ENDS, state.hints["cat"])
        state = state.useHint()!!.useHint()!!
        assertNull(state.useHint())
        assertEquals(4, state.hintsUsed)
        // Finding the word removes its hint marks but not the count.
        val found = state.select(Cell(0, 0), Cell(0, 2)).first
        assertFalse(Cell(0, 0) in found.revealedCells)
        assertEquals(4, found.hintsUsed)
    }
}

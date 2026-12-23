package com.wordhunt.englishmaster.puzzle

import com.wordhunt.englishmaster.model.Cell
import com.wordhunt.englishmaster.model.Direction
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sign

/** Turns drag gestures into straight runs of cells. */
object Selection {

    /** The direction from [start] to [end], or null when they are the same cell or not on a straight line. */
    fun directionBetween(start: Cell, end: Cell): Direction? {
        val dr = end.row - start.row
        val dc = end.col - start.col
        if (dr == 0 && dc == 0) return null
        if (dr != 0 && dc != 0 && abs(dr) != abs(dc)) return null
        return Direction.entries.first { it.dRow == dr.sign && it.dCol == dc.sign }
    }

    /** Every cell from [start] to [end] inclusive, or null when the path is not straight. */
    fun path(start: Cell, end: Cell): List<Cell>? {
        val dir = directionBetween(start, end) ?: return null
        val steps = max(abs(end.row - start.row), abs(end.col - start.col))
        return (0..steps).map { Cell(start.row + dir.dRow * it, start.col + dir.dCol * it) }
    }

    /**
     * Snaps a finger position to the closest of the eight directions so that a slightly crooked
     * drag still selects the line the player meant. Positions are in cell units; (0.5, 0.5) is the
     * centre of the top-left cell.
     */
    fun snapEnd(start: Cell, row: Float, col: Float, gridSize: Int): Cell {
        val dr = row - (start.row + 0.5f)
        val dc = col - (start.col + 0.5f)
        if (max(abs(dr), abs(dc)) < 0.5f) return start
        val octant = (atan2(dr.toDouble(), dc.toDouble()) / (PI / 4)).roundToInt()
        val dir = when ((octant + 8) % 8) {
            0 -> Direction.E
            1 -> Direction.SE
            2 -> Direction.S
            3 -> Direction.SW
            4 -> Direction.W
            5 -> Direction.NW
            6 -> Direction.N
            else -> Direction.NE
        }
        // For a diagonal, average both axes so neither one alone decides the length.
        val length = if (dir.dRow != 0 && dir.dCol != 0) (abs(dr) + abs(dc)) / 2 else max(abs(dr), abs(dc))
        var steps = length.roundToInt()
        while (steps > 0) {
            val end = Cell(start.row + dir.dRow * steps, start.col + dir.dCol * steps)
            if (end.row in 0 until gridSize && end.col in 0 until gridSize) return end
            steps--
        }
        return start
    }
}

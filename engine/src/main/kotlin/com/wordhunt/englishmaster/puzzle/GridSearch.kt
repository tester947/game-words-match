package com.wordhunt.englishmaster.puzzle

import com.wordhunt.englishmaster.model.Cell
import com.wordhunt.englishmaster.model.Direction

/** Brute-force word search that knows nothing about where the generator put things. */
object GridSearch {
    data class Hit(val start: Cell, val end: Cell, val direction: Direction)

    /** Every distinct run of cells that spells [text]. A palindrome read both ways counts once. */
    fun find(letters: List<String>, text: String): List<Hit> {
        val hits = ArrayList<Hit>()
        val seen = HashSet<Set<Cell>>()
        val last = text.length - 1
        for (r in letters.indices) for (c in letters[r].indices) {
            if (letters[r][c] != text[0]) continue
            for (dir in Direction.entries) {
                val endRow = r + dir.dRow * last
                val endCol = c + dir.dCol * last
                if (endRow !in letters.indices || endCol !in letters[endRow].indices) continue
                if ((1..last).any { letters[r + dir.dRow * it][c + dir.dCol * it] != text[it] }) continue
                val start = Cell(r, c)
                val end = Cell(endRow, endCol)
                if (seen.add(setOf(start, end))) hits += Hit(start, end, dir)
            }
        }
        return hits
    }
}

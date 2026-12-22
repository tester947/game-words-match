package com.wordhunt.englishmaster.puzzle

import com.wordhunt.englishmaster.model.Cell
import com.wordhunt.englishmaster.model.Direction
import com.wordhunt.englishmaster.model.Target
import kotlin.random.Random

/** A word to hide, before it has a position. */
data class Placeable(val wordId: String, val text: String, val clue: String? = null)

/** How strongly the filler letters resemble the hidden words. */
enum class DistractorDensity { LOW, MEDIUM, HIGH }

data class GeneratedGrid(val gridSize: Int, val letters: List<String>, val targets: List<Target>, val seed: Long)

/**
 * Places words in a grid from a seed. The same input always gives the same grid. A word is never
 * dropped: if the words cannot be placed, the grid grows up to [MAX_GRID] and then generation fails.
 */
object PuzzleGenerator {
    const val MIN_GRID = 5
    const val MAX_GRID = 14
    private const val LAYOUT_ATTEMPTS = 300
    private const val FILL_ATTEMPTS = 40

    // Roughly how often each letter is used in English.
    private const val COMMON =
        "EEEEEEEEEEEETTTTTTTTTAAAAAAAAOOOOOOOOIIIIIIINNNNNNNSSSSSSHHHHHHRRRRRRDDDDLLLLCCCUUUMMWWFFGGYYPPBBVKJXQZ"

    fun generate(
        words: List<Placeable>,
        gridSize: Int,
        directions: List<Direction>,
        seed: Long,
        density: DistractorDensity = DistractorDensity.MEDIUM,
        blockedText: Set<String> = BlockedText.words,
    ): GeneratedGrid {
        require(words.isNotEmpty() && directions.isNotEmpty())
        require(gridSize in MIN_GRID..MAX_GRID)
        require(words.map { it.wordId }.toSet().size == words.size) { "Duplicate word in level" }
        val random = Random(seed)
        // A blocked word inside a real one ("class") cannot be avoided, so only look for the others.
        val blocked = blockedText.filterTo(HashSet()) { bad -> words.none { bad in it.text || bad.reversed() in it.text } }
        // Longest first: the most constrained words get the most room.
        val ordered = words.sortedWith(compareByDescending<Placeable> { it.text.length }.thenBy { it.wordId })
        for (size in gridSize..MAX_GRID) {
            if (ordered.first().text.length > size) continue
            repeat(LAYOUT_ATTEMPTS) {
                val layout = place(ordered, size, directions, random) ?: return@repeat
                repeat(FILL_ATTEMPTS) {
                    val letters = fill(layout.first, ordered, density, random)
                    if (isClean(letters, ordered, blocked)) {
                        val positions = layout.second
                        return GeneratedGrid(
                            size,
                            letters,
                            words.map { w -> positions.getValue(w.wordId).let { Target(w.wordId, w.text, it.first, it.second, w.clue) } },
                            seed,
                        )
                    }
                }
            }
        }
        error("Could not place ${words.map { it.text }} in a grid of up to $MAX_GRID")
    }

    private fun place(
        words: List<Placeable>,
        size: Int,
        directions: List<Direction>,
        random: Random,
    ): Pair<Array<CharArray>, Map<String, Pair<Cell, Cell>>>? {
        val grid = Array(size) { CharArray(size) { EMPTY } }
        val positions = HashMap<String, Pair<Cell, Cell>>()
        for (word in words) {
            val text = word.text
            // Choose the direction first, so diagonals are not crowded out by having fewer start cells.
            val spot = directions.shuffled(random).firstNotNullOfOrNull { dir ->
                val starts = ArrayList<Cell>()
                for (r in 0 until size) for (c in 0 until size) {
                    if (fits(grid, text, r, c, dir)) starts += Cell(r, c)
                }
                if (starts.isEmpty()) null else starts[random.nextInt(starts.size)] to dir
            } ?: return null
            val (start, dir) = spot
            text.forEachIndexed { i, ch -> grid[start.row + dir.dRow * i][start.col + dir.dCol * i] = ch }
            val last = text.length - 1
            positions[word.wordId] = start to Cell(start.row + dir.dRow * last, start.col + dir.dCol * last)
        }
        return grid to positions
    }

    private fun fits(grid: Array<CharArray>, text: String, row: Int, col: Int, dir: Direction): Boolean {
        val endRow = row + dir.dRow * (text.length - 1)
        val endCol = col + dir.dCol * (text.length - 1)
        if (endRow !in grid.indices || endCol !in grid.indices) return false
        return text.indices.all { i ->
            val current = grid[row + dir.dRow * i][col + dir.dCol * i]
            current == EMPTY || current == text[i]
        }
    }

    private fun fill(
        layout: Array<CharArray>,
        words: List<Placeable>,
        density: DistractorDensity,
        random: Random,
    ): List<String> {
        val fromWords = words.joinToString("") { it.text }
        val share = when (density) {
            DistractorDensity.LOW -> 0f
            DistractorDensity.MEDIUM -> 0.35f
            DistractorDensity.HIGH -> 0.7f
        }
        return layout.map { row ->
            String(CharArray(row.size) { c ->
                when {
                    row[c] != EMPTY -> row[c]
                    random.nextFloat() < share -> fromWords[random.nextInt(fromWords.length)]
                    else -> COMMON[random.nextInt(COMMON.length)]
                }
            })
        }
    }

    private fun isClean(letters: List<String>, words: List<Placeable>, blocked: Set<String>): Boolean =
        words.all { GridSearch.find(letters, it.text).size == 1 } &&
            blocked.none { GridSearch.find(letters, it).isNotEmpty() }

    private const val EMPTY = '\u0000'
}

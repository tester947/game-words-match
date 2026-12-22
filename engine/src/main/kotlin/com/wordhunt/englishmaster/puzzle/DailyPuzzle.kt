package com.wordhunt.englishmaster.puzzle

import com.wordhunt.englishmaster.model.Direction
import com.wordhunt.englishmaster.model.Level
import com.wordhunt.englishmaster.model.LevelMode
import com.wordhunt.englishmaster.model.Word
import kotlin.random.Random

/** Builds the puzzle of the day on the device. Everyone with the same content gets the same puzzle. */
object DailyPuzzle {
    private const val WORDS = 8
    private const val GRID = 10
    const val PREFIX = "daily_"

    fun levelId(isoDate: String) = PREFIX + isoDate

    /** Returns null if the result fails validation; the caller then uses a bundled level instead. */
    fun create(isoDate: String, epochDay: Long, vocabulary: List<Word>): Level? = runCatching {
        val seed = epochDay * 1_000_003L
        val candidates = vocabulary.filter { it.word.length in 4..9 && it.difficulty in 1..6 }.sortedBy { it.id }
        val chosen = WordPicker.pick(candidates.shuffled(Random(seed)), WORDS)
        val grid = PuzzleGenerator.generate(chosen.map { Placeable(it.id, it.word) }, GRID, Direction.ALL, seed)
        Level(
            levelId = levelId(isoDate),
            worldId = "daily",
            levelNumber = 0,
            gridSize = grid.gridSize,
            difficulty = 3,
            mode = LevelMode.DAILY,
            letters = grid.letters,
            targets = grid.targets,
            directions = Direction.ALL,
            hintsAllowed = 3,
            seed = seed,
        ).takeIf { LevelValidator(vocabulary.associateBy(Word::id)).validate(it).isEmpty() }
    }.getOrNull()
}

object WordPicker {
    /** Takes words in order, skipping any that contain, or are contained in, one already taken. */
    fun <T> pick(ordered: Iterable<T>, count: Int, maxLetters: Int = Int.MAX_VALUE, text: (T) -> String): List<T> {
        val taken = ArrayList<T>()
        var letters = 0
        for (item in ordered) {
            if (taken.size == count) break
            val candidate = text(item)
            // Spend the room evenly, so long words early on do not squeeze out the last ones.
            val budget = maxLetters.toLong() * (taken.size + 1) / count + 1
            if (letters + candidate.length > minOf(budget, maxLetters.toLong())) continue
            if (taken.any { overlaps(text(it), candidate) }) continue
            taken += item
            letters += candidate.length
        }
        return taken
    }

    fun pick(ordered: Iterable<Word>, count: Int): List<Word> = pick(ordered, count) { it.word }

    private fun overlaps(a: String, b: String): Boolean =
        a in b || b in a || a.reversed() in b || b.reversed() in a
}

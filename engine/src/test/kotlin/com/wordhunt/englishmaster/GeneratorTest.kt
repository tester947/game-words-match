package com.wordhunt.englishmaster

import com.wordhunt.englishmaster.model.Cell
import com.wordhunt.englishmaster.model.Direction
import com.wordhunt.englishmaster.model.Level
import com.wordhunt.englishmaster.model.Word
import com.wordhunt.englishmaster.puzzle.BlockedText
import com.wordhunt.englishmaster.puzzle.DailyPuzzle
import com.wordhunt.englishmaster.puzzle.GridSearch
import com.wordhunt.englishmaster.puzzle.LevelValidator
import com.wordhunt.englishmaster.puzzle.Placeable
import com.wordhunt.englishmaster.puzzle.PuzzleGenerator
import com.wordhunt.englishmaster.puzzle.Selection
import com.wordhunt.englishmaster.puzzle.WordPicker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class GeneratorTest {
    private val words = listOf("PLANET", "ROCKET", "ORBIT", "COMET", "STAR").map { Placeable(it.lowercase(), it) }
    private val content = words.associate { it.wordId to Word(it.wordId, it.text, it.text, "noun", "A meaning.", "An example.", 1, emptyList()) }

    private fun level(seed: Long, directions: List<Direction> = Direction.ALL): Level {
        val grid = PuzzleGenerator.generate(words, 9, directions, seed)
        return Level("world1_level001", "world1", 1, grid.gridSize, 1, letters = grid.letters, targets = grid.targets, directions = directions, hintsAllowed = 3)
    }

    @Test fun `the same seed gives the same grid`() {
        assertEquals(level(42), level(42))
        assertNotEquals(level(42).letters, level(43).letters)
    }

    @Test fun `two hundred seeds all produce valid grids`() {
        val validator = LevelValidator(content)
        for (seed in 1L..200L) assertEquals("seed $seed", emptyList<String>(), validator.validate(level(seed)))
    }

    @Test fun `every direction gets used and disallowed ones never do`() {
        val used = (1L..100L).flatMap { level(it).targets }.map { Selection.directionBetween(it.start, it.end) }.toSet()
        assertEquals(Direction.entries.toSet(), used)
        val straight = (1L..50L).flatMap { level(it, Direction.STRAIGHT).targets }.map { Selection.directionBetween(it.start, it.end) }.toSet()
        assertEquals(Direction.STRAIGHT.toSet(), straight)
    }

    @Test fun `fillers never spell a blocked word`() {
        for (seed in 1L..100L) for (bad in BlockedText.words) assertTrue(GridSearch.find(level(seed).letters, bad).isEmpty())
    }

    @Test fun `grows the grid rather than dropping a word, and fails loudly when nothing fits`() {
        val long = PuzzleGenerator.generate(listOf(Placeable("a", "ENTHUSIASM"), Placeable("b", "CAT")), 6, Direction.ALL, 1)
        assertTrue(long.gridSize >= 10)
        assertEquals(2, long.targets.size)
        assertThrows(IllegalStateException::class.java) {
            PuzzleGenerator.generate(listOf(Placeable("a", "A".repeat(15))), 14, Direction.ALL, 1)
        }
    }

    @Test fun `search finds each run once, including palindromes`() {
        assertEquals(1, GridSearch.find(listOf("NOON", "XXXX", "XXXX", "XXXX"), "NOON").size)
        assertEquals(2, GridSearch.find(listOf("CAT", "AXX", "TXX"), "CAT").size)
    }

    @Test fun `validator catches broken levels`() {
        val good = level(7)
        val validator = LevelValidator(content)
        fun problems(level: Level) = validator.validate(level).joinToString()
        val first = good.targets[0]
        assertTrue("rows" in problems(good.copy(letters = good.letters.dropLast(1))))
        assertTrue("letters" in problems(good.copy(letters = good.letters.toMutableList().also { it[0] = it[0].dropLast(1) })))
        assertTrue("spell" in problems(good.copy(targets = listOf(first.copy(start = first.end, end = first.start)))))
        assertTrue("out of bounds" in problems(good.copy(targets = listOf(first.copy(end = Cell(99, 0))))))
        assertTrue("no learning content" in problems(good.copy(targets = listOf(first.copy(wordId = "ghost")))))
        assertTrue("listed twice" in problems(good.copy(targets = listOf(first, first))))
        assertTrue("does not allow" in problems(good.copy(directions = Direction.entries - Selection.directionBetween(first.start, first.end)!!)))
        val blank = LevelValidator(content + (first.wordId to content.getValue(first.wordId).copy(meaning = "")))
        assertTrue("incomplete" in blank.validate(good).joinToString())
    }

    @Test fun `picker never pairs a word with one hidden inside it`() {
        val picked = WordPicker.pick(listOf("CART", "ART", "TRA", "DOG", "GODS", "SUN"), 6) { it }
        assertEquals(listOf("CART", "DOG", "SUN"), picked)
    }

    @Test fun `daily puzzle is null rather than broken when there are no words`() {
        assertEquals(null, DailyPuzzle.create("2026-01-01", 20454, emptyList()))
    }
}

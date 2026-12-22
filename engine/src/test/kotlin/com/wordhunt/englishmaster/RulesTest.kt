package com.wordhunt.englishmaster

import com.wordhunt.englishmaster.model.Cell
import com.wordhunt.englishmaster.model.Direction
import com.wordhunt.englishmaster.model.Level
import com.wordhunt.englishmaster.model.Target
import com.wordhunt.englishmaster.model.TimerMode
import com.wordhunt.englishmaster.model.Word
import com.wordhunt.englishmaster.progression.LevelCatalog
import com.wordhunt.englishmaster.review.QuestionType
import com.wordhunt.englishmaster.review.QuizBuilder
import com.wordhunt.englishmaster.review.ReviewScheduler
import com.wordhunt.englishmaster.scoring.Scoring
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RulesTest {
    @Test fun `a new player can only open level 1`() {
        assertEquals(listOf(1), (1..450).filter { LevelCatalog.isUnlocked(it, emptySet()) })
    }

    @Test fun `each level opens the next, across world borders`() {
        for (level in 1 until 400) {
            assertFalse(LevelCatalog.isUnlocked(level + 1, (1 until level).toSet()))
            assertTrue(LevelCatalog.isUnlocked(level + 1, (1..level).toSet()))
            assertEquals(level + 1, LevelCatalog.next(level))
        }
        assertNull(LevelCatalog.next(400))
    }

    @Test fun `bonus tracks open at their own milestones`() {
        assertEquals(mapOf(401 to 10, 411 to 50, 421 to 100, 431 to 150, 441 to 200), LevelCatalog.bonusTracks.associate { it.levels.first to LevelCatalog.prerequisite(it.levels.first) })
        assertEquals(401, LevelCatalog.prerequisite(402))
        assertNull(LevelCatalog.next(410))
    }

    @Test fun `level IDs round-trip`() {
        assertEquals("world1_level001", LevelCatalog.levelId(1))
        assertEquals("bonus_level450", LevelCatalog.levelId(450))
        for (n in 1..450) assertEquals(n, LevelCatalog.levelNumber(LevelCatalog.levelId(n)))
        assertNull(LevelCatalog.levelNumber("world2_level001"))
        assertNull(LevelCatalog.levelNumber("daily_2026-01-01"))
    }

    private fun level(timer: TimerMode = TimerMode.NONE, limit: Int = 0) = Level(
        "x", "x", 1, 5, 2, letters = List(5) { "AAAAA" }, targets = listOf(Target("a", "APPLE", Cell(0, 0), Cell(0, 4))),
        directions = Direction.ALL, hintsAllowed = 3, timerMode = timer, timeLimitSeconds = limit,
    )

    @Test fun `stars fall with hints, mistakes and a missed countdown`() {
        fun stars(hints: Int = 0, mistakes: Int = 0) = Scoring.result(level(), 500, hints, mistakes).stars
        assertEquals(3, stars())
        assertEquals(3, stars(mistakes = 3))
        assertEquals(2, stars(mistakes = 4))
        assertEquals(2, stars(hints = 2))
        assertEquals(1, stars(hints = 3))
        assertEquals(1, stars(hints = 9, mistakes = 90))
        assertEquals(3, Scoring.result(level(TimerMode.COUNTDOWN, 60), 60, 0, 0).stars)
        assertEquals(2, Scoring.result(level(TimerMode.COUNTDOWN, 60), 61, 0, 0).stars)
        // Missing a bonus time costs nothing.
        assertEquals(3, Scoring.result(level(TimerMode.BONUS, 60), 600, 0, 0).stars)
    }

    @Test fun `score rewards speed and is never negative`() {
        val fast = Scoring.result(level(TimerMode.BONUS, 60), 10, 0, 0).score
        val slow = Scoring.result(level(TimerMode.BONUS, 60), 100, 0, 0).score
        assertEquals(100, fast - slow)
        assertTrue(Scoring.result(level(), 10, 50, 500).score > 0)
    }

    @Test fun `coins pay once, then only for improvement`() {
        assertEquals(40, Scoring.coins(3, 0))
        assertEquals(20, Scoring.coins(3, 1))
        assertEquals(0, Scoring.coins(3, 3))
        assertEquals(0, Scoring.coins(1, 3))
    }

    @Test fun `reviews spread out when right and restart when wrong`() {
        val day = 86_400_000L
        assertTrue(ReviewScheduler.isDue(0, null, 0))
        var stage = 0
        val waits = (1..6).map { stage = ReviewScheduler.nextStage(stage, true); ReviewScheduler.dueAt(stage, 0L) / day }
        assertEquals(listOf(1L, 3L, 7L, 14L, 30L, 30L), waits)
        assertEquals(0, ReviewScheduler.nextStage(5, false))
        assertFalse(ReviewScheduler.isDue(2, 0L, 3 * day - 1))
        assertTrue(ReviewScheduler.isDue(2, 0L, 3 * day))
    }

    @Test fun `quiz questions have four different options including the answer`() {
        val pool = (1..30).map { Word("w$it", "WORD$it", "Word$it", if (it % 2 == 0) "noun" else "verb", "Meaning $it", "Here is Word$it.", it % 3, emptyList()) }
        val quiz = QuizBuilder.build(pool.take(8), pool, Random(1))
        assertEquals(5, quiz.size)
        assertEquals(setOf(QuestionType.MEANING_TO_WORD, QuestionType.SENTENCE), quiz.map { it.type }.toSet())
        for (q in quiz) {
            assertEquals(4, q.options.map { it.id }.toSet().size)
            assertTrue(q.word in q.options)
            assertTrue("same part of speech", q.options.all { it.partOfSpeech == q.word.partOfSpeech })
            assertFalse("gives away the answer", q.word.displayWord in q.prompt)
        }
        assertTrue(QuizBuilder.build(emptyList(), pool, Random(1)).isEmpty())
    }
}

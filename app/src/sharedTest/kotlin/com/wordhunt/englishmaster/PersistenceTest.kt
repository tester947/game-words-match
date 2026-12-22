package com.wordhunt.englishmaster

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wordhunt.englishmaster.data.local.PlayerSettings
import com.wordhunt.englishmaster.data.repository.GameRepository
import com.wordhunt.englishmaster.model.Level
import com.wordhunt.englishmaster.progression.LevelCatalog
import com.wordhunt.englishmaster.puzzle.DailyPuzzle
import com.wordhunt.englishmaster.puzzle.HintStage
import com.wordhunt.englishmaster.puzzle.PuzzleState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Uses a real database file that is closed and reopened, as happens when Android kills the app. */
@RunWith(AndroidJUnit4::class)
class PersistenceTest {
    private val name = "persistence-test.db"
    private lateinit var app: TestApp

    @Before fun setUp() {
        TestApp.deleteDatabase(name)
        app = TestApp(name)
    }

    @After fun tearDown() {
        app.close()
        TestApp.deleteDatabase(name)
    }

    private fun relaunch() {
        val clock = app.clock
        app.close()
        app = TestApp(name, clock)
    }

    private suspend fun level(number: Int): Level = app.content.level(LevelCatalog.levelId(number))!!

    private suspend fun play(level: Level, words: Int = level.targets.size, from: PuzzleState? = null): PuzzleState {
        var state = from ?: app.game.open(level).state
        for (t in level.targets.filterNot { state.isFound(it.wordId) }.take(words)) {
            state = state.select(t.start, t.end).first
            app.clock.millis++
            app.game.saveFound(state, 20)
        }
        return state
    }

    @Test fun aHalfPlayedPuzzleSurvivesARestart() = runBlocking {
        val level = level(1)
        var state = play(level, words = 2)
        state = state.useHint()!!
        app.game.saveGame(state, 33)
        relaunch()
        val saved = app.game.open(level)
        assertEquals(state, saved.state)
        assertEquals(33, saved.elapsedSeconds)
        assertEquals(HintStage.START, saved.state.hints.values.single())
    }

    @Test fun completionUnlocksTheNextLevelAndSurvivesARestart() = runBlocking {
        assertFalse(app.game.isUnlocked(level(2)))
        val result = app.game.complete(play(level(1)), 40)!!
        assertEquals(3, result.result.stars)
        assertEquals(listOf("first_steps"), result.badges.map { it.id })
        relaunch()
        assertTrue(app.game.isUnlocked(level(2)))
        assertFalse(app.game.isUnlocked(level(3)))
        assertEquals(setOf(1), app.game.progress.first().keys)
        // 100 to start, 40 for three stars, 20 for the badge.
        assertEquals(160, app.game.balance.first().softCurrency)
        assertEquals(level(1).targets.map { it.wordId }.toSet(), app.game.vocabulary.first().filterValues { it.learnedAt != null }.keys)
    }

    @Test fun onePlaythroughPaysOnlyOnce() = runBlocking {
        val done = play(level(1))
        assertNotNull(app.game.complete(done, 40))
        val coins = app.game.balance.first().softCurrency
        assertNull(app.game.complete(done, 40))
        // Replaying with the same stars earns nothing more.
        assertEquals(0, app.game.complete(play(level(1)), 40)!!.coins)
        assertEquals(coins, app.game.balance.first().softCurrency)
    }

    @Test fun replayingKeepsTheBestResult() = runBlocking {
        app.game.complete(play(level(1)), 40)
        var worse = app.game.open(level(1)).state
        repeat(4) { worse = worse.useHint()!! }
        app.game.complete(play(level(1), from = worse), 90)
        val saved = app.game.progress.first().getValue(1)
        assertEquals(3, saved.stars)
        assertEquals(40, saved.bestTimeSeconds)
        assertEquals(0, saved.hintsUsed)
    }

    @Test fun aLateSaveCannotReviveAFinishedPuzzle() = runBlocking {
        val done = play(level(1))
        app.game.complete(done, 40)
        app.game.saveGame(done, 41)
        assertEquals(0, app.game.open(level(1)).state.found.size)
    }

    @Test fun aPuzzleSavedWithOlderContentStartsAgain() = runBlocking {
        play(level(1), words = 1)
        val dao = app.container.database.dao()
        dao.save(dao.active(LevelCatalog.levelId(1))!!.copy(contentVersion = 0))
        assertEquals(0, app.game.open(level(1)).state.found.size)
    }

    @Test fun dailyStreakGrowsPaysOnceADayAndBreaks() = runBlocking {
        suspend fun solveToday() = app.game.complete(play(app.content.level(DailyPuzzle.levelId(app.clock.today().iso))!!), 60)!!
        assertEquals(50, solveToday().dailyBonus)
        assertEquals(0, solveToday().dailyBonus)
        app.clock.addDays(1)
        relaunch()
        assertEquals(1, GameRepository.currentStreak(app.game.daily.first(), app.clock.today()))
        assertEquals(60, solveToday().dailyBonus)
        repeat(5) { app.clock.addDays(1); solveToday() }
        assertTrue("daily_player" in app.game.achievements.first())
        app.clock.addDays(2)
        assertEquals(0, GameRepository.currentStreak(app.game.daily.first(), app.clock.today()))
        assertEquals(7, GameRepository.bestStreak(app.game.daily.first()))
        assertTrue("daily puzzles are not campaign progress", app.game.progress.first().isEmpty())
    }

    @Test fun hintsAndThemesCannotBeBoughtWithoutEnoughCoins() = runBlocking {
        assertFalse(app.game.useExtraHint())
        assertTrue(app.game.buyHint())
        assertTrue(app.game.buyHint())
        assertFalse(app.game.buyHint())
        assertEquals(0, app.game.balance.first().softCurrency)
        assertTrue(app.game.useExtraHint())
        assertEquals(1, app.game.balance.first().extraHints)
        assertFalse(app.game.buyPalette("OCEAN"))
        assertEquals("INDIGO", app.game.settings.first().palette)
    }

    @Test fun missedWordsAreDifficultUntilAnsweredTwice() = runBlocking {
        app.game.recordAnswer("happy", false)
        assertTrue(app.game.vocabulary.first().getValue("happy").isDifficult)
        app.game.recordAnswer("happy", true)
        assertTrue(app.game.vocabulary.first().getValue("happy").isDifficult)
        app.game.recordAnswer("happy", true)
        relaunch()
        val word = app.game.vocabulary.first().getValue("happy")
        assertFalse(word.isDifficult)
        assertEquals(2, word.reviewStage)
        assertEquals(3, app.game.stats.first().quizAnswered)
    }

    @Test fun resetClearsProgressButKeepsSettingsAndPurchases() = runBlocking {
        app.game.complete(play(level(1)), 40)
        app.game.toggleFavourite("happy")
        app.game.updateSettings { it.copy(sound = false, premium = true) }
        app.game.resetProgress()
        relaunch()
        assertTrue(app.game.progress.first().isEmpty())
        assertTrue(app.game.vocabulary.first().isEmpty())
        assertTrue(app.game.achievements.first().isEmpty())
        assertEquals(100, app.game.balance.first().softCurrency)
        assertEquals(PlayerSettings(sound = false, premium = true), app.game.settings.first())
        assertFalse(app.game.isUnlocked(level(2)))
    }
}

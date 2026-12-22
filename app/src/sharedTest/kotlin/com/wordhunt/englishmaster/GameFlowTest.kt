package com.wordhunt.englishmaster

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wordhunt.englishmaster.model.Cell
import com.wordhunt.englishmaster.model.Level
import com.wordhunt.englishmaster.platform.analytics.Event
import com.wordhunt.englishmaster.platform.speech.Speaker
import com.wordhunt.englishmaster.progression.LevelCatalog
import com.wordhunt.englishmaster.puzzle.DailyPuzzle
import com.wordhunt.englishmaster.review.QuizBuilder
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Every screen and function, used the way a player would. */
@RunWith(AndroidJUnit4::class)
class GameFlowTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val app = TestApp()

    private fun launch() {
        rule.setContent { WordHuntRoot(app.container) }
        rule.waitForText("Daily challenge")
    }

    private fun level(id: String): Level = runBlocking { app.content.level(id)!! }
    private fun level(number: Int) = level(LevelCatalog.levelId(number))

    /** Records levels as finished without playing them. */
    private fun finish(levels: IntRange) = runBlocking {
        for (n in levels) {
            val level = level(n)
            var state = app.game.open(level).state
            level.targets.forEach { state = state.select(it.start, it.end).first }
            app.game.complete(state, 30)
        }
    }

    /** Lets the app's own coroutines run between checks, which a plain waitUntil does not do on the JVM. */
    private fun waitUntil(condition: () -> Boolean) = rule.waitUntil(5000) {
        rule.waitForIdle()
        condition()
    }

    private fun count(event: Event) = synchronized(app.events) { app.events.count { it == event } }

    @Test fun playLearnQuizAndNextLevel() {
        launch()
        assertEquals(1, app.ads.started)
        rule.tap("Play")
        val first = level(1)
        rule.solve(first)
        rule.onNodeWithContentDescription("3 of 3 stars").assertIsDisplayed()
        assertEquals(first.targets.size, count(Event.WORD_FOUND))
        assertEquals(1, count(Event.LEVEL_COMPLETED))
        assertEquals(1, app.ads.levelsFinished)

        rule.tap("Learn words")
        rule.waitForText("You learned ${first.targets.size} words")
        assertEquals("no ad on the way to the lesson", emptyList<Int>(), app.ads.interstitialRequests)
        rule.onNodeWithText("Quick quiz").assertDoesNotExist()
        val words = runBlocking { app.content.wordMap() }
        first.targets.forEachIndexed { i, t ->
            val word = words.getValue(t.wordId)
            rule.waitForText("Word ${i + 1} of")
            rule.onNodeWithText(word.meaning).assertExists()
            rule.onNodeWithText(word.example).assertExists()
            if (i < first.targets.lastIndex) rule.tap("Next")
        }
        val last = words.getValue(first.targets.last().wordId).displayWord
        rule.tap("Hear $last")
        assertEquals(listOf(last), app.speaker.spoken)
        rule.tap("Add $last to My Words")
        rule.waitForText("Remove $last from My Words")

        rule.tap("Quick quiz")
        repeat(first.targets.size.coerceAtMost(5)) { i ->
            rule.waitForText("Which word")
            val answer = first.targets.map { words.getValue(it.wordId) }.first { word ->
                val shown = listOf(word.meaning, QuizBuilder.blankOut(word)!!)
                shown.any { rule.onAllNodes(hasText(it)).fetchSemanticsNodes().isNotEmpty() }
            }
            rule.onNodeWithText(answer.displayWord).assertExists()
            rule.tap(answer.displayWord)
            rule.waitForText("That's right!")
            rule.tap(if (i == first.targets.size - 1) "See result" else "Next question")
        }
        rule.waitForText("Perfect!")
        rule.tap("Done")

        rule.tap("Next level")
        assertEquals(listOf(2), app.ads.interstitialRequests)
        rule.waitForText("Level 2")
        rule.waitForGrid()
    }

    @Test fun lockedLevelsStayLocked() {
        launch()
        rule.tap("Worlds")
        rule.tap("Word Garden")
        rule.waitForText("Level 1, open")
        rule.onNodeWithContentDescription("Level 2, locked").assertIsNotEnabled()
        finish(1..1)
        rule.waitForText("Level 1, completed with 3 stars")
        rule.tap("Level 2, open")
        rule.waitForGrid()
    }

    @Test fun wrongCrookedAndOutsideDragsFindNothing() {
        launch()
        rule.tap("Play")
        rule.waitForGrid()
        val level = level(1)
        val target = level.targets[0]
        // Let go outside the board: cancelled, not a mistake.
        rule.onNodeWithTag("grid").performTouchInput {
            val cell = width / level.gridSize.toFloat()
            down(Offset((target.start.col + 0.5f) * cell, (target.start.row + 0.5f) * cell))
            moveTo(Offset((target.end.col + 0.5f) * cell, (target.end.row + 0.5f) * cell))
            moveTo(Offset(width + 60f, height / 2f))
            up()
        }
        rule.onNodeWithContentDescription("0 of ${level.targets.size} words found").assertExists()
        // A whole row that is not a word is a mistake.
        val row = level.letters.indices.first { r -> level.targets.none { it.text == level.letters[r] || it.text == level.letters[r].reversed() } }
        rule.drag(level, Cell(row, 0), Cell(row, level.gridSize - 1))
        rule.waitForIdle()
        rule.onNodeWithContentDescription("0 of ${level.targets.size} words found").assertExists()
        waitUntil { runBlocking { app.game.stats.first().wrongSelections } == 1 }
        // Finding one word twice counts once.
        repeat(2) { rule.drag(level, target.start, target.end) }
        rule.waitForText("1 of ${level.targets.size} words found")
    }

    @Test fun tapFirstAndLastLetterAlsoWorks() {
        launch()
        rule.tap("Play")
        rule.waitForGrid()
        val level = level(1)
        for (cell in listOf(level.targets[0].start, level.targets[0].end)) {
            rule.onNodeWithTag("grid").performTouchInput {
                val size = width / level.gridSize.toFloat()
                down(Offset((cell.col + 0.5f) * size, (cell.row + 0.5f) * size))
                up()
            }
        }
        rule.waitForText("1 of ${level.targets.size} words found")
    }

    @Test fun pauseExitResumeAndRestart() {
        launch()
        rule.tap("Play")
        rule.waitForGrid()
        val level = level(1)
        rule.drag(level, level.targets[0].start, level.targets[0].end)
        rule.waitForText("1 of")
        rule.tap("Pause")
        rule.tap("Exit to map")
        rule.tap("Level 1, open")
        rule.waitForText("1 of ${level.targets.size} words found")
        rule.tap("Pause")
        rule.tap("Resume")
        rule.waitForText("1 of ${level.targets.size} words found")
        rule.tap("Pause")
        rule.tap("Start again")
        rule.waitForText("0 of ${level.targets.size} words found")
    }

    @Test fun freeHintsThenAdThenCoins() {
        launch()
        rule.tap("Play")
        rule.waitForGrid()
        val allowed = level(1).hintsAllowed
        for (left in allowed downTo 1) rule.tap("Hint ($left)")
        rule.tap("Get a hint")
        // Closing the ad early gives nothing.
        app.ads.watched = false
        rule.tap("Watch an ad")
        rule.waitForText("No hint this time")
        assertEquals(0, count(Event.AD_REWARD_GRANTED))
        // Watching to the end gives two: one is used at once, one is kept.
        app.ads.watched = true
        rule.tap("Watch an ad")
        rule.waitForText("Hint (1)")
        assertEquals(1, count(Event.AD_REWARD_GRANTED))
        rule.tap("Hint (1)")
        // Coins work when no ad is available.
        app.ads.rewardedReady.value = false
        rule.tap("Get a hint")
        rule.waitForText("No ad available right now")
        rule.tap("Use 50 coins")
        waitUntil { runBlocking { app.game.balance.first().softCurrency } == 50 }
        waitUntil { count(Event.HINT_USED) == allowed + 3 }
    }

    @Test fun countdownRunsOutAndPlayCanContinue() {
        finish(1..100)
        val sprint = level(421)
        runBlocking {
            // Bonus track three opens after level 100. Start it with one second on the clock.
            val saved = app.game.open(sprint)
            app.game.saveGame(saved.state, sprint.timeLimitSeconds - 1)
        }
        launch()
        rule.tap("Worlds")
        rule.waitForText("Word Garden")
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Bonus Challenges", substring = true))
        rule.tap("Bonus Challenges")
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasContentDescription("Level 421", substring = true))
        rule.tap("Level 421")
        rule.waitForText("Time's up!")
        rule.tap("Keep going")
        rule.solve(sprint)
        rule.onNodeWithContentDescription("2 of 3 stars").assertIsDisplayed()
    }

    @Test fun dailyChallengeBuildsAStreak() {
        launch()
        rule.tap("Daily challenge")
        rule.waitForText("earn 50 coins")
        rule.tap("Play today's puzzle")
        rule.solve(level(DailyPuzzle.levelId(app.clock.today().iso)))
        rule.tap("Done")
        rule.waitForText("Solved!")
        rule.waitForText("1-day streak")
        assertEquals(1, count(Event.DAILY_CHALLENGE_COMPLETED))
    }

    @Test fun myWordsSearchFilterAndReview() {
        finish(1..2)
        launch()
        rule.tap("My words")
        val words = runBlocking { app.content.wordMap() }
        val word = words.getValue(level(1).targets[0].wordId)
        rule.waitForText("Search your words")
        rule.onNode(hasSetTextAction()).performTextInput(word.displayWord)
        rule.tap(word.meaning)
        rule.waitForText(word.example)
        rule.tap("Add ${word.displayWord} to My Words")
        rule.waitForText("Favourites (1)")
        rule.tap("Difficult (0)")
        rule.waitForText("None of your words match")
        rule.tap("Review (")
        rule.waitForText("Which word")
    }

    @Test fun shopSellsPremiumThemesAndHints() {
        finish(1..15)
        launch()
        assertTrue(rule.onAllNodesWithTag("banner").fetchSemanticsNodes().isNotEmpty())
        rule.tap("Shop")
        val coins = runBlocking { app.game.balance.first().softCurrency }
        rule.tap("1 hint for 50 coins")
        rule.waitForText("Extra hints: 1")
        rule.tap("500 coins")
        waitUntil { runBlocking { app.game.balance.first().softCurrency } == coins - 550 }
        assertEquals("OCEAN", runBlocking { app.game.settings.first().palette })
        rule.tap("Buy for £2.99")
        rule.waitForText("You have Premium")
        rule.tap("Use Sunset")
        waitUntil { runBlocking { app.game.settings.first().palette } == "SUNSET" }
        rule.tap("Back")
        rule.waitForText("My words")
        rule.onNodeWithTag("banner").assertDoesNotExist()
        // A refund takes the ads-free status and the unpaid theme away again.
        app.billing.premium.value = false
        waitUntil { runBlocking { app.game.settings.first() }.let { !it.premium && it.palette == "INDIGO" } }
    }

    @Test fun settingsAreSavedAndResetAsksFirst() {
        finish(1..1)
        launch()
        rule.tap("Settings")
        rule.tap("Sound effects")
        rule.tap("Music")
        rule.tap("Dark")
        waitUntil { app.audio.settings.let { !it.sound && it.music && it.theme == "DARK" } }
        rule.tap("Reset progress")
        rule.tap("Keep my progress")
        assertFalse(runBlocking { app.game.progress.first() }.isEmpty())
        rule.tap("Reset progress")
        rule.onNode(hasText("Reset") and hasClickAction()).performClick()
        waitUntil { runBlocking { app.game.progress.first() }.isEmpty() }
    }

    @Test fun badgesAndStatisticsShowProgress() {
        finish(1..3)
        launch()
        rule.tap("Badges")
        rule.waitForText("First Steps")
        rule.waitForText("3/50")
        rule.tap("Back")
        rule.tap("Stats")
        rule.waitForText("3 of 400 levels")
    }

    @Test fun missingVoiceIsExplained() {
        app.speaker.status.value = Speaker.Status.UNAVAILABLE
        finish(1..1)
        launch()
        rule.tap("Settings")
        rule.waitForText("No English voice is installed")
    }
}

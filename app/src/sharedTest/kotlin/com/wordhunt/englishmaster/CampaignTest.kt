package com.wordhunt.englishmaster

import androidx.activity.ComponentActivity
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wordhunt.englishmaster.data.repository.BADGES
import com.wordhunt.englishmaster.feature.gameplay.GameScreen
import com.wordhunt.englishmaster.progression.LevelCatalog
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Plays every level from 1 to 450 on the real game screen, dragging across the board for each word,
 * with one save file from start to finish. Each level must be locked until the one before it is done.
 */
@RunWith(AndroidJUnit4::class)
class CampaignTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val app = TestApp()

    @Test fun everyLevelCanBePlayedToTheEnd() {
        val current = mutableStateOf(1)
        rule.setContent {
            WordHuntRoot(app.container) {
                key(current.value) { GameScreen(LevelCatalog.levelId(current.value), {}, {}, {}) }
            }
        }
        for (number in 1..LevelCatalog.TOTAL_LEVELS) {
            val level = runBlocking { app.content.level(LevelCatalog.levelId(number))!! }
            val next = LevelCatalog.next(number)?.let { runBlocking { app.content.level(LevelCatalog.levelId(it))!! } }
            if (next != null) assertFalse("level ${next.levelNumber} was open too early", runBlocking { app.game.isUnlocked(next) })
            current.value = number
            rule.waitForIdle()
            try {
                rule.waitForText("0 of ${level.targets.size} words found")
                rule.solve(level)
                rule.onNodeWithText("Level $number complete!").assertExists()
                rule.onNode(hasContentDescription("3 of 3 stars")).assertExists()
            } catch (e: Throwable) {
                throw AssertionError("Level $number failed", e)
            }
            if (next != null) assertTrue("level ${next.levelNumber} did not open", runBlocking { app.game.isUnlocked(next) })
        }
        runBlocking {
            assertEquals((1..450).toSet(), app.game.progress.first().keys)
            assertEquals(1350, app.game.progress.first().values.sumOf { it.stars })
            assertEquals(app.content.words().map { it.id }.toSet(), app.game.vocabulary.first().filterValues { it.learnedAt != null }.keys)
            val playable = BADGES.map { it.id }.toSet() - setOf("daily_player", "collector", "quiz_whiz")
            assertEquals(playable, app.game.achievements.first())
        }
    }
}

package com.wordhunt.englishmaster

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wordhunt.englishmaster.data.repository.BADGES
import com.wordhunt.englishmaster.progression.LevelCatalog
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Draws the main screens on different devices and saves them in app/build/screenshots for people to look at. */
@RunWith(AndroidJUnit4::class)
class ScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val app = TestApp()

    private fun shoot(name: String) {
        rule.waitForIdle()
        val file = File(System.getProperty("screenshots.dir")!!, "$name.png").apply { parentFile!!.mkdirs() }
        val view = rule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 90, it) }
    }

    private fun finish(levels: IntRange) = runBlocking {
        for (n in levels) {
            val level = app.content.level(LevelCatalog.levelId(n))!!
            var state = app.game.open(level).state
            if (n % 4 == 0) state = state.useHint()!!
            level.targets.forEach { state = state.select(it.start, it.end).first }
            app.game.complete(state, 45)
        }
    }

    private fun start() {
        rule.setContent { WordHuntRoot(app.container) }
        rule.waitForText("Daily challenge")
    }

    private fun tour(prefix: String, finished: Int) {
        if (finished > 0) finish(1..finished)
        start()
        shoot("$prefix-home")
        rule.tap(if (finished == 0) "Play" else "Continue")
        val level = runBlocking { app.content.level(LevelCatalog.levelId(finished + 1))!! }
        rule.waitForGrid()
        level.targets.take(level.targets.size / 2).forEach { rule.drag(level, it.start, it.end) }
        rule.tap("Hint (")
        shoot("$prefix-game")
        rule.solve(level)
        shoot("$prefix-complete")
        rule.tap("Learn words")
        rule.waitForText("Meaning")
        shoot("$prefix-learn")
    }

    @Test fun phone() {
        tour("phone", 11)
        rule.tap("Skip")
        rule.tap("Quick quiz")
        rule.waitForText("Which word")
        shoot("phone-quiz")
        rule.tap("Back")
        rule.tap("Back")
        rule.waitForText("Word Garden")
        shoot("phone-map")
    }

    @Test fun otherScreens() {
        finish(1..60)
        start()
        for ((button, wait) in listOf(
            "Worlds" to "Word Garden", "Daily challenge" to "streak", "My words" to "Search", "Badges" to BADGES[0].title,
            "Stats" to "Campaign", "Shop" to "Premium", "Settings" to "Vibration",
        )) {
            rule.tap(button)
            rule.waitForText(wait)
            shoot("phone-" + button.lowercase().replace(' ', '-'))
            rule.tap("Back")
        }
    }

    @Test @Config(qualifiers = "w320dp-h533dp-hdpi") fun smallPhoneWithTheLargestGrid() = tour("small", 382)

    @Test @Config(qualifiers = "w393dp-h851dp-night-xhdpi") fun dark() = tour("dark", 205)

    @Test @Config(qualifiers = "w1280dp-h800dp-land-mdpi") fun tablet() = tour("tablet", 330)

    @Test @Config(qualifiers = "w393dp-h851dp-xhdpi", fontScale = 1.6f) fun largeText() = tour("largetext", 330)
}

package com.wordhunt.englishmaster

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.wordhunt.englishmaster.model.Cell
import com.wordhunt.englishmaster.model.Level

typealias Rule = AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity>

private const val WAIT = 20_000L

/** Drags a finger across the real board, through a few points in between like a real hand. */
fun Rule.drag(level: Level, from: Cell, to: Cell) {
    onNodeWithTag("grid").performTouchInput {
        val cell = width / level.gridSize.toFloat()
        val a = Offset((from.col + 0.5f) * cell, (from.row + 0.5f) * cell)
        val b = Offset((to.col + 0.5f) * cell, (to.row + 0.5f) * cell)
        down(a)
        for (i in 1..4) moveTo(a + (b - a) * (i / 4f), delayMillis = 8)
        up()
    }
}

fun Rule.waitForGrid() = waitUntil(WAIT) { onAllNodesWithTag("grid").fetchSemanticsNodes().isNotEmpty() }

fun Rule.waitForText(text: String) = waitUntil(WAIT) {
    onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty() ||
        onAllNodes(hasContentDescription(text, substring = true)).fetchSemanticsNodes().isNotEmpty()
}

fun Rule.tap(text: String) {
    waitForText(text)
    // Buttons first, so a sentence that happens to contain the same words is not tapped instead.
    val matches = hasText(text, substring = true) or hasContentDescription(text, substring = true)
    val buttons = onAllNodes(matches and hasClickAction())
    val node: SemanticsNodeInteraction = if (buttons.fetchSemanticsNodes().isNotEmpty()) buttons[0] else onAllNodes(matches)[0]
    if (!node.isDisplayed()) node.performScrollTo()
    node.performClick()
    waitForIdle()
}

fun Rule.solve(level: Level) {
    waitForGrid()
    level.targets.forEachIndexed { i, t -> if (i % 2 == 0) drag(level, t.start, t.end) else drag(level, t.end, t.start) }
    waitForText("complete!")
}

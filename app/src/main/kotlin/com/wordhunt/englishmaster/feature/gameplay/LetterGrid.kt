package com.wordhunt.englishmaster.feature.gameplay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import com.wordhunt.englishmaster.core.design.HighlightColors
import com.wordhunt.englishmaster.core.design.Ink
import com.wordhunt.englishmaster.core.design.LocalGameColors
import com.wordhunt.englishmaster.core.design.LocalReducedMotion
import com.wordhunt.englishmaster.core.design.Nunito
import com.wordhunt.englishmaster.model.Cell
import com.wordhunt.englishmaster.puzzle.PuzzleState
import com.wordhunt.englishmaster.puzzle.Selection

/**
 * The letter board. Drag from the first letter to the last, or tap the first and then the last.
 * Letting go outside the board cancels. With [accessible] on, every cell is also a button that a
 * screen reader can reach.
 */
@Composable
fun LetterGrid(
    puzzle: PuzzleState,
    miss: Miss?,
    accessible: Boolean,
    onSelect: (Cell, Cell) -> Unit,
    modifier: Modifier = Modifier,
) {
    val level = puzzle.level
    val n = level.gridSize
    val colors = LocalGameColors.current
    val reducedMotion = LocalReducedMotion.current
    val select by rememberUpdatedState(onSelect)

    var dragStart by remember(level.levelId) { mutableStateOf<Cell?>(null) }
    var dragEnd by remember(level.levelId) { mutableStateOf<Cell?>(null) }
    // First cell of a tap-tap selection.
    var anchor by remember(level.levelId) { mutableStateOf<Cell?>(null) }

    val newest = remember(level.levelId) { Animatable(1f) }
    LaunchedEffect(puzzle.found.size) {
        if (puzzle.found.isEmpty() || reducedMotion) return@LaunchedEffect
        newest.snapTo(0f)
        newest.animateTo(1f, tween(180))
    }
    val missFade = remember(level.levelId) { Animatable(0f) }
    LaunchedEffect(miss?.id) {
        if (miss == null) return@LaunchedEffect
        missFade.snapTo(1f)
        missFade.animateTo(0f, tween(220))
    }

    fun tap(cell: Cell) {
        val first = anchor
        when {
            first == null -> anchor = cell
            first == cell -> anchor = null
            Selection.path(first, cell) == null -> anchor = cell
            else -> { anchor = null; select(first, cell) }
        }
    }

    val measurer = rememberTextMeasurer(cacheSize = 64)
    val covered = remember(puzzle.found) { puzzle.found.flatMapTo(HashSet()) { Selection.path(it.start, it.end).orEmpty() } }
    val hinted = remember(puzzle.hints) { puzzle.revealedCells }

    Box(modifier.aspectRatio(1f).testTag("grid")) {
        Canvas(
            Modifier.fillMaxSize().pointerInput(level.levelId) {
                fun rowCol(p: Offset) = p.y / size.height * n to p.x / size.width * n
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val (r, c) = rowCol(down.position)
                    val start = Cell(r.toInt().coerceIn(0, n - 1), c.toInt().coerceIn(0, n - 1))
                    down.consume()
                    dragStart = start
                    dragEnd = start
                    var moved = false
                    try {
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            val (row, col) = rowCol(change.position)
                            val end = Selection.snapEnd(start, row, col, n)
                            if (end != start) moved = true
                            dragEnd = end
                            change.consume()
                            if (!change.pressed) {
                                val inside = row >= 0 && row < n && col >= 0 && col < n
                                if (!moved) tap(start) else if (inside && end != start) {
                                    anchor = null
                                    select(start, end)
                                }
                                break
                            }
                        }
                    } finally {
                        dragStart = null
                        dragEnd = null
                    }
                }
            },
        ) {
            val cell = size.width / n
            drawRoundRect(colors.board, cornerRadius = CornerRadius(cell * 0.35f))
            for (i in 1 until n) {
                drawLine(colors.boardLine, Offset(i * cell, cell * 0.15f), Offset(i * cell, size.height - cell * 0.15f), 1f)
                drawLine(colors.boardLine, Offset(cell * 0.15f, i * cell), Offset(size.width - cell * 0.15f, i * cell), 1f)
            }
            puzzle.found.forEachIndexed { i, word ->
                val index = level.targets.indexOfFirst { it.wordId == word.wordId }
                val growth = if (i == puzzle.found.lastIndex) newest.value else 1f
                capsule(word.start, word.end, cell, HighlightColors[index % HighlightColors.size], growth, outlined = index >= HighlightColors.size)
            }
            if (miss != null && missFade.value > 0f) {
                capsule(miss.start, miss.end, cell, Color(0xFF9A96B5).copy(alpha = 0.55f * missFade.value))
            }
            val from = dragStart ?: anchor
            val to = dragEnd ?: anchor
            if (from != null && to != null) {
                capsule(from, to, cell, HighlightColors[puzzle.found.size % HighlightColors.size].copy(alpha = 0.75f))
                for (end in setOf(from, to)) drawCircle(Ink.copy(alpha = 0.35f), cell * 0.40f, center(end, cell), style = Stroke(cell * 0.05f))
            }
            for (hint in hinted) {
                drawCircle(Color(0xFFFFC93C), cell * 0.40f, center(hint, cell))
                drawCircle(Ink, cell * 0.40f, center(hint, cell), style = Stroke(cell * 0.05f))
            }
            val dragging = if (from != null && to != null) Selection.path(from, to)?.toSet() ?: setOf(from) else emptySet()
            // Sized from the cell, not from the font-scale setting: the letters already fill the cell.
            val style = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Bold, fontSize = (cell * 0.58f).toSp())
            for (row in 0 until n) for (col in 0 until n) {
                val here = Cell(row, col)
                val onColour = here in covered || here in dragging || here in hinted
                val glyph: TextLayoutResult = measurer.measure(level.letterAt(here).toString(), style, constraints = Constraints())
                val at = center(here, cell) - Offset(glyph.size.width / 2f, glyph.size.height / 2f)
                drawText(glyph, if (onColour) Ink else colors.boardLetter, at)
            }
        }
        if (accessible) {
            Column(Modifier.fillMaxSize()) {
                for (row in 0 until n) Row(Modifier.weight(1f)) {
                    for (col in 0 until n) {
                        val here = Cell(row, col)
                        Box(
                            Modifier.weight(1f).fillMaxSize().semantics {
                                contentDescription = "${level.letterAt(here)}, row ${row + 1}, column ${col + 1}"
                                stateDescription = when (here) {
                                    anchor -> "start of selection"
                                    in covered -> "part of a found word"
                                    in hinted -> "hint"
                                    else -> ""
                                }
                                onClick(if (anchor == null) "start a word here" else "end the word here") { tap(here); true }
                            },
                        )
                    }
                }
            }
        }
    }
}

private fun center(cell: Cell, size: Float) = Offset((cell.col + 0.5f) * size, (cell.row + 0.5f) * size)

private fun DrawScope.capsule(start: Cell, end: Cell, cell: Float, color: Color, growth: Float = 1f, outlined: Boolean = false) {
    val a = center(start, cell)
    val b = center(end, cell).let { a + (it - a) * growth }
    val width = cell * 0.78f
    if (outlined) drawLine(lerp(color, Ink, 0.7f), a, b, width + cell * 0.10f, StrokeCap.Round)
    // A zero-length line draws nothing on some devices, so a single cell is a circle.
    if (a == b) drawCircle(color, width / 2, a) else drawLine(color, a, b, width, StrokeCap.Round)
}

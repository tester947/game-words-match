package com.wordhunt.englishmaster.puzzle

import com.wordhunt.englishmaster.model.Cell
import com.wordhunt.englishmaster.model.Level
import com.wordhunt.englishmaster.model.Target

data class FoundTarget(val wordId: String, val start: Cell, val end: Cell)

/** How much of a word has been given away: first its starting cell, then its last cell too. */
enum class HintStage { START, ENDS }

sealed interface SelectionResult {
    data class Correct(val target: Target) : SelectionResult
    data object AlreadyFound : SelectionResult
    data object Incorrect : SelectionResult

    /** Not a real attempt: a single cell, a crooked line or something shorter than any word. */
    data object Ignored : SelectionResult
}

/** Immutable state of a puzzle in play. All game rules live here, away from the UI. */
data class PuzzleState(
    val level: Level,
    val found: List<FoundTarget> = emptyList(),
    val mistakes: Int = 0,
    val hintsUsed: Int = 0,
    val hints: Map<String, HintStage> = emptyMap(),
) {
    private val foundIds: Set<String> = found.mapTo(HashSet()) { it.wordId }

    val remaining: List<Target> get() = level.targets.filterNot { it.wordId in foundIds }
    val isComplete: Boolean get() = foundIds.size == level.targets.size
    fun isFound(wordId: String) = wordId in foundIds

    fun select(start: Cell, end: Cell): Pair<PuzzleState, SelectionResult> {
        if (start !in level || end !in level) return this to SelectionResult.Ignored
        val path = Selection.path(start, end)
        if (path == null || path.size < level.minWordLength) return this to SelectionResult.Ignored
        val text = path.map(level::letterAt).joinToString("")
        val reversed = text.reversed()
        val target = level.targets.firstOrNull { it.text == text || it.text == reversed }
            ?: return copy(mistakes = mistakes + 1) to SelectionResult.Incorrect
        if (isFound(target.wordId)) return this to SelectionResult.AlreadyFound
        val next = copy(
            found = found + FoundTarget(target.wordId, start, end),
            hints = hints - target.wordId,
        )
        return next to SelectionResult.Correct(target)
    }

    /** Reveals more of one unfound word, or returns null when there is nothing left to reveal. */
    fun useHint(): PuzzleState? {
        val open = remaining
        val target = open.firstOrNull { hints[it.wordId] == HintStage.START }
            ?: open.firstOrNull { it.wordId !in hints }
            ?: return null
        val stage = if (hints[target.wordId] == null) HintStage.START else HintStage.ENDS
        return copy(hintsUsed = hintsUsed + 1, hints = hints + (target.wordId to stage))
    }

    /** Cells the hints have revealed so far. */
    val revealedCells: Set<Cell>
        get() = level.targets.flatMapTo(HashSet()) {
            when (hints[it.wordId]) {
                null -> emptyList()
                HintStage.START -> listOf(it.start)
                HintStage.ENDS -> listOf(it.start, it.end)
            }
        }
}

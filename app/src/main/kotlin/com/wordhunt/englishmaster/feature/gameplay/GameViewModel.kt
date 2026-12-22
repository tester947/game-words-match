package com.wordhunt.englishmaster.feature.gameplay

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordhunt.englishmaster.AppContainer
import com.wordhunt.englishmaster.data.repository.Completion
import com.wordhunt.englishmaster.data.repository.GameRepository
import com.wordhunt.englishmaster.data.repository.SavedGame
import com.wordhunt.englishmaster.model.Cell
import com.wordhunt.englishmaster.model.Level
import com.wordhunt.englishmaster.model.LevelMode
import com.wordhunt.englishmaster.model.TimerMode
import com.wordhunt.englishmaster.model.Word
import com.wordhunt.englishmaster.platform.analytics.Event
import com.wordhunt.englishmaster.platform.audio.Sfx
import com.wordhunt.englishmaster.puzzle.PuzzleState
import com.wordhunt.englishmaster.puzzle.SelectionResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class GameDialog { NONE, PAUSED, OUT_OF_HINTS, TIME_UP }

/** A wrong selection, kept just long enough to fade out. [id] changes every time so repeats animate too. */
data class Miss(val start: Cell, val end: Cell, val id: Int)

data class GameUi(
    val puzzle: PuzzleState,
    val words: Map<String, Word>,
    val seconds: Int,
    val dialog: GameDialog = GameDialog.NONE,
    val timeUpSeen: Boolean = false,
    val miss: Miss? = null,
    val completion: Completion? = null,
    val message: String? = null,
) {
    val level: Level get() = puzzle.level
    val freeHints: Int get() = (level.hintsAllowed - puzzle.hintsUsed).coerceAtLeast(0)
    val secondsLeft: Int? get() = if (level.timerMode == TimerMode.NONE) null else (level.timeLimitSeconds - seconds).coerceAtLeast(0)
}

sealed interface GameScreenState {
    data object Loading : GameScreenState
    data object Unavailable : GameScreenState
    data class Playing(val ui: GameUi) : GameScreenState
}

class GameViewModel(private val app: AppContainer, private val levelId: String) : ViewModel() {
    val state = MutableStateFlow<GameScreenState>(GameScreenState.Loading)
    private var ticker: Job? = null
    private var visible = false

    // Saves run one at a time and in order, so an older save can never land after a newer one.
    private val saves = Mutex()

    private val ui: GameUi? get() = (state.value as? GameScreenState.Playing)?.ui

    init {
        viewModelScope.launch {
            val level = app.content.level(levelId)
            if (level == null || !app.game.isUnlocked(level)) {
                state.value = GameScreenState.Unavailable
                return@launch
            }
            show(app.game.open(level), app.content.wordMap())
            app.analytics.log(Event.LEVEL_STARTED, levelId)
            // The app may have been closed between the last word and the result screen.
            ui?.let { if (it.puzzle.isComplete) finish(it) }
        }
    }

    private fun show(game: SavedGame, words: Map<String, Word>) {
        state.value = GameScreenState.Playing(GameUi(game.state, words, game.elapsedSeconds))
        updateTicker()
    }

    private fun change(block: (GameUi) -> GameUi) =
        state.update { if (it is GameScreenState.Playing) GameScreenState.Playing(block(it.ui)) else it }

    fun onSelect(start: Cell, end: Cell) {
        val now = ui ?: return
        if (now.completion != null || now.puzzle.isComplete || now.dialog != GameDialog.NONE) return
        val (next, result) = now.puzzle.select(start, end)
        when (result) {
            is SelectionResult.Correct -> {
                change { it.copy(puzzle = next, miss = null) }
                app.analytics.log(Event.WORD_FOUND, result.target.wordId)
                if (next.isComplete) updateTicker() else app.audio.play(Sfx.FOUND)
                save { app.game.saveFound(next, now.seconds) }
                if (next.isComplete) app.scope.launch { ui?.let { finish(it) } }
            }
            SelectionResult.Incorrect -> {
                change { it.copy(puzzle = next, miss = Miss(start, end, (it.miss?.id ?: 0) + 1)) }
                app.audio.play(Sfx.MISS)
                save { app.game.saveMistake(next, now.seconds) }
            }
            SelectionResult.AlreadyFound, SelectionResult.Ignored -> Unit
        }
    }

    private suspend fun finish(done: GameUi) {
        val completion = saves.withLock { app.game.complete(done.puzzle, done.seconds) } ?: return
        app.audio.play(Sfx.COMPLETE)
        app.ads.onLevelFinished()
        app.analytics.log(Event.LEVEL_COMPLETED, "$levelId stars=${completion.result.stars}")
        if (done.level.mode == LevelMode.DAILY && done.level.levelNumber == 0) app.analytics.log(Event.DAILY_CHALLENGE_COMPLETED, levelId)
        change { it.copy(completion = completion) }
    }

    fun onHint() {
        val now = ui ?: return
        if (now.puzzle.useHint() == null) return change { it.copy(message = "Every word left already shows its first and last letter.") }
        viewModelScope.launch {
            if (now.freeHints > 0 || app.game.useExtraHint()) revealHint() else openDialog(GameDialog.OUT_OF_HINTS)
        }
    }

    private fun revealHint() {
        val now = ui ?: return
        val next = now.puzzle.useHint() ?: return
        change { it.copy(puzzle = next, dialog = GameDialog.NONE) }
        app.audio.play(Sfx.HINT)
        app.analytics.log(Event.HINT_USED, levelId)
        save { app.game.saveGame(next, now.seconds) }
    }

    fun onBuyHint() {
        viewModelScope.launch {
            if (app.game.buyHint() && app.game.useExtraHint()) revealHint()
            else change { it.copy(message = "You need ${GameRepository.HINT_PRICE} coins for a hint.") }
        }
    }

    fun onRewardedAdClosed(earned: Boolean) {
        viewModelScope.launch {
            if (!earned) return@launch change { it.copy(message = "No hint this time. The ad was closed early or could not play.") }
            app.game.addHints(GameRepository.HINTS_PER_AD)
            app.analytics.log(Event.AD_REWARD_GRANTED, "hints=${GameRepository.HINTS_PER_AD}")
            if (app.game.useExtraHint()) revealHint()
        }
    }

    fun openDialog(dialog: GameDialog) {
        change { it.copy(dialog = dialog) }
        updateTicker()
        saveProgress()
    }

    fun closeDialog() {
        change { it.copy(dialog = GameDialog.NONE, timeUpSeen = it.timeUpSeen || it.dialog == GameDialog.TIME_UP) }
        updateTicker()
    }

    fun onRestart() {
        val now = ui ?: return
        viewModelScope.launch { show(saves.withLock { app.game.restart(now.level) }, now.words) }
    }

    fun onMessageShown() = change { it.copy(message = null) }

    /** The clock only runs while the puzzle is on screen, so nothing is left ticking in the background. */
    fun onVisible(isVisible: Boolean) {
        visible = isVisible
        updateTicker()
        if (!isVisible) saveProgress()
    }

    private fun updateTicker() {
        val now = ui
        val run = visible && now != null && now.dialog == GameDialog.NONE && !now.puzzle.isComplete
        if (!run) {
            ticker?.cancel()
            ticker = null
        } else if (ticker?.isActive != true) {
            ticker = viewModelScope.launch {
                while (true) {
                    delay(1000)
                    tick()
                }
            }
        }
    }

    private fun tick() {
        change { it.copy(seconds = it.seconds + 1) }
        val now = ui ?: return
        if (now.level.timerMode == TimerMode.COUNTDOWN && now.seconds == now.level.timeLimitSeconds + 1 && !now.timeUpSeen) {
            openDialog(GameDialog.TIME_UP)
        }
    }

    private fun saveProgress() {
        val now = ui ?: return
        if (!now.puzzle.isComplete) save { app.game.saveGame(now.puzzle, now.seconds) }
    }

    /** Runs in the app's scope, so leaving the screen does not cancel a save half way. */
    private fun save(block: suspend () -> Unit) {
        app.scope.launch { saves.withLock { block() } }
    }
}

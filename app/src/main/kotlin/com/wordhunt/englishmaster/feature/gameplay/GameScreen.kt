package com.wordhunt.englishmaster.feature.gameplay

import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wordhunt.englishmaster.core.LocalApp
import com.wordhunt.englishmaster.core.LocalSettings
import com.wordhunt.englishmaster.core.appViewModel
import com.wordhunt.englishmaster.core.design.GameButton
import com.wordhunt.englishmaster.core.design.HighlightColors
import com.wordhunt.englishmaster.core.design.Ink
import com.wordhunt.englishmaster.core.design.Loading
import com.wordhunt.englishmaster.core.design.Page
import com.wordhunt.englishmaster.core.design.ProgressLine
import com.wordhunt.englishmaster.core.design.SoftButton
import com.wordhunt.englishmaster.core.findActivity
import com.wordhunt.englishmaster.core.util.formatTime
import com.wordhunt.englishmaster.data.local.CurrencyBalance
import com.wordhunt.englishmaster.data.repository.GameRepository
import com.wordhunt.englishmaster.model.Level
import com.wordhunt.englishmaster.model.LevelMode
import com.wordhunt.englishmaster.model.Target
import com.wordhunt.englishmaster.model.Word
import com.wordhunt.englishmaster.progression.LevelCatalog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun GameScreen(levelId: String, onExit: () -> Unit, onLearn: () -> Unit, onNext: (Int) -> Unit) {
    val model = appViewModel(levelId) { GameViewModel(it, levelId) }
    val screen by model.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(model) {
        model.onVisible(true)
        onPauseOrDispose { model.onVisible(false) }
    }
    when (val state = screen) {
        GameScreenState.Loading -> Loading()
        GameScreenState.Unavailable -> Page("Level locked", onExit) {
            Text("Finish the level before this one to open it.", Modifier.padding(24.dp))
        }
        is GameScreenState.Playing -> {
            val completion = state.ui.completion
            if (completion != null) {
                BackHandler(onBack = onExit)
                CompletionScreen(state.ui.level, completion, onLearn, onNext, onExit)
            } else {
                BackHandler { model.openDialog(GameDialog.PAUSED) }
                PuzzleScreen(state.ui, model)
                Dialogs(state.ui, model, onExit)
            }
        }
    }
}

fun levelTitle(level: Level): String = if (level.levelNumber == 0) "Daily Challenge" else "Level ${level.levelNumber}"

private fun levelSubtitle(level: Level): String = when (level.mode) {
    LevelMode.OPPOSITES -> "Find each word's opposite"
    LevelMode.SPELLING -> "Find the words with missing vowels"
    LevelMode.IDIOMS -> "Find the word missing from each idiom"
    LevelMode.ULTIMATE -> "Ultimate Mix"
    LevelMode.MASTERY -> "Mastery round"
    LevelMode.DAILY -> "Daily Word Hunt"
    LevelMode.CLASSIC -> LevelCatalog.worldOf(level.levelNumber).title
}

@Composable
private fun PuzzleScreen(ui: GameUi, model: GameViewModel) {
    val balance by LocalApp.current.game.balance.collectAsState(CurrencyBalance())
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 12.dp)) {
            val width = maxWidth
            val height = maxHeight
            val wide = width > height
            val grid = @Composable { modifier: Modifier ->
                LetterGrid(ui.puzzle, ui.miss, rememberTouchExploration(), model::onSelect, modifier)
            }
            if (wide) {
                Row(Modifier.fillMaxSize().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    grid(Modifier.size(min(height - 16.dp, width * 0.55f)).align(Alignment.CenterVertically))
                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        TopBar(ui, model)
                        WordList(ui, Modifier.weight(1f))
                        HintBar(ui, balance.extraHints, model)
                    }
                }
            } else {
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    TopBar(ui, model)
                    grid(Modifier.size(min(width, height * 0.62f)))
                    Spacer(Modifier.height(10.dp))
                    WordList(ui, Modifier.weight(1f), compact = height < 640.dp)
                    HintBar(ui, balance.extraHints, model)
                }
            }
        }
    }
}

@Composable
private fun TopBar(ui: GameUi, model: GameViewModel) {
    Column(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton({ model.openDialog(GameDialog.PAUSED) }) { Icon(Icons.Rounded.Pause, "Pause") }
            Column(Modifier.weight(1f).padding(horizontal = 4.dp)) {
                Text(levelTitle(ui.level), style = MaterialTheme.typography.titleLarge)
                Text(levelSubtitle(ui.level), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            ui.secondsLeft?.let { left ->
                val urgent = left <= 20
                Row(
                    Modifier.clip(RoundedCornerShape(50))
                        .background(if (urgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .clearAndSetSemantics { contentDescription = "${formatTime(left)} left" },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val tint = if (urgent) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimaryContainer
                    Icon(Icons.Rounded.Timer, null, Modifier.size(18.dp), tint)
                    Text(" ${formatTime(left)}", color = tint, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        val found = ui.puzzle.found.size
        val total = ui.level.targets.size
        Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            ProgressLine(found, total, Modifier.weight(1f))
            Text(
                "$found / $total",
                Modifier.padding(start = 10.dp).testTag("progress")
                    .semantics { liveRegion = LiveRegionMode.Polite; contentDescription = "$found of $total words found" },
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
private fun WordList(ui: GameUi, modifier: Modifier, compact: Boolean = false) {
    // Short screens cannot show every word at once, so the ones still to find come first.
    val order = ui.level.targets.withIndex().let { all -> if (compact) all.sortedBy { ui.puzzle.isFound(it.value.wordId) } else all }
    FlowRow(
        modifier.fillMaxWidth().verticalScroll(rememberScrollState()).testTag("words"),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
    ) {
        for ((i, target) in order) {
            val found = ui.puzzle.isFound(target.wordId)
            WordChip(chipLabel(ui.level, target, ui.words[target.wordId], found), found, i, compact)
        }
    }
}

/** What the list shows: the word or phrase itself, or a clue until it has been found. */
internal fun chipLabel(level: Level, target: Target, word: Word?, found: Boolean): String {
    val clue = target.clue
    return when {
        clue == null || (found && level.mode != LevelMode.IDIOMS) -> word?.displayWord?.uppercase() ?: target.text
        found -> word?.displayWord ?: target.text
        else -> clue
    }
}

@Composable
private fun WordChip(label: String, found: Boolean, index: Int, compact: Boolean) {
    val color = if (found) HighlightColors[index % HighlightColors.size] else MaterialTheme.colorScheme.surface
    Surface(shape = RoundedCornerShape(12.dp), color = color, shadowElevation = if (found) 0.dp else 1.dp) {
        Row(
            Modifier.padding(horizontal = if (compact) 8.dp else 12.dp, vertical = if (compact) 4.dp else 7.dp)
                .clearAndSetSemantics { contentDescription = if (found) "$label, found" else label },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (found) Icon(Icons.Rounded.Check, null, Modifier.size(18.dp).padding(end = 2.dp), tint = Ink)
            Text(
                label,
                style = MaterialTheme.typography.titleSmall,
                color = if (found) Ink else MaterialTheme.colorScheme.onSurface,
                textDecoration = if (found) TextDecoration.LineThrough else null,
            )
        }
    }
}

@Composable
private fun HintBar(ui: GameUi, extraHints: Int, model: GameViewModel) {
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        ui.message?.let { message ->
            LaunchedEffect(message) { delay(4000); model.onMessageShown() }
            Text(
                message, Modifier.padding(bottom = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val left = ui.freeHints + extraHints
        SoftButton(if (left > 0) "Hint ($left)" else "Get a hint", model::onHint, Modifier.width(220.dp), Icons.Rounded.Lightbulb)
    }
}

@Composable
private fun Dialogs(ui: GameUi, model: GameViewModel, onExit: () -> Unit) {
    when (ui.dialog) {
        GameDialog.NONE -> Unit
        GameDialog.PAUSED -> PauseDialog(model, onExit)
        GameDialog.OUT_OF_HINTS -> HintDialog(ui, model)
        GameDialog.TIME_UP -> AlertDialog(
            onDismissRequest = model::closeDialog,
            title = { Text("Time's up!") },
            text = { Text("You found ${ui.puzzle.found.size} of ${ui.level.targets.size} words. Keep going without the clock for up to two stars, or start again.") },
            confirmButton = { TextButton(model::closeDialog) { Text("Keep going") } },
            dismissButton = { TextButton(model::onRestart) { Text("Start again") } },
        )
    }
}

@Composable
private fun PauseDialog(model: GameViewModel, onExit: () -> Unit) {
    val app = LocalApp.current
    val settings = LocalSettings.current
    AlertDialog(
        onDismissRequest = model::closeDialog,
        title = { Text("Paused") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Your progress is saved.")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Sound effects", Modifier.weight(1f))
                    Switch(
                        settings.sound,
                        { on -> app.scope.launch { app.game.updateSettings { it.copy(sound = on) } } },
                        Modifier.semantics { contentDescription = "Sound effects" },
                    )
                }
                GameButton("Resume", model::closeDialog)
                SoftButton("Start again", model::onRestart)
                SoftButton("Exit to map", onExit)
            }
        },
        confirmButton = {},
    )
}

@Composable
private fun HintDialog(ui: GameUi, model: GameViewModel) {
    val app = LocalApp.current
    val activity = LocalContext.current.findActivity()
    val adReady by app.ads.rewardedReady.collectAsState()
    val balance by app.game.balance.collectAsState(CurrencyBalance())
    AlertDialog(
        onDismissRequest = model::closeDialog,
        title = { Text("Need a hint?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("You have used this level's free hints.")
                GameButton(
                    if (adReady) "Watch an ad for ${GameRepository.HINTS_PER_AD} hints" else "No ad available right now",
                    { if (activity != null) app.ads.showRewarded(activity, model::onRewardedAdClosed) },
                    icon = Icons.Rounded.PlayCircle, enabled = adReady,
                )
                SoftButton(
                    "Use ${GameRepository.HINT_PRICE} coins (you have ${balance.softCurrency})", model::onBuyHint,
                    icon = Icons.Rounded.MonetizationOn, enabled = balance.softCurrency >= GameRepository.HINT_PRICE,
                )
                ui.message?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            }
        },
        confirmButton = { TextButton(model::closeDialog) { Text("Not now") } },
    )
}

/** True while a screen reader such as TalkBack is exploring by touch. */
@Composable
private fun rememberTouchExploration(): Boolean {
    val manager = LocalContext.current.getSystemService(AccessibilityManager::class.java) ?: return false
    var on by remember { mutableStateOf(manager.isTouchExplorationEnabled) }
    DisposableEffect(manager) {
        val listener = AccessibilityManager.TouchExplorationStateChangeListener { on = it }
        manager.addTouchExplorationStateChangeListener(listener)
        onDispose { manager.removeTouchExplorationStateChangeListener(listener) }
    }
    return on
}

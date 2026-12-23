package com.wordhunt.englishmaster.feature.learning

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wordhunt.englishmaster.core.LocalApp
import com.wordhunt.englishmaster.core.LocalSettings
import com.wordhunt.englishmaster.core.design.GameButton
import com.wordhunt.englishmaster.core.design.GameCard
import com.wordhunt.englishmaster.core.design.Loading
import com.wordhunt.englishmaster.core.design.Page
import com.wordhunt.englishmaster.core.design.ProgressLine
import com.wordhunt.englishmaster.core.design.SoftButton
import com.wordhunt.englishmaster.model.Level
import com.wordhunt.englishmaster.model.Word
import com.wordhunt.englishmaster.platform.analytics.Event
import com.wordhunt.englishmaster.platform.speech.Speaker
import com.wordhunt.englishmaster.progression.LevelCatalog
import kotlinx.coroutines.launch

/** One card per word from the level just played. No ads appear here. */
@Composable
fun LearningScreen(levelId: String, onQuiz: () -> Unit, onNext: (Int) -> Unit, onExit: () -> Unit) {
    val app = LocalApp.current
    val lesson by produceState<Pair<Level, List<Word>>?>(null, levelId) {
        val level = app.content.level(levelId) ?: return@produceState
        val words = app.content.wordMap()
        value = level to level.targets.mapNotNull { words[it.wordId] }
    }
    val (level, words) = lesson ?: return Loading()
    val states by app.game.vocabulary.collectAsState(emptyMap())
    val scope = rememberCoroutineScope()
    val pager = rememberPagerState { words.size }
    var furthest by rememberSaveable { mutableStateOf(0) }
    var skipped by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(pager.currentPage) {
        furthest = maxOf(furthest, pager.currentPage)
        app.analytics.log(Event.LEARNING_CARD_VIEWED, words[pager.currentPage].id)
    }
    DisposableEffect(Unit) {
        app.speaker.prepare()
        onDispose { app.speaker.stop() }
    }
    val finished = skipped || furthest >= words.lastIndex

    Page("You learned ${words.size} words", onExit, actions = {
        if (!finished) TextButton({ skipped = true }) { Text("Skip") }
    }) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            ProgressLine(furthest + 1, words.size)
            Text(
                "Word ${pager.currentPage + 1} of ${words.size}", Modifier.fillMaxWidth().padding(top = 8.dp),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
            )
        }
        HorizontalPager(pager, Modifier.weight(1f), verticalAlignment = Alignment.Top) { page ->
            val word = words[page]
            WordCard(word, states[word.id]?.isFavourite == true, Modifier.padding(20.dp)) {
                app.analytics.log(Event.WORD_FAVOURITED, word.id)
                app.scope.launch { app.game.toggleFavourite(word.id) }
            }
        }
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SoftButton("Previous", { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } }, Modifier.weight(1f), enabled = pager.currentPage > 0)
                GameButton("Next", { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } }, Modifier.weight(1f), enabled = pager.currentPage < words.lastIndex)
            }
            if (finished) {
                SoftButton("Quick quiz", onQuiz, icon = Icons.Rounded.Quiz)
                val next = if (level.levelNumber == 0) null else LevelCatalog.next(level.levelNumber)
                if (next != null) GameButton("Next level", { onNext(next) }, color = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary)
                else GameButton("Finish", onExit, color = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary)
            }
        }
    }
}

/** Word, meaning, example, voice and favourite. Also used by My Words. */
@Composable
fun WordCard(word: Word, favourite: Boolean, modifier: Modifier = Modifier, scrollable: Boolean = true, onFavourite: () -> Unit) {
    val app = LocalApp.current
    val rate = LocalSettings.current.speechRate
    val speechOn = LocalSettings.current.speech
    val voice by app.speaker.status.collectAsState()
    Column(if (scrollable) modifier.verticalScroll(rememberScrollState()) else modifier) {
        GameCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(word.displayWord, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                    Text(word.partOfSpeech, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (speechOn && voice != Speaker.Status.UNAVAILABLE) {
                    IconButton({ app.speaker.speak(word.displayWord, rate) }) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, "Hear ${word.displayWord}", tint = MaterialTheme.colorScheme.primary)
                    }
                }
                IconButton(onFavourite) {
                    Icon(
                        if (favourite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        if (favourite) "Remove ${word.displayWord} from My Words" else "Add ${word.displayWord} to My Words",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Label("Meaning")
            Text(word.meaning, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(16.dp))
            Label("Example")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(emphasised(word), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                if (speechOn && voice == Speaker.Status.READY) {
                    IconButton({ app.speaker.speak(word.example, rate) }) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, "Hear the example", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (speechOn && voice == Speaker.Status.UNAVAILABLE) {
                Spacer(Modifier.height(12.dp))
                Text("This phone has no English voice installed, so words cannot be read aloud.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun Label(text: String) =
    Text(text, Modifier.padding(bottom = 2.dp), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)

private fun emphasised(word: Word) = buildAnnotatedString {
    append(word.example)
    val at = word.example.indexOf(word.displayWord, ignoreCase = true)
    if (at >= 0) addStyle(SpanStyle(fontWeight = FontWeight.Bold), at, at + word.displayWord.length)
}

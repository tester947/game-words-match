package com.wordhunt.englishmaster.feature.mywords

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wordhunt.englishmaster.core.LocalApp
import com.wordhunt.englishmaster.core.design.GameButton
import com.wordhunt.englishmaster.core.design.GameCard
import com.wordhunt.englishmaster.core.design.Page
import com.wordhunt.englishmaster.feature.learning.WordCard
import com.wordhunt.englishmaster.model.Word
import com.wordhunt.englishmaster.review.ReviewScheduler
import kotlinx.coroutines.launch

private enum class Filter(val label: String) { ALL("All learned"), FAVOURITES("Favourites"), DIFFICULT("Difficult"), DUE("To review") }

@Composable
fun MyWordsScreen(onBack: () -> Unit, onReview: () -> Unit) {
    val app = LocalApp.current
    val words by produceState(emptyList<Word>()) { value = app.content.words().sortedBy { it.word } }
    val states by app.game.vocabulary.collectAsState(emptyMap())
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(Filter.ALL) }
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    DisposableEffect(Unit) {
        app.speaker.prepare()
        onDispose { app.speaker.stop() }
    }
    val now = app.clock.now()
    val known = words.filter { states[it.id]?.let { s -> s.learnedAt != null || s.isFavourite } == true }
    fun matches(filter: Filter, word: Word): Boolean {
        val state = states.getValue(word.id)
        return when (filter) {
            Filter.ALL -> true
            Filter.FAVOURITES -> state.isFavourite
            Filter.DIFFICULT -> state.isDifficult
            Filter.DUE -> ReviewScheduler.isDue(state.reviewStage, state.lastReviewedAt, now)
        }
    }
    val due = known.count { matches(Filter.DUE, it) }
    val shown = known.filter { matches(filter, it) && (it.displayWord.contains(query.trim(), true) || it.meaning.contains(query.trim(), true)) }

    Page("My words", onBack) {
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            GameButton(if (due > 0) "Review ($due ready)" else "Nothing to review yet", onReview, icon = Icons.Rounded.Quiz, enabled = due > 0)
            OutlinedTextField(
                query, { query = it }, Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp),
                label = { Text("Search your words") }, leadingIcon = { Icon(Icons.Rounded.Search, null) },
            )
            Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                Filter.entries.forEach { FilterChip(filter == it, { filter = it }, { Text("${it.label} (${known.count { w -> matches(it, w) }})") }) }
            }
        }
        if (shown.isEmpty()) {
            Text(
                when {
                    known.isEmpty() -> "Finish a level and its words will appear here."
                    query.isNotBlank() -> "None of your words match \"$query\"."
                    filter == Filter.FAVOURITES -> "Tap the heart on a word to keep it here."
                    filter == Filter.DIFFICULT -> "Words you miss in a quiz appear here."
                    else -> "Nothing to review right now."
                },
                Modifier.padding(24.dp), style = MaterialTheme.typography.bodyLarge,
            )
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(shown, key = { it.id }) { word ->
                if (word.id == openId) {
                    WordCard(word, states[word.id]?.isFavourite == true, scrollable = false) { app.scope.launch { app.game.toggleFavourite(word.id) } }
                } else {
                    GameCard(Modifier.fillMaxWidth(), onClick = { openId = word.id }, padding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
                        Text(word.displayWord, style = MaterialTheme.typography.titleMedium)
                        Text(word.meaning, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

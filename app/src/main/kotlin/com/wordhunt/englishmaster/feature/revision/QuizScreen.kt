package com.wordhunt.englishmaster.feature.revision

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.wordhunt.englishmaster.AppContainer
import com.wordhunt.englishmaster.core.appViewModel
import com.wordhunt.englishmaster.core.design.GameButton
import com.wordhunt.englishmaster.core.design.GameCard
import com.wordhunt.englishmaster.core.design.Loading
import com.wordhunt.englishmaster.core.design.Owl
import com.wordhunt.englishmaster.core.design.Page
import com.wordhunt.englishmaster.core.design.ProgressLine
import com.wordhunt.englishmaster.core.design.SoftButton
import com.wordhunt.englishmaster.model.Word
import com.wordhunt.englishmaster.platform.analytics.Event
import com.wordhunt.englishmaster.platform.audio.Sfx
import com.wordhunt.englishmaster.review.QuestionType
import com.wordhunt.englishmaster.review.QuizBuilder
import com.wordhunt.englishmaster.review.QuizQuestion
import com.wordhunt.englishmaster.review.ReviewScheduler
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class QuizUi(
    val questions: List<QuizQuestion>? = null,
    val index: Int = 0,
    val chosen: Word? = null,
    val correct: Int = 0,
) {
    val done: Boolean get() = questions != null && index >= questions.size
}

/** [source] is a level ID, or [REVIEW] for the words that are due. */
class QuizViewModel(private val app: AppContainer, private val source: String) : ViewModel() {
    val state = MutableStateFlow(QuizUi())

    init {
        viewModelScope.launch {
            val all = app.content.words()
            val byId = app.content.wordMap()
            val saved = app.game.vocabulary.first()
            val now = app.clock.now()
            val words = if (source == REVIEW) {
                saved.values
                    .filter { (it.learnedAt != null || it.isFavourite) && ReviewScheduler.isDue(it.reviewStage, it.lastReviewedAt, now) }
                    .sortedWith(compareByDescending<com.wordhunt.englishmaster.data.local.VocabularyWord> { it.isDifficult }.thenBy { it.lastReviewedAt ?: 0 })
                    .take(10).mapNotNull { byId[it.wordId] }
            } else {
                app.content.level(source)?.targets?.mapNotNull { byId[it.wordId] }.orEmpty()
            }
            state.value = QuizUi(QuizBuilder.build(words, all, Random(now), count = if (source == REVIEW) 10 else 5))
        }
    }

    fun answer(word: Word) {
        val now = state.value
        val question = now.questions?.getOrNull(now.index) ?: return
        if (now.chosen != null) return
        val right = word.id == question.word.id
        state.update { it.copy(chosen = word, correct = it.correct + if (right) 1 else 0) }
        app.audio.play(if (right) Sfx.FOUND else Sfx.MISS)
        app.scope.launch { app.game.recordAnswer(question.word.id, right) }
    }

    fun next() {
        val now = state.value
        if (now.chosen == null) return
        val after = now.copy(index = now.index + 1, chosen = null)
        state.value = after
        if (after.done) {
            app.analytics.log(Event.REVISION_COMPLETED, "${after.correct}/${after.questions?.size}")
            app.scope.launch { app.game.finishQuiz(perfect = after.correct == after.questions?.size) }
        }
    }

    companion object {
        const val REVIEW = "review"
    }
}

@Composable
fun QuizScreen(source: String, onDone: () -> Unit) {
    val model = appViewModel(source) { QuizViewModel(it, source) }
    val ui by model.state.collectAsStateWithLifecycle()
    val questions = ui.questions ?: return Loading()
    Page(if (source == QuizViewModel.REVIEW) "Review" else "Quick quiz", onDone) {
        when {
            questions.isEmpty() -> Message("Nothing to review yet", "Words you learn come back here after a day, then less and less often.", onDone)
            ui.done -> Message(
                "${ui.correct} of ${questions.size} correct",
                if (ui.correct == questions.size) "Perfect! These words will come back in a few days."
                else "Good practice. The words you missed will come back soon.",
                onDone,
            )
            else -> Question(questions[ui.index], ui, questions.size, model)
        }
    }
}

@Composable
private fun Question(question: QuizQuestion, ui: QuizUi, total: Int, model: QuizViewModel) {
    val chosen = ui.chosen
    Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ProgressLine(ui.index, total)
        Text(
            if (question.type == QuestionType.MEANING_TO_WORD) "Which word means this?" else "Which word completes the sentence?",
            style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        GameCard(Modifier.fillMaxWidth()) { Text(question.prompt, style = MaterialTheme.typography.headlineSmall) }
        for (option in question.options) {
            val right = option.id == question.word.id
            when {
                chosen == null -> SoftButton(option.displayWord, { model.answer(option) })
                right -> GameButton("${option.displayWord}  ✓", {}, color = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary)
                else -> SoftButton(if (option.id == chosen.id) "${option.displayWord}  (your answer)" else option.displayWord, {}, enabled = false)
            }
        }
        if (chosen != null) {
            Text(
                if (chosen.id == question.word.id) "That's right!" else "Not quite. ${question.word.displayWord}: ${question.word.meaning}",
                Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodyLarge,
            )
            GameButton(if (ui.index == total - 1) "See result" else "Next question", model::next)
        }
    }
}

@Composable
private fun Message(title: String, body: String, onDone: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(28.dp), Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally) {
        Owl(Modifier.size(130.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Text(body, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        GameButton("Done", onDone)
    }
}

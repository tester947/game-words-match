package com.wordhunt.englishmaster.review

import com.wordhunt.englishmaster.model.Word
import kotlin.random.Random

/** Spaced repetition: a right answer waits longer before the next review, a wrong one starts again. */
object ReviewScheduler {
    private const val DAY = 24L * 60 * 60 * 1000
    private val waitDays = longArrayOf(0, 1, 3, 7, 14, 30)
    val maxStage = waitDays.lastIndex

    fun nextStage(stage: Int, correct: Boolean): Int = if (correct) (stage + 1).coerceAtMost(maxStage) else 0

    fun dueAt(stage: Int, lastReviewedAt: Long?): Long =
        if (lastReviewedAt == null) 0 else lastReviewedAt + waitDays[stage.coerceIn(0, maxStage)] * DAY

    fun isDue(stage: Int, lastReviewedAt: Long?, now: Long) = dueAt(stage, lastReviewedAt) <= now
}

enum class QuestionType { MEANING_TO_WORD, SENTENCE }

data class QuizQuestion(val word: Word, val type: QuestionType, val prompt: String, val options: List<Word>)

object QuizBuilder {
    const val BLANK = "_____"

    fun build(words: List<Word>, pool: List<Word>, random: Random, count: Int = 5): List<QuizQuestion> =
        words.distinctBy { it.id }.shuffled(random).take(count).mapIndexed { i, word ->
            val sentence = blankOut(word)
            val type = if (i % 2 == 1 && sentence != null) QuestionType.SENTENCE else QuestionType.MEANING_TO_WORD
            QuizQuestion(
                word,
                type,
                if (type == QuestionType.SENTENCE) sentence!! else word.meaning,
                (distractors(word, pool, random) + word).shuffled(random),
            )
        }

    /** Prefers wrong options of the same kind, so the grammar alone does not give the answer away. */
    private fun distractors(word: Word, pool: List<Word>, random: Random): List<Word> {
        val others = pool.filter { it.id != word.id && it.meaning != word.meaning }.distinctBy { it.id }.shuffled(random)
        return others.sortedBy {
            (if (it.partOfSpeech == word.partOfSpeech) 0 else 2) + (if (it.difficulty == word.difficulty) 0 else 1)
        }.take(3)
    }

    fun blankOut(word: Word): String? {
        val pattern = Regex("\\b${Regex.escape(word.displayWord)}\\b", RegexOption.IGNORE_CASE)
        return if (pattern.containsMatchIn(word.example)) pattern.replace(word.example, BLANK) else null
    }
}

package com.wordhunt.englishmaster.tools

import com.wordhunt.englishmaster.model.Vocabulary
import com.wordhunt.englishmaster.model.Word
import com.wordhunt.englishmaster.model.normalizeWord
import com.wordhunt.englishmaster.progression.LevelCatalog
import java.io.File

/** Raise this when a published level or word changes, so saved half-played puzzles are not restored onto a new grid. */
const val CONTENT_VERSION = 1

/** An idiom whose starred word is hidden in the Idiom Detective levels. */
data class IdiomKey(val word: Word, val key: String, val clue: String)

data class Opposite(val clue: Word, val answer: Word)

class Content(val vocabulary: Vocabulary, val idioms: List<IdiomKey>, val opposites: List<Opposite>)

/** Reads the hand-written files in content/ and rejects anything incomplete. */
object ContentReader {
    private val level = listOf("", "beginner", "beginner", "elementary", "intermediate", "intermediate", "advanced", "expert", "expert")

    fun read(dir: File): Content {
        val problems = ArrayList<String>()
        val words = ArrayList<Word>()
        val idioms = ArrayList<IdiomKey>()
        for (world in LevelCatalog.worlds.filter { it.id != LevelCatalog.BONUS_WORLD }) {
            File(dir, "vocabulary/${world.id}.txt").readLines().filter { it.isNotBlank() }.forEachIndexed { i, line ->
                val where = "${world.id}.txt:${i + 1}"
                val parts = line.split("|").map { it.trim() }
                if (parts.size != 4 || parts.any { it.isEmpty() }) {
                    problems += "$where needs word|part of speech|meaning|example"
                    return@forEachIndexed
                }
                val (raw, pos, meaning, example) = parts
                val display = raw.replace("*", "")
                val word = Word(
                    id = display.lowercase().replace(Regex("[^a-z]+"), "_").trim('_'),
                    word = normalizeWord(display),
                    displayWord = display,
                    partOfSpeech = pos,
                    meaning = meaning,
                    example = example,
                    difficulty = world.number,
                    tags = listOf(world.id, level[world.number], pos.replace(' ', '-')),
                )
                val whole = Regex("\\b${Regex.escape(display)}\\b", RegexOption.IGNORE_CASE)
                if (!whole.containsMatchIn(example)) problems += "$where example does not use \"$display\""
                if (whole.containsMatchIn(meaning)) problems += "$where explains \"$display\" with itself"
                if (word.word.length < 3) problems += "$where \"$display\" is too short"
                words += word
                Regex("\\*(.+?)\\*").find(raw)?.let {
                    idioms += IdiomKey(word, normalizeWord(it.groupValues[1]), raw.replace(it.value, "____"))
                }
            }
        }
        words.groupBy { it.word }.filterValues { it.size > 1 }.keys.forEach { problems += "$it is defined twice" }
        val byText = words.associateBy { it.word }
        val opposites = File(dir, "opposites.txt").readLines().filter { it.isNotBlank() && !it.startsWith("#") }.mapNotNull { line ->
            val pair = line.split("|").map { byText[normalizeWord(it)] }
            if (pair.size != 2 || pair.any { it == null }) {
                problems += "opposites.txt: \"$line\" uses a word that is not in the vocabulary"
                null
            } else {
                Opposite(pair[0]!!, pair[1]!!)
            }
        }
        check(problems.isEmpty()) { "Content problems:\n" + problems.joinToString("\n") }
        return Content(Vocabulary(CONTENT_VERSION, words), idioms, opposites)
    }
}

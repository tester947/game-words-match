package com.wordhunt.englishmaster.puzzle

import com.wordhunt.englishmaster.model.Level
import com.wordhunt.englishmaster.model.TimerMode
import com.wordhunt.englishmaster.model.Word
import com.wordhunt.englishmaster.progression.LevelCatalog

/** Checks finished levels. It shares no placement code with [PuzzleGenerator]. */
class LevelValidator(private val words: Map<String, Word>) {

    /** Problems found in one level; empty means it passed. */
    fun validate(level: Level): List<String> = buildList {
        val size = level.gridSize
        if (size !in PuzzleGenerator.MIN_GRID..PuzzleGenerator.MAX_GRID) add("grid size $size out of range")
        if (level.letters.size != size) add("expected $size rows, found ${level.letters.size}")
        level.letters.forEachIndexed { i, row ->
            if (row.length != size) add("row $i has ${row.length} letters, expected $size")
            if (row.any { it !in 'A'..'Z' }) add("row $i has a character that is not A-Z")
        }
        if (isNotEmpty()) return@buildList

        if (level.targets.isEmpty()) add("no target words")
        level.targets.groupBy { it.wordId }.filterValues { it.size > 1 }.keys.forEach { add("$it is listed twice") }
        level.targets.groupBy { it.text }.filterValues { it.size > 1 }.keys.forEach { add("$it is hidden twice") }

        for (t in level.targets) {
            val word = words[t.wordId]
            if (word == null) {
                add("${t.wordId} has no learning content")
            } else {
                if (listOf(word.displayWord, word.partOfSpeech, word.meaning, word.example).any { it.isBlank() }) {
                    add("${t.wordId} has incomplete learning content")
                }
                if (t.text !in word.word) add("${t.text} does not belong to ${t.wordId}")
            }
            if (t.start !in level || t.end !in level) {
                add("${t.text} is out of bounds")
                continue
            }
            val direction = Selection.directionBetween(t.start, t.end)
            if (direction == null) add("${t.text} is not on a straight line")
            else if (direction !in level.directions) add("${t.text} runs $direction, which this level does not allow")
            val stored = Selection.path(t.start, t.end)?.map(level::letterAt)?.joinToString("")
            if (stored != t.text) add("${t.text} is stored at cells that spell $stored")
            val hits = GridSearch.find(level.letters, t.text)
            if (hits.size != 1) add("${t.text} appears ${hits.size} times in the grid")
        }
        for (a in level.targets) for (b in level.targets) {
            if (a !== b && (a.text in b.text || a.text.reversed() in b.text)) add("${a.text} is hidden inside ${b.text}")
        }
        if (level.timerMode != TimerMode.NONE && level.timeLimitSeconds <= 0) add("timed level has no time limit")
        if (level.hintsAllowed < 0) add("negative hint count")
        if (isEmpty()) simulate(level)?.let(::add)
    }

    /** Plays the level through the real game rules, alternating forward and backward drags. */
    private fun simulate(level: Level): String? {
        var state = PuzzleState(level)
        level.targets.forEachIndexed { i, t ->
            val (next, result) = if (i % 2 == 0) state.select(t.start, t.end) else state.select(t.end, t.start)
            if (result != SelectionResult.Correct(t)) return "selecting ${t.text} gave $result"
            state = next
        }
        return if (state.isComplete) null else "level did not complete"
    }

    /** Checks the campaign as a whole: IDs, numbering and unlock links. */
    fun validateCampaign(levels: List<Level>): List<String> = buildList {
        val byId = levels.associateBy { it.levelId }
        if (byId.size != levels.size) add("level IDs are not unique")
        val expected = (1..LevelCatalog.TOTAL_LEVELS).toList()
        if (levels.map { it.levelNumber }.sorted() != expected) add("level numbers are not 1..${LevelCatalog.TOTAL_LEVELS}")
        for (level in levels) {
            if (level.levelId != LevelCatalog.levelId(level.levelNumber)) add("${level.levelId} has the wrong ID")
            if (level.worldId != LevelCatalog.worldOf(level.levelNumber).id) add("${level.levelId} is in the wrong world")
            if (level.unlockAfter != LevelCatalog.unlockAfter(level.levelNumber)) add("${level.levelId} has the wrong unlock link")
        }
        // Unlock everything reachable; whatever is left could never be played.
        val done = HashSet<String>()
        do {
            val opened = levels.filter { it.levelId !in done && (it.unlockAfter == null || it.unlockAfter in done) }
            done += opened.map { it.levelId }
        } while (opened.isNotEmpty())
        levels.filter { it.levelId !in done }.forEach { add("${it.levelId} can never be unlocked") }
    }
}

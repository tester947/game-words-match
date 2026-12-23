package com.wordhunt.englishmaster.model

import kotlinx.serialization.Serializable

@Serializable
data class Cell(val row: Int, val col: Int)

/** The eight straight-line directions a word can run in. */
enum class Direction(val dRow: Int, val dCol: Int) {
    E(0, 1), W(0, -1), S(1, 0), N(-1, 0),
    SE(1, 1), NW(-1, -1), SW(1, -1), NE(-1, 1);

    companion object {
        val STRAIGHT = listOf(E, S)
        val FORWARD = listOf(E, S, SE, NE)
        val REVERSE = listOf(W, N, NW, SW)
        val ALL = entries.toList()
    }
}

/** One vocabulary entry with everything the learning screen needs. */
@Serializable
data class Word(
    val id: String,
    /** Uppercase letters only, exactly as it appears in a grid. */
    val word: String,
    val displayWord: String,
    val partOfSpeech: String,
    val meaning: String,
    val example: String,
    val difficulty: Int,
    val tags: List<String>,
)

/** A word hidden in a level's grid. */
@Serializable
data class Target(
    val wordId: String,
    /** The letters hidden in the grid. For idiom levels this is only the missing word. */
    val text: String,
    val start: Cell,
    val end: Cell,
    /** When set, the word list shows this clue until the word is found. */
    val clue: String? = null,
)

@Serializable
enum class TimerMode {
    /** Untimed. */
    NONE,

    /** Finishing inside the limit earns bonus points; nothing is lost otherwise. */
    BONUS,

    /** A visible countdown. Running out costs a star, but play can continue. */
    COUNTDOWN,
}

@Serializable
enum class LevelMode { CLASSIC, MASTERY, DAILY, OPPOSITES, SPELLING, IDIOMS, ULTIMATE }

@Serializable
data class Level(
    val levelId: String,
    val worldId: String,
    val levelNumber: Int,
    val gridSize: Int,
    val difficulty: Int,
    val mode: LevelMode = LevelMode.CLASSIC,
    /** One string of [gridSize] uppercase letters per row. */
    val letters: List<String>,
    val targets: List<Target>,
    val directions: List<Direction>,
    val hintsAllowed: Int,
    val timerMode: TimerMode = TimerMode.NONE,
    val timeLimitSeconds: Int = 0,
    /** Level that must be completed first, or null when the level is always open. */
    val unlockAfter: String? = null,
    val seed: Long = 0,
) {
    fun letterAt(cell: Cell): Char = letters[cell.row][cell.col]
    operator fun contains(cell: Cell) = cell.row in 0 until gridSize && cell.col in 0 until gridSize
    val minWordLength: Int get() = targets.minOf { it.text.length }
}

@Serializable
data class LevelPack(val contentVersion: Int, val worldId: String, val levels: List<Level>)

@Serializable
data class Vocabulary(val contentVersion: Int, val words: List<Word>)

/** Letters-only uppercase form used in grids. */
fun normalizeWord(text: String): String = text.filter { it.isLetter() }.uppercase()

package com.wordhunt.englishmaster.scoring

import com.wordhunt.englishmaster.model.Level
import com.wordhunt.englishmaster.model.TimerMode

data class LevelResult(val stars: Int, val score: Int, val seconds: Int, val hintsUsed: Int, val mistakes: Int, val timedOut: Boolean)

object Scoring {
    private const val POINTS_PER_LETTER = 20
    private const val NO_HINT_BONUS = 100
    private const val TIME_POINTS_PER_SECOND = 2
    private const val HINT_COST = 40
    private const val MISTAKE_COST = 10

    fun result(level: Level, seconds: Int, hintsUsed: Int, mistakes: Int): LevelResult {
        val timedOut = level.timerMode == TimerMode.COUNTDOWN && seconds > level.timeLimitSeconds
        // Three stray drags are forgiven; every fourth one counts like a hint.
        val penalties = hintsUsed + (mistakes / 4) + if (timedOut) 1 else 0
        val stars = when (penalties) {
            0 -> 3
            1, 2 -> 2
            else -> 1
        }
        val base = level.targets.sumOf { it.text.length } * POINTS_PER_LETTER * level.difficulty.coerceAtLeast(1)
        val timeBonus =
            if (level.timerMode == TimerMode.NONE) 0
            else (level.timeLimitSeconds - seconds).coerceAtLeast(0) * TIME_POINTS_PER_SECOND
        val score = base + timeBonus + (if (hintsUsed == 0) NO_HINT_BONUS else 0) - hintsUsed * HINT_COST - mistakes * MISTAKE_COST
        return LevelResult(stars, score.coerceAtLeast(base / 4), seconds, hintsUsed, mistakes, timedOut)
    }

    /** Coins for a finish: full pay the first time, then only for stars gained. */
    fun coins(stars: Int, previousStars: Int): Int =
        if (previousStars == 0) 10 + stars * 10 else (stars - previousStars).coerceAtLeast(0) * 10
}

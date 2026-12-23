package com.wordhunt.englishmaster.tools

import com.wordhunt.englishmaster.model.Direction
import com.wordhunt.englishmaster.model.Level
import com.wordhunt.englishmaster.model.LevelMode
import com.wordhunt.englishmaster.model.TimerMode
import com.wordhunt.englishmaster.model.Word
import com.wordhunt.englishmaster.progression.LevelCatalog
import com.wordhunt.englishmaster.puzzle.DistractorDensity
import com.wordhunt.englishmaster.puzzle.Placeable
import com.wordhunt.englishmaster.puzzle.PuzzleGenerator
import com.wordhunt.englishmaster.puzzle.WordPicker
import kotlin.random.Random

/** What a level should be like before any words are chosen. */
data class Spec(
    val grid: Int,
    val words: Int,
    val lengths: IntRange,
    val directions: List<Direction>,
    val density: DistractorDensity,
    val hints: Int,
    val mode: LevelMode = LevelMode.CLASSIC,
    val timer: TimerMode = TimerMode.NONE,
    val seconds: Int = 0,
)

/** The difficulty curve. Grid size, word count and directions rise at different points, never all at once. */
fun specFor(number: Int): Spec {
    val world = LevelCatalog.worldOf(number)
    val i = number - world.levels.first // 0..49
    val reverseLight = Direction.FORWARD + listOf(Direction.W, Direction.N)
    return when (world.number) {
        1 -> Spec(
            grid = if (i < 10) 5 else if (i < 30) 6 else 7,
            words = if (i < 15) 4 else if (i < 35) 5 else 6,
            lengths = if (i < 10) 3..5 else if (i < 30) 3..6 else 3..7,
            directions = if (i < 20) Direction.STRAIGHT else if (i < 40) Direction.STRAIGHT + Direction.SE else Direction.FORWARD,
            density = DistractorDensity.LOW,
            hints = 5,
        )
        2 -> Spec(
            grid = if (i < 25) 7 else 8,
            words = 6,
            lengths = 3..(if (i < 15) 6 else 9),
            directions = if (i < 35) Direction.FORWARD else reverseLight,
            density = DistractorDensity.LOW,
            hints = 5,
        )
        3 -> Spec(
            grid = if (i < 25) 8 else 9,
            words = if (i < 15) 6 else 7,
            lengths = 3..9,
            directions = if (i < 20) reverseLight else Direction.ALL,
            density = DistractorDensity.MEDIUM,
            hints = 4,
        )
        4 -> Spec(
            grid = if (i < 25) 9 else 10,
            words = if (i < 30) 7 else 8,
            lengths = 4..9,
            directions = Direction.ALL,
            density = DistractorDensity.MEDIUM,
            hints = 4,
        ).challengeEvery(10, i, TimerMode.BONUS, 180)
        5 -> Spec(
            grid = if (i < 25) 10 else 11,
            words = if (i < 15) 8 else 9,
            lengths = 4..11,
            directions = Direction.ALL,
            density = DistractorDensity.MEDIUM,
            hints = 3,
        ).challengeEvery(10, i, TimerMode.BONUS, 210)
        6 -> Spec(
            grid = if (i < 15) 10 else if (i < 32) 11 else 12,
            words = if (i < 25) 8 else 9,
            lengths = 4..12,
            directions = Direction.ALL,
            density = DistractorDensity.HIGH,
            hints = 3,
        ).challengeEvery(10, i, TimerMode.BONUS, 240)
        7 -> Spec(
            grid = if (i < 15) 11 else if (i < 32) 12 else 13,
            words = if (i < 25) 8 else 10,
            lengths = 5..12,
            directions = Direction.ALL,
            density = DistractorDensity.HIGH,
            hints = 3,
        ).challengeEvery(10, i, TimerMode.COUNTDOWN, 330)
        8 -> Spec(
            grid = if (i < 15) 12 else if (i < 32) 13 else 14,
            words = if (i < 20) 10 else if (i < 35) 11 else 12,
            lengths = 5..12,
            directions = Direction.ALL,
            density = DistractorDensity.HIGH,
            hints = 2,
        ).challengeEvery(5, i, TimerMode.COUNTDOWN, 390).let { if ((i + 1) % 5 == 0) it.copy(mode = LevelMode.MASTERY) else it }
        else -> when (i / 10) {
            0 -> Spec(10, 8, 4..9, Direction.ALL, DistractorDensity.MEDIUM, 3, LevelMode.DAILY)
            1 -> Spec(10, 8, 3..10, Direction.ALL, DistractorDensity.MEDIUM, 3, LevelMode.OPPOSITES)
            2 -> Spec(8, 6, 4..8, Direction.FORWARD, DistractorDensity.MEDIUM, 2, LevelMode.SPELLING, TimerMode.COUNTDOWN, 120)
            3 -> Spec(10, 7, 3..9, Direction.ALL, DistractorDensity.MEDIUM, 3, LevelMode.IDIOMS)
            // Odd rounds hide every word backwards; even rounds use all eight directions.
            else -> Spec(
                if (i % 10 < 5) 13 else 14, if (i % 10 < 5) 10 else 12, 5..12,
                if (i % 2 == 0) Direction.REVERSE else Direction.ALL,
                DistractorDensity.HIGH, 2, LevelMode.ULTIMATE,
            )
        }
    }
}

private fun Spec.challengeEvery(n: Int, index: Int, timer: TimerMode, seconds: Int) =
    if ((index + 1) % n == 0) copy(timer = timer, seconds = seconds) else this

/** Chooses words for every level and hides them. The output depends only on content/ and [specFor]. */
class LevelBuilder(private val content: Content) {
    private val uses = HashMap<String, Int>()

    fun buildAll(): List<Level> = (1..LevelCatalog.TOTAL_LEVELS).map(::build)

    private fun build(number: Int): Level {
        val spec = specFor(number)
        val seed = 7_919L * number + 20_261
        val random = Random(seed)
        val words = choose(spec, number, random)
        check(words.size == spec.words) { "Level $number: only ${words.size} of ${spec.words} words fit" }
        val grid = PuzzleGenerator.generate(words, spec.grid, spec.directions, seed, spec.density)
        check(grid.gridSize == spec.grid) { "Level $number needed a ${grid.gridSize} grid instead of ${spec.grid}" }
        val world = LevelCatalog.worldOf(number)
        return Level(
            levelId = LevelCatalog.levelId(number),
            worldId = world.id,
            levelNumber = number,
            gridSize = grid.gridSize,
            difficulty = world.number.coerceAtMost(8),
            mode = spec.mode,
            letters = grid.letters,
            targets = grid.targets,
            directions = spec.directions,
            hintsAllowed = spec.hints,
            timerMode = spec.timer,
            timeLimitSeconds = spec.seconds,
            unlockAfter = LevelCatalog.unlockAfter(number),
            seed = seed,
        )
    }

    private fun choose(spec: Spec, number: Int, random: Random): List<Placeable> {
        val room = spec.grid * spec.grid * 2 / 3
        val all = content.vocabulary.words
        fun placeables(words: List<Word>, clue: (Word) -> String? = { null }) =
            pick(words.map { Placeable(it.id, it.word, clue(it)) }, spec, room, random)
        return when (spec.mode) {
            LevelMode.OPPOSITES -> pick(
                content.opposites.flatMap { (a, b) -> listOf(a to b, b to a) }
                    .map { (clue, answer) -> Placeable(answer.id, answer.word, "Opposite of ${clue.displayWord.lowercase()}") },
                spec, room, random,
            )
            LevelMode.IDIOMS -> pick(content.idioms.map { Placeable(it.word.id, it.key, it.clue) }, spec, room, random)
            LevelMode.SPELLING -> placeables(all.filter { ' ' !in it.displayWord && it.difficulty >= 3 }) { word ->
                word.word.replace(Regex("[AEIOU]"), "_")
            }
            LevelMode.DAILY, LevelMode.ULTIMATE -> placeables(all.filter { it.difficulty >= 2 })
            LevelMode.MASTERY -> placeables(all.filter { it.difficulty >= 4 })
            LevelMode.CLASSIC -> placeables(all.filter { it.difficulty == LevelCatalog.worldOf(number).number })
        }
    }

    /** Least-used words first, so every word gets its turn before any comes back. */
    private fun pick(candidates: List<Placeable>, spec: Spec, room: Int, random: Random): List<Placeable> {
        val ordered = candidates.filter { it.text.length in spec.lengths && it.text.length <= spec.grid }
            .shuffled(random)
            .sortedBy { uses[it.wordId] ?: 0 }
            .distinctBy { it.wordId }
        val chosen = WordPicker.pick(ordered, spec.words, room) { it.text }
        chosen.forEach { uses.merge(it.wordId, 1, Int::plus) }
        return chosen
    }
}

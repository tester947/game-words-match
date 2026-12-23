package com.wordhunt.englishmaster.data.repository

import androidx.room.withTransaction
import com.wordhunt.englishmaster.core.util.Clock
import com.wordhunt.englishmaster.core.util.Day
import com.wordhunt.englishmaster.data.json.ContentRepository
import com.wordhunt.englishmaster.data.local.Achievement
import com.wordhunt.englishmaster.data.local.ActivePuzzle
import com.wordhunt.englishmaster.data.local.CurrencyBalance
import com.wordhunt.englishmaster.data.local.DailyChallenge
import com.wordhunt.englishmaster.data.local.FoundWord
import com.wordhunt.englishmaster.data.local.GameDatabase
import com.wordhunt.englishmaster.data.local.LevelProgress
import com.wordhunt.englishmaster.data.local.PlayerSettings
import com.wordhunt.englishmaster.data.local.PlayerStats
import com.wordhunt.englishmaster.data.local.VocabularyWord
import com.wordhunt.englishmaster.model.Cell
import com.wordhunt.englishmaster.model.Level
import com.wordhunt.englishmaster.progression.LevelCatalog
import com.wordhunt.englishmaster.puzzle.DailyPuzzle
import com.wordhunt.englishmaster.puzzle.FoundTarget
import com.wordhunt.englishmaster.puzzle.HintStage
import com.wordhunt.englishmaster.puzzle.PuzzleState
import com.wordhunt.englishmaster.review.ReviewScheduler
import com.wordhunt.englishmaster.scoring.LevelResult
import com.wordhunt.englishmaster.scoring.Scoring
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

data class SavedGame(val state: PuzzleState, val elapsedSeconds: Int)

data class Completion(val result: LevelResult, val coins: Int, val dailyBonus: Int, val badges: List<Badge>)

/** All saved player state. Every method that changes more than one table does it in one transaction. */
class GameRepository(private val db: GameDatabase, private val content: ContentRepository, private val clock: Clock) {
    private val dao = db.dao()

    val progress: Flow<Map<Int, LevelProgress>> =
        dao.progressFlow().map { rows -> rows.filter { it.levelNumber > 0 }.associateBy { it.levelNumber } }
    val vocabulary: Flow<Map<String, VocabularyWord>> = dao.wordsFlow().map { rows -> rows.associateBy { it.wordId } }
    val daily: Flow<List<DailyChallenge>> = dao.dailyFlow()
    val achievements: Flow<Set<String>> = dao.achievementsFlow().map { rows -> rows.mapTo(HashSet()) { it.achievementId } }
    val settings: Flow<PlayerSettings> = dao.settingsFlow().map { it ?: PlayerSettings() }.distinctUntilChanged()
    val balance: Flow<CurrencyBalance> = dao.balanceFlow().map { it ?: CurrencyBalance() }.distinctUntilChanged()
    val stats: Flow<PlayerStats> = dao.statsFlow().map { it ?: PlayerStats() }.distinctUntilChanged()

    // --- Playing -------------------------------------------------------------------------------

    suspend fun isUnlocked(level: Level): Boolean =
        level.levelNumber == 0 || LevelCatalog.isUnlocked(level.levelNumber, dao.progress().mapTo(HashSet()) { it.levelNumber })

    /** Restores a half-played puzzle, or starts a new one. */
    suspend fun open(level: Level): SavedGame = db.withTransaction {
        val version = content.contentVersion()
        val active = dao.active(level.levelId)
        val saved = active?.takeIf { it.contentVersion == version }?.let { restore(level, it) }
        if (saved != null) return@withTransaction saved
        startOver(level, version)
    }

    suspend fun restart(level: Level): SavedGame = db.withTransaction { startOver(level, content.contentVersion()) }

    private suspend fun startOver(level: Level, version: Int): SavedGame {
        dao.deleteFound(level.levelId)
        dao.save(ActivePuzzle(level.levelId, version, 0, 0, 0, ""))
        return SavedGame(PuzzleState(level), 0)
    }

    private suspend fun restore(level: Level, active: ActivePuzzle): SavedGame {
        val targets = level.targets.mapTo(HashSet()) { it.wordId }
        val hints = active.hints.split(",").filter { it.isNotEmpty() }.associate {
            it.substringBeforeLast(":") to HintStage.valueOf(it.substringAfterLast(":"))
        }
        val found = dao.found(level.levelId).filter { it.wordId in targets }
            .map { FoundTarget(it.wordId, Cell(it.startRow, it.startCol), Cell(it.endRow, it.endCol)) }
        return SavedGame(PuzzleState(level, found, active.mistakes, active.hintsUsed, hints), active.elapsedSeconds)
    }

    /** Saves counters and hints. Found words are saved separately, as they happen. */
    suspend fun saveGame(state: PuzzleState, elapsedSeconds: Int) = db.withTransaction {
        // The row disappears on completion; a late save must not bring the puzzle back.
        val active = dao.active(state.level.levelId) ?: return@withTransaction
        dao.save(
            active.copy(
                elapsedSeconds = elapsedSeconds,
                mistakes = state.mistakes,
                hintsUsed = state.hintsUsed,
                hints = state.hints.entries.joinToString(",") { "${it.key}:${it.value}" },
            ),
        )
    }

    suspend fun saveFound(state: PuzzleState, elapsedSeconds: Int) = db.withTransaction {
        val last = state.found.last()
        dao.save(FoundWord(state.level.levelId, last.wordId, last.start.row, last.start.col, last.end.row, last.end.col, clock.now()))
        updateStats { it.copy(correctSelections = it.correctSelections + 1) }
        saveGame(state, elapsedSeconds)
    }

    suspend fun saveMistake(state: PuzzleState, elapsedSeconds: Int) = db.withTransaction {
        updateStats { it.copy(wrongSelections = it.wrongSelections + 1) }
        saveGame(state, elapsedSeconds)
    }

    /**
     * Records a finished puzzle: result, coins, learned words, daily streak and badges, all or
     * nothing. Returns null if this playthrough was already recorded, so it can never pay twice.
     */
    suspend fun complete(state: PuzzleState, elapsedSeconds: Int): Completion? = db.withTransaction {
        require(state.isComplete)
        val level = state.level
        if (dao.deleteActive(level.levelId) == 0) return@withTransaction null
        dao.deleteFound(level.levelId)
        val now = clock.now()
        val result = Scoring.result(level, elapsedSeconds, state.hintsUsed, state.mistakes)
        for (target in level.targets) {
            val word = dao.word(target.wordId) ?: VocabularyWord(target.wordId)
            if (word.learnedAt == null) dao.save(word.copy(learnedAt = now))
        }
        updateStats { it.copy(secondsPlayed = it.secondsPlayed + elapsedSeconds) }

        val old = dao.progress(level.levelId)
        val isDaily = level.levelId.startsWith(DailyPuzzle.PREFIX)
        var dailyBonus = 0
        if (isDaily) {
            val date = level.levelId.removePrefix(DailyPuzzle.PREFIX)
            val row = dao.daily(date)
            dao.save(DailyChallenge(date, level.seed, completed = true, rewardClaimed = true, stars = maxOf(result.stars, row?.stars ?: 0)))
            if (row?.rewardClaimed != true) dailyBonus = dailyReward(streakEnding(dao.daily(), date))
        } else {
            dao.save(
                LevelProgress(
                    level.levelId, level.levelNumber,
                    stars = maxOf(result.stars, old?.stars ?: 0),
                    score = maxOf(result.score, old?.score ?: 0),
                    bestTimeSeconds = minOf(result.seconds, old?.bestTimeSeconds ?: Int.MAX_VALUE),
                    hintsUsed = minOf(result.hintsUsed, old?.hintsUsed ?: Int.MAX_VALUE),
                    completedAt = old?.completedAt ?: now,
                ),
            )
        }
        val coins = if (isDaily) 0 else Scoring.coins(result.stars, old?.stars ?: 0)
        changeBalance(coins = coins + dailyBonus)
        Completion(result, coins, dailyBonus, unlockBadges())
    }

    // --- Rewards -------------------------------------------------------------------------------

    suspend fun addHints(count: Int) = db.withTransaction { changeBalance(hints = count) }

    /** Takes one bought or earned hint. Returns false when there are none. */
    suspend fun useExtraHint(): Boolean = db.withTransaction {
        if (currentBalance().extraHints <= 0) return@withTransaction false
        changeBalance(hints = -1)
        true
    }

    suspend fun buyHint(): Boolean = db.withTransaction {
        if (currentBalance().softCurrency < HINT_PRICE) return@withTransaction false
        changeBalance(coins = -HINT_PRICE, hints = 1)
        true
    }

    suspend fun buyPalette(id: String): Boolean = db.withTransaction {
        val settings = dao.settings() ?: PlayerSettings()
        val owned = settings.ownedPalettes.split(",")
        if (id in owned) return@withTransaction true
        if (currentBalance().softCurrency < PALETTE_PRICE) return@withTransaction false
        changeBalance(coins = -PALETTE_PRICE)
        dao.save(settings.copy(ownedPalettes = (owned + id).joinToString(","), palette = id))
        true
    }

    private suspend fun currentBalance() = dao.balance() ?: CurrencyBalance()

    private suspend fun changeBalance(coins: Int = 0, hints: Int = 0) {
        val old = currentBalance()
        dao.save(old.copy(softCurrency = old.softCurrency + coins, extraHints = old.extraHints + hints, updatedAt = clock.now()))
    }

    private suspend fun unlockBadges(): List<Badge> {
        val owned = dao.achievements().mapTo(HashSet()) { it.achievementId }
        val totals = milestones(dao.progress(), dao.learnedCount(), dao.favouriteCount(), dao.stats() ?: PlayerStats(), dao.daily())
        val earned = BADGES.filter { it.id !in owned && it.value(totals) >= it.goal }
        earned.forEach { dao.save(Achievement(it.id, clock.now())) }
        if (earned.isNotEmpty()) changeBalance(coins = earned.sumOf { it.reward })
        return earned
    }

    // --- Learning ------------------------------------------------------------------------------

    suspend fun toggleFavourite(wordId: String): List<Badge> = db.withTransaction {
        val word = dao.word(wordId) ?: VocabularyWord(wordId)
        dao.save(word.copy(isFavourite = !word.isFavourite))
        unlockBadges()
    }

    suspend fun recordAnswer(wordId: String, correct: Boolean) = db.withTransaction {
        val word = dao.word(wordId) ?: VocabularyWord(wordId)
        val stage = ReviewScheduler.nextStage(word.reviewStage, correct)
        dao.save(
            word.copy(
                reviewStage = stage,
                lastReviewedAt = clock.now(),
                // A missed word stays on the difficult list until it is answered correctly twice in a row.
                isDifficult = if (correct) word.isDifficult && stage < 2 else true,
            ),
        )
        updateStats { it.copy(quizAnswered = it.quizAnswered + 1, quizCorrect = it.quizCorrect + if (correct) 1 else 0) }
    }

    suspend fun finishQuiz(perfect: Boolean): List<Badge> = db.withTransaction {
        if (perfect) updateStats { it.copy(perfectQuizzes = it.perfectQuizzes + 1) }
        unlockBadges()
    }

    private suspend fun updateStats(change: (PlayerStats) -> PlayerStats) = dao.save(change(dao.stats() ?: PlayerStats()))

    // --- Settings ------------------------------------------------------------------------------

    suspend fun updateSettings(change: (PlayerSettings) -> PlayerSettings) = db.withTransaction {
        dao.save(change(dao.settings() ?: PlayerSettings()))
    }

    /** Clears everything earned by playing. Settings and purchases stay. */
    suspend fun resetProgress() = db.withTransaction {
        dao.clearProgress()
        dao.clearActive()
        dao.clearFound()
        dao.clearWords()
        dao.clearDaily()
        dao.clearAchievements()
        dao.clearBalance()
        dao.clearStats()
    }

    companion object {
        const val HINT_PRICE = 50
        const val PALETTE_PRICE = 500
        const val HINTS_PER_AD = 2

        fun dailyReward(streak: Int): Int = 50 + 10 * (streak - 1).coerceIn(0, 5)

        /** Days in a row completed, counting back from [date]. */
        fun streakEnding(rows: List<DailyChallenge>, date: String): Int {
            val done = rows.filter { it.completed }.mapNotNullTo(HashSet()) { Day.parse(it.challengeDate)?.epochDay }
            var day = Day.parse(date)?.epochDay ?: return 0
            var streak = 0
            while (day in done) { streak++; day-- }
            return streak
        }

        /** The streak to show today: still alive if yesterday was solved and today is not yet. */
        fun currentStreak(rows: List<DailyChallenge>, today: Day): Int =
            streakEnding(rows, today.iso).takeIf { it > 0 } ?: streakEnding(rows, (today - 1).iso)

        fun bestStreak(rows: List<DailyChallenge>): Int = rows.maxOfOrNull { streakEnding(rows, it.challengeDate) } ?: 0

        fun milestones(progress: List<LevelProgress>, learned: Int, favourites: Int, stats: PlayerStats, daily: List<DailyChallenge>): Milestones {
            val done = progress.mapTo(HashSet()) { it.levelNumber }
            return Milestones(
                levelsCompleted = done.size,
                wordsLearned = learned,
                totalStars = progress.sumOf { it.stars },
                bestStreak = bestStreak(daily),
                favourites = favourites,
                perfectQuizzes = stats.perfectQuizzes,
                bonusCompleted = done.count { it > LevelCatalog.MAIN_LEVELS },
                worldsCompleted = LevelCatalog.worlds.count { it.id != LevelCatalog.BONUS_WORLD && it.levels.all(done::contains) },
            )
        }
    }
}

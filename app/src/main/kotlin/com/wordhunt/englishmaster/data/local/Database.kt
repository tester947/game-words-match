package com.wordhunt.englishmaster.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** A finished level. Best results are kept when it is replayed. */
@Entity
data class LevelProgress(
    @PrimaryKey val levelId: String,
    val levelNumber: Int,
    val stars: Int,
    val score: Int,
    val bestTimeSeconds: Int,
    val hintsUsed: Int,
    val completedAt: Long,
)

/** A puzzle in play, so it can be restored after the app is closed. */
@Entity
data class ActivePuzzle(
    @PrimaryKey val levelId: String,
    val contentVersion: Int,
    val elapsedSeconds: Int,
    val mistakes: Int,
    val hintsUsed: Int,
    /** `wordId:stage` pairs separated by commas. */
    val hints: String,
)

@Entity(primaryKeys = ["levelId", "wordId"])
data class FoundWord(
    val levelId: String,
    val wordId: String,
    val startRow: Int,
    val startCol: Int,
    val endRow: Int,
    val endCol: Int,
    val foundAt: Long,
)

/** What the player knows about one word. */
@Entity
data class VocabularyWord(
    @PrimaryKey val wordId: String,
    val learnedAt: Long? = null,
    val isFavourite: Boolean = false,
    val isDifficult: Boolean = false,
    val lastReviewedAt: Long? = null,
    val reviewStage: Int = 0,
)

@Entity
data class DailyChallenge(
    @PrimaryKey val challengeDate: String,
    val levelSeed: Long,
    val completed: Boolean,
    val rewardClaimed: Boolean,
    val stars: Int,
)

@Entity
data class Achievement(@PrimaryKey val achievementId: String, val unlockedAt: Long)

@Entity
data class PlayerSettings(
    @PrimaryKey val id: Int = 0,
    val sound: Boolean = true,
    val music: Boolean = false,
    val haptics: Boolean = true,
    val speech: Boolean = true,
    val speechRate: Float = 0.9f,
    /** SYSTEM, LIGHT or DARK. */
    val theme: String = "SYSTEM",
    val palette: String = "INDIGO",
    val ownedPalettes: String = "INDIGO",
    /** Last known purchase state, so ad-free also works offline. */
    val premium: Boolean = false,
)

@Entity
data class CurrencyBalance(
    @PrimaryKey val id: Int = 0,
    val softCurrency: Int = 100,
    val extraHints: Int = 0,
    val updatedAt: Long = 0,
)

/** Running totals for the statistics screen. */
@Entity
data class PlayerStats(
    @PrimaryKey val id: Int = 0,
    val correctSelections: Int = 0,
    val wrongSelections: Int = 0,
    val quizAnswered: Int = 0,
    val quizCorrect: Int = 0,
    val perfectQuizzes: Int = 0,
    val secondsPlayed: Long = 0,
)

@Dao
interface GameDao {
    @Query("SELECT * FROM LevelProgress") fun progressFlow(): Flow<List<LevelProgress>>
    @Query("SELECT * FROM LevelProgress") suspend fun progress(): List<LevelProgress>
    @Query("SELECT * FROM LevelProgress WHERE levelId = :levelId") suspend fun progress(levelId: String): LevelProgress?
    @Upsert suspend fun save(progress: LevelProgress)

    @Query("SELECT * FROM ActivePuzzle WHERE levelId = :levelId") suspend fun active(levelId: String): ActivePuzzle?
    @Upsert suspend fun save(active: ActivePuzzle)
    @Query("DELETE FROM ActivePuzzle WHERE levelId = :levelId") suspend fun deleteActive(levelId: String): Int
    @Query("SELECT * FROM FoundWord WHERE levelId = :levelId ORDER BY foundAt") suspend fun found(levelId: String): List<FoundWord>
    @Upsert suspend fun save(found: FoundWord)
    @Query("DELETE FROM FoundWord WHERE levelId = :levelId") suspend fun deleteFound(levelId: String)

    @Query("SELECT * FROM VocabularyWord") fun wordsFlow(): Flow<List<VocabularyWord>>
    @Query("SELECT * FROM VocabularyWord WHERE wordId = :wordId") suspend fun word(wordId: String): VocabularyWord?
    @Query("SELECT COUNT(*) FROM VocabularyWord WHERE learnedAt IS NOT NULL") suspend fun learnedCount(): Int
    @Query("SELECT COUNT(*) FROM VocabularyWord WHERE isFavourite = 1") suspend fun favouriteCount(): Int
    @Upsert suspend fun save(word: VocabularyWord)

    @Query("SELECT * FROM DailyChallenge") fun dailyFlow(): Flow<List<DailyChallenge>>
    @Query("SELECT * FROM DailyChallenge") suspend fun daily(): List<DailyChallenge>
    @Query("SELECT * FROM DailyChallenge WHERE challengeDate = :date") suspend fun daily(date: String): DailyChallenge?
    @Upsert suspend fun save(daily: DailyChallenge)

    @Query("SELECT * FROM Achievement") fun achievementsFlow(): Flow<List<Achievement>>
    @Query("SELECT * FROM Achievement") suspend fun achievements(): List<Achievement>
    @Upsert suspend fun save(achievement: Achievement)

    @Query("SELECT * FROM PlayerSettings WHERE id = 0") fun settingsFlow(): Flow<PlayerSettings?>
    @Query("SELECT * FROM PlayerSettings WHERE id = 0") suspend fun settings(): PlayerSettings?
    @Upsert suspend fun save(settings: PlayerSettings)

    @Query("SELECT * FROM CurrencyBalance WHERE id = 0") fun balanceFlow(): Flow<CurrencyBalance?>
    @Query("SELECT * FROM CurrencyBalance WHERE id = 0") suspend fun balance(): CurrencyBalance?
    @Upsert suspend fun save(balance: CurrencyBalance)

    @Query("SELECT * FROM PlayerStats WHERE id = 0") fun statsFlow(): Flow<PlayerStats?>
    @Query("SELECT * FROM PlayerStats WHERE id = 0") suspend fun stats(): PlayerStats?
    @Upsert suspend fun save(stats: PlayerStats)

    @Query("DELETE FROM LevelProgress") suspend fun clearProgress()
    @Query("DELETE FROM ActivePuzzle") suspend fun clearActive()
    @Query("DELETE FROM FoundWord") suspend fun clearFound()
    @Query("DELETE FROM VocabularyWord") suspend fun clearWords()
    @Query("DELETE FROM DailyChallenge") suspend fun clearDaily()
    @Query("DELETE FROM Achievement") suspend fun clearAchievements()
    @Query("DELETE FROM CurrencyBalance") suspend fun clearBalance()
    @Query("DELETE FROM PlayerStats") suspend fun clearStats()
}

@Database(
    entities = [
        LevelProgress::class, ActivePuzzle::class, FoundWord::class, VocabularyWord::class, DailyChallenge::class,
        Achievement::class, PlayerSettings::class, CurrencyBalance::class, PlayerStats::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class GameDatabase : RoomDatabase() {
    abstract fun dao(): GameDao

    companion object {
        const val NAME = "wordhunt.db"
    }
}

package com.wordhunt.englishmaster.data.json

import android.content.res.AssetManager
import com.wordhunt.englishmaster.core.util.Day
import com.wordhunt.englishmaster.model.Level
import com.wordhunt.englishmaster.model.LevelPack
import com.wordhunt.englishmaster.model.Vocabulary
import com.wordhunt.englishmaster.model.Word
import com.wordhunt.englishmaster.progression.LevelCatalog
import com.wordhunt.englishmaster.puzzle.DailyPuzzle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/** Loads the bundled words and levels. Nothing here touches the network. */
class ContentRepository(private val assets: AssetManager) {
    private val json = Json { ignoreUnknownKeys = true }
    private val lock = Mutex()
    private var vocabulary: Vocabulary? = null
    private var wordsById: Map<String, Word> = emptyMap()
    private val packs = HashMap<String, List<Level>>()
    private var daily: Level? = null

    suspend fun words(): List<Word> = lock.withLock { loadVocabulary().words }
    suspend fun wordMap(): Map<String, Word> = lock.withLock { loadVocabulary(); wordsById }
    suspend fun contentVersion(): Int = lock.withLock { loadVocabulary().contentVersion }

    /** Finds a campaign level by ID, or builds the puzzle for a `daily_` ID. */
    suspend fun level(levelId: String): Level? = lock.withLock {
        if (levelId.startsWith(DailyPuzzle.PREFIX)) return@withLock dailyLevel(levelId.removePrefix(DailyPuzzle.PREFIX))
        val number = LevelCatalog.levelNumber(levelId) ?: return@withLock null
        loadPack(LevelCatalog.worldOf(number).id).firstOrNull { it.levelNumber == number }
    }

    private suspend fun dailyLevel(iso: String): Level? {
        val day = Day.parse(iso) ?: return null
        val id = DailyPuzzle.levelId(day.iso)
        daily?.takeIf { it.levelId == id }?.let { return it }
        val words = loadVocabulary().words
        val built = withContext(Dispatchers.Default) { DailyPuzzle.create(day.iso, day.epochDay, words) }
            ?: loadPack(LevelCatalog.BONUS_WORLD)[Math.floorMod(day.epochDay, 10L).toInt()].copy(levelId = id, worldId = "daily", levelNumber = 0)
        return built.also { daily = it }
    }

    private suspend fun loadVocabulary(): Vocabulary = vocabulary ?: withContext(Dispatchers.IO) {
        json.decodeFromString<Vocabulary>(read("words/vocabulary.json"))
    }.also {
        vocabulary = it
        wordsById = it.words.associateBy(Word::id)
    }

    private suspend fun loadPack(world: String): List<Level> = packs[world] ?: withContext(Dispatchers.IO) {
        json.decodeFromString<LevelPack>(read("levels/$world.json")).levels
    }.also { packs[world] = it }

    private fun read(path: String) = assets.open(path).bufferedReader().use { it.readText() }
}

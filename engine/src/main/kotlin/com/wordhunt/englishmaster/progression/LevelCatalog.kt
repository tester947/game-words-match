package com.wordhunt.englishmaster.progression

data class World(
    val id: String,
    val number: Int,
    val title: String,
    val theme: String,
    val difficulty: String,
    val levels: IntRange,
)

data class BonusTrack(val title: String, val description: String, val levels: IntRange, val unlockLevel: Int)

/** The shape of the campaign: 8 worlds of 50 levels, then 5 bonus tracks of 10. */
object LevelCatalog {
    const val MAIN_LEVELS = 400
    const val TOTAL_LEVELS = 450
    const val BONUS_WORLD = "bonus"

    val worlds = listOf(
        World("world1", 1, "Word Garden", "Feelings, size and speed", "Beginner", 1..50),
        World("world2", 2, "Animal World", "Animals and nature", "Beginner", 51..100),
        World("world3", 3, "Daily Life", "Home, school, food and travel", "Easy to medium", 101..150),
        World("world4", 4, "Synonym Springs", "Describing words and opposites", "Medium", 151..200),
        World("world5", 5, "Action Valley", "Verbs and everyday expressions", "Medium to hard", 201..250),
        World("world6", 6, "Discovery Lab", "Work, study and science", "Hard", 251..300),
        World("world7", 7, "Idiom Island", "Idioms and phrasal verbs", "Expert", 301..350),
        World("world8", 8, "Word Champion", "Advanced words and mastery rounds", "Expert+", 351..400),
        World(BONUS_WORLD, 9, "Bonus Challenges", "Five special ways to play", "Challenge", 401..450),
    )

    val bonusTracks = listOf(
        BonusTrack("Daily Word Hunt", "Mixed puzzles from the daily pool", 401..410, 10),
        BonusTrack("Opposite Match", "Read a word, find its opposite", 411..420, 50),
        BonusTrack("Spelling Sprint", "Beat the clock, fill in the vowels", 421..430, 100),
        BonusTrack("Idiom Detective", "Find the missing word in each idiom", 431..440, 150),
        BonusTrack("Ultimate Mix", "Big grids, every direction", 441..450, 200),
    )

    fun worldOf(levelNumber: Int): World = worlds.first { levelNumber in it.levels }

    fun levelId(levelNumber: Int): String = "%s_level%03d".format(java.util.Locale.ROOT, worldOf(levelNumber).id, levelNumber)

    fun levelNumber(levelId: String): Int? =
        levelId.substringAfterLast("_level", "").toIntOrNull()?.takeIf { it in 1..TOTAL_LEVELS && levelId(it) == levelId }

    /** Number of the level that opens [levelNumber], or null for the first level. */
    fun prerequisite(levelNumber: Int): Int? {
        if (levelNumber == 1) return null
        bonusTracks.firstOrNull { it.levels.first == levelNumber }?.let { return it.unlockLevel }
        return levelNumber - 1
    }

    fun unlockAfter(levelNumber: Int): String? = prerequisite(levelNumber)?.let(::levelId)

    fun isUnlocked(levelNumber: Int, completed: Set<Int>): Boolean {
        // A finished level always stays open, even if its prerequisite changes in an update.
        if (levelNumber in completed) return true
        val before = prerequisite(levelNumber) ?: return true
        return before in completed
    }

    /** The level to offer after [levelNumber], or null at the end of the campaign or of a bonus track. */
    fun next(levelNumber: Int): Int? = when {
        levelNumber == MAIN_LEVELS || levelNumber >= TOTAL_LEVELS -> null
        bonusTracks.any { it.levels.last == levelNumber } -> null
        else -> levelNumber + 1
    }

    /** Where "Continue" on the home screen leads: the first main level that is not finished yet. */
    fun current(completed: Set<Int>): Int = (1..MAIN_LEVELS).firstOrNull { it !in completed } ?: MAIN_LEVELS
}

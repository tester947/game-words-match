package com.wordhunt.englishmaster.data.repository

/** Totals that badges are measured against. */
data class Milestones(
    val levelsCompleted: Int,
    val wordsLearned: Int,
    val totalStars: Int,
    val bestStreak: Int,
    val favourites: Int,
    val perfectQuizzes: Int,
    val bonusCompleted: Int,
    val worldsCompleted: Int,
)

data class Badge(val id: String, val title: String, val description: String, val goal: Int, val reward: Int, val value: (Milestones) -> Int)

val BADGES = listOf(
    Badge("first_steps", "First Steps", "Complete your first level", 1, 20) { it.levelsCompleted },
    Badge("word_explorer", "Word Explorer", "Complete 50 levels", 50, 100) { it.levelsCompleted },
    Badge("trail_blazer", "Trail Blazer", "Complete 200 levels", 200, 200) { it.levelsCompleted },
    Badge("word_master", "Word Master", "Finish all 8 worlds", 8, 500) { it.worldsCompleted },
    Badge("vocabulary_seed", "Vocabulary Seed", "Learn 100 words", 100, 50) { it.wordsLearned },
    Badge("vocabulary_star", "Vocabulary Star", "Learn 500 words", 500, 200) { it.wordsLearned },
    Badge("vocabulary_legend", "Vocabulary Legend", "Learn 900 words", 900, 400) { it.wordsLearned },
    Badge("star_collector", "Star Collector", "Earn 300 stars", 300, 150) { it.totalStars },
    Badge("daily_player", "Daily Player", "Solve the daily puzzle 7 days in a row", 7, 100) { it.bestStreak },
    Badge("collector", "Word Keeper", "Save 20 favourite words", 20, 50) { it.favourites },
    Badge("quiz_whiz", "Quiz Whiz", "Get 10 perfect quizzes", 10, 100) { it.perfectQuizzes },
    Badge("bonus_hunter", "Bonus Hunter", "Complete 25 bonus levels", 25, 200) { it.bonusCompleted },
)

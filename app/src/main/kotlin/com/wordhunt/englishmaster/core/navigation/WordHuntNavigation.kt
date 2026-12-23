package com.wordhunt.englishmaster.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.wordhunt.englishmaster.core.LocalApp
import com.wordhunt.englishmaster.core.LocalSettings
import com.wordhunt.englishmaster.core.findActivity
import com.wordhunt.englishmaster.feature.achievements.AchievementsScreen
import com.wordhunt.englishmaster.feature.daily.DailyScreen
import com.wordhunt.englishmaster.feature.gameplay.GameScreen
import com.wordhunt.englishmaster.feature.home.HomeScreen
import com.wordhunt.englishmaster.feature.learning.LearningScreen
import com.wordhunt.englishmaster.feature.levelmap.LevelMapScreen
import com.wordhunt.englishmaster.feature.mywords.MyWordsScreen
import com.wordhunt.englishmaster.feature.premium.ShopScreen
import com.wordhunt.englishmaster.feature.revision.QuizScreen
import com.wordhunt.englishmaster.feature.revision.QuizViewModel
import com.wordhunt.englishmaster.feature.settings.SettingsScreen
import com.wordhunt.englishmaster.feature.splash.SplashScreen
import com.wordhunt.englishmaster.feature.statistics.StatisticsScreen
import com.wordhunt.englishmaster.feature.worlds.WorldsScreen
import com.wordhunt.englishmaster.progression.LevelCatalog

object Routes {
    const val SPLASH = "splash"
    const val HOME = "home"
    const val WORLDS = "worlds"
    const val DAILY = "daily"
    const val WORDS = "words"
    const val ACHIEVEMENTS = "achievements"
    const val STATS = "stats"
    const val SETTINGS = "settings"
    const val SHOP = "shop"
    fun map(worldId: String) = "map/$worldId"
    fun game(levelId: String) = "game/$levelId"
    fun learn(levelId: String) = "learn/$levelId"
    fun quiz(source: String) = "quiz/$source"
}

@Composable
fun WordHuntNavigation(nav: NavHostController = rememberNavController()) {
    val app = LocalApp.current
    val activity = LocalContext.current.findActivity()
    val premium = LocalSettings.current.premium
    val go: (String) -> Unit = { nav.navigate(it) { launchSingleTop = true } }

    // Leaves the level or its lesson and opens the next one, with an ad in between if the policy allows.
    val toNext: (Int) -> Unit = { number ->
        val open = {
            nav.navigate(Routes.game(LevelCatalog.levelId(number))) {
                popUpTo(nav.currentDestination?.route ?: Routes.HOME) { inclusive = true }
            }
        }
        if (activity == null) open() else app.ads.showInterstitial(activity, premium, number, open)
    }

    NavHost(nav, Routes.SPLASH) {
        composable(Routes.SPLASH) {
            SplashScreen { nav.navigate(Routes.HOME) { popUpTo(Routes.SPLASH) { inclusive = true } } }
        }
        composable(Routes.HOME) { HomeScreen(go) }
        composable(Routes.WORLDS) { entry -> WorldsScreen(nav.back(entry)) { go(Routes.map(it)) } }
        composable("map/{id}") { entry -> LevelMapScreen(entry.id(), nav.back(entry)) { go(Routes.game(it)) } }
        composable("game/{id}") { entry ->
            val levelId = entry.id()
            GameScreen(
                levelId,
                onExit = nav.exitLevel(entry, levelId),
                onLearn = { nav.navigate(Routes.learn(levelId)) { popUpTo("game/{id}") { inclusive = true } } },
                onNext = toNext,
            )
        }
        composable("learn/{id}") { entry ->
            val levelId = entry.id()
            LearningScreen(levelId, onQuiz = { go(Routes.quiz(levelId)) }, onNext = toNext, onExit = nav.exitLevel(entry, levelId))
        }
        composable("quiz/{id}") { entry -> QuizScreen(entry.id(), nav.back(entry)) }
        composable(Routes.WORDS) { entry -> MyWordsScreen(nav.back(entry)) { go(Routes.quiz(QuizViewModel.REVIEW)) } }
        composable(Routes.DAILY) { entry -> DailyScreen(nav.back(entry)) { go(Routes.game(it)) } }
        composable(Routes.ACHIEVEMENTS) { entry -> AchievementsScreen(nav.back(entry)) }
        composable(Routes.STATS) { entry -> StatisticsScreen(nav.back(entry)) }
        composable(Routes.SETTINGS) { entry -> SettingsScreen(nav.back(entry)) }
        composable(Routes.SHOP) { entry -> ShopScreen(nav.back(entry)) }
    }
}

private fun NavBackStackEntry.id() = arguments?.getString("id").orEmpty()

/** Ignores a second tap while the screen is already closing, which would otherwise pop two screens. */
private fun NavHostController.back(entry: NavBackStackEntry): () -> Unit = {
    if (entry.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) popBackStack()
}

/** Goes to the level's map, or back to the daily screen for a daily puzzle. */
private fun NavHostController.exitLevel(entry: NavBackStackEntry, levelId: String): () -> Unit = {
    if (entry.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
        val number = LevelCatalog.levelNumber(levelId)
        val target = if (number == null) Routes.DAILY else Routes.map(LevelCatalog.worldOf(number).id)
        navigate(target) {
            popUpTo(Routes.HOME)
            launchSingleTop = true
        }
    }
}

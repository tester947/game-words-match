package com.wordhunt.englishmaster.feature.statistics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wordhunt.englishmaster.core.LocalApp
import com.wordhunt.englishmaster.core.design.GameCard
import com.wordhunt.englishmaster.core.design.Page
import com.wordhunt.englishmaster.core.design.ProgressLine
import com.wordhunt.englishmaster.data.local.PlayerStats
import com.wordhunt.englishmaster.data.repository.GameRepository
import com.wordhunt.englishmaster.progression.LevelCatalog

@Composable
fun StatisticsScreen(onBack: () -> Unit) {
    val app = LocalApp.current
    val progress by app.game.progress.collectAsState(emptyMap())
    val words by app.game.vocabulary.collectAsState(emptyMap())
    val stats by app.game.stats.collectAsState(PlayerStats())
    val daily by app.game.daily.collectAsState(emptyList())
    val main = progress.keys.count { it <= LevelCatalog.MAIN_LEVELS }
    val minutes = stats.secondsPlayed / 60
    Page("Your progress", onBack) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), Arrangement.spacedBy(12.dp)) {
            GameCard(Modifier.fillMaxWidth()) {
                Text("Campaign", style = MaterialTheme.typography.titleMedium)
                Text("$main of ${LevelCatalog.MAIN_LEVELS} levels", Modifier.padding(bottom = 10.dp), style = MaterialTheme.typography.bodyLarge)
                ProgressLine(main, LevelCatalog.MAIN_LEVELS)
            }
            Pair2("Words learned" to "${words.values.count { it.learnedAt != null }}", "Stars" to "${progress.values.sumOf { it.stars }}")
            Pair2("Bonus levels" to "${progress.size - main}", "Time played" to if (minutes < 60) "$minutes min" else "${minutes / 60} h ${minutes % 60} min")
            Pair2(
                "Search accuracy" to percent(stats.correctSelections, stats.correctSelections + stats.wrongSelections),
                "Quiz accuracy" to percent(stats.quizCorrect, stats.quizAnswered),
            )
            Pair2(
                "Daily streak" to "${GameRepository.currentStreak(daily, app.clock.today())}",
                "Best streak" to "${GameRepository.bestStreak(daily)}",
            )
        }
    }
}

private fun percent(part: Int, whole: Int) = if (whole == 0) "No data yet" else "${part * 100 / whole}%"

@Composable
private fun Pair2(left: Pair<String, String>, right: Pair<String, String>) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        for ((label, value) in listOf(left, right)) {
            GameCard(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

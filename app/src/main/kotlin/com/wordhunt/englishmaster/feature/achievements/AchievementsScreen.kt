package com.wordhunt.englishmaster.feature.achievements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wordhunt.englishmaster.core.LocalApp
import com.wordhunt.englishmaster.core.design.GameCard
import com.wordhunt.englishmaster.core.design.LocalGameColors
import com.wordhunt.englishmaster.core.design.Page
import com.wordhunt.englishmaster.core.design.ProgressLine
import com.wordhunt.englishmaster.data.local.PlayerStats
import com.wordhunt.englishmaster.data.repository.BADGES
import com.wordhunt.englishmaster.data.repository.GameRepository

@Composable
fun AchievementsScreen(onBack: () -> Unit) {
    val game = LocalApp.current.game
    val owned by game.achievements.collectAsState(emptySet())
    val progress by game.progress.collectAsState(emptyMap())
    val words by game.vocabulary.collectAsState(emptyMap())
    val stats by game.stats.collectAsState(PlayerStats())
    val daily by game.daily.collectAsState(emptyList())
    val totals = GameRepository.milestones(
        progress.values.toList(), words.values.count { it.learnedAt != null }, words.values.count { it.isFavourite }, stats, daily,
    )
    Page("Badges", onBack, actions = { Text("${owned.size} of ${BADGES.size}", Modifier.padding(end = 16.dp), style = MaterialTheme.typography.titleMedium) }) {
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(BADGES, key = { it.id }) { badge ->
                val got = badge.id in owned
                val value = if (got) badge.goal else badge.value(totals).coerceAtMost(badge.goal)
                val colors = LocalGameColors.current
                GameCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.EmojiEvents, null, Modifier.size(40.dp), if (got) colors.star else colors.starEmpty)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(badge.title, style = MaterialTheme.typography.titleMedium)
                            Text(badge.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (got) Icon(Icons.Rounded.CheckCircle, "Earned", tint = MaterialTheme.colorScheme.secondary)
                        else Text("+${badge.reward}", style = MaterialTheme.typography.titleSmall)
                    }
                    Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        ProgressLine(value, badge.goal, Modifier.weight(1f))
                        Text("  $value/${badge.goal}", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

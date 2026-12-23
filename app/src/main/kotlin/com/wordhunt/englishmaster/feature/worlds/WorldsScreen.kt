package com.wordhunt.englishmaster.feature.worlds

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TheaterComedy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.wordhunt.englishmaster.core.LocalApp
import com.wordhunt.englishmaster.core.design.GameCard
import com.wordhunt.englishmaster.core.design.HighlightColors
import com.wordhunt.englishmaster.core.design.Ink
import com.wordhunt.englishmaster.core.design.LocalGameColors
import com.wordhunt.englishmaster.core.design.Page
import com.wordhunt.englishmaster.core.design.ProgressLine
import com.wordhunt.englishmaster.progression.LevelCatalog

private val icons = listOf(
    Icons.Rounded.LocalFlorist, Icons.Rounded.Pets, Icons.Rounded.Home, Icons.Rounded.SwapHoriz, Icons.AutoMirrored.Rounded.DirectionsRun,
    Icons.Rounded.Science, Icons.Rounded.TheaterComedy, Icons.Rounded.EmojiEvents, Icons.Rounded.Extension,
)

@Composable
fun WorldsScreen(onBack: () -> Unit, onWorld: (String) -> Unit) {
    val progress by LocalApp.current.game.progress.collectAsState(emptyMap())
    Page("Choose a world", onBack) {
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(LevelCatalog.worlds, key = { it.id }) { world ->
                val done = world.levels.count { it in progress }
                val stars = world.levels.sumOf { progress[it]?.stars ?: 0 }
                val open = LevelCatalog.isUnlocked(world.levels.first, progress.keys)
                GameCard(Modifier.fillMaxWidth(), onClick = { onWorld(world.id) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(56.dp).clip(RoundedCornerShape(16.dp))
                                .background(if (open) HighlightColors[(world.number - 1) % HighlightColors.size] else MaterialTheme.colorScheme.surfaceVariant),
                            Alignment.Center,
                        ) {
                            Icon(
                                if (open) icons[world.number - 1] else Icons.Rounded.Lock, if (open) null else "Locked",
                                tint = if (open) Ink else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Column(Modifier.weight(1f).padding(start = 14.dp)) {
                            Text(world.title, style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Levels ${world.levels.first} to ${world.levels.last} · ${world.difficulty}",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(world.theme, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        ProgressLine(done, world.levels.count(), Modifier.weight(1f))
                        Text("  $done/${world.levels.count()}  ", style = MaterialTheme.typography.titleSmall)
                        Icon(Icons.Rounded.Star, "stars", Modifier.size(18.dp), LocalGameColors.current.star)
                        Text(" $stars", style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }
    }
}

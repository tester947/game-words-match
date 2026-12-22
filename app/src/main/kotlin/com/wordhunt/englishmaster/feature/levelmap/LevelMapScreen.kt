package com.wordhunt.englishmaster.feature.levelmap

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wordhunt.englishmaster.core.LocalApp
import com.wordhunt.englishmaster.core.LocalSettings
import com.wordhunt.englishmaster.core.design.Page
import com.wordhunt.englishmaster.core.design.Stars
import com.wordhunt.englishmaster.progression.LevelCatalog

@Composable
fun LevelMapScreen(worldId: String, onBack: () -> Unit, onLevel: (String) -> Unit) {
    val app = LocalApp.current
    val saved by app.game.progress.collectAsState(null)
    val world = LevelCatalog.worlds.firstOrNull { it.id == worldId } ?: LevelCatalog.worlds.first()
    val progress = saved.orEmpty()
    val bonus = world.id == LevelCatalog.BONUS_WORLD
    val current = world.levels.firstOrNull { it !in progress && LevelCatalog.isUnlocked(it, progress.keys) }
    val grid = rememberLazyGridState()
    LaunchedEffect(saved != null) {
        if (saved != null && current != null && !bonus) grid.scrollToItem((current - world.levels.first - 8).coerceAtLeast(0))
    }
    Page(world.title, onBack) {
        LazyVerticalGrid(
            GridCells.Adaptive(72.dp), Modifier.weight(1f), grid, PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val sections = if (bonus) LevelCatalog.bonusTracks.map { it to it.levels } else listOf(null to world.levels)
            for ((track, levels) in sections) {
                if (track != null) {
                    item(key = track.title, span = { GridItemSpan(maxLineSpan) }) {
                        Column(Modifier.padding(top = 8.dp)) {
                            Text(track.title, style = MaterialTheme.typography.titleLarge)
                            val open = LevelCatalog.isUnlocked(track.levels.first, progress.keys)
                            Text(
                                if (open) track.description else "${track.description}. Opens after level ${track.unlockLevel}.",
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                items(levels.toList(), key = { it }) { number ->
                    LevelNode(number, progress[number]?.stars, LevelCatalog.isUnlocked(number, progress.keys), number == current) {
                        onLevel(LevelCatalog.levelId(number))
                    }
                }
            }
        }
        if (!LocalSettings.current.premium) app.ads.Banner(Modifier)
    }
}

@Composable
private fun LevelNode(number: Int, stars: Int?, open: Boolean, current: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val state = when {
        stars != null -> "completed with $stars stars"
        open -> "open"
        else -> "locked"
    }
    Surface(
        onClick, Modifier.aspectRatio(1f).semantics(mergeDescendants = true) { contentDescription = "Level $number, $state" },
        enabled = open, shape = RoundedCornerShape(18.dp),
        color = if (current) scheme.primary else if (stars != null) scheme.primaryContainer else if (open) scheme.surface else scheme.surfaceVariant,
        contentColor = if (current) scheme.onPrimary else if (stars != null) scheme.onPrimaryContainer else if (open) scheme.onSurface else scheme.onSurfaceVariant,
        border = if (current) BorderStroke(3.dp, scheme.secondary) else null,
        shadowElevation = if (open) 1.dp else 0.dp,
    ) {
        Column(Modifier.padding(6.dp), Arrangement.Center, Alignment.CenterHorizontally) {
            Text("$number", style = MaterialTheme.typography.titleLarge)
            if (stars != null) Stars(stars, size = 16.dp)
            if (!open) Icon(Icons.Rounded.Lock, null, Modifier.size(16.dp))
        }
    }
}

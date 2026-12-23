package com.wordhunt.englishmaster.feature.daily

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wordhunt.englishmaster.core.LocalApp
import com.wordhunt.englishmaster.core.design.GameButton
import com.wordhunt.englishmaster.core.design.GameCard
import com.wordhunt.englishmaster.core.design.Owl
import com.wordhunt.englishmaster.core.design.Page
import com.wordhunt.englishmaster.core.design.Stars
import com.wordhunt.englishmaster.data.repository.GameRepository
import com.wordhunt.englishmaster.puzzle.DailyPuzzle

@Composable
fun DailyScreen(onBack: () -> Unit, onPlay: (String) -> Unit) {
    val app = LocalApp.current
    val rows by app.game.daily.collectAsState(emptyList())
    val today = app.clock.today()
    val row = rows.firstOrNull { it.challengeDate == today.iso && it.completed }
    val streak = GameRepository.currentStreak(rows, today)
    val solved = rows.filter { it.completed }.mapTo(HashSet()) { it.challengeDate }
    Page("Daily challenge", onBack) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(16.dp), Alignment.CenterHorizontally,
        ) {
            Owl(Modifier.size(120.dp))
            Text(today.label, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            if (row != null) Stars(row.stars, size = 36.dp)
            Text(
                if (row != null) "Solved! A new puzzle arrives tomorrow."
                else "Solve today's puzzle to earn ${GameRepository.dailyReward(streak + 1)} coins.",
                style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
            )
            GameButton(if (row != null) "Play again" else "Play today's puzzle", { onPlay(DailyPuzzle.levelId(today.iso)) })
            GameCard(Modifier.fillMaxWidth()) {
                Text(if (streak == 1) "1-day streak" else "$streak-day streak", style = MaterialTheme.typography.titleLarge)
                Text("Best: ${GameRepository.bestStreak(rows)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), Arrangement.SpaceBetween) {
                    for (back in 6 downTo 0) {
                        val day = today - back
                        val done = day.iso in solved
                        Column(
                            Modifier.clearAndSetSemantics { contentDescription = "${day.label}, ${if (done) "solved" else "not solved"}" },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                Modifier.size(36.dp).clip(CircleShape)
                                    .background(if (done) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant),
                                Alignment.Center,
                            ) { if (done) Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.onSecondary) }
                            Text(if (back == 0) "Today" else day.label.take(3), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

package com.wordhunt.englishmaster.feature.gameplay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wordhunt.englishmaster.core.design.GameButton
import com.wordhunt.englishmaster.core.design.GameCard
import com.wordhunt.englishmaster.core.design.LocalGameColors
import com.wordhunt.englishmaster.core.design.LocalReducedMotion
import com.wordhunt.englishmaster.core.design.Owl
import com.wordhunt.englishmaster.core.design.SkyBackground
import com.wordhunt.englishmaster.core.design.SoftButton
import com.wordhunt.englishmaster.core.design.Stars
import com.wordhunt.englishmaster.core.util.formatTime
import com.wordhunt.englishmaster.data.repository.Completion
import com.wordhunt.englishmaster.model.Level
import com.wordhunt.englishmaster.progression.LevelCatalog

@Composable
fun CompletionScreen(level: Level, completion: Completion, onLearn: () -> Unit, onNext: (Int) -> Unit, onExit: () -> Unit) {
    val result = completion.result
    val reducedMotion = LocalReducedMotion.current
    val pop = remember { Animatable(if (reducedMotion) 1f else 0.4f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 260f)) }
    SkyBackground {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Owl(Modifier.size(110.dp))
            GameCard(Modifier.widthIn(max = 420.dp).fillMaxWidth()) {
                Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
                    Text("${levelTitle(level)} complete!", Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                    Stars(result.stars, Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value }, 56.dp)
                    Text("Score ${"%,d".format(result.score)}", style = MaterialTheme.typography.titleLarge)
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) {
                        Fact("Words", "${level.targets.size}")
                        Fact("Time", formatTime(result.seconds))
                        Fact("Hints", "${result.hintsUsed}")
                        Fact("Coins", "+${completion.coins + completion.dailyBonus}")
                    }
                    completion.badges.forEach {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.EmojiEvents, null, tint = LocalGameColors.current.star)
                            Text(" New badge: ${it.title} (+${it.reward} coins)", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }
            Column(Modifier.widthIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GameButton("Learn words", onLearn, color = Color(0xFF1E7A45), contentColor = Color.White, icon = Icons.Rounded.School)
                val next = if (level.levelNumber == 0) null else LevelCatalog.next(level.levelNumber)
                if (next != null) GameButton("Next level", { onNext(next) })
                SoftButton(if (level.levelNumber == 0) "Done" else "Level map", onExit)
            }
        }
    }
}

@Composable
private fun Fact(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

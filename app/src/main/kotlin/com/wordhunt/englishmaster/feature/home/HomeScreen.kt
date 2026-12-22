package com.wordhunt.englishmaster.feature.home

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wordhunt.englishmaster.core.LocalApp
import com.wordhunt.englishmaster.core.LocalSettings
import com.wordhunt.englishmaster.core.design.Coins
import com.wordhunt.englishmaster.core.design.GameButton
import com.wordhunt.englishmaster.core.design.GameLogo
import com.wordhunt.englishmaster.core.design.Owl
import com.wordhunt.englishmaster.core.design.SkyBackground
import com.wordhunt.englishmaster.core.findActivity
import com.wordhunt.englishmaster.core.navigation.Routes
import com.wordhunt.englishmaster.data.local.CurrencyBalance
import com.wordhunt.englishmaster.data.repository.GameRepository
import com.wordhunt.englishmaster.progression.LevelCatalog

@Composable
fun HomeScreen(go: (String) -> Unit) {
    val app = LocalApp.current
    val activity = LocalContext.current.findActivity()
    val progress by app.game.progress.collectAsState(null)
    val balance by app.game.balance.collectAsState(CurrencyBalance())
    val daily by app.game.daily.collectAsState(emptyList())
    // Consent and ads start here, after the home screen is already usable.
    LaunchedEffect(Unit) { activity?.let(app.ads::start) }

    val done = progress?.keys.orEmpty()
    val current = LevelCatalog.current(done)
    val today = app.clock.today()
    val solvedToday = daily.any { it.challengeDate == today.iso && it.completed }
    val streak = GameRepository.currentStreak(daily, today)

    Column(Modifier.fillMaxSize()) {
        SkyBackground(Modifier.weight(1f)) {
            Column(
                Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(Modifier.fillMaxWidth(), Arrangement.End) { Coins(balance.softCurrency) }
                GameLogo(size = 44.sp)
                Owl(Modifier.size(140.dp))
                Column(Modifier.widthIn(max = 380.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    GameButton(
                        if (done.isEmpty()) "Play" else "Continue: level $current",
                        { go(Routes.game(LevelCatalog.levelId(current))) },
                        color = Color(0xFF1E7A45), contentColor = Color.White, icon = Icons.Rounded.PlayArrow, enabled = progress != null,
                    )
                    GameButton(
                        if (solvedToday) "Daily done · $streak-day streak" else if (streak > 0) "Daily challenge · $streak-day streak" else "Daily challenge",
                        { go(Routes.DAILY) }, color = Color(0xFFB2470A), contentColor = Color.White, icon = Icons.Rounded.CalendarMonth,
                    )
                    GameButton("Worlds", { go(Routes.WORLDS) }, icon = Icons.Rounded.Map)
                    GameButton("My words", { go(Routes.WORDS) }, color = Color(0xFF1C66B8), contentColor = Color.White, icon = Icons.AutoMirrored.Rounded.MenuBook)
                }
                Row(Modifier.widthIn(max = 380.dp).fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                    Shortcut("Badges", Icons.Rounded.EmojiEvents, Modifier.weight(1f)) { go(Routes.ACHIEVEMENTS) }
                    Shortcut("Stats", Icons.Rounded.BarChart, Modifier.weight(1f)) { go(Routes.STATS) }
                    Shortcut("Shop", Icons.Rounded.Storefront, Modifier.weight(1f)) { go(Routes.SHOP) }
                    Shortcut("Settings", Icons.Rounded.Settings, Modifier.weight(1f)) { go(Routes.SETTINGS) }
                }
            }
        }
        if (!LocalSettings.current.premium) app.ads.Banner(Modifier)
    }
}

@Composable
private fun Shortcut(label: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick, modifier, shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, textAlign = TextAlign.Center)
        }
    }
}

package com.wordhunt.englishmaster.feature.premium

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.wordhunt.englishmaster.core.LocalApp
import com.wordhunt.englishmaster.core.LocalSettings
import com.wordhunt.englishmaster.core.design.Coins
import com.wordhunt.englishmaster.core.design.GameButton
import com.wordhunt.englishmaster.core.design.GameCard
import com.wordhunt.englishmaster.core.design.Page
import com.wordhunt.englishmaster.core.design.Palette
import com.wordhunt.englishmaster.core.design.SoftButton
import com.wordhunt.englishmaster.core.findActivity
import com.wordhunt.englishmaster.data.local.CurrencyBalance
import com.wordhunt.englishmaster.data.repository.GameRepository
import com.wordhunt.englishmaster.platform.analytics.Event
import kotlinx.coroutines.launch

@Composable
fun ShopScreen(onBack: () -> Unit) {
    val app = LocalApp.current
    val activity = LocalContext.current.findActivity()
    val settings = LocalSettings.current
    val balance by app.game.balance.collectAsState(CurrencyBalance())
    val store by app.billing.store.collectAsState()
    val adReady by app.ads.rewardedReady.collectAsState()
    LaunchedEffect(Unit) { app.billing.connect() }

    Page("Shop", onBack, actions = { Coins(balance.softCurrency, Modifier.padding(end = 8.dp)) }) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), Arrangement.spacedBy(12.dp)) {
            GameCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.WorkspacePremium, null, Modifier.size(36.dp), MaterialTheme.colorScheme.primary)
                    Text("  Word Hunt Premium", style = MaterialTheme.typography.titleLarge)
                }
                Text(
                    "No banners and no ads between levels, and every colour theme. One payment, no subscription. All levels stay free for everyone.",
                    Modifier.padding(vertical = 10.dp), style = MaterialTheme.typography.bodyLarge,
                )
                when {
                    settings.premium -> Text("You have Premium. Thank you!", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                    store.available -> GameButton("Buy for ${store.price ?: "the price shown by Google Play"}", { activity?.let(app.billing::buyPremium) })
                    else -> GameButton("Not available right now", {}, enabled = false)
                }
                TextButton(app.billing::restore) { Text("Restore purchase") }
                store.message?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            }
            GameCard(Modifier.fillMaxWidth()) {
                Text("Hints", style = MaterialTheme.typography.titleLarge)
                Text("Extra hints: ${balance.extraHints}. They work in any level.", Modifier.padding(vertical = 8.dp), style = MaterialTheme.typography.bodyLarge)
                SoftButton(
                    "1 hint for ${GameRepository.HINT_PRICE} coins", { app.scope.launch { app.game.buyHint() } },
                    icon = Icons.Rounded.Lightbulb, enabled = balance.softCurrency >= GameRepository.HINT_PRICE,
                )
                Box(Modifier.size(8.dp))
                SoftButton(
                    if (adReady) "Watch an ad for ${GameRepository.HINTS_PER_AD} hints" else "No ad available right now",
                    {
                        if (activity != null) app.ads.showRewarded(activity) { earned ->
                            if (earned) app.scope.launch {
                                app.game.addHints(GameRepository.HINTS_PER_AD)
                                app.analytics.log(Event.AD_REWARD_GRANTED, "hints=${GameRepository.HINTS_PER_AD}")
                            }
                        }
                    },
                    icon = Icons.Rounded.PlayCircle, enabled = adReady,
                )
            }
            GameCard(Modifier.fillMaxWidth()) {
                Text("Colour themes", style = MaterialTheme.typography.titleLarge)
                val owned = settings.ownedPalettes.split(",")
                Palette.entries.forEach { palette ->
                    val has = settings.premium || palette.name in owned
                    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(36.dp).clip(CircleShape).background(palette.primary))
                        Text(palette.title, Modifier.weight(1f).padding(start = 12.dp), style = MaterialTheme.typography.titleMedium)
                        when {
                            palette.name == settings.palette -> Text("In use", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
                            has -> SoftButton("Use ${palette.title}", { app.scope.launch { app.game.updateSettings { it.copy(palette = palette.name) } } }, Modifier.width(170.dp))
                            else -> SoftButton(
                                "${GameRepository.PALETTE_PRICE} coins", { app.scope.launch { app.game.buyPalette(palette.name) } },
                                Modifier.width(170.dp), enabled = balance.softCurrency >= GameRepository.PALETTE_PRICE,
                            )
                        }
                    }
                }
            }
        }
    }
}

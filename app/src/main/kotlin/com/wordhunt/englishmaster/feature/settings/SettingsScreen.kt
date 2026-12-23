package com.wordhunt.englishmaster.feature.settings

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.wordhunt.englishmaster.BuildConfig
import com.wordhunt.englishmaster.core.LocalApp
import com.wordhunt.englishmaster.core.LocalSettings
import com.wordhunt.englishmaster.core.design.GameCard
import com.wordhunt.englishmaster.core.design.Page
import com.wordhunt.englishmaster.core.design.SoftButton
import com.wordhunt.englishmaster.core.findActivity
import com.wordhunt.englishmaster.data.local.PlayerSettings
import com.wordhunt.englishmaster.platform.speech.Speaker
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val app = LocalApp.current
    val context = LocalContext.current
    val settings = LocalSettings.current
    val voice by app.speaker.status.collectAsState()
    val privacyForm by app.ads.privacyOptionsRequired.collectAsState()
    var confirmReset by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        app.speaker.prepare()
        onDispose { app.speaker.stop() }
    }
    fun update(change: (PlayerSettings) -> PlayerSettings) {
        app.scope.launch { app.game.updateSettings(change) }
    }
    Page("Settings", onBack) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), Arrangement.spacedBy(12.dp)) {
            GameCard(Modifier.fillMaxWidth()) {
                Text("Sound", style = MaterialTheme.typography.titleMedium)
                Toggle("Sound effects", settings.sound) { on -> update { it.copy(sound = on) } }
                Toggle("Music", settings.music) { on -> update { it.copy(music = on) } }
                Toggle("Vibration", settings.haptics) { on -> update { it.copy(haptics = on) } }
                Toggle("Spoken words", settings.speech) { on -> update { it.copy(speech = on) } }
                if (settings.speech) {
                    var rate by remember(settings.speechRate) { mutableFloatStateOf(settings.speechRate) }
                    Text("Speaking speed", Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyLarge)
                    Slider(
                        rate, { rate = it }, Modifier.semantics { contentDescription = "Speaking speed" }, valueRange = 0.5f..1.3f, steps = 7,
                        onValueChangeFinished = {
                            update { it.copy(speechRate = rate) }
                            app.speaker.speak("I am happy to help you learn.", rate)
                        },
                    )
                    if (voice == Speaker.Status.UNAVAILABLE) {
                        Text("No English voice is installed on this phone. You can add one in Android's text-to-speech settings.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            GameCard(Modifier.fillMaxWidth()) {
                Text("Appearance", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for ((id, label) in listOf("SYSTEM" to "Phone setting", "LIGHT" to "Light", "DARK" to "Dark")) {
                        FilterChip(settings.theme == id, { update { it.copy(theme = id) } }, { Text(label) })
                    }
                }
                Text("Language: English", Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyLarge)
            }
            GameCard(Modifier.fillMaxWidth()) {
                Text("Privacy", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Your progress stays on this phone and in your own Android backup. Word Hunt has no accounts and collects no play data. Ads are provided by Google AdMob.",
                    Modifier.padding(vertical = 8.dp), style = MaterialTheme.typography.bodyMedium,
                )
                if (BuildConfig.PRIVACY_POLICY_URL.isNotEmpty()) {
                    TextButton({ runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, BuildConfig.PRIVACY_POLICY_URL.toUri())) } }) { Text("Privacy policy") }
                }
                if (privacyForm) TextButton({ context.findActivity()?.let(app.ads::showPrivacyOptions) }) { Text("Ad privacy choices") }
            }
            GameCard(Modifier.fillMaxWidth()) {
                Text("Start over", style = MaterialTheme.typography.titleMedium)
                Text("Removes your levels, stars, words, coins and badges. Purchases are kept.", Modifier.padding(vertical = 8.dp), style = MaterialTheme.typography.bodyMedium)
                SoftButton("Reset progress", { confirmReset = true })
            }
            Text("Word Hunt ${BuildConfig.VERSION_NAME}", Modifier.padding(8.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset all progress?") },
            text = { Text("Every level, star, word, coin and badge will be removed. This cannot be undone.") },
            confirmButton = {
                TextButton({ confirmReset = false; app.scope.launch { app.game.resetProgress() } }) { Text("Reset", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton({ confirmReset = false }) { Text("Keep my progress") } },
        )
    }
}

@Composable
private fun Toggle(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(on, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(on, onCheckedChange = null)
    }
}

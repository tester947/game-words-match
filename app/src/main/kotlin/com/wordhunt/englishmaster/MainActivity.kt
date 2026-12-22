package com.wordhunt.englishmaster

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wordhunt.englishmaster.core.LocalApp
import com.wordhunt.englishmaster.core.LocalSettings
import com.wordhunt.englishmaster.core.findActivity
import com.wordhunt.englishmaster.core.design.Palette
import com.wordhunt.englishmaster.core.design.WordHuntTheme
import com.wordhunt.englishmaster.core.navigation.WordHuntNavigation
import com.wordhunt.englishmaster.data.local.PlayerSettings
import com.wordhunt.englishmaster.platform.analytics.Event

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as WordHuntApp).container
        setContent { WordHuntRoot(container) }
    }
}

/** The whole app for a given container. Tests start here with fakes. */
@Composable
fun WordHuntRoot(app: AppContainer, content: @Composable () -> Unit = { WordHuntNavigation() }) {
    val settings by app.game.settings.collectAsStateWithLifecycle(PlayerSettings())
    val premium by app.billing.premium.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { app.billing.connect() }
    LaunchedEffect(settings) { app.audio.apply(settings) }
    LaunchedEffect(premium) {
        val owned = premium ?: return@LaunchedEffect
        app.game.updateSettings {
            if (owned && !it.premium) app.analytics.log(Event.PURCHASE_COMPLETED, "premium")
            // After a refund, fall back to a theme the player still owns.
            val palette = if (owned || it.palette in it.ownedPalettes.split(",")) it.palette else Palette.INDIGO.name
            it.copy(premium = owned, palette = palette)
        }
    }
    LifecycleStartEffect(Unit) {
        app.audio.setForeground(true)
        onStopOrDispose { app.audio.setForeground(false) }
    }
    SystemBars(settings.theme)
    CompositionLocalProvider(LocalApp provides app, LocalSettings provides settings) {
        WordHuntTheme(settings.theme, Palette.of(settings.palette), content)
    }
}

/** Keeps status-bar icons readable when the in-game theme differs from the phone's. */
@Composable
private fun SystemBars(theme: String) {
    val activity = LocalContext.current.findActivity() as? ComponentActivity ?: return
    val dark = if (theme == "SYSTEM") isSystemInDarkTheme() else theme == "DARK"
    LaunchedEffect(dark) {
        val clear = Color.Transparent.toArgb()
        val style = if (dark) SystemBarStyle.dark(clear) else SystemBarStyle.light(clear, clear)
        activity.enableEdgeToEdge(style, style)
    }
}

package com.wordhunt.englishmaster.feature.splash

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wordhunt.englishmaster.core.LocalApp
import com.wordhunt.englishmaster.core.design.GameLogo
import com.wordhunt.englishmaster.core.design.Owl
import com.wordhunt.englishmaster.core.design.SkyBackground
import kotlinx.coroutines.delay

/** Shown while the bundled words load. It waits for that and nothing else, least of all the network. */
@Composable
fun SplashScreen(onReady: () -> Unit) {
    val app = LocalApp.current
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val loaded = runCatching { app.content.words() }.isSuccess
        delay(500)
        if (loaded) onReady() else failed = true
    }
    SkyBackground {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            GameLogo()
            Owl(Modifier.size(200.dp))
            if (failed) Text("The game files are damaged. Please reinstall Word Hunt.", style = MaterialTheme.typography.bodyLarge)
        }
    }
}

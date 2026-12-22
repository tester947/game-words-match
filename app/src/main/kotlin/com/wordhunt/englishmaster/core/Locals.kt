package com.wordhunt.englishmaster.core

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.wordhunt.englishmaster.AppContainer
import com.wordhunt.englishmaster.data.local.PlayerSettings

val LocalApp = staticCompositionLocalOf<AppContainer> { error("No app container") }
val LocalSettings = staticCompositionLocalOf { PlayerSettings() }

@Composable
inline fun <reified T : ViewModel> appViewModel(key: String? = null, crossinline create: (AppContainer) -> T): T {
    val app = LocalApp.current
    return viewModel(key = key, factory = viewModelFactory { initializer { create(app) } })
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

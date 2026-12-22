package com.wordhunt.englishmaster.core.design

import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.wordhunt.englishmaster.R

/** Display face for titles and buttons. */
val Fredoka = FontFamily(Font(R.font.fredoka_semibold, FontWeight.SemiBold), Font(R.font.fredoka_bold, FontWeight.Bold))

/** Reading face for lessons and the letter grid. */
val Nunito = FontFamily(Font(R.font.nunito_semibold, FontWeight.Normal), Font(R.font.nunito_extrabold, FontWeight.Bold))

/** Near-black used on every highlight colour, in light and dark themes alike. */
val Ink = Color(0xFF1E1B33)

/** Word highlights. Each one keeps [Ink] letters readable; repeats get an outline as well. */
val HighlightColors = listOf(
    Color(0xFFFF9CC2), Color(0xFFFFD84D), Color(0xFF6FDCEB), Color(0xFFC3A6FF),
    Color(0xFF8BE08B), Color(0xFFFFB066), Color(0xFF90BEFF), Color(0xFFD3E36B),
)

enum class Palette(val title: String, val primary: Color, val primaryDark: Color, val accent: Color, val skyTop: Color, val skyBottom: Color) {
    INDIGO("Indigo", Color(0xFF3D3A9C), Color(0xFFBDBAFF), Color(0xFF14785F), Color(0xFF6C8CF5), Color(0xFFD6E6FF)),
    OCEAN("Ocean", Color(0xFF075E85), Color(0xFF8ED3F2), Color(0xFF146F6B), Color(0xFF37A6CF), Color(0xFFD3F3FA)),
    FOREST("Forest", Color(0xFF256B3F), Color(0xFF9BDBAF), Color(0xFF6A5A12), Color(0xFF7CC68D), Color(0xFFEAF7DC)),
    SUNSET("Sunset", Color(0xFF9C2F63), Color(0xFFFFB1CE), Color(0xFF8F4A0B), Color(0xFFF58A7B), Color(0xFFFFE6C7)),
    ;

    companion object {
        fun of(id: String) = entries.firstOrNull { it.name == id } ?: INDIGO
    }
}

@Immutable
data class GameColors(
    val board: Color,
    val boardLetter: Color,
    val boardLine: Color,
    val skyTop: Color,
    val skyBottom: Color,
    val hillFar: Color,
    val hillNear: Color,
    val star: Color,
    val starEmpty: Color,
)

val LocalGameColors = staticCompositionLocalOf<GameColors> { error("No theme") }

/** True when the player has turned animations off in Android settings. */
val LocalReducedMotion = staticCompositionLocalOf { false }

@Composable
fun WordHuntTheme(theme: String, palette: Palette, content: @Composable () -> Unit) {
    val dark = when (theme) {
        "LIGHT" -> false
        "DARK" -> true
        else -> isSystemInDarkTheme()
    }
    val scheme = if (dark) {
        darkColorScheme(
            primary = palette.primaryDark, onPrimary = Ink,
            primaryContainer = Color(0xFF34325C), onPrimaryContainer = Color(0xFFE6E4FF),
            secondary = Color(0xFF7FDDBF), onSecondary = Ink,
            secondaryContainer = Color(0xFF174D3E), onSecondaryContainer = Color(0xFFC4F5E3),
            background = Color(0xFF15142A), onBackground = Color(0xFFECEAFB),
            surface = Color(0xFF211F3D), onSurface = Color(0xFFECEAFB),
            surfaceVariant = Color(0xFF2E2C50), onSurfaceVariant = Color(0xFFC9C6E3),
            outline = Color(0xFF8B88AD), error = Color(0xFFFFB3AE), onError = Ink,
        )
    } else {
        lightColorScheme(
            primary = palette.primary, onPrimary = Color.White,
            primaryContainer = Color(0xFFE6E5FA), onPrimaryContainer = Color(0xFF25235F),
            secondary = palette.accent, onSecondary = Color.White,
            secondaryContainer = Color(0xFFD4F1E7), onSecondaryContainer = Color(0xFF0C4637),
            background = Color(0xFFFBF8F3), onBackground = Ink,
            surface = Color.White, onSurface = Ink,
            surfaceVariant = Color(0xFFEFECF6), onSurfaceVariant = Color(0xFF524F6B),
            outline = Color(0xFF79769A), error = Color(0xFFB3261E), onError = Color.White,
        )
    }
    val game = if (dark) {
        GameColors(
            board = Color(0xFF25234A), boardLetter = Color(0xFFF3F1FF), boardLine = Color(0xFF37345F),
            skyTop = Color(0xFF15142A), skyBottom = Color(0xFF37346E), hillFar = Color(0xFF24413F), hillNear = Color(0xFF1C3331),
            star = Color(0xFFFFC93C), starEmpty = Color(0xFF4B4872),
        )
    } else {
        GameColors(
            board = Color.White, boardLetter = Ink, boardLine = Color(0xFFECE8F4),
            skyTop = palette.skyTop, skyBottom = palette.skyBottom, hillFar = Color(0xFFA9DB9A), hillNear = Color(0xFF7CC576),
            star = Color(0xFFFFB800), starEmpty = Color(0xFFD5D1E3),
        )
    }
    val context = LocalContext.current
    val reducedMotion = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    CompositionLocalProvider(LocalGameColors provides game, LocalReducedMotion provides reducedMotion) {
        MaterialTheme(colorScheme = scheme, typography = GameTypography, content = content)
    }
}

private val GameTypography = Typography().run {
    fun TextStyle.display() = copy(fontFamily = Fredoka, fontWeight = FontWeight.SemiBold)
    fun TextStyle.reading() = copy(fontFamily = Nunito)
    copy(
        displayLarge = displayLarge.display(), displayMedium = displayMedium.display(), displaySmall = displaySmall.display(),
        headlineLarge = headlineLarge.display(), headlineMedium = headlineMedium.display(), headlineSmall = headlineSmall.display(),
        titleLarge = titleLarge.display(), titleMedium = titleMedium.display().copy(fontSize = 17.sp), titleSmall = titleSmall.display(),
        bodyLarge = bodyLarge.reading(), bodyMedium = bodyMedium.reading(), bodySmall = bodySmall.reading(),
        labelLarge = labelLarge.display(), labelMedium = labelMedium.reading(), labelSmall = labelSmall.reading(),
    )
}

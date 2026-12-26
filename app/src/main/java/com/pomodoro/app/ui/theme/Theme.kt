package com.pomodoro.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.pomodoro.app.model.PomodoroMode
import com.pomodoro.app.model.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFFD84339),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDAD6),
    onPrimaryContainer = Color(0xFF410002),
    secondary = Color(0xFF00796B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFB2DFDB),
    onSecondaryContainer = Color(0xFF00251A),
    tertiary = Color(0xFF3949AB),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFDDE1FF),
    onTertiaryContainer = Color(0xFF001159),
    background = Color(0xFFFCF8F7),
    onBackground = Color(0xFF201A19),
    surface = Color(0xFFFCF8F7),
    onSurface = Color(0xFF201A19),
    surfaceVariant = Color(0xFFF3E4E2),
    onSurfaceVariant = Color(0xFF534341),
    outline = Color(0xFF857370)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFFF8A80),
    onPrimary = Color(0xFF5F1412),
    primaryContainer = Color(0xFF8C1D18),
    onPrimaryContainer = Color(0xFFFFDAD6),
    secondary = Color(0xFF80CBC4),
    onSecondary = Color(0xFF003731),
    secondaryContainer = Color(0xFF005047),
    onSecondaryContainer = Color(0xFFB2DFDB),
    tertiary = Color(0xFFB3C5FF),
    onTertiary = Color(0xFF0D217A),
    tertiaryContainer = Color(0xFF223791),
    onTertiaryContainer = Color(0xFFDDE1FF),
    background = Color(0xFF141212),
    onBackground = Color(0xFFEDE0DE),
    surface = Color(0xFF141212),
    onSurface = Color(0xFFEDE0DE),
    surfaceVariant = Color(0xFF2B2322),
    onSurfaceVariant = Color(0xFFD8C2BF),
    outline = Color(0xFFA08C89)
)

@Composable
fun modeAccentColor(mode: PomodoroMode): Color {
    return when (mode) {
        PomodoroMode.FOCUS -> MaterialTheme.colorScheme.primary
        PomodoroMode.SHORT_BREAK -> MaterialTheme.colorScheme.secondary
        PomodoroMode.LONG_BREAK -> MaterialTheme.colorScheme.tertiary
    }
}

@Composable
fun PomodoroTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    MaterialTheme(
        colorScheme = if (useDarkTheme) DarkColorScheme else LightColorScheme,
        content = content
    )
}

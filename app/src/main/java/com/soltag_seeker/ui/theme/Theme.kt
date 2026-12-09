package com.soltag_seeker.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private val SolTagDarkScheme = darkColorScheme(
    primary = DarkSolTagColors.accent,
    secondary = DarkSolTagColors.purple,
    tertiary = DarkSolTagColors.lime,
    background = DarkSolTagColors.bg,
    surface = DarkSolTagColors.card,
    surfaceVariant = DarkSolTagColors.surface,
    onBackground = DarkSolTagColors.textPrimary,
    onSurface = DarkSolTagColors.textPrimary,
    onPrimary = DarkSolTagColors.onAccent,
    onSecondary = DarkSolTagColors.textPrimary,
    error = DarkSolTagColors.crimson,
)

private val SolTagLightScheme = lightColorScheme(
    primary = LightSolTagColors.accent,
    secondary = LightSolTagColors.purple,
    tertiary = LightSolTagColors.lime,
    background = LightSolTagColors.bg,
    surface = LightSolTagColors.card,
    surfaceVariant = LightSolTagColors.surface,
    onBackground = LightSolTagColors.textPrimary,
    onSurface = LightSolTagColors.textPrimary,
    onPrimary = LightSolTagColors.onAccent,
    onSecondary = Color.White,
    error = LightSolTagColors.crimson,
)

@Composable
fun SoltagSeekerTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkSolTagColors else LightSolTagColors
    val scheme = if (darkTheme) SolTagDarkScheme else SolTagLightScheme
    CompositionLocalProvider(LocalSolTagColors provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            typography = Typography,
            content = content,
        )
    }
}

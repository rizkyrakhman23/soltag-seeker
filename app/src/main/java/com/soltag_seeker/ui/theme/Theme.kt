package com.soltag_seeker.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val SolTagDarkScheme = darkColorScheme(
    primary = SolanaEmerald,
    secondary = SolanaPurple,
    tertiary = CoinGeckoLime,
    background = Obsidian,
    surface = GlassCard,
    surfaceVariant = ObsidianSurface,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    onPrimary = Obsidian,
    onSecondary = TextPrimary,
    error = Crimson,
)

@Composable
fun SoltagSeekerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SolTagDarkScheme,
        typography = Typography,
        content = content,
    )
}

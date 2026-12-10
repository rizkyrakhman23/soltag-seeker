package com.soltag_seeker.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Legacy static defaults (kept for splash bumper & dark fallback)
val Obsidian = Color(0xFF06080C)
val ObsidianSurface = Color(0xFF0A0E15)
val GlassCard = Color(0xFF101520)
val CarbonElevated = Color(0xFF161D2B)
val GlassBorder = Color(0x18FFFFFF)
val HairlineDivider = Color(0x10FFFFFF)

val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFF94A3B8)
val TextMuted = Color(0xFF64748B)

val SolanaEmerald = Color(0xFF14F195)
val SolanaPurple = Color(0xFFA78BFA)
val Amber = Color(0xFFF59E0B)
val Crimson = Color(0xFFFB7185)
val CoinGeckoLime = Color(0xFF8DC63F)
val SkyCyan = Color(0xFF38BDF8)

@Immutable
data class SolTagColors(
    val isDark: Boolean,
    val bg: Color,
    val surface: Color,
    val card: Color,
    val elevated: Color,
    val border: Color,
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val onAccent: Color,
    val purple: Color,
    val amber: Color,
    val crimson: Color,
    val lime: Color,
    val cyan: Color,
)

val DarkSolTagColors = SolTagColors(
    isDark = true,
    bg = Color(0xFF07090D),
    surface = Color(0xFF0D1118),
    card = Color(0xFF121722),
    elevated = Color(0xFF1A2130),
    border = Color(0x14FFFFFF),
    divider = Color(0x0EFFFFFF),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFF94A3B8),
    textMuted = Color(0xFF64748B),
    accent = Color(0xFF14F195),
    onAccent = Color(0xFF06080C),
    purple = Color(0xFFA78BFA),
    amber = Color(0xFFF59E0B),
    crimson = Color(0xFFFB7185),
    lime = Color(0xFF8DC63F),
    cyan = Color(0xFF38BDF8),
)

// High-contrast Apple / Revolut Pearl Light Mode (crisp outdoors in daylight!)
val LightSolTagColors = SolTagColors(
    isDark = false,
    bg = Color(0xFFF4F6FA),
    surface = Color(0xFFEAEFF6),
    card = Color(0xFFFFFFFF),
    elevated = Color(0xFFF1F5F9),
    border = Color(0xFFDFE6F0),
    divider = Color(0xFFE6ECF4),
    textPrimary = Color(0xFF0B1220),
    textSecondary = Color(0xFF475569),
    textMuted = Color(0xFF64748B),
    accent = Color(0xFF059669),     // Deep emerald for AAA daylight readability
    onAccent = Color(0xFFFFFFFF),
    purple = Color(0xFF7C3AED),
    amber = Color(0xFFD97706),
    crimson = Color(0xFFE11D48),
    lime = Color(0xFF4D7C0F),
    cyan = Color(0xFF0284C7),
)

val LocalSolTagColors = staticCompositionLocalOf { DarkSolTagColors }

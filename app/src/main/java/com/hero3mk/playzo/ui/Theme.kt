package com.hero3mk.playzo.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// PLAYZO palette, exactly as specified: deep space background, purple as the accent,
// cyan for the things that need to stand out. Nothing is allowed to glow at once.
val Bg = Color(0xFF080710)
val Bg2 = Color(0xFF141020)
val CardBg = Color(0xFF201831)
val CardHi = Color(0xFF2A2140)
val Purple = Color(0xFF873BFF)
val NeonPurple = Color(0xFFBD75FF)
val Cyan = Color(0xFF36D9FF)
val Ink = Color(0xFFF4F0FF)
val Muted = Color(0xFF8B84A8)

// Old names kept so every existing screen picks up the new palette without a rewrite.
val Mint = Cyan
val Gold = NeonPurple

private val scheme = darkColorScheme(
    primary = Purple,
    onPrimary = Ink,
    secondary = Cyan,
    background = Bg,
    onBackground = Ink,
    surface = CardBg,
    onSurface = Ink,
    surfaceVariant = CardHi,
    onSurfaceVariant = Muted,
    outline = Color(0xFF3A2F55),
    error = Color(0xFFFF6B8A)
)

@Composable
fun PlayzoTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = Typography(), content = content)
}

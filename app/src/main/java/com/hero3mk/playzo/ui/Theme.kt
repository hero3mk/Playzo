package com.hero3mk.playzo.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Bg = Color(0xFF0B0F14)
val CardBg = Color(0xFF151C24)
val CardHi = Color(0xFF1D2731)
val Mint = Color(0xFF7CFFCB)
val Ink = Color(0xFFE8EEF5)
val Muted = Color(0xFF8FA0B3)
val Gold = Color(0xFFFFD166)

private val scheme = darkColorScheme(
    primary = Mint,
    onPrimary = Color(0xFF06231A),
    secondary = Gold,
    background = Bg,
    onBackground = Ink,
    surface = CardBg,
    onSurface = Ink,
    surfaceVariant = CardHi,
    onSurfaceVariant = Muted,
    outline = Color(0xFF2A3644),
    error = Color(0xFFFF8FA3)
)

@Composable
fun PlayzoTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = Typography(), content = content)
}

package com.hero3mk.playzo.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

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

/** The type scale. One display weight per screen, one section size, one label size. */
object Type {
    val display = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.6).sp)
    val hero = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.3).sp)
    val title = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold)
    val section = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
    val body = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal)
    val caption = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Normal)
    val number = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Black)
}

/**
 * A colour with an alpha that is always inside the range Compose accepts. An animation, a
 * spring or an eased ramp can land a hair above 1.0, and Color.copy refuses it with an
 * IllegalArgumentException - which kills the frame, and with it the app. Every computed alpha
 * in the app goes through here.
 */
fun Color.a(value: Float): Color {
    val v = if (value.isNaN()) 0f else value.coerceIn(0f, 1f)
    return copy(alpha = v)
}

// Glass tints, used by every card so the surfaces feel like one material.
val GlassTop = Color(0x14FFFFFF)
val GlassBottom = Color(0x05FFFFFF)
val GlassBorderTop = Color(0x2EFFFFFF)
val GlassBorderBottom = Color(0x0AFFFFFF)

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

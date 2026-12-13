package com.hero3mk.playzo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hero3mk.playzo.AVATAR_COLORS
import com.hero3mk.playzo.AVATAR_GLYPHS
import com.hero3mk.playzo.Profile

/**
 * The player's avatar: a preset glyph on their colour, inside their frame.
 * Drawn, not uploaded: the free plan has no file storage, and this stays sharp at any size.
 */
@Composable
fun PlayerAvatar(profile: Profile, size: Dp = 44.dp) {
    val base = Color(AVATAR_COLORS[profile.color.coerceIn(0, AVATAR_COLORS.size - 1)])
    val glyph = AVATAR_GLYPHS[profile.avatar.coerceIn(0, AVATAR_GLYPHS.size - 1)]
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val r = this.size.minDimension / 2f
            drawCircle(
                brush = Brush.linearGradient(
                    listOf(base.copy(alpha = 0.95f), Purple.copy(alpha = 0.85f)),
                    start = Offset(0f, 0f),
                    end = Offset(this.size.width, this.size.height)
                ),
                radius = r
            )
            drawCircle(color = Color(0xFF0B0912).copy(alpha = 0.55f), radius = r * 0.78f)
            when (profile.frame) {
                1 -> drawCircle(color = NeonPurple, radius = r * 0.92f, style = Stroke(width = r * 0.09f))
                2 -> {
                    drawCircle(color = Cyan, radius = r * 0.95f, style = Stroke(width = r * 0.06f))
                    drawCircle(color = NeonPurple, radius = r * 0.80f, style = Stroke(width = r * 0.05f))
                }
                else -> drawCircle(color = base.copy(alpha = 0.55f), radius = r * 0.98f, style = Stroke(width = r * 0.05f))
            }
        }
        Text(
            text = glyph,
            color = Ink,
            fontSize = (size.value * 0.40f).sp,
            fontWeight = FontWeight.Black
        )
    }
}

/** Avatar for someone we only know by name (a room seat, a recent player). */
@Composable
fun NameAvatar(name: String, size: Dp = 40.dp) {
    val seed = name.fold(0) { acc, c -> acc * 31 + c.code }
    val color = Color(AVATAR_COLORS[Math.floorMod(seed, AVATAR_COLORS.size)])
    val initial = name.trim().take(1).ifBlank { "?" }.uppercase()
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val r = this.size.minDimension / 2f
            drawCircle(color = color.copy(alpha = 0.85f), radius = r)
            drawCircle(color = Color(0xFF0B0912).copy(alpha = 0.5f), radius = r * 0.78f)
        }
        Text(initial, color = Ink, fontSize = (size.value * 0.40f).sp, fontWeight = FontWeight.Bold)
    }
}

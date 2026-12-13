package com.hero3mk.playzo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hero3mk.playzo.R

/**
 * The PLAYZO mark: the folded P, drawn by the designer and shipped as the same image
 * everywhere (launcher icon, splash, home). Not redrawn in code, so it never drifts
 * from the artwork.
 */
@Composable
fun PlayzoMark(size: Dp = 96.dp, glow: Float = 1f) {
    Image(
        painter = painterResource(R.drawable.playzo_mark),
        contentDescription = null,
        modifier = Modifier.size(size).alpha(glow.coerceIn(0f, 1f))
    )
}

@Composable
fun PlayzoWordmark(size: Int = 30) {
    // The platform font on purpose: a font resource that fails to resolve throws in
    // composition, and this wordmark sits on the first screen after the splash.
    Text(
        text = "PLAYZO",
        color = Ink,
        fontSize = size.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 2.sp
    )
}

/** Circular avatar with the player's initial. Real image uploads come with the profile system. */
@Composable
fun Avatar(name: String, size: Dp = 40.dp) {
    val initial = name.trim().take(1).ifBlank { "?" }.uppercase()
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val r = this.size.minDimension / 2f
            drawCircle(
                brush = Brush.linearGradient(listOf(Purple, Cyan)),
                radius = r,
                center = Offset(r, r)
            )
            drawCircle(color = Color(0xFF0B0912), radius = r * 0.88f, center = Offset(r, r))
        }
        Text(
            text = initial,
            color = Ink,
            fontSize = (size.value * 0.42f).sp,
            fontWeight = FontWeight.Bold
        )
    }
}

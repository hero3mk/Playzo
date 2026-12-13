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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The PLAYZO mark: a geometric P standing inside an opening portal.
 * Drawn rather than shipped as an image, so it stays sharp at any size and can animate.
 */
@Composable
fun PlayzoMark(size: Dp = 96.dp, glow: Float = 1f) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val cx = w / 2f
        val cy = this.size.height / 2f
        val r = w * 0.40f

        // The portal: a sweep of purple into cyan, brightest at the top right.
        drawCircle(
            brush = Brush.sweepGradient(listOf(Purple, NeonPurple, Cyan, Purple)),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = w * 0.06f),
            alpha = 0.75f * glow
        )

        // The P is one filled glyph with a real counter, laid out in a 100x100 box.
        val u = w / 100f
        fun gx(x: Float) = cx + (x - 50f) * u
        fun gy(y: Float) = cy + (y - 50f) * u
        val p = Path().apply {
            fillType = PathFillType.EvenOdd
            moveTo(gx(28.5f), gy(78f))
            lineTo(gx(28.5f), gy(22f))
            lineTo(gx(54.5f), gy(22f))
            cubicTo(gx(63.89f), gy(22f), gx(71.5f), gy(29.61f), gx(71.5f), gy(39f))
            cubicTo(gx(71.5f), gy(48.39f), gx(63.89f), gy(56f), gx(54.5f), gy(56f))
            lineTo(gx(40.5f), gy(56f))
            lineTo(gx(40.5f), gy(78f))
            close()
            moveTo(gx(40.5f), gy(31f))
            lineTo(gx(54.5f), gy(31f))
            cubicTo(gx(58.92f), gy(31f), gx(62.5f), gy(34.58f), gx(62.5f), gy(39f))
            cubicTo(gx(62.5f), gy(43.42f), gx(58.92f), gy(47f), gx(54.5f), gy(47f))
            lineTo(gx(40.5f), gy(47f))
            close()
        }
        drawPath(p, color = Ink)
    }
}

@Composable
fun PlayzoWordmark(size: Int = 30) {
    Text(
        text = "PLAYZO",
        color = Ink,
        fontSize = size.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 4.sp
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

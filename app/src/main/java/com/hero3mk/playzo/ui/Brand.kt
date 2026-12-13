package com.hero3mk.playzo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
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

        drawCircle(
            brush = Brush.sweepGradient(listOf(Purple, NeonPurple, Cyan, Purple)),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = w * 0.075f),
            alpha = 0.55f * glow
        )
        drawArc(
            color = Cyan,
            startAngle = -40f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(cx - r * 0.78f, cy - r * 0.78f),
            size = Size(r * 1.56f, r * 1.56f),
            style = Stroke(width = w * 0.045f, cap = StrokeCap.Round),
            alpha = 0.9f * glow
        )

        val stroke = Stroke(width = w * 0.095f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val left = cx - r * 0.42f
        val top = cy - r * 0.62f
        val bottom = cy + r * 0.62f
        val bowlRight = cx + r * 0.42f
        val bowlMid = cy - r * 0.06f

        val p = Path().apply {
            moveTo(left, bottom)
            lineTo(left, top)
            lineTo(bowlRight - r * 0.05f, top)
            cubicTo(
                bowlRight + r * 0.28f, top,
                bowlRight + r * 0.28f, bowlMid,
                bowlRight - r * 0.05f, bowlMid
            )
            lineTo(left, bowlMid)
        }
        drawPath(p, color = Ink, style = stroke)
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

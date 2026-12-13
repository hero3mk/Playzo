package com.hero3mk.playzo.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The win beat for one game. Each game gets its own motion instead of the same confetti
 * everywhere: a line through the row, discs dropping, tokens dancing, cards fanning, a brush
 * stroke. Transforms and alpha only, and it only exists while the result screen is on.
 */
@Composable
fun Victory(kind: String, accent: Color, modifier: Modifier = Modifier) {
    val p = remember { Animatable(0f) }
    LaunchedEffect(kind) {
        p.snapTo(0f)
        p.animateTo(1f, tween(900, easing = LinearEasing))
    }
    Canvas(modifier) {
        val t = p.value
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        when (kind) {
            "line" -> {
                // A line drawn through the winning row, then a second pass that fades.
                val grow = (t / 0.55f).coerceIn(0f, 1f)
                val start = Offset(w * 0.08f, h * 0.72f)
                val end = Offset(w * 0.08f + (w * 0.84f) * grow, h * 0.28f)
                drawLine(accent, start, end, strokeWidth = 9f)
                drawCircle(Color.White.copy(alpha = 0.9f * (1f - grow)), 7f, end)
                if (t > 0.55f) {
                    val f = ((t - 0.55f) / 0.45f).coerceIn(0f, 1f)
                    drawLine(accent.copy(alpha = 0.5f * (1f - f)), start, end, strokeWidth = 9f + 18f * f)
                }
            }
            "discs" -> {
                // Four discs dropping into a row.
                for (k in 0 until 4) {
                    val delay = k * 0.10f
                    val q = ((t - delay) / 0.45f).coerceIn(0f, 1f)
                    if (q <= 0f) continue
                    val drop = 1f - (1f - q) * (1f - q)
                    val x = cx + (k - 1.5f) * (w * 0.17f)
                    val y = -h * 0.2f + (cy - (-h * 0.2f)) * drop
                    drawCircle(accent, w * 0.06f, Offset(x, y))
                    drawCircle(Color.White.copy(alpha = 0.35f), w * 0.06f, Offset(x, y), style = Stroke(width = 3f))
                }
            }
            "tokens" -> {
                // Tokens bouncing round the centre, one per corner colour.
                val colours = listOf(accent, Cyan, Mint, Rose)
                for (k in 0 until 4) {
                    val ang = t * 2f * PI.toFloat() + k * (PI.toFloat() / 2f)
                    val r = h * 0.28f * (0.6f + 0.4f * sin(t * 6f + k))
                    val x = cx + cos(ang) * r
                    val y = cy + sin(ang) * r * 0.7f
                    drawCircle(colours[k], w * 0.055f, Offset(x, y))
                    drawCircle(Color(0xFF0B0918), w * 0.055f, Offset(x, y), style = Stroke(width = 4f))
                }
            }
            "cards" -> {
                // A hand of cards fanning out from the centre.
                for (k in -2..2) {
                    val q = ((t - (k + 2) * 0.06f) / 0.5f).coerceIn(0f, 1f)
                    if (q <= 0f) continue
                    val ang = k * 14f * q
                    val rad = ang * PI.toFloat() / 180f
                    val dist = h * 0.22f * q
                    val x = cx + sin(rad) * dist
                    val y = cy + dist * 0.5f
                    drawRoundRect(
                        color = if (k % 2 == 0) accent.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.85f),
                        topLeft = Offset(x - w * 0.045f, y - h * 0.09f),
                        size = Size(w * 0.09f, h * 0.18f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f)
                    )
                }
            }
            "brush" -> {
                // A brush stroke sweeping across, thinning as it goes.
                var x = w * 0.1f
                val endX = w * 0.1f + w * 0.8f * t
                while (x < endX) {
                    val wave = sin((x / w) * 3.4f * PI.toFloat()) * h * 0.10f
                    drawCircle(accent.copy(alpha = 0.85f), 7f - 3f * (x / w), Offset(x, cy + wave))
                    x += 6f
                }
            }
            else -> {
                // Confetti, the shared fallback.
                val rnd = kotlin.random.Random(7)
                repeat(40) {
                    val x = rnd.nextFloat() * w
                    val speed = 0.4f + rnd.nextFloat()
                    val y = -20f + ((t * speed * 1.6f) % 1.2f) * (h + 40f)
                    drawCircle(
                        if (it % 3 == 0) Color.White else accent,
                        3f + rnd.nextFloat() * 3f,
                        Offset(x, y)
                    )
                }
            }
        }
    }
}

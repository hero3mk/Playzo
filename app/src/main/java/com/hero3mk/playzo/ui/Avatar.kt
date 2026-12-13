package com.hero3mk.playzo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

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
                    listOf(base.a(0.95f), Purple.a(0.85f)),
                    start = Offset(0f, 0f),
                    end = Offset(this.size.width, this.size.height)
                ),
                radius = r
            )
            drawCircle(color = Color(0xFF0B0912).a(0.55f), radius = r * 0.78f)
            when (profile.frame) {
                1 -> drawCircle(color = NeonPurple, radius = r * 0.92f, style = Stroke(width = r * 0.09f))
                2 -> {
                    drawCircle(color = Cyan, radius = r * 0.95f, style = Stroke(width = r * 0.06f))
                    drawCircle(color = NeonPurple, radius = r * 0.80f, style = Stroke(width = r * 0.05f))
                }
                3 -> {
                    drawArc(
                        color = Cyan, startAngle = 20f, sweepAngle = 120f, useCenter = false,
                        topLeft = Offset(r * 0.06f, r * 0.06f),
                        size = Size(r * 1.88f, r * 1.88f),
                        style = Stroke(width = r * 0.10f)
                    )
                    drawArc(
                        color = NeonPurple, startAngle = 200f, sweepAngle = 120f, useCenter = false,
                        topLeft = Offset(r * 0.06f, r * 0.06f),
                        size = Size(r * 1.88f, r * 1.88f),
                        style = Stroke(width = r * 0.10f)
                    )
                }
                4 -> {
                    val path = Path()
                    for (k in 0..6) {
                        val a = (-PI.toFloat() / 2f) + k * (2f * PI.toFloat() / 6f)
                        val x = r + cos(a) * r * 0.94f
                        val y = r + sin(a) * r * 0.94f
                        if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    path.close()
                    drawPath(path, color = Mint, style = Stroke(width = r * 0.08f))
                }
                5 -> {
                    for (k in 0 until 12) {
                        drawArc(
                            color = NeonPurple.a(0.9f),
                            startAngle = k * 30f, sweepAngle = 16f, useCenter = false,
                            topLeft = Offset(r * 0.05f, r * 0.05f),
                            size = Size(r * 1.9f, r * 1.9f),
                            style = Stroke(width = r * 0.09f)
                        )
                    }
                }
                6 -> {
                    drawCircle(color = Cyan.a(0.85f), radius = r * 0.96f, style = Stroke(width = r * 0.04f))
                    drawCircle(color = NeonPurple.a(0.75f), radius = r * 0.86f, style = Stroke(width = r * 0.035f))
                    drawCircle(color = Rose.a(0.65f), radius = r * 0.76f, style = Stroke(width = r * 0.03f))
                }
                7 -> {
                    // A glow ring: three passes, wider and fainter outward.
                    drawCircle(color = NeonPurple.a(0.16f), radius = r * 0.94f, style = Stroke(width = r * 0.26f))
                    drawCircle(color = NeonPurple.a(0.38f), radius = r * 0.94f, style = Stroke(width = r * 0.14f))
                    drawCircle(color = Color.White.a(0.85f), radius = r * 0.94f, style = Stroke(width = r * 0.045f))
                }
                8 -> {
                    drawCircle(color = Cyan.a(0.35f), radius = r * 0.96f, style = Stroke(width = r * 0.03f))
                    for (k in 0 until 14) {
                        val a = k * (2f * PI.toFloat() / 14f)
                        drawCircle(
                            color = if (k % 2 == 0) Mint else Color.White,
                            radius = r * (if (k % 2 == 0) 0.07f else 0.045f),
                            center = Offset(r + cos(a) * r * 0.94f, r + sin(a) * r * 0.94f)
                        )
                    }
                }
                9 -> {
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(NeonPurple.a(0.45f), Color.Transparent),
                            center = Offset(r, r), radius = r
                        ),
                        radius = r, center = Offset(r, r)
                    )
                    drawArc(
                        color = NeonPurple, startAngle = 0f, sweepAngle = 300f, useCenter = false,
                        topLeft = Offset(r * 0.08f, r * 0.08f), size = Size(r * 1.84f, r * 1.84f),
                        style = Stroke(width = r * 0.09f)
                    )
                    drawCircle(color = Cyan, radius = r * 0.06f, center = Offset(r * 1.86f, r))
                }
                else -> drawCircle(color = base.a(0.55f), radius = r * 0.98f, style = Stroke(width = r * 0.05f))
            }
        }
        val picture = remember(profile.photo) { com.hero3mk.playzo.Photo.bitmap(profile.photo) }
        if (picture != null) {
            Image(
                bitmap = picture.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size * 0.74f)
                    .clip(CircleShape)
            )
        } else {
            Text(
                text = glyph,
                color = Ink,
                fontSize = (size.value * 0.40f).sp,
                fontWeight = FontWeight.Black
            )
        }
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
            drawCircle(color = color.a(0.85f), radius = r)
            drawCircle(color = Color(0xFF0B0912).a(0.5f), radius = r * 0.78f)
        }
        Text(initial, color = Ink, fontSize = (size.value * 0.40f).sp, fontWeight = FontWeight.Bold)
    }
}

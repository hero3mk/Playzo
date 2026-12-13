package com.hero3mk.playzo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Banner backgrounds for the account. Photo upload would need file storage, which is the paid
 * tier, so the banner is designed instead: twelve surfaces drawn in code, sharp at any size and
 * free to store as a single number on the profile.
 */
val BANNERS = listOf(
    "Aurora", "Nebula", "Portal", "Grid", "Waves", "Stars",
    "Rings", "Hex", "Split", "Dusk", "Embers", "Quiet"
)

@Composable
fun BannerArt(index: Int, modifier: Modifier = Modifier) {
    val i = Math.floorMod(index, BANNERS.size)
    Box(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    when (i) {
                        1 -> listOf(Color(0xFF1B1035), Color(0xFF0B0918))
                        2 -> listOf(Color(0xFF241246), Color(0xFF090713))
                        3 -> listOf(Color(0xFF0E1224), Color(0xFF090713))
                        4 -> listOf(Color(0xFF101A33), Color(0xFF0A0A16))
                        5 -> listOf(Color(0xFF1A1030), Color(0xFF0A0A16))
                        6 -> listOf(Color(0xFF2A1030), Color(0xFF0A0A16))
                        7 -> listOf(Color(0xFF14203A), Color(0xFF090713))
                        8 -> listOf(Color(0xFF3A1030), Color(0xFF120A20))
                        9 -> listOf(Color(0xFF101033), Color(0xFF080710))
                        10 -> listOf(Color(0xFF2A1206), Color(0xFF0A0710))
                        11 -> listOf(Color(0xFF0C0C12), Color(0xFF080710))
                        else -> listOf(Color(0xFF231046), Color(0xFF0B0918))
                    }
                )
            )
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            when (i) {
                0 -> {
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Purple.copy(alpha = 0.55f), Color.Transparent),
                            center = Offset(w * 0.25f, h * 0.2f),
                            radius = w * 0.7f
                        ),
                        radius = w * 0.7f,
                        center = Offset(w * 0.25f, h * 0.2f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Cyan.copy(alpha = 0.35f), Color.Transparent),
                            center = Offset(w * 0.85f, h * 0.9f),
                            radius = w * 0.6f
                        ),
                        radius = w * 0.6f,
                        center = Offset(w * 0.85f, h * 0.9f)
                    )
                }
                1 -> {
                    listOf(
                        Triple(0.3f, 0.35f, Purple),
                        Triple(0.65f, 0.65f, Cyan),
                        Triple(0.8f, 0.25f, Rose)
                    ).forEach { (x, y, c) ->
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(c.copy(alpha = 0.30f), Color.Transparent),
                                center = Offset(w * x, h * y),
                                radius = w * 0.42f
                            ),
                            radius = w * 0.42f,
                            center = Offset(w * x, h * y)
                        )
                    }
                }
                2 -> {
                    val c = Offset(w * 0.5f, h * 0.5f)
                    val r = h * 0.55f
                    drawCircle(NeonPurple.copy(alpha = 0.55f), r, c, style = Stroke(width = 3f))
                    drawCircle(Cyan.copy(alpha = 0.35f), r * 0.82f, c, style = Stroke(width = 2f))
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(NeonPurple.copy(alpha = 0.35f), Color.Transparent),
                            center = c,
                            radius = r
                        ),
                        radius = r,
                        center = c
                    )
                }
                3 -> {
                    val step = w / 14f
                    var x = 0f
                    while (x < w) {
                        drawLine(Color.White.copy(alpha = 0.06f), Offset(x, 0f), Offset(x, h), 1f)
                        x += step
                    }
                    var y = 0f
                    while (y < h) {
                        drawLine(Color.White.copy(alpha = 0.06f), Offset(0f, y), Offset(w, y), 1f)
                        y += step
                    }
                    drawCircle(Cyan.copy(alpha = 0.14f), h * 0.5f, Offset(w * 0.7f, h * 0.5f))
                }
                4 -> {
                    for (k in 0..3) {
                        val yy = h * (0.3f + k * 0.16f)
                        var x = 0f
                        while (x < w) {
                            val y2 = yy + sin((x / w) * 3.2f * PI.toFloat() + k) * h * 0.09f
                            drawLine(
                                if (k % 2 == 0) NeonPurple.copy(alpha = 0.35f) else Cyan.copy(alpha = 0.22f),
                                Offset(x, y2),
                                Offset(x + 12f, y2),
                                3f
                            )
                            x += 12f
                        }
                    }
                }
                5 -> {
                    val rnd = kotlin.random.Random(i * 31 + 7)
                    repeat(60) {
                        val x = rnd.nextFloat() * w
                        val y = rnd.nextFloat() * h
                        val r = 0.6f + rnd.nextFloat() * 1.8f
                        drawCircle(Color.White.copy(alpha = 0.25f + rnd.nextFloat() * 0.5f), r, Offset(x, y))
                    }
                }
                6 -> {
                    val c = Offset(w * 0.5f, h * 0.5f)
                    for (k in 1..5) {
                        drawCircle(
                            if (k % 2 == 0) Cyan.copy(alpha = 0.18f) else NeonPurple.copy(alpha = 0.22f),
                            h * 0.16f * k,
                            c,
                            style = Stroke(width = 2f)
                        )
                    }
                }
                7 -> {
                    val r = h * 0.42f
                    val cx = w * 0.78f
                    val cy = h * 0.5f
                    val pts = (0..6).map { k ->
                        val a = (-PI.toFloat() / 2f) + k * (2f * PI.toFloat() / 6f)
                        Offset(cx + cos(a) * r, cy + sin(a) * r)
                    }
                    for (k in 0 until 6) {
                        drawLine(Rose.copy(alpha = 0.35f), pts[k], pts[k + 1], 3f)
                    }
                }
                8 -> {
                    drawRect(
                        brush = Brush.linearGradient(listOf(Color.Transparent, Rose.copy(alpha = 0.28f))),
                        topLeft = Offset(w * 0.45f, 0f),
                        size = Size(w * 0.55f, h)
                    )
                }
                9 -> {
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(NeonPurple.copy(alpha = 0.28f), Color.Transparent, Cyan.copy(alpha = 0.14f))
                        )
                    )
                }
                10 -> {
                    val rnd = kotlin.random.Random(99)
                    repeat(26) {
                        val x = rnd.nextFloat() * w
                        val y = h * (0.35f + rnd.nextFloat() * 0.65f)
                        drawCircle(Color(0xFFFFB13B).copy(alpha = 0.20f + rnd.nextFloat() * 0.35f), 1.6f, Offset(x, y))
                    }
                    drawRect(brush = Brush.verticalGradient(listOf(Color(0x33FF8A3B), Color.Transparent)))
                }
                else -> {
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color.White.copy(alpha = 0.06f), Color.Transparent),
                            center = Offset(w * 0.5f, h * 0.4f),
                            radius = w * 0.6f
                        ),
                        radius = w * 0.6f,
                        center = Offset(w * 0.5f, h * 0.4f)
                    )
                }
            }
            // A soft top sheen on every banner so text stays readable over it.
            drawRect(brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.05f), Color.Transparent)))
        }
    }
}

/** How many banners exist, for the picker. */
val BANNER_COUNT = BANNERS.size

/** Kept here so the profile header and the picker agree on the corner radius. */
val bannerShape = RoundedCornerShape(18.dp)

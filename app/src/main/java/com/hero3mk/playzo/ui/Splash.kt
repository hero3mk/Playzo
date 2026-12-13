package com.hero3mk.playzo.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hero3mk.playzo.Sound
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

private val Magenta = Color(0xFFFF48BE)
private val SplashBg = Color(0xFF080710)

/** Phase helpers. Everything in this file is a pure function of one clock. */
private fun ramp(t: Float, a: Float, b: Float): Float {
    if (b <= a) return if (t >= b) 1f else 0f
    return ((t - a) / (b - a)).coerceIn(0f, 1f)
}

private fun easeOut(x: Float, power: Float = 3f): Float = 1f - (1f - x).pow(power)

private fun Float.pow(p: Float): Float = Math.pow(this.toDouble(), p.toDouble()).toFloat()

/** A single damped overshoot: starts small, crosses 1 once, settles. */
private fun springAt(u: Float, start: Float = 0.18f, damping: Float = 8f, freq: Float = 12f): Float {
    if (u < 0f) return start
    val a = start - 1f
    return 1f + a * exp(-damping * u) * cos(freq * u)
}

/**
 * The entry, frame for frame the same beat sheet as the amplified render:
 *
 * a structured nebula and three parallax star layers with a slow drift and shooting streaks,
 * a gate that opens with a travelling head, an energy arc and a ripple in the stars as it
 * passes, the mark arriving from far back with a slight turn and a reflection under it, one
 * impact beat with a shockwave, a spray of particles and sparks, a short exposure lift and a
 * camera shake that resolves in under 200 ms, the wordmark arriving with its own sweep and the
 * tagline last, then the portal breathing faintly behind the logo with light drifting inward.
 *
 * One clock drives everything, and every animated value is read inside a draw or layer lambda,
 * so nothing recomposes per frame. No blur on any full-screen surface. Home is usable at 3 s.
 */
@Composable
fun SplashScreen(onDone: () -> Unit) {
    val clock = remember { Animatable(0f) }
    val seconds = 3f

    LaunchedEffect(Unit) {
        coroutineScope {
            launch { Sound.play("whoosh", 0.38f) }
            launch {
                delay(960)
                Sound.play("impact", 0.40f)
            }
            launch {
                delay(1400)
                Sound.play("shimmer", 0.24f)
            }
            launch { clock.animateTo(1f, tween((seconds * 1000).toInt(), easing = LinearEasing)) }
        }
        onDone()
    }

    val farStars = remember {
        List(70) {
            floatArrayOf(
                Random.nextFloat() * (2f * PI.toFloat()),
                0.15f + Random.nextFloat() * 0.45f,
                0.5f + Random.nextFloat() * 0.5f,
                0.4f + Random.nextFloat() * 0.6f
            )
        }
    }
    val midStars = remember {
        List(46) {
            floatArrayOf(
                Random.nextFloat() * (2f * PI.toFloat()),
                0.25f + Random.nextFloat() * 0.6f,
                0.9f + Random.nextFloat() * 0.6f,
                0.6f + Random.nextFloat() * 0.4f
            )
        }
    }
    val nearStars = remember {
        List(20) {
            floatArrayOf(
                Random.nextFloat() * (2f * PI.toFloat()),
                0.35f + Random.nextFloat() * 0.65f,
                1.5f + Random.nextFloat() * 1.1f,
                0.8f + Random.nextFloat() * 0.2f
            )
        }
    }
    val sparks = remember {
        List(96) {
            floatArrayOf(
                Random.nextFloat() * (2f * PI.toFloat()),
                0.9f + Random.nextFloat() * 2.6f,
                1.2f + Random.nextFloat() * 2.4f,
                0.35f + Random.nextFloat() * 0.65f,
                if (Random.nextFloat() < 0.14f) 1f else 0f
            )
        }
    }
    // Hoisted so the draw pass allocates nothing per frame.
    val streaks = remember {
        listOf(
            floatArrayOf(0.55f, 0.20f, 0.10f),
            floatArrayOf(1.25f, 0.75f, 0.08f),
            floatArrayOf(2.20f, 0.35f, 0.07f)
        )
    }
    val inward = remember {
        List(26) {
            floatArrayOf(
                Random.nextFloat() * (2f * PI.toFloat()),
                0.45f + Random.nextFloat() * 0.35f,
                Random.nextFloat() * 3f
            )
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(SplashBg)
            .graphicsLayer {
                val t = clock.value * seconds
                val shake = max(0f, 1f - (t - 0.98f) / 0.18f) * 4f
                translationX = shake * sin(t * 92f)
                translationY = shake * cos(t * 77f)
            }
    ) {
        // The nebula: three soft fields, dim, with a slow drift. Structure comes from the
        // different centres and sizes, not from a single wash.
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val t = clock.value * seconds
                    val a = ramp(t, 0f, 0.9f)
                    alpha = 0.55f * a
                    translationX = 10f * sin(t * 0.5f)
                    translationY = -8f * cos(t * 0.4f)
                    scaleX = 1.05f
                    scaleY = 1.05f
                }
                .background(
                    Brush.radialGradient(
                        0.0f to Purple.copy(alpha = 0.22f),
                        0.35f to Color(0xFF2A1A55).copy(alpha = 0.16f),
                        0.7f to Color(0xFF141034).copy(alpha = 0.10f),
                        1.0f to Color.Transparent,
                        center = Offset(0.40f, 0.34f),
                        radius = 900f
                    )
                )
        )
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val t = clock.value * seconds
                    alpha = 0.40f * ramp(t, 0.1f, 1.1f)
                    translationY = 10f * sin(t * 0.35f)
                }
                .background(
                    Brush.radialGradient(
                        0.0f to Color(0xFF1E7FD0).copy(alpha = 0.14f),
                        0.55f to Color(0xFF14204A).copy(alpha = 0.08f),
                        1.0f to Color.Transparent,
                        center = Offset(0.78f, 0.72f),
                        radius = 760f
                    )
                )
        )
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val t = clock.value * seconds
                    alpha = 0.30f * ramp(t, 0.2f, 1.2f)
                }
                .background(
                    Brush.radialGradient(
                        0.0f to Magenta.copy(alpha = 0.10f),
                        1.0f to Color.Transparent,
                        center = Offset(0.18f, 0.66f),
                        radius = 620f
                    )
                )
        )

        Canvas(Modifier.fillMaxSize()) {
            val t = clock.value * seconds
            val cx = size.width / 2f
            val cy = size.height * 0.42f
            val gate = 56f + 620f * easeOut(ramp(t, 0f, 0.95f), 4f)
            val gateOpen = ramp(t, 0f, 0.95f)

            // Stars: three depths, a slow drift that never stops, and a ripple as the gate passes.
            fun drawLayer(layer: List<FloatArray>, reach: Float, bright: Float) {
                val r = reach * (0.25f + 0.75f * easeOut(ramp(t, 0f, 1.4f)))
                layer.forEach { s ->
                    var radius = s[1] * size.minDimension * 0.62f * r
                    if (gateOpen > 0f && gateOpen < 1f && kotlin.math.abs(radius - gate) < 70f) {
                        radius += 18f * sin((radius - gate) / 70f * PI.toFloat()) *
                            ramp(gateOpen, 0f, 0.2f) * (1f - ramp(gateOpen, 0.8f, 1f))
                    }
                    val drift = 8f * sin(t * 0.35f) * (0.4f + s[1])
                    val x = cx + cos(s[0]) * radius + drift
                    val y = cy + sin(s[0]) * radius * 0.95f
                    if (x in 0f..size.width && y in 0f..size.height) {
                        drawCircle(
                            color = Color.White.copy(alpha = (s[3] * bright) * (0.35f + 0.9f * ramp(t, 0f, 1.2f))),
                            radius = s[2] * 1.6f,
                            center = Offset(x, y)
                        )
                    }
                }
            }
            drawLayer(farStars, 0.45f, 0.45f)
            drawLayer(midStars, 0.70f, 0.75f)
            drawLayer(nearStars, 1.00f, 1.00f)

            // Shooting streaks.
            streaks.forEach { s ->
                val q = ramp(t, s[0], s[0] + s[2])
                if (q > 0f && q < 1f) {
                    val x = -120f + q * (size.width + 240f)
                    val y = s[1] * size.height
                    drawLine(
                        color = Color.White.copy(alpha = 0.75f * (1f - q)),
                        start = Offset(x, y),
                        end = Offset(x - 90f, y + 34f),
                        strokeWidth = 2.2f
                    )
                }
            }

            // The gate.
            if (gateOpen < 1.001f) {
                val a = if (gateOpen < 0.9f) 1f else 1f - ramp(gateOpen, 0.9f, 1f) * 0.5f
                drawCircle(
                    color = NeonPurple.copy(alpha = a),
                    radius = gate,
                    center = Offset(cx, cy),
                    style = Stroke(width = 6.2f)
                )
                drawCircle(
                    color = Cyan.copy(alpha = 0.8f * a),
                    radius = gate + 3f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.6f)
                )
                drawCircle(
                    color = Magenta.copy(alpha = 0.5f * a),
                    radius = gate - 3f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.4f)
                )
                drawCircle(
                    color = Purple.copy(alpha = 0.24f * a),
                    radius = gate * 0.86f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.4f)
                )
                // The travelling head, with a short tail.
                val head = (t * 720f) % 360f
                for (k in 0 until 8) {
                    val ang = ((head - k * 4f) * PI.toFloat() / 180f)
                    drawCircle(
                        color = Color.White.copy(alpha = a * (1f - k / 8f)),
                        radius = (8f - k * 0.8f).coerceAtLeast(1.5f),
                        center = Offset(cx + cos(ang) * gate, cy + sin(ang) * gate)
                    )
                }
            }

            // Impact: shockwave, spray, sparks.
            val e = ramp(t, 0.98f, 1.44f)
            if (e > 0f && e < 1f) {
                val rr = 180f + 380f * easeOut(e, 3f)
                val a = (1f - e) * (1f - e)
                drawCircle(
                    color = Color.White.copy(alpha = 0.55f * a),
                    radius = rr,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2f + 8f * a)
                )
                drawCircle(
                    color = NeonPurple.copy(alpha = 0.35f * a),
                    radius = rr * 0.82f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 3f)
                )
                val dt = t - 0.98f
                sparks.forEach { s ->
                    val dist = s[1] * 190f * dt
                    val life = max(0f, 1f - dt / (if (s[4] > 0.5f) 0.42f else 0.62f))
                    if (life > 0f) {
                        val x = cx + cos(s[0]) * dist
                        val y = cy + sin(s[0]) * dist * 0.97f
                        drawCircle(
                            color = Color.White.copy(alpha = 0.95f * life * s[3]),
                            radius = s[2] * (0.5f + 1.2f * life) * (if (s[4] > 0.5f) 1.9f else 1f),
                            center = Offset(x, y)
                        )
                    }
                }
            }

            // The portal stays open behind the logo, breathing, with light drifting inward.
            if (t > 1.55f) {
                val b = ramp(t, 1.55f, 2.0f)
                val breathe = 0.5f + 0.5f * sin(t * 2f)
                drawCircle(
                    color = NeonPurple.copy(alpha = (0.10f + 0.07f * breathe) * b),
                    radius = 600f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 5f)
                )
                drawCircle(
                    color = Cyan.copy(alpha = (0.06f + 0.04f * breathe) * b),
                    radius = 603f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.4f)
                )
                inward.forEach { p ->
                    val rr = (p[1] - 70f * ((t * 0.5f + p[2]) % 1f) * b) * size.minDimension / 1000f
                    val x = cx + cos(p[0]) * rr
                    val y = cy + sin(p[0]) * rr * 0.95f
                    drawCircle(
                        color = Color.White.copy(alpha = 0.55f * b),
                        radius = 1.6f + 0.6f * sin(t * 3f + p[2]),
                        center = Offset(x, y)
                    )
                }
            }
        }

        // The mark: arrives from far back, turns slightly as it settles, with a reflection.
        Column(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier
                    .graphicsLayer {
                        val t = clock.value * seconds
                        val s = springAt(t - 0.40f)
                        scaleX = s
                        scaleY = s
                        rotationY = 14f * exp(-7f * max(0f, t - 0.40f)) * cos(12f * max(0f, t - 0.40f))
                        alpha = ramp(t, 0.40f, 0.50f)
                    },
                contentAlignment = Alignment.Center
            ) {
                PlayzoMark(size = 168.dp, glow = 1f)
                // The reflection sits under the letter, fading downward.
                Image(
                    painter = androidx.compose.ui.res.painterResource(id = com.hero3mk.playzo.R.drawable.playzo_mark),
                    contentDescription = null,
                    modifier = Modifier
                        .size(168.dp)
                        .graphicsLayer {
                            val t = clock.value * seconds
                            alpha = 0.22f * ramp(t, 0.55f, 0.95f)
                            scaleY = -0.55f
                            translationY = 168.dp.toPx() * 0.92f
                            compositingStrategy = CompositingStrategy.Offscreen
                        }
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    listOf(Color.Black, Color.Transparent)
                                ),
                                blendMode = BlendMode.DstIn
                            )
                        }
                )
            }

            Spacer(Modifier.height(20.dp))

            // The wordmark, letter by letter, with one sweep across it.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        val t = clock.value * seconds
                        val sw = ramp(t, 1.38f, 1.60f)
                        if (sw > 0f && sw < 1f) {
                            val pos = -300f + sw * (size.width + 600f)
                            drawRect(
                                brush = Brush.linearGradient(
                                    listOf(Color.Transparent, Color.White.copy(alpha = 0.30f), Color.Transparent),
                                    start = Offset(pos - 90f, 0f),
                                    end = Offset(pos + 90f, size.height)
                                ),
                                blendMode = BlendMode.SrcAtop
                            )
                        }
                    }
            ) {
                "PLAYZO".forEachIndexed { i, ch ->
                    Text(
                        ch.toString(),
                        color = Color(0xFFF8F6FF),
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier
                            .padding(horizontal = 1.6.dp)
                            .graphicsLayer {
                                val t = clock.value * seconds
                                val p = easeOut(ramp(t, 1.12f + i * 0.03f, 1.32f + i * 0.03f))
                                alpha = p
                                translationY = (1f - p) * 12f
                            }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                "Play. Connect. Compete.",
                color = Color(0xFF9690B2),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.sp,
                modifier = Modifier.graphicsLayer {
                    val t = clock.value * seconds
                    val q = easeOut(ramp(t, 1.62f, 1.86f))
                    alpha = q
                    translationY = (1f - q) * 10f
                }
            )
        }

        // The exposure lift on the impact frame.
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.White)
                .graphicsLayer {
                    val t = clock.value * seconds
                    alpha = 0.09f * ramp(t, 0.98f, 1.03f) * (1f - ramp(t, 1.03f, 1.11f))
                }
        )
    }
}

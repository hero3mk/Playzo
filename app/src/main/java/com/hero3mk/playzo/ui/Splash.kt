package com.hero3mk.playzo.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val Fringe = Color(0xFFFF48BE)

/**
 * The entry, as an event rather than a fade.
 *
 * A point of light already moving, the portal opening with a bright leading edge and a
 * chromatic fringe, a nebula blooming while the star field pushes toward the camera, the mark
 * landing on a spring with a light band crossing the letter, one impact frame with a shockwave,
 * a particle burst and a short camera push, then the wordmark arriving letter by letter and the
 * tagline under it. Only transforms and alphas animate, nothing blurs a full-screen surface, and
 * the whole thing is over in 2.5 s so it never holds up a tap.
 */
@Composable
fun SplashScreen(onDone: () -> Unit) {
    val point = remember { Animatable(0f) }
    val ring = remember { Animatable(0f) }
    val push = remember { Animatable(0f) }
    val nebula = remember { Animatable(0f) }
    val markAlpha = remember { Animatable(0f) }
    val markScale = remember { Animatable(0.55f) }
    val sweep = remember { Animatable(0f) }
    val impact = remember { Animatable(0f) }
    val cam = remember { Animatable(1f) }
    val track = remember { Animatable(2.6f) }
    val letters = remember { List(6) { Animatable(0f) } }
    val tag = remember { Animatable(0f) }

    val drift = rememberInfiniteTransition(label = "splash")
    val phase: State<Float> = drift.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(16000, easing = LinearEasing), RepeatMode.Restart),
        label = "drift"
    )
    val twinkle: State<Float> = drift.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1900), RepeatMode.Reverse),
        label = "twinkle"
    )

    val stars = remember {
        List(110) {
            FloatArray(3).also { a ->
                a[0] = Random.nextFloat() * 6.2832f
                a[1] = 0.2f + Random.nextFloat() * 0.8f
                a[2] = 0.25f + Random.nextFloat() * 0.75f
            }
        }
    }
    val particles = remember {
        List(70) {
            FloatArray(4).also { a ->
                a[0] = Random.nextFloat() * 6.2832f
                a[1] = 0.35f + Random.nextFloat() * 0.75f
                a[2] = 1.6f + Random.nextFloat() * 3.4f
                a[3] = 0.4f + Random.nextFloat() * 0.6f
            }
        }
    }

    LaunchedEffect(Unit) {
        coroutineScope {
            launch { Sound.play("whoosh", 0.38f) }
            launch { point.animateTo(1f, tween(380)) }
            launch { ring.animateTo(1f, tween(850, easing = FastOutSlowInEasing)) }
            launch { push.animateTo(1f, tween(1350, easing = FastOutSlowInEasing)) }
            launch { nebula.animateTo(1f, tween(900)) }
            launch {
                delay(620)
                markAlpha.animateTo(1f, tween(120))
            }
            launch {
                delay(620)
                markScale.animateTo(1f, spring(dampingRatio = 0.34f, stiffness = 300f))
            }
            launch {
                delay(700)
                Sound.play("impact", 0.42f)
                impact.animateTo(1f, tween(620))
            }
            launch {
                delay(700)
                cam.animateTo(1.045f, tween(130))
                cam.animateTo(1f, tween(460))
            }
            launch {
                delay(1020)
                sweep.animateTo(1f, tween(340))
            }
            launch {
                delay(1250)
                Sound.play("shimmer", 0.26f)
                track.animateTo(0.5f, tween(620, easing = FastOutSlowInEasing))
            }
            letters.forEachIndexed { i, a ->
                launch {
                    delay(1250L + i * 40L)
                    a.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 520f))
                }
            }
            launch {
                delay(1760)
                tag.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 520f))
            }
        }
        delay(2500)
        onDone()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Bg, Bg2, Bg)))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val p = phase.value
            val tw = twinkle.value
            val reach = size.minDimension * 0.62f * (0.12f + 0.88f * push.value)
            stars.forEach { s ->
                val r = s[1] * reach
                val x = size.width / 2f + cos(s[0]) * r
                val y = size.height * 0.42f + sin(s[0]) * r * 0.95f
                if (x > 0f && x < size.width && y > 0f && y < size.height) {
                    val wobble = 1f + 0.03f * sin(p * 6.2832f)
                    drawCircle(
                        color = Color.White.copy(alpha = (0.10f + 0.55f * s[2] * tw) * minOf(1f, push.value * 1.4f)),
                        radius = (0.6f + s[1] * 2.2f * push.value) * wobble,
                        center = Offset(x, y)
                    )
                }
            }
        }

        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = nebula.value }
                .background(
                    Brush.radialGradient(
                        0f to Color.Transparent,
                        0.35f to Purple.copy(alpha = 0.18f),
                        0.62f to NeonPurple.copy(alpha = 0.10f),
                        1f to Color.Transparent,
                        center = Offset(0.42f, 0.38f),
                        radius = 1000f
                    )
                )
        )

        Box(Modifier.fillMaxSize().graphicsLayer { scaleX = cam.value; scaleY = cam.value }) {
            Column(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.size(420.dp), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .size(280.dp)
                            .graphicsLayer { alpha = nebula.value * 0.85f }
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(
                                        NeonPurple.copy(alpha = 0.42f),
                                        Purple.copy(alpha = 0.18f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )

                    Canvas(Modifier.fillMaxSize()) {
                        val p = ring.value
                        val c = Offset(size.width / 2f, size.height / 2f)
                        if (point.value > 0f && point.value < 1f) {
                            val pp = point.value
                            val off = Offset(c.x - 22f * (1f - pp), c.y - 12f * (1f - pp))
                            drawCircle(Color.White.copy(alpha = 1f - pp), radius = 4f, center = off)
                            drawCircle(NeonPurple.copy(alpha = 0.35f * (1f - pp)), radius = 16f, center = off)
                        }
                        if (p > 0f && p < 1f) {
                            val r = size.minDimension * (0.06f + 0.40f * p)
                            val a = (1f - p) * (1f - p) * 1.5f
                            drawCircle(NeonPurple.copy(alpha = minOf(1f, a)), radius = r, center = c, style = Stroke(width = 3f + 14f * a))
                            drawCircle(Cyan.copy(alpha = minOf(0.45f, a * 0.5f)), radius = r + 5f, center = c, style = Stroke(width = 2.5f))
                            drawCircle(Fringe.copy(alpha = minOf(0.45f, a * 0.5f)), radius = r - 5f, center = c, style = Stroke(width = 2.5f))
                            drawLine(
                                color = Color.White.copy(alpha = 0.30f * a),
                                start = Offset(c.x - r, c.y),
                                end = Offset(c.x + r, c.y),
                                strokeWidth = 2f
                            )
                        }
                    }

                    if (impact.value > 0f && impact.value < 1f) {
                        Canvas(Modifier.fillMaxSize()) {
                            val e = impact.value
                            val c = Offset(size.width / 2f, size.height / 2f)
                            val r = size.minDimension * (0.16f + 0.36f * e)
                            val a = (1f - e) * (1f - e)
                            drawCircle(Color.White.copy(alpha = 0.55f * a), radius = r, center = c, style = Stroke(width = 2f + 9f * a))
                            drawCircle(NeonPurple.copy(alpha = 0.35f * a), radius = r * 0.82f, center = c, style = Stroke(width = 4f))
                            particles.forEach { pt ->
                                val d = pt[1] * 190f * e
                                val x = c.x + cos(pt[0]) * d
                                val y = c.y + sin(pt[0]) * d
                                val life = 1f - e
                                if (life > 0f) {
                                    drawCircle(
                                        Color.White.copy(alpha = 0.85f * life * pt[3]),
                                        radius = pt[2] * (0.5f + 0.9f * life),
                                        center = Offset(x, y)
                                    )
                                }
                            }
                        }
                    }

                    Box(
                        Modifier
                            .size(150.dp)
                            .graphicsLayer {
                                alpha = markAlpha.value
                                scaleX = markScale.value
                                scaleY = markScale.value
                                compositingStrategy = CompositingStrategy.Offscreen
                            }
                            .drawWithContent {
                                drawContent()
                                val p = sweep.value
                                if (p > 0f && p < 1f) {
                                    val x = -size.width + p * size.width * 2.2f
                                    drawRect(
                                        brush = Brush.linearGradient(
                                            listOf(
                                                Color.Transparent,
                                                Color.White.copy(alpha = 0.55f),
                                                Color.Transparent
                                            ),
                                            start = Offset(x, 0f),
                                            end = Offset(x + size.width * 0.6f, size.height)
                                        ),
                                        blendMode = BlendMode.SrcAtop
                                    )
                                }
                            }
                    ) {
                        PlayzoMark(size = 150.dp, glow = markAlpha.value)
                    }
                }

                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    "PLAYZO".forEachIndexed { i, ch ->
                        Text(
                            ch.toString(),
                            color = Ink,
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier
                                .padding(horizontal = (track.value / 2f).dp)
                                .graphicsLayer {
                                    val v = letters[i].value
                                    alpha = v
                                    translationY = (1f - v) * 22f
                                    scaleX = 0.92f + 0.08f * v
                                    scaleY = 0.92f + 0.08f * v
                                }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "Play. Connect. Compete.",
                    color = Muted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.sp,
                    modifier = Modifier.graphicsLayer {
                        alpha = tag.value
                        translationY = (1f - tag.value) * 14f
                    }
                )
            }
        }
    }
}

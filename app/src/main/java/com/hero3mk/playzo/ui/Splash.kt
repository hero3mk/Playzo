package com.hero3mk.playzo.ui

import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * The splash: the mark lands with weight, the portal blooms behind it, stars drift on a
 * slow parallax, then the wordmark and the tagline arrive 120 ms apart.
 * Everything is a spring, the whole thing is done in under 1.8 s, and it never waits on
 * anything the user asked for: the app is already behind it.
 */
@Composable
fun SplashScreen(onDone: () -> Unit) {
    val markScale = remember { Animatable(0.78f) }
    val ring = remember { Animatable(0f) }
    val sweep = remember { Animatable(0f) }
    val markAlpha = remember { Animatable(0f) }
    val glow = remember { Animatable(0f) }
    val word = remember { Animatable(0f) }
    val tag = remember { Animatable(0f) }

    val drift = rememberInfiniteTransition(label = "splash")
    val phase: State<Float> = drift.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Restart),
        label = "drift"
    )
    val twinkle: State<Float> = drift.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Reverse),
        label = "twinkle"
    )

    // depth, x, y, size
    val stars = remember {
        List(64) {
            FloatArray(4).also { a ->
                a[0] = 0.3f + Random.nextFloat() * 0.7f
                a[1] = Random.nextFloat()
                a[2] = Random.nextFloat()
                a[3] = 0.6f + Random.nextFloat() * 1.6f
            }
        }
    }

    LaunchedEffect(Unit) {
        coroutineScope {
            // The portal: a ring opens outward while the sweep turns behind the mark.
            launch { ring.animateTo(1f, tween(900)) }
            launch { sweep.animateTo(1f, tween(1200)) }
            launch { markAlpha.animateTo(1f, tween(240)) }
            launch { markScale.animateTo(1f, spring(dampingRatio = 0.40f, stiffness = 240f)) }
            launch {
                delay(60)
                glow.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = 130f))
            }
            launch {
                delay(340)
                word.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 520f))
            }
            launch {
                delay(460)
                tag.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 520f))
            }
        }
        delay(620)
        onDone()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Bg, Bg2, Bg)))
    ) {
        // Star field: reads the drift state inside the draw lambda, so only the drawing
        // phase runs each frame and nothing recomposes.
        Canvas(Modifier.fillMaxSize()) {
            val p = phase.value
            val tw = twinkle.value
            stars.forEach { s ->
                val depth = s[0]
                val x = ((s[1] + p * depth * 0.08f) % 1f) * size.width
                val y = ((s[2] + p * depth * 0.16f) % 1f) * size.height
                drawCircle(
                    color = Color.White.copy(alpha = 0.06f + 0.22f * tw * depth),
                    radius = s[3],
                    center = Offset(x, y)
                )
            }
        }

        Column(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(contentAlignment = Alignment.Center) {
                // The portal opening: an expanding ring, and a slow sweep behind it.
                Canvas(Modifier.size(320.dp)) {
                    val p = ring.value
                    val r = size.minDimension * (0.16f + 0.36f * p)
                    drawCircle(
                        color = NeonPurple.copy(alpha = (1f - p) * 0.55f),
                        radius = r,
                        center = Offset(size.width / 2f, size.height / 2f),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f + 6f * (1f - p))
                    )
                    drawCircle(
                        color = Cyan.copy(alpha = (1f - p) * 0.25f),
                        radius = r * 0.72f,
                        center = Offset(size.width / 2f, size.height / 2f),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f)
                    )
                }
                Box(
                    Modifier
                        .size(230.dp)
                        .graphicsLayer { rotationZ = sweep.value * 200f; alpha = sweep.value * 0.5f }
                        .clip(CircleShape)
                        .background(
                            Brush.sweepGradient(
                                listOf(
                                    Color.Transparent,
                                    NeonPurple.copy(alpha = 0.55f),
                                    Color.Transparent,
                                    Cyan.copy(alpha = 0.35f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                // The portal blooming behind the mark.
                Box(
                    Modifier
                        .size(260.dp)
                        .graphicsLayer { alpha = glow.value * 0.85f }
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    NeonPurple.copy(alpha = 0.40f),
                                    Purple.copy(alpha = 0.16f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Box(
                    Modifier
                        .size(150.dp)
                        .graphicsLayer {
                            scaleX = markScale.value
                            scaleY = markScale.value
                        }
                ) {
                    PlayzoMark(size = 150.dp, glow = markAlpha.value)
                }
            }
            Spacer(Modifier.height(22.dp))
            Box(
                Modifier.graphicsLayer {
                    alpha = word.value
                    translationY = (1f - word.value) * 18f
                }
            ) {
                PlayzoWordmark(34)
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
                    translationY = (1f - tag.value) * 12f
                }
            )
        }
    }
}

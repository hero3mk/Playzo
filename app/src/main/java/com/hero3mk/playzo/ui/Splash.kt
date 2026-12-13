package com.hero3mk.playzo.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.runtime.getValue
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
import kotlinx.coroutines.delay
import kotlin.random.Random

/**
 * Cosmic splash: the portal opens behind the mark, the mark scales and fades in,
 * stars drift, then the tagline lands and the app moves to the home screen.
 */
@Composable
fun SplashScreen(onDone: () -> Unit) {
    val appear = remember { Animatable(0f) }
    val drift = rememberInfiniteTransition(label = "splash")
    val twinkle by drift.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600), RepeatMode.Reverse),
        label = "twinkle"
    )
    val stars = remember {
        List(54) { Triple(Random.nextFloat(), Random.nextFloat(), 0.5f + Random.nextFloat()) }
    }

    LaunchedEffect(Unit) {
        appear.animateTo(1f, tween(700))
        delay(750)
        onDone()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Bg, Bg2, Bg)))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            stars.forEach { s ->
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f + 0.22f * twinkle * s.third),
                    radius = s.third * 1.7f,
                    center = Offset(s.first * size.width, s.second * size.height)
                )
            }
        }
        Column(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(200.dp)
                        .graphicsLayer { alpha = appear.value * 0.9f }
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(Purple.copy(alpha = 0.45f), Color.Transparent)
                            )
                        )
                )
                Box(
                    Modifier.graphicsLayer {
                        alpha = appear.value
                        scaleX = 0.8f + 0.2f * appear.value
                        scaleY = 0.8f + 0.2f * appear.value
                    }
                ) {
                    PlayzoMark(150.dp, appear.value)
                }
            }
            Spacer(Modifier.height(20.dp))
            Box(Modifier.graphicsLayer { alpha = appear.value }) {
                PlayzoWordmark(34)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Play. Connect. Compete.",
                color = Muted,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.sp,
                modifier = Modifier.graphicsLayer { alpha = appear.value }
            )
        }
    }
}

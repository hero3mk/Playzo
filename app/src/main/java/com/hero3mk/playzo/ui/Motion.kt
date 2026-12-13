package com.hero3mk.playzo.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * One place for every spring in the app, so motion feels like one hand made it.
 * Nothing here is a linear tween except the confetti fall.
 */
object Springs {
    /** Buttons and cards: quick, slight overshoot on release. */
    val press = spring<Float>(dampingRatio = 0.42f, stiffness = 780f)

    /** Anything that enters the screen: soft, no bounce, never slow. */
    val enter = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 420f)

    /** The mark and other hero elements: a visible overshoot. */
    val hero = spring<Float>(dampingRatio = 0.52f, stiffness = 320f)

    /** Layout changes that should not draw attention. */
    val gentle = spring<Float>(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = 260f)
}

@Composable
fun rememberTapHaptic(): () -> Unit {
    val h = LocalHapticFeedback.current
    return remember(h) { { h.performHapticFeedback(HapticFeedbackType.LongPress) } }
}

/** The ripple colour used across the app: purple, not the platform grey. */
@Composable
fun purpleRipple() = rememberRipple(color = NeonPurple)

/**
 * A card that answers the finger: it presses down on touch down, lifts with a small
 * overshoot on release, tilts a few degrees toward the finger, and ticks with haptics.
 * The pointer handler only observes on the initial pass, so the click still lands.
 */
@Composable
fun TiltCard(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    tilt: Boolean = true,
    scaleTo: Float = 0.97f,
    content: @Composable () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val haptic = rememberTapHaptic()
    var fingerX by remember { mutableStateOf(0f) }
    var fingerY by remember { mutableStateOf(0f) }

    val ripple = purpleRipple()
    val scale by animateFloatAsState(if (pressed) scaleTo else 1f, Springs.press, label = "press")
    val rx by animateFloatAsState(if (pressed && tilt) -fingerY * 5f else 0f, Springs.press, label = "rx")
    val ry by animateFloatAsState(if (pressed && tilt) fingerX * 5f else 0f, Springs.press, label = "ry")

    Box(
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationX = rx
                rotationY = ry
                cameraDistance = 16f * density
            }
            .pointerInput(tilt) {
                if (!tilt) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val e = awaitPointerEvent(PointerEventPass.Initial)
                        val p = e.changes.firstOrNull() ?: continue
                        if (p.pressed) {
                            fingerX = ((p.position.x / size.width) - 0.5f) * 2f
                            fingerY = ((p.position.y / size.height) - 0.5f) * 2f
                        } else {
                            fingerX = 0f
                            fingerY = 0f
                        }
                    }
                }
            }
            .clickable(
                interactionSource = interaction,
                indication = ripple,
                onClick = {
                    haptic()
                    com.hero3mk.playzo.Sound.tap()
                    onClick()
                }
            )
    ) { content() }
}

/**
 * Entrance for list rows: each row rises and fades in, 35 ms behind the one above it.
 * The delay stops growing after [cap] rows so a long list never crawls.
 */
@Composable
fun staggerIn(index: Int, cap: Int = 7): Float {
    val target = 1f
    var started by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        started = true
        val delay = (index.coerceAtMost(cap) * 35).toLong()
        if (delay > 0) kotlinx.coroutines.delay(delay)
        progress.animateTo(target, spring(dampingRatio = 0.8f, stiffness = 500f))
    }
    return if (started) progress.value else 0f
}

/** Scale punch used when a result lands. */
@Composable
fun punch(trigger: Int, from: Float = 0.72f): Float {
    val a = remember { Animatable(from) }
    LaunchedEffect(trigger) {
        a.snapTo(from)
        a.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 400f))
    }
    return a.value
}

/** A number that counts up from zero instead of jumping to its value. */
@Composable
fun countUp(value: Int, durationMs: Int = 900): Int {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val shown by animateIntAsState(
        targetValue = if (started) value else 0,
        animationSpec = tween(durationMs),
        label = "count"
    )
    return shown
}

private data class Confetto(
    val x: Float,
    val drift: Float,
    val speed: Float,
    val size: Float,
    val spin: Float,
    val delay: Float,
    val color: Color
)

/** Confetti for a win. One animatable drives every piece, so it costs nothing to run. */
@Composable
fun Confetti(modifier: Modifier = Modifier, trigger: Int, count: Int = 60) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(trigger) {
        if (trigger > 0) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(1600, easing = LinearEasing))
        }
    }
    val palette = remember { listOf(Purple, NeonPurple, Cyan, Gold, Ink) }
    val pieces = remember(count) {
        List(count) {
            Confetto(
                x = Random.nextFloat(),
                drift = (Random.nextFloat() - 0.5f) * 0.45f,
                speed = 0.65f + Random.nextFloat() * 0.55f,
                size = 5f + Random.nextFloat() * 7f,
                spin = Random.nextFloat() * 900f - 450f,
                delay = Random.nextFloat() * 0.22f,
                color = palette[Random.nextInt(palette.size)]
            )
        }
    }
    Canvas(modifier) {
        val p = progress.value
        if (p <= 0f) return@Canvas
        pieces.forEach { c ->
            val t = ((p - c.delay) / (1f - c.delay)).coerceIn(0f, 1f)
            if (t <= 0f) return@forEach
            val y = -24f + t * (size.height + 48f) * c.speed
            val x = c.x * size.width + c.drift * size.width * t
            val alpha = (1f - t * t).coerceIn(0f, 1f)
            rotate(c.spin * t, Offset(x, y)) {
                drawRect(
                    color = c.color.copy(alpha = alpha),
                    topLeft = Offset(x - c.size / 2f, y - c.size / 2f),
                    size = Size(c.size, c.size * 0.62f)
                )
            }
        }
    }
}

/** Rounded percentage for a win-rate line without pulling in a formatter. */
fun winRate(wins: Int, matches: Int): Int =
    if (matches <= 0) 0 else ((wins.toFloat() / matches.toFloat()) * 100f).roundToInt()

package com.hero3mk.playzo.ui

import android.app.ActivityManager
import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hero3mk.playzo.Diag
import com.hero3mk.playzo.Sound
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val Magenta = Color(0xFFFF48BE)
private val SplashBg = Color(0xFF080710)

/** How long the entry is allowed to run, whatever happens inside it. */
private const val SPLASH_MS = 1800L

private fun ramp(t: Float, a: Float, b: Float): Float {
    if (b <= a) return if (t >= b) 1f else 0f
    return ((t - a) / (b - a)).coerceIn(0f, 1f)
}

private fun easeOut(x: Float): Float = 1f - (1f - x) * (1f - x) * (1f - x)

/**
 * The entry, cut down to what a low-end phone can actually draw: one nebula, three thin star
 * layers, a gate that opens, the mark landing, the wordmark, and a short impact beat.
 *
 * Two hard rules on this screen:
 *  - every animated value is read inside a draw or layer lambda, so nothing recomposes per frame;
 *  - nothing here is worth a crash. The whole thing runs inside a guard with a timeout, and on a
 *    low-RAM phone it is a static logo, so the app always reaches Home.
 */
@Composable
fun SplashScreen(onDone: () -> Unit) {
    val ctx = LocalContext.current
    val clock = remember { Animatable(0f) }
    val lowEnd = remember { isLowEnd(ctx) }
    val seconds = if (lowEnd) 0.7f else 1.8f

    LaunchedEffect(Unit) {
        runCatching { com.hero3mk.playzo.Prefs.setSplashOk(ctx, false) }
        try {
            withTimeoutOrNull(SPLASH_MS + 1200L) {
                if (!lowEnd) {
                    Sound.play("whoosh", 0.34f)
                    delay(700)
                    Sound.play("impact", 0.34f)
                }
                clock.animateTo(1f, tween((seconds * 1000).toFloat().toInt(), easing = LinearEasing))
            }
        } catch (e: Throwable) {
            // A splash is never worth a crash: fall through to the app.
            Diag.log("splash: " + (e.message ?: e.javaClass.simpleName))
        } finally {
            runCatching { com.hero3mk.playzo.Prefs.setSplashOk(ctx, true) }
            runCatching { onDone() }
        }
    }

    if (lowEnd) {
        // Low RAM, or animations are off: a static logo, then straight in.
        Box(Modifier.fillMaxSize().background(SplashBg), contentAlignment = Alignment.Center) {
            PlayzoMark(size = 120.dp, glow = 1f)
        }
    } else {
        SplashBody(clock, seconds, lowEnd)
    }
}

/** True on a phone that should not be drawing this much: little RAM, or no animation scale. */
private fun isLowEnd(ctx: Context): Boolean {
    return try {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val lowRam = am?.isLowRamDevice == true
        val anim = android.provider.Settings.Global.getFloat(
            ctx.contentResolver,
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
        lowRam || anim == 0f
    } catch (e: Throwable) {
        false
    }
}

@Composable
private fun SplashBody(clock: Animatable<Float, *>, seconds: Float, lowEnd: Boolean) {
    // Seeded, hoisted, allocated once. Nothing in the draw pass allocates.
    val stars = remember {
        val rnd = Random(7)
        List(if (lowEnd) 24 else 74) {
            floatArrayOf(
                rnd.nextFloat() * (2f * PI.toFloat()),
                0.16f + rnd.nextFloat() * 0.84f,
                0.6f + rnd.nextFloat() * 1.1f,
                0.35f + rnd.nextFloat() * 0.65f
            )
        }
    }
    val sparks = remember {
        val rnd = Random(11)
        List(if (lowEnd) 12 else 40) {
            floatArrayOf(
                rnd.nextFloat() * (2f * PI.toFloat()),
                0.9f + rnd.nextFloat() * 2.4f,
                1.2f + rnd.nextFloat() * 2.0f,
                0.4f + rnd.nextFloat() * 0.6f
            )
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(SplashBg)
            .graphicsLayer {
                val t = clock.value * seconds
                val shake = (1f - ramp(t, 0.62f, 0.78f)) * 3f
                translationX = shake * sin(t * 90f)
                translationY = shake * cos(t * 76f)
            }
    ) {
        // One nebula, drawn as a background brush: no extra layer, no extra composable.
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        0.0f to Purple.copy(alpha = 0.26f),
                        0.45f to Color(0xFF1B1440).copy(alpha = 0.14f),
                        1.0f to Color.Transparent,
                        center = Offset(0.42f, 0.36f),
                        radius = 820f
                    )
                )
        )

        Canvas(Modifier.fillMaxSize()) {
            val t = clock.value * seconds
            val cx = size.width / 2f
            val cy = size.height * 0.42f
            val open = ramp(t, 0f, 0.62f)
            val gate = 50f + 560f * easeOut(open)

            // Stars: one pass, three depths folded into the radius, no per-star objects.
            val reach = 0.3f + 0.7f * easeOut(ramp(t, 0f, 0.9f))
            stars.forEach { s ->
                val r = s[1] * size.minDimension * 0.6f * reach
                val drift = 7f * sin(t * 0.4f) * (0.4f + s[1])
                val x = cx + cos(s[0]) * r + drift
                val y = cy + sin(s[0]) * r * 0.95f
                if (x > 0f && x < size.width && y > 0f && y < size.height) {
                    drawCircle(
                        color = Color.White.copy(alpha = s[3] * (0.3f + 0.8f * ramp(t, 0f, 0.8f))),
                        radius = s[2] * 1.5f,
                        center = Offset(x, y)
                    )
                }
            }

            // The gate, closing as the mark lands.
            if (open < 1f) {
                val a = 1f - open
                drawCircle(NeonPurple.copy(alpha = a), gate, Offset(cx, cy), style = Stroke(width = 5f))
                drawCircle(Cyan.copy(alpha = 0.75f * a), gate + 3f, Offset(cx, cy), style = Stroke(width = 1.4f))
                drawCircle(Magenta.copy(alpha = 0.45f * a), gate - 3f, Offset(cx, cy), style = Stroke(width = 1.2f))
            }

            // Impact: one ring and a short spray.
            val e = ramp(t, 0.62f, 1.0f)
            if (e > 0f && e < 1f) {
                val rr = 150f + 320f * easeOut(e)
                val a = (1f - e) * (1f - e)
                drawCircle(Color.White.copy(alpha = 0.5f * a), rr, Offset(cx, cy), style = Stroke(width = 2f + 7f * a))
                drawCircle(NeonPurple.copy(alpha = 0.3f * a), rr * 0.8f, Offset(cx, cy), style = Stroke(width = 2.5f))
                val dt = t - 0.62f
                sparks.forEach { s ->
                    val life = 1f - dt / 0.55f
                    if (life > 0f) {
                        val d = s[1] * 170f * dt
                        drawCircle(
                            color = Color.White.copy(alpha = 0.9f * life * s[3]),
                            radius = s[2] * (0.5f + life),
                            center = Offset(cx + cos(s[0]) * d, cy + sin(s[0]) * d * 0.97f)
                        )
                    }
                }
            }
        }

        Column(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier.graphicsLayer {
                    val t = clock.value * seconds
                    val s = ramp(t, 0.22f, 0.52f)
                    val bounce = 1f + 0.10f * sin(s * PI.toFloat())
                    scaleX = 0.6f + 0.4f * s * bounce
                    scaleY = 0.6f + 0.4f * s * bounce
                    alpha = s
                }
            ) { PlayzoMark(size = 152.dp, glow = 1f) }

            Spacer(Modifier.height(18.dp))
            Text(
                "PLAYZO",
                color = Color(0xFFF8F6FF),
                fontSize = 38.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp,
                modifier = Modifier.graphicsLayer {
                    val t = clock.value * seconds
                    val p = easeOut(ramp(t, 0.5f, 0.8f))
                    alpha = p
                    translationY = (1f - p) * 10f
                }
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Play. Connect. Compete.",
                color = Color(0xFF9690B2),
                fontSize = 13.sp,
                letterSpacing = 1.sp,
                modifier = Modifier.graphicsLayer {
                    val t = clock.value * seconds
                    val q = easeOut(ramp(t, 0.62f, 0.9f))
                    alpha = q
                    translationY = (1f - q) * 8f
                }
            )
        }
    }
}

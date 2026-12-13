package com.hero3mk.playzo.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The background, never a flat fill: near-black base, one large purple glow behind the hero,
 * a smaller cyan glow offset from it, a vignette, and a faint grid so the black is not dead.
 * The drift is read inside the draw lambda, so it never recomposes anything.
 */
@Composable
fun AuroraBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val drift = rememberInfiniteTransition(label = "aurora")
    val phase: State<Float> = drift.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(24000, easing = LinearEasing), RepeatMode.Reverse),
        label = "drift"
    )
    Box(modifier.fillMaxSize().background(Bg)) {
        // Drawn once, then only its transform moves: the glow drifts without repainting.
        Canvas(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = phase.value
                    translationX = (p - 0.5f) * size.width * 0.06f
                    translationY = (p - 0.5f) * size.height * 0.03f
                }
        ) {
            val w = size.width
            val h = size.height
            // Purple identity glow, upper left.
            val px = w * 0.18f
            val py = h * 0.14f
            val pr = w * 1.15f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Purple.copy(alpha = 0.30f), Purple.copy(alpha = 0.10f), Color.Transparent),
                    center = Offset(px, py),
                    radius = pr
                ),
                radius = pr,
                center = Offset(px, py)
            )

            // Cyan action glow, lower right.
            val cx = w * 0.92f
            val cy = h * 0.78f
            val cr = w * 0.78f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Cyan.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = cr
                ),
                radius = cr,
                center = Offset(cx, cy)
            )

            // Faint grid: structure without noise.
            val step = 56f
            val grid = Color.White.copy(alpha = 0.022f)
            var x = 0f
            while (x < w) {
                drawLine(grid, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                x += step
            }
            var y = 0f
            while (y < h) {
                drawLine(grid, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                y += step
            }

            // Vignette: pulls the corners down so the middle reads brighter.
            drawRect(
                brush = Brush.radialGradient(
                    listOf(Color.Transparent, Color(0x88000000)),
                    center = Offset(w * 0.5f, h * 0.45f),
                    radius = h * 0.95f
                )
            )
        }
        content()
    }
}

/**
 * The one card material: translucent over the background, a gradient border that is light at
 * the top edge and gone at the bottom, a faint inner highlight, and a real shadow under it.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    tint: Color = CardBg.copy(alpha = 0.62f),
    elevation: Dp = 14.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val base = modifier
        .shadow(elevation, shape, clip = false)
        .clip(shape)
        .background(tint)
        .background(Brush.verticalGradient(listOf(GlassTop, GlassBottom)))
        .border(1.dp, Brush.verticalGradient(listOf(GlassBorderTop, GlassBorderBottom)), shape)
    if (onClick != null) {
        TiltCard(modifier = base, onClick = onClick) {
            Box(Modifier.fillMaxWidth()) { content() }
        }
    } else {
        Box(base) { content() }
    }
}

/** Section label with a small accent line that grows in when the section appears. */
@Composable
fun SectionHeader(
    text: String,
    accent: Color = Cyan,
    trailing: (@Composable () -> Unit)? = null
) {
    val grow by animateFloatAsState(targetValue = 1f, animationSpec = Springs.enter, label = "accent")
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(width = 22.dp, height = 10.dp)) {
            val w = size.width * grow
            drawLine(
                brush = Brush.horizontalGradient(listOf(accent, accent.copy(alpha = 0f))),
                start = Offset(0f, size.height / 2f),
                end = Offset(w, size.height / 2f),
                strokeWidth = 2.5f
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(text.uppercase(), style = Type.section, color = accent)
        Spacer(Modifier.weight(1f))
        if (trailing != null) trailing()
    }
}

/** A dot that breathes while someone is online, and sits still when they are not. */
@Composable
fun PresenceDot(online: Boolean, size: Dp = 10.dp) {
    val pulse = rememberInfiniteTransition(label = "dot")
    val breath: State<Float> = pulse.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Reverse),
        label = "breath"
    )
    Canvas(Modifier.size(size)) {
        val r = this.size.minDimension / 2f
        if (online) {
            val b = breath.value
            drawCircle(color = Mint.copy(alpha = 0.25f * b), radius = r)
            drawCircle(color = Mint, radius = r * (0.45f + 0.15f * b))
        } else {
            drawCircle(color = Muted.copy(alpha = 0.55f), radius = r * 0.45f)
        }
    }
}

/** Big number with its label under it, on the glass material. */
@Composable
fun StatTile(
    label: String,
    value: String,
    accent: Color = Ink,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(CardBg.copy(alpha = 0.55f))
            .border(1.dp, Brush.verticalGradient(listOf(GlassBorderTop, GlassBorderBottom)), RoundedCornerShape(18.dp))
            .padding(vertical = 12.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, style = Type.number, color = accent)
        Spacer(Modifier.height(3.dp))
        Text(label.uppercase(), style = Type.caption, color = Muted)
    }
}

/** Progress bar that fills from zero when it appears. */
@Composable
fun XpBar(progress: Float, modifier: Modifier = Modifier, height: Dp = 7.dp) {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val fill by animateFloatAsState(
        targetValue = if (started) progress.coerceIn(0f, 1f) else 0f,
        animationSpec = tween(900),
        label = "xp"
    )
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(CardHi)
    ) {
        Box(
            Modifier
                .fillMaxWidth(fill)
                .height(height)
                .clip(RoundedCornerShape(height / 2))
                .background(Brush.horizontalGradient(listOf(NeonPurple, Cyan)))
        )
    }
}

/** A designed empty state: it looks deliberate, not like a gap. */
@Composable
fun EmptyState(
    title: String,
    body: String,
    accent: Color = NeonPurple,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(34.dp)) {
                    val r = size.minDimension / 2f
                    drawCircle(brush = Brush.radialGradient(listOf(accent.copy(alpha = 0.55f), Color.Transparent)), radius = r)
                    drawCircle(color = accent.copy(alpha = 0.75f), radius = r * 0.34f, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f))
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(title, style = Type.title, color = Ink)
                    Spacer(Modifier.height(2.dp))
                    Text(body, style = Type.caption, color = Muted)
                }
            }
        }
    }
}

/** Three stacked lines of a shelf that is still being filled, so it reads as intentional. */
@Composable
fun ComingShelf(labels: List<String>, accent: Color = NeonPurple) {
    GlassCard(Modifier.fillMaxWidth(), tint = Bg2.copy(alpha = 0.45f), elevation = 6.dp) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PresenceDot(online = true, size = 8.dp)
                Spacer(Modifier.width(8.dp))
                Text("IN THE WORKSHOP", style = Type.section, color = accent)
            }
            labels.forEach { l ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.6f))
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(l, style = Type.body, color = Muted)
                }
            }
        }
    }
}

/** Small pill used for tags and counts. */
@Composable
fun Pill(text: String, accent: Color = Cyan, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(text, style = Type.caption, color = accent)
    }
}

/** A thin divider that fades at both ends. */
@Composable
fun FadeDivider(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(1.dp)) {
        drawLine(
            brush = Brush.horizontalGradient(listOf(Color.Transparent, GlassBorderTop, Color.Transparent)),
            start = Offset(0f, 0.5f),
            end = Offset(size.width, 0.5f),
            strokeWidth = 1f
        )
    }
}

/** Keeps a value alive across recompositions without pulling in rememberSaveable semantics. */
@Composable
fun <T> steady(value: T): T = remember { value }

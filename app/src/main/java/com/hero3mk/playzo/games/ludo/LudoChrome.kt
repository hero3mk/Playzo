package com.hero3mk.playzo.games.ludo

import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hero3mk.playzo.AVATAR_GLYPHS
import com.hero3mk.playzo.Player
import com.hero3mk.playzo.Profile
import com.hero3mk.playzo.ui.Ink
import com.hero3mk.playzo.ui.Muted
import com.hero3mk.playzo.ui.a

/** The die's measurements, from the handoff, in one place for the art and the game. */
/** A straight mix of two colours, for the pawn's own tones. */
private fun pawnMix(a: Color, b: Color, t: Float): Color = Color(
    red = a.red + (b.red - a.red) * t,
    green = a.green + (b.green - a.green) * t,
    blue = a.blue + (b.blue - a.blue) * t,
    alpha = a.alpha + (b.alpha - a.alpha) * t
)

/** The pawn's dark edge, shared by the glyph and the board it stands on. */
internal val PAWN_EDGE = Color(0xFF0B0918)

internal object LudoDie {
    // The handoff's die: a 33 dp front face with a depth of 0.36 of it, so the silhouette is
    // 44.9 dp and the well around it is a full thumb target.
    val front = 33.dp
    val face = 45.dp
    val touch = 56.dp
    /** One 360 degree turn about its own centre, no travel, no scale change, dead stop. */
    const val spin = 360f
    const val throwMs = 400
    /** The face settles here, before the die stops. */
    const val settleAt = 0.78f
}


/**
 * The Ludo chrome: the seat card, the die, the bottom card and the pawn glyph.
 *
 * These are top-level and internal so the screenshot test can draw exactly what the game draws,
 * instead of a copy of it that drifts. Nothing here decides anything: it renders what it is given.
 */

internal fun DrawScope.ludoPawn(
    centre: Offset,
    height: Float,
    colour: Color,
    scale: Float = 1f,
    movable: Boolean = false,
    /** 0 to 1: the marker's pop, times its breathing. */
    dotScale: Float = 1f
) {
    val h = height * scale
    val w = h * 0.80f
    val cx = centre.x
    val cy = centre.y
    // A real pawn: a round head over a body that tapers to a waist and flares onto a plinth.
    // The base is anchored where it always was, so nothing else on the board moves.
    val baseY = cy + h * 0.40f
    val topY = baseY - h
    val headR = w * 0.31f
    val headCy = topY + headR
    val neckHalf = w * 0.145f
    val baseHalf = w * 0.47f
    val edgeCol = pawnMix(colour, Color(0xFF05040B), 0.66f)
    val lightCol = pawnMix(colour, Color.White, 0.40f)
    val darkCol = pawnMix(colour, Color(0xFF05040B), 0.40f)
    val edge = (h * 0.035f).coerceAtLeast(1.1f)

    // The shadow first, so the pawn sits on the cell instead of floating over it.
    drawOval(
        color = Color(0x66000000),
        topLeft = Offset(cx - baseHalf * 1.16f, baseY - h * 0.055f),
        size = Size(baseHalf * 2.32f, h * 0.115f)
    )
    // The plinth: a slightly wider foot in the darker tone.
    drawOval(
        color = darkCol,
        topLeft = Offset(cx - baseHalf * 1.02f, baseY - h * 0.105f),
        size = Size(baseHalf * 2.04f, h * 0.16f)
    )

    // Head and body as one closed path, so the outline runs round the whole silhouette in one
    // line instead of drawing a seam across the neck.
    val body = Path()
    body.moveTo(cx - headR, headCy)
    body.arcTo(
        Rect(cx - headR, headCy - headR, cx + headR, headCy + headR),
        180f, 180f, false
    )
    body.cubicTo(
        cx + headR * 0.96f, headCy + headR * 1.02f,
        cx + neckHalf * 1.30f, headCy + headR * 1.16f,
        cx + neckHalf * 1.18f, headCy + headR * 1.60f
    )
    body.cubicTo(
        cx + neckHalf * 1.10f, headCy + h * 0.36f,
        cx + baseHalf * 0.70f, baseY - h * 0.30f,
        cx + baseHalf, baseY - h * 0.10f
    )
    body.cubicTo(
        cx + baseHalf * 0.66f, baseY - h * 0.015f,
        cx - baseHalf * 0.66f, baseY - h * 0.015f,
        cx - baseHalf, baseY - h * 0.10f
    )
    body.cubicTo(
        cx - baseHalf * 0.70f, baseY - h * 0.30f,
        cx - neckHalf * 1.10f, headCy + h * 0.36f,
        cx - neckHalf * 1.18f, headCy + headR * 1.60f
    )
    body.cubicTo(
        cx - neckHalf * 1.30f, headCy + headR * 1.16f,
        cx - headR * 0.96f, headCy + headR * 1.02f,
        cx - headR, headCy
    )
    body.close()

    drawPath(
        body,
        Brush.verticalGradient(
            listOf(lightCol, colour, darkCol),
            startY = topY,
            endY = baseY
        )
    )
    // A sheen down the left of the body, inside the silhouette.
    clipPath(body) {
        drawOval(
            color = Color.White.copy(alpha = 0.22f),
            topLeft = Offset(cx - neckHalf * 1.9f, headCy + headR * 0.9f),
            size = Size(neckHalf * 1.5f, h * 0.52f)
        )
    }
    drawPath(body, edgeCol, style = Stroke(width = edge))
    // The head's highlight, and a small secondary glint.
    drawCircle(
        Color.White.copy(alpha = 0.62f),
        headR * 0.30f,
        Offset(cx - headR * 0.34f, headCy - headR * 0.36f)
    )
    drawCircle(
        Color.White.copy(alpha = 0.26f),
        headR * 0.13f,
        Offset(cx + headR * 0.10f, headCy - headR * 0.58f)
    )

    // A quiet dot on the plinth marks a pawn that can move.
    if (movable && dotScale > 0.01f) {
        val d = h * 0.055f * dotScale
        drawCircle(Color(0xFF0B0912).copy(alpha = 0.40f), d * 1.55f, Offset(cx, baseY - h * 0.02f))
        drawCircle(Color.White.copy(alpha = 0.92f), d, Offset(cx, baseY - h * 0.02f))
    }
}

@Composable
private fun SeatAvatar(p: Player?, look: Profile?, colour: Color, lit: Boolean) {
    val glyph = if (look != null) {
        AVATAR_GLYPHS[look.avatar.coerceIn(0, AVATAR_GLYPHS.size - 1)]
    } else {
        (p?.name ?: "?").trim().take(1).ifBlank { "?" }.uppercase()
    }
    Box(Modifier.size(38.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(38.dp)) {
            val r = size.minDimension / 2f - 0.65.dp.toPx()
            drawCircle(Color(0xFF0C0A18), r)
            drawCircle(
                color = colour.copy(alpha = if (lit) 215f / 255f else 120f / 255f),
                radius = r,
                style = Stroke(width = 1.3.dp.toPx())
            )
        }
        Text(glyph, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SeatPip(colour: Color, out: Boolean) {
    Canvas(Modifier.size(13.6.dp)) {
        val c = Offset(size.width / 2f, size.height / 2f)
        if (out) {
            drawCircle(colour.copy(alpha = 26f / 255f), 3.2.dp.toPx(), c)
            drawCircle(
                colour.copy(alpha = 95f / 255f),
                3.2.dp.toPx(),
                c,
                style = Stroke(width = 0.9.dp.toPx())
            )
        } else {
            // 11.6 dp tall, its base 5.6 dp under the pip's centre.
            val h = 11.6.dp.toPx()
            val w = h * 0.66f
            val base = c.y + 5.6.dp.toPx()
            val headR = w * 0.30f
            val headY = base - h + headR
            drawCircle(colour, headR, Offset(c.x, headY))
            val body = Path()
            body.moveTo(c.x - w * 0.10f, headY + headR * 0.5f)
            body.cubicTo(
                c.x - w * 0.16f, headY + h * 0.42f,
                c.x - w * 0.50f, base - h * 0.20f,
                c.x - w * 0.50f, base - h * 0.10f
            )
            body.cubicTo(
                c.x - w * 0.50f, base,
                c.x + w * 0.50f, base,
                c.x + w * 0.50f, base - h * 0.10f
            )
            body.cubicTo(
                c.x + w * 0.50f, base - h * 0.20f,
                c.x + w * 0.16f, headY + h * 0.42f,
                c.x + w * 0.10f, headY + headR * 0.5f
            )
            body.close()
            drawPath(body, colour)
        }
    }
}

@Composable
internal fun LudoSeatCard(
    p: Player?,
    seat: Int,
    look: Profile?,
    lit: Boolean,
    tokens: List<Int>?,
    ar: Boolean
) {
    val colour = LudoArt.seats[seat.coerceIn(0, 3)]
    Box(Modifier.fillMaxWidth()) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF16142A), Color(0xFF0E0C1C)))
                )
                .border(
                    width = if (lit) 1.6.dp else 1.dp,
                    color = colour.copy(alpha = if (lit) 0.88f else 0.23f),
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SeatAvatar(p, look, colour, lit)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            p?.name ?: (if (ar) "لاعب" else "Player"),
                            color = if (lit) Ink else Ink.copy(alpha = 0.92f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            "P" + (seat + 1),
                            color = colour.copy(alpha = 0.76f),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    // Four pips: a pawn still in the yard is solid, one on the board is a ring.
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        (0 until LudoLogic.TOKENS).forEach { i ->
                            val pos = tokens?.getOrNull(i) ?: LudoLogic.BASE
                            SeatPip(colour, out = pos != LudoLogic.BASE)
                        }
                    }
                }
            }
        }
        if (lit) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 6.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colour)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    if (ar) "دورك" else "TURN",
                    color = Color(0xFF120F1E),
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
internal fun LudoDieFace(
    face: Int,
    enabled: Boolean,
    tumbling: Boolean,
    ar: Boolean,
    onRoll: () -> Unit
) {
    val throwAt = remember { Animatable(0f) }
    LaunchedEffect(tumbling) {
        if (tumbling) {
            throwAt.snapTo(0f)
            throwAt.animateTo(
                1f,
                tween(durationMillis = LudoDie.throwMs, easing = FastOutSlowInEasing)
            )
        } else {
            throwAt.snapTo(0f)
        }
    }
    val p = throwAt.value
    // The faces step while it turns and settle on the landed one before it stops.
    val shown = if (!tumbling && face !in 1..6) 1 else if (tumbling) {
        val order = intArrayOf(1, 4, 2, 6, 5, 3)
        if (p >= LudoDie.settleAt) face else order[((p * 6f).toInt()).coerceIn(0, 5)]
    } else {
        face
    }
    Canvas(
        Modifier
            .size(LudoDie.face)
            .graphicsLayer { rotationZ = p * LudoDie.spin }
            .clickable(enabled = enabled) { if (enabled) onRoll() }
    ) {
        val s = size.minDimension / 44.9f          // the handoff's numbers, at this size
        val edge = 33f * s
        val d = 0.36f * edge
        val tx = 0.62f * d
        val ty = -d
        val ox = (size.width - (edge + tx)) / 2f
        val oy = (size.height - (edge - ty)) / 2f - ty
        // Contact shadow under the base.
        drawOval(
            color = Color.Black.copy(alpha = 0.55f),
            topLeft = Offset(ox + edge * 0.10f, oy + d + edge * 0.94f),
            size = Size(edge * 0.80f, edge * 0.23f)
        )
        // Side plane.
        val side = Path().apply {
            moveTo(ox + edge, oy + d)
            lineTo(ox + edge + tx, oy + d + ty)
            lineTo(ox + edge + tx, oy + d + ty + edge)
            lineTo(ox + edge, oy + d + edge)
            close()
        }
        drawPath(side, Color(0xFFB5AECB))
        // Top plane.
        val top = Path().apply {
            moveTo(ox, oy + d)
            lineTo(ox + tx, oy + d + ty)
            lineTo(ox + edge + tx, oy + d + ty)
            lineTo(ox + edge, oy + d)
            close()
        }
        drawPath(top, Color(0xFFFDFBFF))
        // Front face.
        val r = CornerRadius(3.3f * s)
        drawRoundRect(
            color = Color(0xFFEFEBF9),
            topLeft = Offset(ox, oy + d),
            size = Size(edge, edge),
            cornerRadius = r
        )
        // Gloss along the top and the left of the front face.
        drawLine(
            color = Color.White.copy(alpha = 0.82f),
            start = Offset(ox + edge * 0.17f, oy + d + 1f * s),
            end = Offset(ox + edge * 0.83f, oy + d + 1f * s),
            strokeWidth = 1f * s
        )
        drawLine(
            color = Color.White.copy(alpha = 0.59f),
            start = Offset(ox + 1.1f * s, oy + d + edge * 0.17f),
            end = Offset(ox + 1.1f * s, oy + d + edge * 0.83f),
            strokeWidth = 1f * s
        )
        // Pips on a 3 x 3 grid.
        val m = 0.28f * edge
        val step = (edge - 2f * m) / 2f
        val pipR = 3.23f * s
        val grid = when (shown) {
            1 -> listOf(1 to 1)
            2 -> listOf(0 to 0, 2 to 2)
            3 -> listOf(0 to 0, 1 to 1, 2 to 2)
            4 -> listOf(0 to 0, 2 to 0, 0 to 2, 2 to 2)
            5 -> listOf(0 to 0, 2 to 0, 1 to 1, 0 to 2, 2 to 2)
            6 -> listOf(0 to 0, 0 to 1, 0 to 2, 2 to 0, 2 to 1, 2 to 2)
            else -> emptyList()
        }
        grid.forEach { (cx, cy) ->
            val c = Offset(ox + m + cx * step, oy + d + m + cy * step)
            drawCircle(Color(0xFF191532), pipR, c)
            drawCircle(
                Color.White.copy(alpha = 0.31f),
                pipR * 0.32f,
                Offset(c.x - pipR * 0.26f, c.y - pipR * 0.30f)
            )
        }
    }
}

/**
 * The bottom card: the die's well on the left and one roll control beside it. The control says
 * what is happening, so nothing under the board has to say it twice.
 */
@Composable
internal fun LudoBottomCard(
    face: Int,
    canRoll: Boolean,
    tumbling: Boolean,
    status: String,
    ar: Boolean,
    onRoll: () -> Unit
) {
// The bottom card, as the handoff draws it: a die well on the left and one roll
// control beside it. The control says what is happening, so the line above it is
// not needed twice.
Box(
    Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(26.dp))
        .background(
            Brush.verticalGradient(listOf(Color(0xFF131126), Color(0xFF0B0918)))
        )
        .border(1.dp, Color(0xFF292541), RoundedCornerShape(26.dp))
        .padding(12.dp)
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        // The well: a recess the die sits in, wider than the die on every side.
        Box(
            Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0A0816), Color(0xFF070610))
                    )
                )
                .border(1.dp, Color(0xFF2E2A49), RoundedCornerShape(20.dp))
                .clickable(enabled = canRoll) { onRoll() },
            contentAlignment = Alignment.Center
        ) {
            LudoDieFace(
                face = face,
                enabled = canRoll,
                tumbling = tumbling,
                ar = ar
            ) { onRoll() }
        }
        Spacer(Modifier.width(12.dp))
        Box(
            Modifier
                .weight(1f)
                .height(60.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF9B5CF8), Color(0xFF8547F0), Color(0xFF6D34DF))
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(20.dp))
                .clickable(enabled = canRoll) { onRoll() },
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (ar) "ارمي الزهر" else "ROLL DICE",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    status,
                    color = Color.White.copy(alpha = 0.80f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
}

/**
 * The "Your Board" pill: a chip the height of the TURN chip, in the player's own corner colour.
 * It was set in hero type, which made it the loudest thing on the screen and pushed the board
 * down the page.
 */
@Composable
internal fun LudoYourBoardPill(colour: Color, ar: Boolean) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .clip(RoundedCornerShape(9.dp))
                .background(colour.copy(alpha = 0.22f))
                .border(1.dp, colour.copy(alpha = 0.85f), RoundedCornerShape(9.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                if (ar) "بوردتك" else "Your Board",
                color = Ink,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.2.sp
            )
        }
    }
}

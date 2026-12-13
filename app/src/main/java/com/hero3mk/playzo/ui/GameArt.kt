package com.hero3mk.playzo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * One drawn mark per game, in the app's own line style: the game's accent, a thin light line,
 * and nothing else. Drawn in code rather than shipped as bitmaps so it stays sharp, costs
 * nothing, and never needs the network.
 *
 * Every mark is authored on a 100 x 100 grid and scaled to whatever box it is given.
 */
@Composable
fun GameArt(id: String, accent: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val s = size.minDimension / 100f
        scale(s, s, pivot = Offset.Zero) { mark(id, accent) }
    }
}

private fun DrawScope.line(a: Offset, b: Offset, c: Color, w: Float = 4f) =
    drawLine(c, a, b, strokeWidth = w, cap = androidx.compose.ui.graphics.StrokeCap.Round)

private fun DrawScope.ring(c: Offset, r: Float, col: Color, w: Float = 4f) =
    drawCircle(col, r, c, style = Stroke(width = w))

private fun DrawScope.mark(id: String, accent: Color) {
    val ink = Ink
    val soft = Color.White.copy(alpha = 0.45f)
    when (id) {
        // Name, animal, plant: a letter tile with a clock arc.
        "stop" -> {
            drawRoundRect(accent.copy(alpha = 0.22f), Offset(18f, 24f), Size(64f, 52f), androidx.compose.ui.geometry.CornerRadius(10f))
            drawRoundRect(accent, Offset(18f, 24f), Size(64f, 52f), androidx.compose.ui.geometry.CornerRadius(10f), style = Stroke(4f))
            line(Offset(32f, 62f), Offset(46f, 38f), ink)
            line(Offset(46f, 38f), Offset(60f, 62f), ink)
            line(Offset(38f, 54f), Offset(54f, 54f), ink)
            drawArc(accent, 300f, 120f, false, Offset(70f, 8f), Size(26f, 26f), style = Stroke(3f))
        }
        // Tic tac toe: a grid with an X and an O.
        "ttt" -> {
            line(Offset(38f, 14f), Offset(38f, 86f), soft)
            line(Offset(62f, 14f), Offset(62f, 86f), soft)
            line(Offset(14f, 38f), Offset(86f, 38f), soft)
            line(Offset(14f, 62f), Offset(86f, 62f), soft)
            line(Offset(20f, 20f), Offset(32f, 32f), accent, 5f)
            line(Offset(32f, 20f), Offset(20f, 32f), accent, 5f)
            ring(Offset(70f, 70f), 10f, ink, 5f)
        }
        // Connect four: discs dropping into a column.
        "c4" -> {
            for (r in 0 until 3) for (c in 0 until 3) {
                ring(Offset(28f + c * 22f, 30f + r * 22f), 8f, soft, 3f)
            }
            drawCircle(accent, 8f, Offset(28f, 74f))
            drawCircle(ink.copy(alpha = 0.7f), 8f, Offset(50f, 74f))
            drawCircle(accent, 8f, Offset(72f, 52f))
            line(Offset(72f, 8f), Offset(72f, 40f), accent, 3f)
        }
        // Rock paper scissors: three shapes.
        "rps" -> {
            ring(Offset(32f, 62f), 18f, accent, 4f)
            drawRect(ink.copy(alpha = 0.75f), Offset(50f, 16f), Size(34f, 34f), style = Stroke(4f))
            line(Offset(74f, 62f), Offset(58f, 86f), accent, 4f)
            line(Offset(74f, 62f), Offset(90f, 86f), accent, 4f)
            ring(Offset(74f, 60f), 5f, ink, 3f)
        }
        // Hangman: gallows with the figure half drawn.
        "hangman" -> {
            line(Offset(20f, 86f), Offset(66f, 86f), soft)
            line(Offset(32f, 86f), Offset(32f, 16f), soft)
            line(Offset(32f, 16f), Offset(66f, 16f), soft)
            line(Offset(66f, 16f), Offset(66f, 30f), accent)
            ring(Offset(66f, 40f), 10f, accent, 4f)
            line(Offset(66f, 50f), Offset(66f, 70f), accent)
            line(Offset(66f, 56f), Offset(54f, 66f), ink)
            line(Offset(66f, 56f), Offset(78f, 66f), ink)
        }
        // Memory: four cards, two of them matching.
        "memory" -> {
            for (c in 0 until 2) {
                drawRoundRect(soft, Offset(16f + c * 36f, 18f), Size(28f, 64f), androidx.compose.ui.geometry.CornerRadius(6f), style = Stroke(3f))
            }
            drawCircle(accent, 7f, Offset(30f, 50f))
            drawCircle(accent, 7f, Offset(66f, 50f))
            drawCircle(ink.copy(alpha = 0.6f), 4f, Offset(30f, 30f))
            drawCircle(ink.copy(alpha = 0.6f), 4f, Offset(66f, 30f))
        }
        // Scramble: loose letter tiles.
        "scramble" -> {
            val spots = listOf(Offset(16f, 20f), Offset(44f, 14f), Offset(70f, 26f), Offset(24f, 56f), Offset(56f, 52f), Offset(74f, 66f))
            spots.forEachIndexed { i, p ->
                drawRoundRect(
                    if (i % 2 == 0) accent.copy(alpha = 0.30f) else ink.copy(alpha = 0.16f),
                    p, Size(24f, 24f), androidx.compose.ui.geometry.CornerRadius(5f)
                )
            }
            line(Offset(24f, 76f), Offset(76f, 76f), soft, 3f)
        }
        // Would you rather: two choices.
        "wyr" -> {
            drawRoundRect(accent.copy(alpha = 0.28f), Offset(14f, 20f), Size(34f, 60f), androidx.compose.ui.geometry.CornerRadius(8f))
            drawRoundRect(ink.copy(alpha = 0.14f), Offset(52f, 20f), Size(34f, 60f), androidx.compose.ui.geometry.CornerRadius(8f))
            line(Offset(24f, 44f), Offset(38f, 44f), accent, 4f)
            line(Offset(62f, 44f), Offset(76f, 44f), ink, 4f)
        }
        // Guess the drawing: a brush and a stroke.
        "draw" -> {
            val p = Path()
            p.moveTo(14f, 70f)
            p.cubicTo(34f, 30f, 58f, 92f, 86f, 40f)
            drawPath(p, accent, style = Stroke(width = 6f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
            line(Offset(70f, 74f), Offset(88f, 88f), ink, 5f)
            drawCircle(ink, 5f, Offset(88f, 88f))
        }
        // Trivia: a question mark in a ring.
        "trivia" -> {
            ring(Offset(50f, 50f), 34f, accent, 4f)
            drawArc(ink, 200f, 150f, false, Offset(36f, 28f), Size(28f, 28f), style = Stroke(5f))
            line(Offset(50f, 56f), Offset(50f, 62f), ink, 5f)
            drawCircle(ink, 4f, Offset(50f, 72f))
        }
        // Truth or dare: two cards, a question and a bang.
        "tod" -> {
            drawRoundRect(accent.copy(alpha = 0.26f), Offset(14f, 18f), Size(34f, 62f), androidx.compose.ui.geometry.CornerRadius(7f))
            drawRoundRect(ink.copy(alpha = 0.14f), Offset(52f, 18f), Size(34f, 62f), androidx.compose.ui.geometry.CornerRadius(7f))
            drawArc(accent, 200f, 150f, false, Offset(22f, 30f), Size(18f, 18f), style = Stroke(3.5f))
            line(Offset(31f, 62f), Offset(31f, 64f), accent, 4f)
            line(Offset(69f, 32f), Offset(69f, 58f), ink, 4f)
            drawCircle(ink, 2.6f, Offset(69f, 68f))
        }
        // Never have I ever: a raised hand.
        "nhie" -> {
            val fingers = listOf(24f, 38f, 52f, 66f)
            fingers.forEach { x -> line(Offset(x, 52f), Offset(x, 24f + (x - 24f) * 0.18f), accent, 6f) }
            line(Offset(18f, 54f), Offset(78f, 58f), ink, 5f)
            line(Offset(30f, 66f), Offset(72f, 70f), ink.copy(alpha = 0.6f), 4f)
        }
        // This or that: two arrows apart.
        "tot" -> {
            line(Offset(14f, 50f), Offset(44f, 50f), accent, 5f)
            line(Offset(34f, 40f), Offset(44f, 50f), accent, 5f)
            line(Offset(34f, 60f), Offset(44f, 50f), accent, 5f)
            line(Offset(86f, 50f), Offset(56f, 50f), ink, 5f)
            line(Offset(66f, 40f), Offset(56f, 50f), ink, 5f)
            line(Offset(66f, 60f), Offset(56f, 50f), ink, 5f)
        }
        // Ludo: the cross board and a die.
        "ludo" -> {
            drawRoundRect(accent.copy(alpha = 0.22f), Offset(12f, 12f), Size(34f, 34f), androidx.compose.ui.geometry.CornerRadius(6f))
            drawRoundRect(ink.copy(alpha = 0.12f), Offset(54f, 54f), Size(34f, 34f), androidx.compose.ui.geometry.CornerRadius(6f))
            line(Offset(46f, 18f), Offset(54f, 18f), soft, 4f)
            line(Offset(50f, 12f), Offset(50f, 88f), soft, 4f)
            line(Offset(12f, 50f), Offset(88f, 50f), soft, 4f)
            drawCircle(accent, 6f, Offset(24f, 24f))
            drawCircle(ink.copy(alpha = 0.7f), 6f, Offset(76f, 76f))
        }
        // Mafia: a hat and a shadowed eye.
        "mafia" -> {
            val hat = Path()
            hat.moveTo(20f, 52f)
            hat.lineTo(80f, 52f)
            hat.lineTo(70f, 26f)
            hat.lineTo(30f, 26f)
            hat.close()
            drawPath(hat, accent.copy(alpha = 0.85f))
            line(Offset(14f, 52f), Offset(86f, 52f), ink, 5f)
            drawOval(ink.copy(alpha = 0.85f), Offset(30f, 62f), Size(40f, 20f))
            drawCircle(accent, 5f, Offset(50f, 72f))
        }
        // Card Clash: a fan of cards.
        "cards" -> {
            for (k in -1..1) {
                val ang = k * 16f * PI.toFloat() / 180f
                val cx = 50f + sin(ang) * 26f
                val cy = 52f + (1f - cos(ang)) * 20f
                drawRoundRect(
                    if (k == 0) accent else ink.copy(alpha = 0.35f),
                    Offset(cx - 12f, cy - 20f), Size(24f, 40f),
                    androidx.compose.ui.geometry.CornerRadius(4f),
                    style = if (k == 0) Stroke(4f) else Stroke(3f)
                )
            }
        }
        else -> {
            ring(Offset(50f, 50f), 30f, accent, 4f)
            drawCircle(ink, 6f, Offset(50f, 50f))
        }
    }
}

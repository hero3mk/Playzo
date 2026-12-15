package com.hero3mk.playzo.games.ludo

import com.hero3mk.playzo.ui.a

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.lerp
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hero3mk.playzo.AppViewModel
import com.hero3mk.playzo.Room
import com.hero3mk.playzo.Sound
import com.hero3mk.playzo.Txt
import com.hero3mk.playzo.games.GameCategory
import com.hero3mk.playzo.games.GameInfo
import com.hero3mk.playzo.games.PlayzoGame
import com.hero3mk.playzo.ui.Bg2
import com.hero3mk.playzo.ui.CardBg
import com.hero3mk.playzo.ui.GameResult
import com.hero3mk.playzo.ui.GameShell
import com.hero3mk.playzo.ui.Ink
import com.hero3mk.playzo.ui.Muted
import com.hero3mk.playzo.ui.PlayerBar
import com.hero3mk.playzo.ui.TiltCard
import com.hero3mk.playzo.ui.Type
import com.hero3mk.playzo.ui.WaitLine
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import com.hero3mk.playzo.Dice
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.border
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.collectAsState
import com.hero3mk.playzo.Player
import com.hero3mk.playzo.AVATAR_GLYPHS
import com.hero3mk.playzo.Profile
import com.hero3mk.playzo.ui.NameAvatar
import com.hero3mk.playzo.ui.PlayerAvatar
import com.hero3mk.playzo.ui.BannerArt
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width

/** Ludo: four pawns each, one die, first player home wins. */
object LudoGame : PlayzoGame {

    override val info = GameInfo(
        id = "ludo",
        nameAr = "لودو",
        nameEn = "Ludo",
        descAr = "٤ قطع، زهر واحد، وأول واحد يوصّل قطعه البيت يكسب.",
        descEn = "Four pawns, one die, and the first player home wins.",
        category = GameCategory.Strategy,
        minPlayers = 2,
        maxPlayers = 4,
        accent = Color(0xFFE63946),
        rulesAr = listOf(
            "٦ بس هو اللي بيطلّع القطعة من البيت.",
            "الحركة بالعدد بالظبط: ٣ معناه ٣ خانات.",
            "بعد لفة كاملة القطعة تدخل عمود لونك، والبيت محتاج الرقم بالظبط. الزيادة مش مسموحة.",
            "الوقوف على قطعة خصم واحدة بترجّعها بيتها، وصاحبها يخسر دوره اللي بعده.",
            "الخانات الآمنة وخانات البداية الملوّنة مش فيها أكل.",
            "قطعتين من نفس اللون على خانة = سد، الخصم مابيعديهاش ولا ينزل عليها.",
            "٦ تديك دور تاني، لكن الستة التالتة ورا بعضها بتتلغي: مفيش قطعة بتتحرك والدور بيعدي على طول.",
            "لو مفيش قطعة تتحرك، الدور بيعدي وبيقولهالك.",
            "أول واحد يوصّل الأربع قطع للبيت ياخد المركز الأول، والباقي بيكمّلوا على المراكز اللي بعدها."
        ),
        rulesEn = listOf(
            "Only a six brings a pawn out of the yard.",
            "Movement is exact: a three moves three cells.",
            "After a full lap a pawn enters its own colour column, and home needs the exact number. Overshooting is refused.",
            "Landing on a single opponent pawn sends it back to the yard and costs that player their next turn.",
            "The safe squares and the coloured start squares never capture.",
            "Two pawns of one colour on a cell block opponents: they cannot pass or land there.",
            "A six gives another roll, but the third six in a row is cancelled: no pawn moves and the turn passes.",
            "If nothing can move, the turn passes and the player is told why.",
            "The first player with all four pawns home takes first place; the rest play on for the remaining places."
        )
    )

    /** Classic Ludo colours at full strength, on the dark board. */
    // The concept C palette, in seat order: red, green, yellow, blue. The board, the pawns and
    // the chrome all read their colour from here, so a seat is one colour everywhere.
    private val COLOURS = LudoArt.seats

    private val PAWN_EDGE = Color(0xFF0B0918)
    private val CELL_FACE = Color(0xFFFDFCFF)
    private val CELL_SAFE = Color(0xFFFFFFFF)
    private val CELL_LINE = Color(0xFFC3C7D4)
    private val BOARD_BG = Color(0xFF16111F)

    /** Which way each colour's start arrow points, the way that colour travels. */
    private val START_DIR = listOf(Offset(1f, 0f), Offset(0f, 1f), Offset(-1f, 0f), Offset(0f, -1f))

    /**
     * The board is drawn turned so that the player holding this phone always sits at the
     * bottom left, the way every Ludo app does it. Everything on the grid goes through here;
     * the dice, the buttons and the header text are not rotated.
     */
    private fun rotFor(mySeat: Int): Int = LudoLogic.rotFor(mySeat)

    private fun turned(c: Pair<Int, Int>, rot: Int): Pair<Int, Int> = LudoLogic.turned(c, rot)

    private fun turnedDir(d: Offset, rot: Int): Offset = when (rot) {
        1 -> Offset(-d.y, d.x)
        2 -> Offset(-d.x, -d.y)
        3 -> Offset(d.y, -d.x)
        else -> d
    }

    /** One pawn to draw, and the cell it stands on. */
    private class Tok(
        val seat: Int,
        val index: Int,
        val cell: Pair<Int, Int>,
        val legal: Boolean,
        val landing: Pair<Int, Int>?
    )

    /**
     * A Ludo pawn, not a ball: flared foot, narrow neck, round head, a shadow underneath and
     * a highlight on the head. [height] is the whole piece from foot to crown.
     */
    private fun DrawScope.pawn(
        centre: Offset,
        height: Float,
        colour: Color,
        scale: Float = 1f,
        movable: Boolean = false,
        /** 0 to 1: the marker's pop, times its breathing. */
        dotScale: Float = 1f
    ) {
        val h = height * scale
        val w = h * 0.82f
        val cx = centre.x
        val cy = centre.y
        // A peg: a round head, a narrow neck, a flared skirt that sits on the socket. The
        // proportions are the reference's family, the shading is ours.
        val headR = w * 0.335f
        val headY = cy - h * 0.27f
        val neck = w * 0.165f
        val baseHalf = w * 0.50f
        val baseY = cy + h * 0.21f
        val footY = cy + h * 0.40f
        val edge = (h * 0.06f).coerceAtLeast(1.4f)

        // A quiet dot on the skirt marks a pawn that can move. Not a ring and not a halo, so the
        // board stays the loudest thing on screen and the dot only says "this one is playable".
        if (movable && dotScale > 0.01f) {
            val d = h * 0.055f * dotScale
            drawCircle(Color(0xFF0B0912).a(0.40f), d * 1.55f, Offset(cx, cy + h * 0.335f))
            drawCircle(Color.White.a(0.92f), d, Offset(cx, cy + h * 0.335f))
        }
        drawOval(
            color = Color(0x66000000),
            topLeft = Offset(cx - baseHalf * 1.32f, footY - h * 0.02f),
            size = Size(baseHalf * 2.64f, h * 0.15f)
        )

        val body = Path()
        body.moveTo(cx - neck, headY + headR * 0.30f)
        body.cubicTo(
            cx - neck * 1.10f, headY + headR * 1.60f,
            cx - baseHalf * 0.50f, cy + h * 0.01f,
            cx - baseHalf, baseY
        )
        body.cubicTo(
            cx - baseHalf * 1.03f, footY,
            cx + baseHalf * 1.03f, footY,
            cx + baseHalf, baseY
        )
        body.cubicTo(
            cx + baseHalf * 0.50f, cy + h * 0.01f,
            cx + neck * 1.10f, headY + headR * 1.60f,
            cx + neck, headY + headR * 0.30f
        )
        body.close()
        drawPath(body, colour)
        // A darker base tone, clipped to the body so it reads as a shadowed foot rather than
        // a band drawn over the shape. Two flat tones, no blur, no extra layer.
        clipPath(body) {
            drawRect(
                color = lerp(colour, PAWN_EDGE, 0.42f),
                topLeft = Offset(cx - w, baseY - h * 0.02f),
                size = Size(w * 2f, h * 0.30f)
            )
        }
        drawPath(body, PAWN_EDGE, style = Stroke(width = edge))
        // A lit rim down the left of the body: one thin stroke, half the edge weight.
        drawPath(
            body,
            lerp(colour, Color.White, 0.45f).a(0.55f),
            style = Stroke(width = edge * 0.6f)
        )

        drawOval(
            color = Color.White.a(0.22f),
            topLeft = Offset(cx - baseHalf * 0.70f, cy + h * 0.03f),
            size = Size(baseHalf * 0.42f, h * 0.17f)
        )
        // The head: a dark rim, the colour, a shadowed underside for the gloss, then the
        // specular dot on the upper left. All flat shapes, no blur.
        drawCircle(PAWN_EDGE, headR + edge * 0.85f, Offset(cx, headY))
        drawCircle(colour, headR, Offset(cx, headY))
        drawOval(
            color = lerp(colour, PAWN_EDGE, 0.30f).a(0.55f),
            topLeft = Offset(cx - headR * 0.86f, headY + headR * 0.30f),
            size = Size(headR * 1.72f, headR * 0.95f)
        )
        drawCircle(
            Color.White.a(0.62f),
            headR * 0.30f,
            Offset(cx - headR * 0.34f, headY - headR * 0.36f)
        )
        drawCircle(
            Color.White.a(0.30f),
            headR * 0.14f,
            Offset(cx - headR * 0.02f, headY - headR * 0.56f)
        )
        // A lit line along the top of the skirt, so the flare reads at small size.
        drawOval(
            color = lerp(colour, Color.White, 0.40f).a(0.55f),
            topLeft = Offset(cx - baseHalf * 0.86f, baseY - h * 0.015f),
            size = Size(baseHalf * 1.72f, h * 0.055f)
        )
    }

    /** A small five point star, used for the safe squares. */
    private fun DrawScope.star(centre: Offset, radius: Float, colour: Color) {
        val path = Path()
        for (k in 0 until 10) {
            val ang = -PI / 2 + k * PI / 5
            val rr = if (k % 2 == 0) radius else radius * 0.45f
            val x = centre.x + (cos(ang) * rr).toFloat()
            val y = centre.y + (sin(ang) * rr).toFloat()
            if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, colour)
    }

    @Composable
    private fun Board(
        state: LudoLogic.State,
        players: Int,
        mySeat: Int,
        roll: Int,
        showMoves: Boolean,
        onToken: (Int) -> Unit,
        onTapReport: (String) -> Unit = {},
        arText: Boolean = false
    ) {
        val count = players.coerceIn(1, 4)
        val all = (0 until count).associateWith { state.tokens[it] }

        // One hop per move, not a teleport: each pawn remembers the cell it came from, the
        // move in flight is drawn between the two, and a capture or a home arrival gets a beat.
        class Hop(val cells: List<Pair<Int, Int>>, val start: Long, val kind: Int) {
            val from: Pair<Int, Int> get() = cells.first()
            val to: Pair<Int, Int> get() = cells.last()
        }
        val hops = remember { HashMap<String, Hop>() }
        val prevCells = remember { HashMap<String, Pair<Int, Int>>() }
        val prevPos = remember { HashMap<String, Int>() }
        // One fixed beat per cell: a move of one cell is one beat, a move of six is six, and a
        // pawn walks the cells it actually passes through instead of cutting the corner.
        // The handoff's beat: 300 ms a cell, 600 ms for the single arc out of the yard, and
        // 330 ms a leg for a pawn sent back to its yard, so the eye can follow it.
        val perCellMs = 300L
        val yardExitMs = 600L
        val captureMs = 330L
        var tick by remember { mutableStateOf(0) }
        LaunchedEffect(state.moves, state.tokens) {
            var moving = false
            for (seat in 0 until 4) {
                val positions = state.tokens.getOrNull(seat) ?: List(LudoLogic.TOKENS) { LudoLogic.BASE }
                positions.forEachIndexed { idx, pos ->
                    val key = seat.toString() + "-" + idx
                    val cell = LudoLogic.cellFor(seat, pos, idx)
                    val old = prevCells[key]
                    if (old != null && cell != null && old != cell) {
                        val toYard = LudoLogic.yardCells(seat).contains(cell)
                        val fromYard = LudoLogic.yardCells(seat).contains(old)
                        val kind = when {
                            pos == LudoLogic.HOME -> 2
                            toYard && !fromYard -> 1
                            fromYard && !toYard -> 3   // out of the yard: one longer arc
                            else -> 0
                        }
                        val was = prevPos[key]
                        val path = ArrayList<Pair<Int, Int>>()
                        path.add(old)
                        if (kind == 0 && was != null && was >= LudoLogic.BASE && pos > was) {
                            for (step in was + 1..pos) {
                                val c2 = LudoLogic.cellFor(seat, step, idx) ?: break
                                if (c2 != path.last()) path.add(c2)
                            }
                        }
                        if (path.last() != cell) path.add(cell)
                        hops[key] = Hop(path, System.currentTimeMillis(), kind)
                        moving = true
                    }
                    if (cell != null) prevCells[key] = cell
                    prevPos[key] = pos
                }
            }
            if (moving) {
                // The beats have a voice: a pawn leaving the board is a capture, reaching home
                // is the shimmer, and an ordinary step is the soft tap. One sound per move, not
                // one per cell, so a six does not turn into a drum roll.
                when {
                    hops.values.any { it.kind == 1 } -> Sound.play("impact", 0.95f)
                    hops.values.any { it.kind == 2 } -> Sound.play("shimmer", 0.9f)
                    else -> Sound.tap()
                }
                val longest = hops.values.maxOfOrNull {
                    (it.cells.size - 1) * when (it.kind) {
                        1 -> captureMs
                        3 -> yardExitMs
                        else -> perCellMs
                    } + if (it.kind == 1) 270L else 0L
                } ?: 0L
                val start = System.currentTimeMillis()
                while (System.currentTimeMillis() - start < longest + 240L) {
                    tick++
                    delay(16)
                }
                hops.clear()
                tick++
            }
        }
        // The win sequence runs on the board itself: the column lights, the rings go out, the
        // motes rise. It is driven by one clock started when the match ended, so a phone that
        // slept through it lands on the end state instead of replaying it.
        var overAt by remember { mutableStateOf(0L) }
        var winTick by remember { mutableStateOf(0) }
        LaunchedEffect(LudoLogic.over(state), state.places.size) {
            if (!LudoLogic.over(state)) {
                overAt = 0L
                return@LaunchedEffect
            }
            if (overAt == 0L) overAt = System.currentTimeMillis()
            val start = overAt
            while (System.currentTimeMillis() - start < 4700L) {
                winTick++
                delay(16)
            }
        }
        val legalNow = if (showMoves && roll in 1..6 && mySeat >= 0) LudoLogic.legalFor(mySeat, roll, all) else emptyList()
        // The marker pops in over 280 ms with a back-out, then breathes on a 1.35 s period: a
        // quiet dot, not a ring, and it never competes with the board.
        var dotAt by remember { mutableStateOf(0L) }
        LaunchedEffect(legalNow.size, state.moves) {
            if (legalNow.isNotEmpty()) dotAt = System.currentTimeMillis()
        }
        val breathe by androidx.compose.animation.core.rememberInfiniteTransition(label = "dot")
            .animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                    animation = androidx.compose.animation.core.tween(
                        durationMillis = 1350,
                        easing = androidx.compose.animation.core.LinearEasing
                    )
                ),
                label = "breathe"
            )
        Canvas(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(22.dp))
                .pointerInput(legalNow, roll, showMoves, mySeat) {
                    detectTapGestures { off ->
                        val cell = size.width / 15f
                        val cx = (off.x / cell).toInt()
                        val cy = (off.y / cell).toInt()
                        val mine = state.tokens.getOrNull(mySeat) ?: emptyList()
                        val where = mine.mapIndexed { i, pos -> "$i@" + (LudoLogic.cellFor(mySeat, pos, i)?.let { "${it.first},${it.second}" } ?: "?") }
                        if (!showMoves || roll !in 1..6 || mySeat < 0) {
                            onTapReport("tap $cx,$cy · not your move (roll $roll, seat $mySeat, moves ${state.moves})")
                            return@detectTapGestures
                        }
                        // First the exact cell, then the nearest legal pawn within a cell: a
                        // tap lands on a pixel, not on a grid coordinate, and a pawn in its
                        // yard socket must be as tappable as one on the track.
                        // The board on screen is turned, so the finger is mapped back to the
                        // board's own coordinates before it is matched to a pawn.
                        val tapCell = turned(cx to cy, Math.floorMod(4 - rotFor(mySeat), 4))
                        var hit = -1
                        mine.forEachIndexed { idx, pos ->
                            val cp = LudoLogic.cellFor(mySeat, pos, idx)
                            if (cp != null && cp.first == tapCell.first && cp.second == tapCell.second) hit = idx
                        }
                        if (hit < 0) {
                            var best = Float.MAX_VALUE
                            val reach = cell * 1.05f
                            mine.forEachIndexed { idx, pos ->
                                val cp = LudoLogic.cellFor(mySeat, pos, idx) ?: return@forEachIndexed
                                val v = turned(cp, rotFor(mySeat))
                                val dx = (v.first + 0.5f) * cell - off.x
                                val dy = (v.second + 0.5f) * cell - off.y
                                val d = dx * dx + dy * dy
                                if (d < best && d <= reach * reach) {
                                    best = d
                                    hit = idx
                                }
                            }
                        }
                        // Every one of his own pawns answers a tap. A pawn that cannot move
                        // says why in one line instead of the tap doing nothing.
                        val why = when {
                            hit < 0 -> "no pawn there"
                            hit in legalNow -> ""
                            roll !in 1..6 -> if (arText) "ارمي الزهر الأول" else "Roll the die first"
                            mine[hit] == LudoLogic.HOME -> if (arText) "القطعة دي خلصت" else "That pawn is home"
                            mine[hit] == LudoLogic.BASE -> if (arText) "لازم ستة تطلّعها" else "Only a six brings a pawn out"
                            else -> (if (arText) "القطعة دي مش بتتحرك بـ" else "That pawn cannot move with ") + " $roll"
                        }
                        onTapReport(if (why.isEmpty()) "" else why)
                        if (hit >= 0 && hit in legalNow) onToken(hit)
                    }
                }
        ) {
            // Reading the frame counter here is what keeps a pawn hop redrawing while it moves.
            val frame = tick
            // One cell size for the whole board, so no column can be wider than another.
            val cell = size.minDimension / 15f
            val line = (cell * 0.045f).coerceAtLeast(1f)
            val inset = cell * 0.035f
            val rot = rotFor(mySeat)
            fun topLeft(c: Pair<Int, Int>): Offset {
                val v = turned(c, rot)
                return Offset(v.first * cell + inset, v.second * cell + inset)
            }
            fun box() = Size(cell - inset * 2f, cell - inset * 2f)
            fun centreOf(c: Pair<Int, Int>): Offset {
                val v = turned(c, rot)
                return Offset((v.first + 0.5f) * cell, (v.second + 0.5f) * cell)
            }

            drawRoundRect(BOARD_BG, Offset.Zero, Size(size.width, size.height), CornerRadius(cell * 0.5f))

            // The board itself, drawn from the concept C handoff: slab, the band under the
            // route, separate tiles, white safe cells with a star, coloured start cells with a
            // centred arrow, home columns as one bar with dividers, yards, and the centre.
            // No rail and no line along the route, and nothing at the end of a home column.
            conceptCBoard(cell, if (LudoLogic.over(state)) -1 else state.turn, count, rot)
            if (overAt > 0L) {
                if (winTick < 0) Unit
                val t = System.currentTimeMillis() - overAt
                val winner = state.places.firstOrNull() ?: state.turn
                // The column lights cell by cell, 110 ms apart, and stays lit as the path the
                // pawn walked.
                LudoArt.homeRun(winner).map { turned(it, rot) }.forEachIndexed { k, c ->
                    val start = k * 110L
                    if (t >= start) {
                        val f = ((t - start) / 350f).coerceIn(0f, 1f)
                        val v = centreOf(c)
                        drawRoundRect(
                            color = COLOURS[winner].copy(alpha = 0.55f * (0.35f + 0.65f * f)),
                            topLeft = Offset(v.x - cell * 0.46f, v.y - cell * 0.46f),
                            size = Size(cell * 0.92f, cell * 0.92f),
                            cornerRadius = CornerRadius(cell * 0.30f)
                        )
                    }
                }
                // Two rings out of the centre: the winner's colour, then the chrome's violet.
                val centre = Offset(cell * 7.5f, cell * 7.5f)
                if (t >= 340L) {
                    val u = ((t - 340L) / 1400f).coerceIn(0f, 1f)
                    val fade = (1f - u).coerceAtLeast(0f)
                    val e = 1f - (1f - u) * (1f - u) * (1f - u)
                    drawCircle(
                        color = COLOURS[winner].copy(alpha = 0.30f * fade),
                        radius = cell * (0.6f + 4.3f * e),
                        center = centre,
                        style = Stroke(width = cell * 0.16f)
                    )
                    drawCircle(
                        color = Color(0xFFA855F7).copy(alpha = 0.26f * fade),
                        radius = cell * (0.6f + 3.0f * e),
                        center = centre,
                        style = Stroke(width = cell * 0.12f)
                    )
                }
                // Sixteen motes rising in the winner's yard.
                if (t >= 340L) {
                    val u = ((t - 340L) / 1060f).coerceIn(0f, 1f)
                    val rnd = kotlin.random.Random(5)
                    val yard = LudoLogic.yardCells(winner)
                    val base = centreOf(yard[0])
                    repeat(16) {
                        val x = base.x + (rnd.nextFloat() - 0.5f) * cell * 4.4f
                        val y0 = base.y + (rnd.nextFloat() - 0.5f) * cell * 4.4f
                        val rise = cell * 1.75f * u
                        val a = (sin(u * PI.toFloat()) * 0.7f).coerceIn(0f, 1f)
                        drawCircle(
                            COLOURS[winner].copy(alpha = a),
                            cell * 0.055f,
                            Offset(x, y0 - rise)
                        )
                    }
                }
            }

            // A pawn still in its yard is drawn at the sheet's yard size and sits a little lower
            // on its socket than a pawn on the route does on its cell.
            val inYard = HashSet<String>()
            // Pawns, back to front so a shared cell reads as a stack.
            val allTokens = ArrayList<Tok>()
            // Only the seats that are actually in the match. Drawing four pawns in an empty
            // colour put ghosts in the yards of a two or three player game.
            for (seat in state.tokens.indices) {
                val positions = state.tokens.getOrNull(seat) ?: continue
                positions.forEachIndexed { idx, pos ->
                    val cp = LudoLogic.cellFor(seat, pos, idx) ?: return@forEachIndexed
                    val to = if (pos == LudoLogic.BASE) 0 else pos + roll
                    if (pos == LudoLogic.BASE) inYard.add("$seat-$idx")
                    allTokens.add(Tok(seat, idx, cp, false, LudoLogic.cellFor(seat, to, idx)))
                }
            }
            val byCell = LinkedHashMap<String, MutableList<Tok>>()
            allTokens.forEach { tk ->
                byCell.getOrPut("${tk.cell.first},${tk.cell.second}") { ArrayList() }.add(tk)
            }
            byCell.values.forEach { list ->
                val n = list.size
                list.forEachIndexed { j, tk ->
                    val depth = (n - 1 - j).toFloat()
                    val base = centreOf(tk.cell)
                    var spot = Offset(base.x + depth * cell * 0.14f, base.y - depth * cell * 0.14f)
                    val scale = if (n == 1) 1f else 1f - depth * 0.16f
                    // A pawn in flight is drawn between the two cells, on a small arc.
                    val key = tk.seat.toString() + "-" + tk.index
                    val hop = hops[key]
                    if (hop != null && hop.cells.size >= 2) {
                        if (frame >= 0) Unit
                        // Walk the path one cell at a time, the same beat per cell.
                        // A captured pawn is held for 270 ms while the rings go out, and only
                        // then walks back to its yard.
                        val hold = if (hop.kind == 1) 270L else 0L
                        val elapsed = (System.currentTimeMillis() - hop.start - hold).coerceAtLeast(0L)
                        val legs = hop.cells.size - 1
                        // A captured pawn gets a slower beat than a move, so the eye can follow
                        // it back into its yard instead of seeing it blink there.
                        val step = when (hop.kind) {
                            1 -> captureMs.toFloat()
                            3 -> yardExitMs.toFloat()
                            else -> perCellMs.toFloat()
                        }
                        val legF = (elapsed / step).coerceIn(0f, legs.toFloat())
                        val leg = legF.toInt().coerceAtMost(legs - 1)
                        val q = (legF - leg).coerceIn(0f, 1f)
                        val a = centreOf(hop.cells[leg])
                        val b = centreOf(hop.cells[leg + 1])
                        val lift = sin(q * PI.toFloat()) * cell * 0.42f
                        spot = Offset(a.x + (b.x - a.x) * q, a.y + (b.y - a.y) * q - lift)
                        if (q < 1f) {
                            // the cell it left, fading
                            drawCircle(COLOURS[tk.seat].a(0.16f * (1f - q)), cell * 0.44f, a)
                        }
                    }
                    // The capture rings: the mover's colour out to 0.42 of a cell and a white one
                    // to 0.30, while the victim is held.
                    if (hop != null && hop.kind == 1) {
                        val held = System.currentTimeMillis() - hop.start
                        if (held in 0L..270L) {
                            val u = (held / 270f).coerceIn(0f, 1f)
                            val at = centreOf(hop.from)
                            drawCircle(
                                color = COLOURS[tk.seat].copy(alpha = 0.45f * (1f - u)),
                                radius = cell * (0.08f + 0.34f * u),
                                center = at,
                                style = Stroke(width = cell * 0.07f)
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.40f * (1f - u)),
                                radius = cell * (0.06f + 0.24f * u),
                                center = at,
                                style = Stroke(width = cell * 0.05f)
                            )
                        }
                    }
                    // The landing flash: the cell it landed on lights in the mover's colour and
                    // fades over 220 ms, drawn under the pawn.
                    if (hop != null && hop.cells.size >= 2) {
                        val legMs = when (hop.kind) {
                            1 -> captureMs
                            3 -> yardExitMs
                            else -> perCellMs
                        }
                        val since = System.currentTimeMillis() - hop.start - legMs * (hop.cells.size - 1)
                        if (since in 0L..220L) {
                            val f = 1f - since / 220f
                            val c0 = centreOf(hop.to)
                            drawRoundRect(
                                color = COLOURS[tk.seat].copy(alpha = 0.55f * f),
                                topLeft = Offset(c0.x - cell * 0.45f, c0.y - cell * 0.45f),
                                size = Size(cell * 0.9f, cell * 0.9f),
                                cornerRadius = CornerRadius(cell * 0.30f)
                            )
                        }
                    }
                    // Each home column cell flashes as the pawn passes it, so the walk into the
                    // column is visible cell by cell.
                    if (hop != null && hop.kind != 1) {
                        val run = LudoArt.homeRun(tk.seat)
                        val now = System.currentTimeMillis()
                        hop.cells.forEachIndexed { j, c ->
                            if (j == 0 || !run.contains(c)) return@forEachIndexed
                            val passAt = hop.start + perCellMs * j
                            val since = now - passAt
                            if (since in 0L..220L) {
                                val f = 1f - since / 220f
                                val v = centreOf(c)
                                drawRoundRect(
                                    color = Color(0xFFFFD54A).copy(alpha = 0.50f * f),
                                    topLeft = Offset(v.x - cell * 0.45f, v.y - cell * 0.45f),
                                    size = Size(cell * 0.9f, cell * 0.9f),
                                    cornerRadius = CornerRadius(cell * 0.30f)
                                )
                            }
                        }
                    }
                    val popAge = ((System.currentTimeMillis() - dotAt) / 280f).coerceIn(0f, 1f)
                    val back = 1f + 2.9f * (popAge - 1f) * (popAge - 1f) * (popAge - 1f) +
                        1.9f * (popAge - 1f) * (popAge - 1f)
                    val dot = back.coerceAtLeast(0f) * (0.88f + 0.12f * kotlin.math.sin(breathe * 2f * Math.PI.toFloat()))
                    val yard = inYard.contains(tk.seat.toString() + "-" + tk.index)
                    val pawnH = cell * (if (yard) 0.7328f else 0.7845f)   // 17.0 / 18.2 dp
                    val lift = cell * (if (yard) 0.0647f else 0.0698f)    // base at +8.3 / +8.9
                    pawn(Offset(spot.x, spot.y + lift), pawnH, COLOURS[tk.seat], scale, tk.legal, dot)
                    if (hop != null && hop.kind != 0) {
                        val total = ((hop.cells.size - 1) * when (hop.kind) {
                            1 -> captureMs
                            3 -> yardExitMs
                            else -> perCellMs
                        } + if (hop.kind == 1) 270L else 0L).coerceAtLeast(1L)
                        val q = ((System.currentTimeMillis() - hop.start).toFloat() / total).coerceIn(0f, 1f)
                        val at = centreOf(hop.to)
                        val r = cell * (0.45f + 0.5f * q)
                        val c = if (hop.kind == 2) Color(0xFFFFD54A) else COLOURS[tk.seat]
                        drawCircle(c.a(0.75f * (1f - q)), r, at, style = Stroke(width = cell * 0.07f))
                    }
                }
            }

            // The frame on top, so nothing bleeds over the edge: one bevel tone, then the hairline.
            drawRoundRect(
                color = Color(0xFF241B33),
                topLeft = Offset(0f, 0f),
                size = Size(size.width, size.height),
                cornerRadius = CornerRadius(cell * 0.5f),
                style = Stroke(width = line * 3.2f)
            )
            drawRoundRect(
                color = Color.White.a(0.16f),
                topLeft = Offset(0f, 0f),
                size = Size(size.width, size.height),
                cornerRadius = CornerRadius(cell * 0.5f),
                style = Stroke(width = line * 1.6f)
            )
        }
    }

    /**
     * The four identity headers, one per yard corner. Each is a single row of cells at the
     * outer edge of its yard, where the board has nothing else to draw, so the playing square
     * keeps its size and its cell size.
     *
     * Nothing here animates and nothing decodes: the avatar and the banner come from
     * Photo.bitmap, which decodes each distinct image once and keeps it, and the turn is a
     * plain colour and border change, so passing the turn costs one recomposition.
     */
    @Composable
    private fun YardHeads(
        state: LudoLogic.State,
        players: List<Player>,
        looks: Map<String, Profile>,
        mySeat: Int
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val cell = maxWidth / 15f
            val rot = rotFor(mySeat)
            players.take(4).forEachIndexed { seat, p ->
                // The header sits in the corner its own yard was drawn in, so it turns with
                // the board while its text stays upright.
                val ox = if (seat == 1 || seat == 2) 9 else 0
                val oy = if (seat == 2 || seat == 3) 9 else 0
                // The yard is a six-cell block and it turns as a block, so its own turned top
                // left is the smallest of its four turned corners. The old arithmetic added a
                // turned offset to the seat's origin as well, which counted the turn twice:
                // with the board turned to seat 2, two of the four headers computed to x = 18
                // cells, off the board, and in practice all four landed in the bottom row of
                // the board instead of on their own yards.
                val block = listOf(ox to oy, ox + 5 to oy, ox to oy + 5, ox + 5 to oy + 5)
                    .map { turned(it, rot) }
                val left = block.minOf { it.first }.toFloat()
                val top = block.minOf { it.second }.toFloat()
                val look = looks[p.uid]
                val turn = !LudoLogic.over(state) && state.turn == seat
                val colour = COLOURS[seat.coerceIn(0, 3)]
                // The header sits in the free row between the yard's two pairs of sockets
                // (sockets are rows 1 and 4 of the six cell block), so a stacked picture and
                // name never covers a pawn waiting in the yard.
                Column(
                    Modifier
                        .offset(x = cell * (left + 0.17f), y = cell * (top + 2.06f))
                        .size(width = cell * 5.66f, height = cell * 1.46f)
                        .clip(RoundedCornerShape(cell * 0.34f))
                        .background(if (turn) colour.a(0.30f) else Color(0xFF0B0912).a(0.55f))
                        .border(
                            width = if (turn) cell * 0.055f else cell * 0.022f,
                            color = if (turn) colour else colour.a(0.42f),
                            shape = RoundedCornerShape(cell * 0.34f)
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.height(cell * 0.07f))
                    // The picture inside its own frame, straight from the profile record:
                    // PlayerAvatar draws the frame art and the photo when there is one, and
                    // NameAvatar gives the first letter when the seat has no picture at all.
                    if (look != null) {
                        PlayerAvatar(look, cell * 0.72f)
                    } else {
                        NameAvatar(p.name, cell * 0.72f)
                    }
                    Text(
                        p.name,
                        color = if (turn) Ink else Muted,
                        fontSize = (cell.value * 0.40f).sp,
                        fontWeight = if (turn) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    // A thin band of the player's own banner along the bottom edge.
                    if (look != null && look.bannerPhoto.isNotBlank()) {
                        val bmp = remember(look.bannerPhoto) { com.hero3mk.playzo.Photo.bitmap(look.bannerPhoto) }
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth().height(cell * 0.16f)
                            )
                        } else {
                            Band(look.banner, cell, colour)
                        }
                    } else {
                        Band(look?.banner ?: 0, cell, colour)
                    }
                }
            }
        }
    }


    /**
     * The seat's avatar as the handoff draws it: a dark disc with the corner colour as its ring
     * and the player's glyph inside. It takes the corner colour, never a violet or gold disc.
     */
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

    /**
     * One seat-card pip: a pawn still in the yard is a small pawn, and a pawn on the board is a
     * ring. Both are the corner colour, so a pip never introduces a fifth colour.
     */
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

    /**
     * A seat as the handoff draws it: a dark card with the player's colour on its rim, the
     * picture in its frame, the name and the seat tag, four pips for the four pawns, and a TURN
     * chip on the seat to play. It sits in the chrome above and below the board, not on the board.
     */
    @Composable
    private fun SeatCard(
        p: Player?,
        seat: Int,
        look: Profile?,
        lit: Boolean,
        tokens: List<Int>?,
        ar: Boolean
    ) {
        val colour = COLOURS[seat.coerceIn(0, 3)]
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

    /**
     * The result card, at the handoff's proportions: 0.89 of the width, the handoff's radius and
     * violet rim, GAME OVER above the headline, the four places with their colour disc, name and
     * score, and one call to action.
     */
    @Composable
    private fun ConceptResult(
        places: List<Int>,
        names: List<String>,
        scores: List<Int>,
        mySeat: Int,
        ar: Boolean,
        canRematch: Boolean,
        onRematch: () -> Unit,
        onExit: () -> Unit
    ) {
        val iWon = places.firstOrNull() == mySeat
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(
                Modifier
                    .fillMaxWidth(0.89f)
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFF131126), Color(0xFF0B0918)))
                    )
                    .border(1.2.dp, Color(0xFFA855F7).copy(alpha = 0.43f), RoundedCornerShape(26.dp))
                    .padding(horizontal = 18.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    if (ar) "انتهت اللعبة" else "GAME OVER",
                    color = Muted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.6.sp
                )
                Spacer(Modifier.height(6.dp))
                // The trophy: the glyph alone in the winner's corner colour, at 0.042 of the
                // screen width. No disc behind it.
                val winColour = COLOURS[(places.firstOrNull() ?: 0).coerceIn(0, 3)]
                Text(
                    "★",
                    color = winColour,
                    fontSize = (LocalConfiguration.current.screenWidthDp * 0.042f).sp,
                    fontWeight = FontWeight.Black
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    when {
                        iWon -> if (ar) "كسبت" else "YOU WIN"
                        else -> if (ar) "خلصت" else "GAME OVER"
                    },
                    color = Ink,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    if (ar) "الأربع قطع وصلوا البيت" else "All four pawns home",
                    color = Muted,
                    fontSize = 11.sp
                )
                Spacer(Modifier.height(14.dp))
                places.forEachIndexed { i, seat ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${i + 1}",
                            color = Muted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(18.dp)
                        )
                        Box(
                            Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(50))
                                .background(COLOURS[seat.coerceIn(0, 3)])
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            names.getOrNull(seat) ?: (if (ar) "لاعب" else "Player"),
                            color = if (seat == mySeat) Ink else Ink.copy(alpha = 0.88f),
                            fontSize = 13.sp,
                            fontWeight = if (seat == mySeat) FontWeight.Black else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            (scores.getOrNull(seat) ?: 0).toString() +
                                (if (ar) " نقطة" else " pts"),
                            color = Muted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                if (canRematch) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF9B5CF8), Color(0xFF8547F0), Color(0xFF6D34DF))
                                )
                            )
                            .clickable { onRematch() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (ar) "العب تاني" else "PLAY AGAIN",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
                TextButton(onClick = onExit) {
                    Text(if (ar) "خروج" else "Exit", color = Muted, fontSize = 12.sp)
                }
            }
        }
    }

    @Composable
    private fun Band(index: Int, cell: androidx.compose.ui.unit.Dp, colour: Color) {
        Box(Modifier.fillMaxWidth().height(cell * 0.16f)) {
            BannerArt(index, Modifier.fillMaxSize())
        }
    }

    /**
     * The die is a die, not a panel. It reads as a small object under the board, and the room
     * that frees goes back to the board. The face is half what it was; the touch box is smaller
     * too but stays a comfortable thumb target, and the throw scales with the face so a small
     * die does not tumble like a big one.
     */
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
     * The handoff's die: three planes, not a rounded square. A 33 dp front face with a depth of
     * 0.36 of it, a lighter top plane and a darker side plane, pips on the front only, and a
     * contact shadow underneath. It turns once, 360 degrees about its own centre, over 400 ms
     * with no travel and no scale change, and the face settles before the turn stops.
     *
     * The faces it steps through are decoration: the value that moves a pawn is the room's, read
     * through LudoLogic.dieValue.
     */
    @Composable
    private fun Die(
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

    @Composable
    override fun Screen(t: Txt, vm: AppViewModel, room: Room, myUid: String?) {
        val ar = t.isAr
        val players = room.ordered().take(4)
        val looks by vm.looks.collectAsState()
        val n = players.size.coerceAtLeast(1)
        val mySeat = players.indexOfFirst { it.uid == myUid }
        val logs = players.map { LudoLogic.decode(room.log(it.uid, "ludo"), players.indexOf(it)) }
        val state = LudoLogic.replay(n, LudoLogic.merge(logs))
        val myTurn = !LudoLogic.over(state) && state.turn == mySeat
        // The board celebrates first and the card takes over at 4640 ms, the handoff's beat.
        var showResult by remember { mutableStateOf(false) }
        LaunchedEffect(state.places.size) {
            if (!LudoLogic.over(state)) {
                showResult = false
                return@LaunchedEffect
            }
            delay(4640)
            showResult = true
        }
        val all = (0 until n).associateWith { state.tokens[it] }
        // The die comes from the room's own node, never from the rolling player's seat.
        val shownRoll = LudoLogic.dieValue(state, room.dieSeat, room.dieV, room.dieN)
        val myRoll = if (myTurn) shownRoll else 0
        // A third six has no move at all: the engine cancels it, so the board shows nothing to
        // pick and the pass below ends the turn.
        val legal = if (myTurn && myRoll in 1..6 && !LudoLogic.thirdSix(state, myRoll)) {
            LudoLogic.legalFor(mySeat, myRoll, all)
        } else {
            emptyList()
        }
        var tumbling by remember { mutableStateOf(false) }
        var face by remember { mutableStateOf(0) }
        // One move per roll: the write takes a round trip, and a second tap inside that window
        // used to write a second move with the same roll.
        var submitting by remember { mutableStateOf(false) }
        LaunchedEffect(state.moves, state.turn, myRoll) {
            // Cleared when the board moves on, and cleared anyway after a couple of seconds so a
            // write that never lands cannot lock the board.
            submitting = false
            delay(2500)
            submitting = false
        }

        // The host closes the match the moment a seat wins, so the result reaches the room's
        // result phase and is written into match history and statistics like every other game.
        LaunchedEffect(state.places.size) {
            if (LudoLogic.over(state)) Sound.win()
            if (LudoLogic.over(state) && room.host == myUid) vm.setMeta("phase", "result")
        }

        // The die tumbles for as long as its throw lasts, then the value it landed on stays.
        // The faces change with the throw, so a small die settles crisply instead of flickering
        // after it has already stopped.
        LaunchedEffect(tumbling) {
            if (!tumbling) return@LaunchedEffect
            val start = System.currentTimeMillis()
            var gap = 40L
            while (System.currentTimeMillis() - start < LudoDie.throwMs.toLong()) {
                face = Dice.roll()
                delay(gap)
                gap = (gap * 1.25).toLong().coerceAtMost(90L)
            }
            tumbling = false
        }

        fun stamp(): Long {
            // The move order is the log's own clock, not the phone's. If this phone's clock is
            // behind the host's, a move stamped from the wall clock alone would sort before the
            // move it answers, and the replay would drop it: the pawn would not move and the
            // player would call the board dead. So the stamp is always past the whole log.
            // It is a Long on purpose: epoch milliseconds do not fit in an Int, and truncating
            // them wrapped the stamp to a negative number, which reorders every move after it.
            val top = logs.flatten().maxOfOrNull { it.at } ?: 0L
            return maxOf(System.currentTimeMillis(), top + 1L)
        }

        fun rollNow() {
            if (!myTurn || myRoll != 0 || tumbling) return
            val v = Dice.roll()
            tumbling = true
            Sound.dice()
            // The room holds the roll, not my own seat, and the write is a transaction so a
            // second tap in the same turn cannot replace the number the board will use.
            vm.rollDie(mySeat, v, state.moves) { err ->
                // A refused write is not the player's problem: the board keeps its state and
                // the die well stays tappable, so the next tap rolls again.
                if (err != null) tumbling = false
            }
        }

        fun play(token: Int) {
            if (!myTurn || myRoll !in 1..6 || tumbling || submitting) {

                return
            }
            submitting = true
            val mine = logs.getOrNull(mySeat) ?: emptyList()
            val mv = LudoLogic.Move(mySeat, myRoll, token, stamp())
            vm.setMyLog("ludo", LudoLogic.encode(mine + mv))
            Sound.tap()
        }

        // A forced move plays itself: one legal pawn, no tap. With a real choice the board waits
        // for his finger exactly as before, and AutoPlay makes sure a roll is never played twice.
        val auto = remember { LudoLogic.AutoPlay() }
        LaunchedEffect(myTurn, myRoll, tumbling, submitting, legal.size, state.moves) {
            if (!myTurn || tumbling || submitting || legal.size != 1) return@LaunchedEffect
            val only = auto.due(state, myRoll, all) ?: return@LaunchedEffect
            delay(800)
            play(only)
        }

        // Nothing can move: say why, then pass the turn so the game never stalls.
        LaunchedEffect(myTurn, myRoll, tumbling, legal.size) {
            if (!myTurn || tumbling || myRoll !in 1..6 || legal.isNotEmpty()) return@LaunchedEffect
            delay(1600)
            val mine = logs.getOrNull(mySeat) ?: emptyList()
            vm.setMyLog(
                "ludo",
                LudoLogic.encode(mine + LudoLogic.Move(mySeat, myRoll, LudoLogic.PASS, stamp()))
            )
        }

        GameShell(
            title = if (ar) "لودو" else "Ludo",
            subtitle = when {
                LudoLogic.over(state) -> if (ar) "خلصت" else "Match over"
                myTurn -> if (myRoll in 1..6) {
                    if (legal.isEmpty()) {
                        if (ar) "مفيش قطعة تتحرك بالرقم ده، الدور بيعدي" else "Nothing can move on that, passing your turn"
                    } else ""
                } else ""
                else -> if (ar) "دور ${players.getOrNull(state.turn)?.name ?: ""}" else "${players.getOrNull(state.turn)?.name ?: ""}'s turn"
            },
            onExit = vm::leave,
            accent = COLOURS[mySeat.coerceIn(0, 3)],
            rules = if (ar) info.rulesAr else info.rulesEn
        ) {
            if (showResult) {
                val order = if (state.places.isNotEmpty()) state.places else LudoLogic.ranking(state.tokens)
                ConceptResult(
                    places = order,
                    names = players.map { it.name },
                    scores = order.map { LudoLogic.points(state, it) },
                    mySeat = mySeat,
                    ar = ar,
                    canRematch = room.host == myUid,
                    onRematch = vm::backToLobby,
                    onExit = vm::leave
                )
            } else {
                // Before the first roll: "Your Board", the board already in this player's own
                // layout, so nobody has to work out which colour is theirs once it starts.
                if (state.moves == 0) {
                    val mine = COLOURS[mySeat.coerceIn(0, 3)]
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(mine.a(0.22f))
                                .border(1.5.dp, mine, RoundedCornerShape(50))
                                .padding(horizontal = 22.dp, vertical = 8.dp)
                        ) {
                            Text(
                                if (ar) "بوردتك" else "Your Board",
                                style = Type.hero,
                                color = Ink
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (ar) "انت تحت على الشمال، وكل واحد شايف نفسه مكانك. ارمي الزهر تبدأ."
                        else "You are bottom left, and everyone sees themselves there. Roll to start.",
                        style = Type.caption,
                        color = Muted,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(Modifier.height(10.dp))
                }
                // The seats live in the chrome now, two above the board and two below, the way
                // the handoff lays them out, so the board carries only the board.
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (seat in 0 until 2) {
                        if (seat < n) {
                            Box(Modifier.weight(1f)) {
                                val pl = players.getOrNull(seat)
                                SeatCard(
                                    p = pl,
                                    seat = seat,
                                    look = pl?.let { looks[it.uid] },
                                    lit = !LudoLogic.over(state) && state.turn == seat,
                                    tokens = state.tokens.getOrNull(seat),
                                    ar = ar
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Box(Modifier.fillMaxWidth()) {
                    Board(
                        state = state,
                        players = n,
                        mySeat = mySeat,
                        roll = myRoll,
                        showMoves = !tumbling && myTurn,
                        onToken = { play(it) },
                        onTapReport = {},
                        arText = ar
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Under the board, the card sits under its own yard: seat 3 owns the bottom
                    // left corner and seat 2 the bottom right, so the row runs 3 then 2.
                    for (seat in listOf(3, 2)) {
                        if (seat < n) {
                            Box(Modifier.weight(1f)) {
                                val pl = players.getOrNull(seat)
                                SeatCard(
                                    p = pl,
                                    seat = seat,
                                    look = pl?.let { looks[it.uid] },
                                    lit = !LudoLogic.over(state) && state.turn == seat,
                                    tokens = state.tokens.getOrNull(seat),
                                    ar = ar
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                val canRoll = myTurn && myRoll == 0 && !tumbling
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
                                .clickable(enabled = canRoll) { rollNow() },
                            contentAlignment = Alignment.Center
                        ) {
                            Die(
                                face = if (tumbling) face else shownRoll,
                                enabled = canRoll,
                                tumbling = tumbling,
                                ar = ar
                            ) { rollNow() }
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
                                .clickable(enabled = canRoll) { rollNow() },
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
                                    when {
                                        tumbling -> if (ar) "بيترمي…" else "Rolling…"
                                        LudoLogic.over(state) -> if (ar) "خلصت" else "Match over"
                                        myTurn && LudoLogic.thirdSix(state, myRoll) ->
                                            if (ar) "ستة تالتة" else "Third six"
                                        myTurn && myRoll == 0 -> if (ar) "دورك" else "Your turn"
                                        myTurn -> if (ar) "اختار قطعة" else "Pick a pawn"
                                        else -> if (ar) "استنى دورك" else "Waiting"
                                    },
                                    color = Color.White.copy(alpha = 0.80f),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                if (!myTurn) {
                    WaitLine(if (ar) "استنى دورك" else "Waiting for your turn")
                } else if (state.sixes >= 2) {
                    WaitLine(if (ar) "ستة تالتة هتضيّع الدور" else "A third six loses the turn")
                }
            }
        }
    }

    @Composable
    override fun Solo(t: Txt, onExit: () -> Unit) {
        val ar = t.isAr
        var players by remember { mutableStateOf(2) }
        var log by remember { mutableStateOf(emptyList<LudoLogic.Move>()) }
        var roll by remember { mutableStateOf(0) }
        var tumbling by remember { mutableStateOf(false) }
        var face by remember { mutableStateOf(0) }
        var pending by remember { mutableStateOf(0) }
        // What the last tap on the practice board resolved to, so a screenshot can say why a
        // pawn did or did not move. The same line the room board carries.
        val state = LudoLogic.replay(players, log)
        val all = (0 until players).associateWith { state.tokens[it] }
        // A third six has nothing to play, here as in a room: the engine cancels that roll.
        // Same hand-off as a room: the board celebrates, then the card.
        var showResult by remember { mutableStateOf(false) }
        LaunchedEffect(state.places.size) {
            if (!LudoLogic.over(state)) {
                showResult = false
                return@LaunchedEffect
            }
            delay(4640)
            showResult = true
        }
        val legal = if (roll in 1..6 && !LudoLogic.thirdSix(state, roll)) {
            LudoLogic.legalFor(state.turn, roll, all)
        } else {
            emptyList()
        }

        LaunchedEffect(tumbling) {
            if (!tumbling) return@LaunchedEffect
            val start = System.currentTimeMillis()
            var gap = 52L
            while (System.currentTimeMillis() - start < 460L) {
                face = Dice.roll()
                delay(gap)
                gap = (gap * 1.22).toLong().coerceAtMost(130L)
            }
            roll = pending
            tumbling = false
        }

        fun stamp(): Long = maxOf(System.currentTimeMillis(), (log.lastOrNull()?.at ?: 0L) + 1L)

        /** Apply a move for whoever is to play, used by the phone's own turns. */
        fun commit(token: Int) {
            log = log + LudoLogic.Move(state.turn, roll, token, stamp())
            roll = 0
            Sound.tap()
        }

        /**
         * A tap from the person holding the phone. Only their own seat and only their own
         * turn: without this a tap during the phone's turn was written down as a move for the
         * phone's seat, with the tapped pawn's index, so a piece other than the one tapped
         * moved and the turn landed on the wrong player.
         */
        fun play(token: Int) {
            if (state.turn != 0 || roll !in 1..6 || tumbling) return
            commit(token)
        }

        // A forced move plays itself here too, so practice behaves like a room.
        val auto = remember { LudoLogic.AutoPlay() }
        LaunchedEffect(state.turn, roll, tumbling, legal.size, state.moves) {
            if (state.turn != 0 || tumbling || LudoLogic.over(state) || legal.size != 1) return@LaunchedEffect
            val only = auto.due(state, roll, all) ?: return@LaunchedEffect
            delay(320)
            play(only)
        }

        // Pass automatically when the roll cannot move anything, exactly like online.
        // The phone takes its own turns, so practice can be played alone. It rolls after a
        // beat, then moves with one simple plan: bring a pawn out of the yard, otherwise push
        // the pawn that is furthest along.
        LaunchedEffect(state.turn, roll, tumbling, state.moves) {
            if (state.turn == 0 || tumbling || LudoLogic.over(state)) return@LaunchedEffect
            if (roll == 0) {
                delay(700)
                pending = Dice.roll()
                tumbling = true
                Sound.dice()
            }
        }
        LaunchedEffect(state.turn, roll, tumbling, legal.size, state.moves) {
            if (state.turn == 0 || tumbling || LudoLogic.over(state)) return@LaunchedEffect
            if (roll !in 1..6 || legal.isEmpty()) return@LaunchedEffect
            delay(650)
            val pick = legal.maxByOrNull { t ->
                val at = state.tokens.getOrNull(state.turn)?.getOrNull(t) ?: LudoLogic.BASE
                if (at == LudoLogic.BASE) -2 else at
            }
            if (pick != null) commit(pick)
        }
        LaunchedEffect(roll, tumbling, legal.size) {
            if (roll !in 1..6 || tumbling || legal.isNotEmpty()) return@LaunchedEffect
            delay(1600)
            log = log + LudoLogic.Move(state.turn, roll, LudoLogic.PASS, stamp())
            roll = 0
        }

        GameShell(
            title = if (ar) "لودو" else "Ludo",
            subtitle = when {
                LudoLogic.over(state) -> if (ar) "خلصت" else "Match over"
                roll in 1..6 && LudoLogic.thirdSix(state, roll) ->
                    if (ar) "ستة تالتة، الدور بيعدي" else "Third six, the turn passes"
                roll in 1..6 -> if (legal.isEmpty()) {
                    if (ar) "مفيش قطعة تتحرك، الدور بيعدي" else "Nothing can move, passing"
                } else if (ar) "اختار قطعة" else "Pick a pawn"
                else -> if (ar) "الموبايل بيلعب" else "The phone is playing"
            },
            onExit = onExit,
            accent = COLOURS[state.turn.coerceIn(0, 3)],
            rules = if (ar) info.rulesAr else info.rulesEn
        ) {
            if (showResult) {
                val order = if (state.places.isNotEmpty()) state.places else LudoLogic.ranking(state.tokens)
                ConceptResult(
                    places = order,
                    names = List(players) { i ->
                        if (i == 0) (if (ar) "انت" else "You") else (if (ar) "الموبايل" else "Phone")
                    },
                    scores = order.map { LudoLogic.points(state, it) },
                    mySeat = 0,
                    ar = ar,
                    canRematch = true,
                    onRematch = {
                        log = emptyList()
                        roll = 0
                    },
                    onExit = onExit
                )
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 3, 4).forEach { k ->
                        Box(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (players == k) COLOURS[0].a(0.24f) else CardBg.a(0.45f))
                                .clickable {
                                    players = k
                                    log = emptyList()
                                    roll = 0
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "$k",
                                style = Type.caption,
                                color = if (players == k) Ink else Muted,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (state.moves == 0) {
                    Text(
                        if (ar) "بوردتك · انت تحت على الشمال" else "Your Board · you are bottom left",
                        style = Type.hero,
                        color = Ink,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                }
                // Practice carries the same headers as a room, so the board never looks like a
                // different game: each yard's corner says who is playing it, and the seat to
                // move is lit. The names are made here because there is no room to read them.
                val seats = List(players) { i ->
                    Player(
                        uid = "solo-" + i,
                        name = if (i == 0) (if (ar) "انت" else "You") else (if (ar) "الموبايل" else "Phone"),
                        seat = i
                    )
                }
                Box(Modifier.fillMaxWidth()) {
                    Board(
                        state = state,
                        players = players,
                        mySeat = 0,
                        roll = roll,
                        showMoves = !tumbling && state.turn == 0,
                        onToken = { play(it) },
                        onTapReport = {},
                        arText = ar
                    )
                    YardHeads(state, seats, emptyMap(), 0)
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(LudoDie.touch)
                            .clickable(enabled = state.turn == 0 && roll == 0 && !tumbling) {
                                if (roll == 0 && !tumbling) {
                                    pending = Dice.roll()
                                    tumbling = true
                                    Sound.dice()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Die(
                            face = if (tumbling) face else roll,
                            enabled = state.turn == 0 && roll == 0 && !tumbling,
                            tumbling = tumbling,
                            ar = ar
                        ) {
                            if (roll == 0 && !tumbling) {
                                // The value lands when the tumble ends, so pawns only light up after it.
                                pending = Dice.roll()
                                tumbling = true
                                Sound.dice()
                            }
                        }
                    }
                    Spacer(Modifier.size(14.dp))
                    Text(
                        when {
                            tumbling -> if (ar) "بيترمي…" else "Rolling…"
                            roll == 0 -> if (ar) "اضغط الزهر" else "Tap the die"
                            else -> if (ar) "اختار قطعة" else "Pick a pawn"
                        },
                        style = Type.body,
                        color = Ink,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                }
                WaitLine(
                    if (ar) "لاعبين على نفس الموبايل" else "Pass the phone between players"
                )
            }
        }
    }
}

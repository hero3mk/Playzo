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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.StrokeCap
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
import kotlin.math.pow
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
/**
 * The clock the board's animations read. It is the wall clock in the app, and a test sets it to
 * a fixed timeline so the beats can be rendered frame by frame instead of being waited for.
 */
internal var ludoNow: () -> Long = { System.currentTimeMillis() }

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
    internal fun Board(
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
                        hops[key] = Hop(path, ludoNow(), kind)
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
                val start = ludoNow()
                while (ludoNow() - start < longest + 240L) {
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
            if (overAt == 0L) overAt = ludoNow()
            val start = overAt
            while (ludoNow() - start < 4700L) {
                winTick++
                delay(16)
            }
        }
        val legalNow = if (showMoves && roll in 1..6 && mySeat >= 0) LudoLogic.legalFor(mySeat, roll, all) else emptyList()
        // The marker pops in over 280 ms with a back-out, then breathes on a 1.35 s period: a
        // quiet dot, not a ring, and it never competes with the board.
        var dotAt by remember { mutableStateOf(0L) }
        LaunchedEffect(legalNow.size, state.moves) {
            if (legalNow.isNotEmpty()) dotAt = ludoNow()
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
                .graphicsLayer {
                    // A capture hits the board: it shakes for a quarter of a second and damps out.
                    val cap = hops.values.firstOrNull { it.kind == 1 }
                    if (cap != null) {
                        val since = ludoNow() - cap.start
                        if (since in 0L..280L) {
                            val k = 1f - since / 280f
                            translationX = sin(since * 0.10f) * 13f * k
                            translationY = kotlin.math.cos(since * 0.13f) * 10f * k
                        }
                    }
                }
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
            // Life at rest: a slow sheen crosses the slab on a 5 s loop, so a board with no move
            // in it is never completely dead.
            run {
                val phase = ((ludoNow() % 5000L) / 5000f)
                val x0 = -cell * 5f + phase * cell * 25f
                drawRect(
                    brush = Brush.linearGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.05f), Color.Transparent),
                        start = Offset(x0, 0f),
                        end = Offset(x0 + cell * 4.5f, cell * 9f)
                    ),
                    size = size
                )
            }
            if (overAt > 0L) {
                if (winTick < 0) Unit
                val t = ludoNow() - overAt
                val winner = state.places.firstOrNull() ?: state.turn
                // The board drops back as the win lands so the celebration is the only bright
                // thing on screen, and it comes back up as the rings die away.
                val dim = (t / 240f).coerceIn(0f, 1f) *
                    (1f - ((t - 4000L) / 700f).coerceIn(0f, 1f))
                if (dim > 0f) drawRect(color = Color(0xFF0A0714).copy(alpha = 0.42f * dim), size = size)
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
                    // A third ring, half a beat later, so the waves overlap instead of stacking.
                    if (t >= 700L) {
                        val u2 = ((t - 700L) / 1300f).coerceIn(0f, 1f)
                        val f2 = (1f - u2).coerceAtLeast(0f)
                        val e2 = 1f - (1f - u2) * (1f - u2) * (1f - u2)
                        drawCircle(
                            color = Color.White.copy(alpha = 0.20f * f2),
                            radius = cell * (0.4f + 5.4f * e2),
                            center = centre,
                            style = Stroke(width = cell * 0.09f)
                        )
                    }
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
                    // The marker only ever draws on a pawn that can actually move: this flag was
                    // hard-wired to false, so the legal-move marker has never once been drawn.
                    val canMove = seat == mySeat && idx in legalNow
                    allTokens.add(Tok(seat, idx, cp, canMove, LudoLogic.cellFor(seat, to, idx)))
                }
            }
            val byCell = LinkedHashMap<String, MutableList<Tok>>()
            allTokens.forEach { tk ->
                byCell.getOrPut("${tk.cell.first},${tk.cell.second}") { ArrayList() }.add(tk)
            }
            // The home column lights for the pawn that is in it: every cell it has passed stays
            // lit, and a gold highlight runs up the column on a 1.4 s loop, so the last stretch
            // of the board reads as its own place rather than five more squares.
            run {
                val sweep = ((ludoNow() % 1400L) / 1400f)
                state.tokens.forEachIndexed { seat, list ->
                    if (list.none { it in LudoLogic.COLUMN..LudoLogic.HOME }) return@forEachIndexed
                    val runCells = LudoArt.homeRun(seat)
                    val passed = list.maxOf { if (it >= LudoLogic.HOME) runCells.size else it - LudoLogic.COLUMN + 1 }
                    runCells.forEachIndexed { k, c ->
                        if (k >= passed) return@forEachIndexed
                        val v = centreOf(c)
                        drawRoundRect(
                            color = Color(0xFFFFD54A).copy(alpha = 0.72f + 0.18f * sin(sweep * 2f * PI.toFloat())),
                            topLeft = Offset(v.x - cell * 0.45f, v.y - cell * 0.45f),
                            size = Size(cell * 0.9f, cell * 0.9f),
                            cornerRadius = CornerRadius(cell * 0.30f)
                        )
                    }
                    val head = (sweep * runCells.size).toInt().coerceIn(0, runCells.size - 1)
                    val hv = centreOf(runCells[head])
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color.White.copy(alpha = 0.42f), Color.Transparent),
                            center = hv,
                            radius = cell * 0.60f
                        ),
                        radius = cell * 0.60f,
                        center = hv
                    )
                }
            }
            // A capture is an event: for a quarter of a second the board drops back and shards
            // come off the cell, under the pieces so the pawns stay the top layer.
            hops.values.firstOrNull { it.kind == 1 }?.let { ch ->
                val held = ludoNow() - ch.start
                if (held in 0L..300L) {
                    val u = (held / 300f).coerceIn(0f, 1f)
                    drawRect(color = Color(0xFF0A0714).copy(alpha = 0.55f * (1f - u)), size = size)
                    // and one bright flash on the cell itself, gone in 120 ms
                    val flash = (1f - (held / 120f)).coerceIn(0f, 1f)
                    if (flash > 0f) {
                        val at0 = centreOf(ch.from)
                        drawCircle(
                            color = Color.White.copy(alpha = 0.55f * flash),
                            radius = cell * (0.9f - 0.4f * flash),
                            center = at0
                        )
                    }
                    val at = centreOf(ch.from)
                    repeat(10) { k ->
                        val ang = k * (2f * PI.toFloat() / 10f) + 0.35f
                        val d0 = cell * (0.22f + 0.85f * u)
                        val d1 = d0 + cell * 0.38f * (1f - u)
                        drawLine(
                            color = Color.White.copy(alpha = 0.80f * (1f - u)),
                            start = Offset(at.x + kotlin.math.cos(ang) * d0, at.y + kotlin.math.sin(ang) * d0),
                            end = Offset(at.x + kotlin.math.cos(ang) * d1, at.y + kotlin.math.sin(ang) * d1),
                            strokeWidth = cell * 0.085f
                        )
                    }
                }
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
                        val elapsed = (ludoNow() - hop.start - hold).coerceAtLeast(0L)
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
                        // A real hop: it gathers low, springs, crosses on a smoothstep so it
                        // leaves and arrives slowly, and the arc is taller for a move than for
                        // the short walk out of the yard.
                        val gather = if (q < 0.16f) -sin(q / 0.16f * PI.toFloat()) * cell * 0.06f else 0f
                        val ease = q * q * (3f - 2f * q)
                        // A move hops higher than the short walk out of the yard, so the two
                        // beats read differently even when they pass the same cells.
                        val lift = sin(q * PI.toFloat()) * cell * (if (hop.kind == 3) 0.95f else 0.78f)
                        spot = Offset(a.x + (b.x - a.x) * ease, a.y + (b.y - a.y) * ease - lift + gather)
                        if (q < 1f) {
                            // the cell it left, fading
                            drawCircle(COLOURS[tk.seat].a(0.16f * (1f - q)), cell * 0.44f, a)
                        }
                        // A trail: the pawn drags its colour behind it while it is in the air, so
                        // the eye follows the move instead of finding it already finished.
                        if (lift > cell * 0.04f) {
                            repeat(6) { k ->
                                val back = 0.07f + k * 0.085f
                                val fade = 1f - k / 6f
                                drawCircle(
                                    color = COLOURS[tk.seat].copy(alpha = 0.42f * fade),
                                    radius = cell * (0.24f - k * 0.03f),
                                    center = Offset(
                                        a.x + (spot.x - a.x) * (1f - back),
                                        a.y + (spot.y - a.y) * (1f - back) + k * cell * 0.03f
                                    )
                                )
                            }
                            // dust kicked up where it left the ground
                            repeat(3) { k ->
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.18f * (1f - q)),
                                    radius = cell * (0.10f + k * 0.07f + q * 0.18f),
                                    center = Offset(a.x + (k - 1) * cell * 0.16f, a.y + cell * 0.26f),
                                    style = Stroke(width = cell * 0.03f)
                                )
                            }
                        }
                    }
                    // The capture rings: the mover's colour out to 0.42 of a cell and a white one
                    // to 0.30, while the victim is held.
                    if (hop != null && hop.kind == 1) {
                        val held = ludoNow() - hop.start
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
                        val since = ludoNow() - hop.start - legMs * (hop.cells.size - 1)
                        if (since in 0L..220L) {
                            val f = 1f - since / 220f
                            val c0 = centreOf(hop.to)
                            drawRoundRect(
                                color = COLOURS[tk.seat].copy(alpha = 0.55f * f),
                                topLeft = Offset(c0.x - cell * 0.45f, c0.y - cell * 0.45f),
                                size = Size(cell * 0.9f, cell * 0.9f),
                                cornerRadius = CornerRadius(cell * 0.30f)
                            )
                            // and a ring opening out of the cell it landed on
                            drawCircle(
                                color = COLOURS[tk.seat].copy(alpha = 0.45f * f),
                                radius = cell * (0.30f + 0.30f * (1f - f)),
                                center = c0,
                                style = Stroke(width = cell * 0.06f * f)
                            )
                        }
                    }
                    // Each home column cell flashes as the pawn passes it, so the walk into the
                    // column is visible cell by cell.
                    if (hop != null && hop.kind != 1) {
                        val run = LudoArt.homeRun(tk.seat)
                        val now = ludoNow()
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
                    val popAge = ((ludoNow() - dotAt) / 280f).coerceIn(0f, 1f)
                    val back = 1f + 2.9f * (popAge - 1f) * (popAge - 1f) * (popAge - 1f) +
                        1.9f * (popAge - 1f) * (popAge - 1f)
                    val dot = back.coerceAtLeast(0f) * (0.88f + 0.12f * kotlin.math.sin(breathe * 2f * Math.PI.toFloat()))
                    val yard = inYard.contains(tk.seat.toString() + "-" + tk.index)
                    // Bigger than the handoff's 18.2 dp: on a 24 dp cell the old size read as a
                    // token rather than a piece.
                    val pawnH = cell * (if (yard) 0.84f else 0.90f)
                    val lift = cell * (if (yard) 0.0647f else 0.0698f)    // base at +8.3 / +8.9
                    // A pawn that can move lifts off its cell and hovers, so the marker has
                    // something to be attached to.
                    val bob = if (tk.legal) (0.5f + 0.5f * sin(breathe * 2f * PI.toFloat())) * cell * 0.13f else 0f
                    ludoPawn(Offset(spot.x, spot.y + lift - bob), pawnH, COLOURS[tk.seat], scale, tk.legal, dot)
                    if (tk.legal) {
                        // The marker: a halo opens out from under the pawn on a 900 ms loop, and
                        // eight dashes turn round its base, so the piece that can move is obvious
                        // from across the table instead of being a dot on the cell.
                        val halo = ((ludoNow() - dotAt) % 900L) / 900f
                        val ring = Offset(spot.x, spot.y + cell * 0.26f)
                        drawCircle(
                            color = Color.White.copy(alpha = 0.34f * (1f - halo) * popAge),
                            radius = cell * (0.30f + 0.42f * halo),
                            center = ring,
                            style = Stroke(width = cell * 0.06f)
                        )
                        val turn = ((ludoNow() % 1200L) / 1200f) * 360f
                        repeat(8) { k ->
                            drawArc(
                                color = Color.White.copy(alpha = 0.90f),
                                startAngle = turn + k * 45f,
                                sweepAngle = 20f,
                                useCenter = false,
                                topLeft = Offset(ring.x - cell * 0.42f, ring.y - cell * 0.42f),
                                size = Size(cell * 0.84f, cell * 0.84f),
                                style = Stroke(width = cell * 0.075f, cap = StrokeCap.Round)
                            )
                        }
                    }
                    if (hop != null && hop.kind != 0) {
                        val total = ((hop.cells.size - 1) * when (hop.kind) {
                            1 -> captureMs
                            3 -> yardExitMs
                            else -> perCellMs
                        } + if (hop.kind == 1) 270L else 0L).coerceAtLeast(1L)
                        val q = ((ludoNow() - hop.start).toFloat() / total).coerceIn(0f, 1f)
                        val at = centreOf(hop.to)
                        val r = cell * (0.45f + 0.5f * q)
                        val c = if (hop.kind == 2) Color(0xFFFFD54A) else COLOURS[tk.seat]
                        drawCircle(c.a(0.75f * (1f - q)), r, at, style = Stroke(width = cell * 0.07f))
                    }
                }
            }

            // Confetti: thirty pieces with gravity and rotation, falling through the rings.
            if (overAt > 0L) {
                val wt = ludoNow() - overAt
                if (wt >= 260L) {
                    val u = ((wt - 260L) / 2400f).coerceIn(0f, 1f)
                    val rnd = kotlin.random.Random(11)
                    repeat(44) { k ->
                        val x0 = cell * (0.2f + rnd.nextFloat() * 14.6f)
                        val y0 = -cell * (0.1f + rnd.nextFloat() * 1.2f)
                        val fall = cell * (5f + rnd.nextFloat() * 13f) * u.pow(1.35f)
                        val sway = sin(u * 8f + k) * cell * 0.45f
                        val al = (1f - u * u).coerceIn(0f, 1f)
                        val sz = cell * (0.11f + rnd.nextFloat() * 0.08f)
                        rotate(sin(u * 6f + k) * 44f, Offset(x0 + sway, y0 + fall)) {
                            drawRect(
                                color = COLOURS[k % 4].copy(alpha = 0.92f * al),
                                topLeft = Offset(x0 + sway - sz, y0 + fall - sz * 0.5f),
                                size = Size(sz * 2f, sz)
                            )
                        }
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
            // The win hits the screen: one white flash over everything, gone in a quarter second.
            if (overAt > 0L) {
                val ft = ludoNow() - overAt
                if (ft in 0L..240L) {
                    drawRect(color = Color.White.copy(alpha = 0.55f * (1f - ft / 240f)), size = size)
                }
            }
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

    /**
     * One seat-card pip: a pawn still in the yard is a small pawn, and a pawn on the board is a
     * ring. Both are the corner colour, so a pip never introduces a fifth colour.
     */

    /**
     * A seat as the handoff draws it: a dark card with the player's colour on its rim, the
     * picture in its frame, the name and the seat tag, four pips for the four pawns, and a TURN
     * chip on the seat to play. It sits in the chrome above and below the board, not on the board.
     */

    /**
     * The result card, at the handoff's proportions: 0.89 of the width, the handoff's radius and
     * violet rim, GAME OVER above the headline, the four places with their colour disc, name and
     * score, and one call to action.
     */
    @Composable
    internal fun ConceptResult(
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
        // The card arrives rather than appearing: it rises and settles, the trophy pops a beat
        // later, and the rows come in one after another so the result is read in order.
        val enter = remember { Animatable(0f) }
        LaunchedEffect(places) {
            enter.snapTo(0f)
            enter.animateTo(1f, tween(durationMillis = 620, easing = FastOutSlowInEasing))
        }
        val e = enter.value
        val tp = ((e - 0.38f) / 0.62f).coerceIn(0f, 1f)
        val trophyPop = 1f + 2.2f * (tp - 1f) * (tp - 1f) * (tp - 1f) + 1.6f * (tp - 1f) * (tp - 1f)
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(
                Modifier
                    .fillMaxWidth(0.89f)
                    .graphicsLayer {
                        alpha = e.coerceIn(0f, 1f)
                        val sc = 0.90f + 0.10f * e
                        scaleX = sc
                        scaleY = sc
                        translationY = (1f - e) * 26f
                    }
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
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.graphicsLayer {
                        scaleX = trophyPop
                        scaleY = trophyPop
                    }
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
                    val rowE = ((e - 0.30f - i * 0.10f) / 0.45f).coerceIn(0f, 1f)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                alpha = rowE
                                translationX = (1f - rowE) * 18f
                            }
                            .padding(vertical = 4.dp),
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
                    // A chip and nothing else: the board already shows him his own corner, and a
                    // line of explanation under the chip was more text than he wants on the screen.
                    LudoYourBoardPill(COLOURS[mySeat.coerceIn(0, 3)], ar)
                    Spacer(Modifier.height(4.dp))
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
                                LudoSeatCard(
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
                                LudoSeatCard(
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
                // control beside it. It lives in the chrome file so the screenshot test can draw
                // the same card the game draws.
                LudoBottomCard(
                    face = if (tumbling) face else shownRoll,
                    canRoll = myTurn && myRoll == 0 && !tumbling,
                    tumbling = tumbling,
                    status = when {
                        tumbling -> if (ar) "بيترمي…" else "Rolling…"
                        LudoLogic.over(state) -> if (ar) "خلصت" else "Match over"
                        myTurn && LudoLogic.thirdSix(state, myRoll) -> if (ar) "ستة تالتة" else "Third six"
                        myTurn && myRoll == 0 -> if (ar) "دورك" else "Your turn"
                        myTurn -> if (ar) "اختار قطعة" else "Pick a pawn"
                        else -> if (ar) "استنى دورك" else "Waiting"
                    },
                    ar = ar
                ) { rollNow() }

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
                        LudoDieFace(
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

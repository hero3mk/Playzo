package com.hero3mk.playzo.games.ludo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.hero3mk.playzo.ui.Cyan
import com.hero3mk.playzo.ui.GameResult
import com.hero3mk.playzo.ui.GameShell
import com.hero3mk.playzo.ui.Ink
import com.hero3mk.playzo.ui.Mint
import com.hero3mk.playzo.ui.Muted
import com.hero3mk.playzo.ui.NeonPurple
import com.hero3mk.playzo.ui.PlayerBar
import com.hero3mk.playzo.ui.Rose
import com.hero3mk.playzo.ui.TiltCard
import com.hero3mk.playzo.ui.Type
import com.hero3mk.playzo.ui.WaitLine
import kotlin.random.Random
import androidx.compose.ui.graphics.Path
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.graphics.drawscope.DrawScope

/** Ludo: four tokens each, one die, first player home wins. */
object LudoGame : PlayzoGame {

    override val info = GameInfo(
        id = "ludo",
        nameAr = "لودو",
        nameEn = "Ludo",
        descAr = "٤ قطع، زهر واحد، وأول واحد يوصّل قطعه البيت يكسب. ٦ بيدي دور تاني.",
        descEn = "Four tokens, one die, and the first player home wins. A six rolls again.",
        category = GameCategory.Strategy,
        minPlayers = 2,
        maxPlayers = 4,
        accent = Mint,
        rulesAr = listOf(
            "٦ لازم تخرج بيه قطعة من البيت.",
            "اللي يقف على قطعة خصم يرجّعها بيتها، إلا على الخانات الآمنة.",
            "٦ أو أكل قطعة بيديك دور تاني.",
            "أول واحد يوصّل أربع قطع للنهاية يكسب."
        ),
        rulesEn = listOf(
            "You need a six to bring a token out of your yard.",
            "Landing on an opponent sends it home, except on the safe squares.",
            "A six, or a capture, gives you another roll.",
            "First player to bring all four tokens home wins."
        )
    )

    /** Four player colours that are obviously different from each other, inside his palette. */
    private val COLOURS = listOf(
        Color(0xFFFF5C6C), // red
        Color(0xFFFFC24B), // amber
        Color(0xFF3BD9A0), // green
        Color(0xFF3BA9FF)  // blue
    )

    @Composable
    private fun Board(
        state: LudoLogic.State,
        players: Int,
        mySeat: Int,
        roll: Int,
        onToken: (Int) -> Unit
    ) {
        val legalNow = if (roll in 1..6 && mySeat >= 0) LudoLogic.legal(state.tokens[mySeat], roll) else emptyList()
        Canvas(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(24.dp))
        ) {
            val cell = size.minDimension / 15f
            fun centreOf(c: Pair<Int, Int>) = Offset((c.first + 0.5f) * cell, (c.second + 0.5f) * cell)

            // The board itself: a dark surface with a light frame, so it reads as an object.
            drawRoundRect(
                color = Color(0xFF120E1F),
                topLeft = Offset(0f, 0f),
                size = Size(size.width, size.height),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(cell * 0.8f)
            )

            // Four yards, each with a rounded panel, a coloured border and four sockets.
            for (c in 0 until players.coerceAtMost(4)) {
                val ox = if (c == 0 || c == 3) 0 else 9
                val oy = if (c == 0 || c == 1) 0 else 9
                val corner = androidx.compose.ui.geometry.CornerRadius(cell * 0.7f)
                drawRoundRect(
                    color = COLOURS[c].copy(alpha = 0.16f),
                    topLeft = Offset(ox * cell + 3f, oy * cell + 3f),
                    size = Size(6 * cell - 6f, 6 * cell - 6f),
                    cornerRadius = corner
                )
                drawRoundRect(
                    color = COLOURS[c].copy(alpha = 0.75f),
                    topLeft = Offset(ox * cell + 3f, oy * cell + 3f),
                    size = Size(6 * cell - 6f, 6 * cell - 6f),
                    cornerRadius = corner,
                    style = Stroke(width = 3f)
                )
                LudoLogic.yardCells(c).forEach { socket ->
                    val p = centreOf(socket)
                    drawCircle(Color(0xFF0B0918), cell * 0.62f, p)
                    drawCircle(COLOURS[c].copy(alpha = 0.85f), cell * 0.62f, p, style = Stroke(width = 3f))
                }
            }

            // The shared path: light cells with a thin dark border.
            LudoLogic.TRACK_CELLS.forEachIndexed { i, c ->
                val topLeft = Offset(c.first * cell + 1.5f, c.second * cell + 1.5f)
                val cellSize = Size(cell - 3f, cell - 3f)
                drawRect(color = Color(0xFFEFEAF8), topLeft = topLeft, size = cellSize)
                drawRect(color = Color(0xFF2A2438), topLeft = topLeft, size = cellSize, style = Stroke(width = 2f))
                if (i in LudoLogic.SAFE) {
                    star(centreOf(c), cell * 0.34f, Color(0xFF6C6183))
                }
            }

            // Start cells in each player's colour, with an arrow pointing into the board.
            for (c in 0 until players.coerceAtMost(4)) {
                val cellPos = LudoLogic.TRACK_CELLS[LudoLogic.STARTS[c]]
                drawRect(
                    color = COLOURS[c],
                    topLeft = Offset(cellPos.first * cell + 1.5f, cellPos.second * cell + 1.5f),
                    size = Size(cell - 3f, cell - 3f)
                )
                val mid = centreOf(cellPos)
                val dir = when (c) {
                    0 -> 1f
                    1 -> -1f
                    2 -> -1f
                    else -> 1f
                }
                val tri = Path().apply {
                    if (c == 0 || c == 2) {
                        moveTo(mid.x - cell * 0.18f * dir, mid.y - cell * 0.20f)
                        lineTo(mid.x + cell * 0.22f * dir, mid.y)
                        lineTo(mid.x - cell * 0.18f * dir, mid.y + cell * 0.20f)
                    } else {
                        moveTo(mid.x - cell * 0.20f, mid.y - cell * 0.18f * dir)
                        lineTo(mid.x, mid.y + cell * 0.22f * dir)
                        lineTo(mid.x + cell * 0.20f, mid.y - cell * 0.18f * dir)
                    }
                    close()
                }
                drawPath(tri, Color(0xFF120E1F))
            }

            // Home columns: five cells in the player's colour running in to the centre.
            for (c in 0 until players.coerceAtMost(4)) {
                LudoLogic.HOME_COLUMNS[c].take(5).forEach { hc ->
                    val topLeft = Offset(hc.first * cell + 1.5f, hc.second * cell + 1.5f)
                    drawRect(color = COLOURS[c], topLeft = topLeft, size = Size(cell - 3f, cell - 3f))
                    drawRect(color = Color(0xFF2A2438), topLeft = topLeft, size = Size(cell - 3f, cell - 3f), style = Stroke(width = 2f))
                }
            }

            // The centre: four triangles pointing in, one per player.
            val cx0 = 6 * cell
            val cy0 = 6 * cell
            val cx3 = 9 * cell
            val cy3 = 9 * cell
            drawRect(Color(0xFFEFEAF8), Offset(cx0, cy0), Size(3 * cell, 3 * cell))
            val mid = Offset((cx0 + cx3) / 2f, (cy0 + cy3) / 2f)
            val tris = listOf(
                0 to Path().apply { moveTo(cx0, cy0); lineTo(cx3, cy0); lineTo(mid.x, mid.y); close() },
                1 to Path().apply { moveTo(cx3, cy0); lineTo(cx3, cy3); lineTo(mid.x, mid.y); close() },
                2 to Path().apply { moveTo(cx3, cy3); lineTo(cx0, cy3); lineTo(mid.x, mid.y); close() },
                3 to Path().apply { moveTo(cx0, cy3); lineTo(cx0, cy0); lineTo(mid.x, mid.y); close() }
            )
            tris.forEach { (c, path) ->
                if (c < players) drawPath(path, COLOURS[c].copy(alpha = 0.9f))
            }
            drawRect(Color(0xFF2A2438), Offset(cx0, cy0), Size(3 * cell, 3 * cell), style = Stroke(width = 2f))

            // Tokens, with a dark outline, a highlight, and an offset when they share a cell.
            for (seat in 0 until players.coerceAtMost(4)) {
                val used = HashMap<String, Int>()
                state.tokens[seat].forEachIndexed { idx, pos ->
                    val cellPos = LudoLogic.cellFor(seat, pos, idx) ?: return@forEachIndexed
                    val key = "${cellPos.first},${cellPos.second}"
                    val stack = used.getOrDefault(key, 0)
                    used[key] = stack + 1
                    val base = centreOf(cellPos)
                    val centre = Offset(base.x + stack * cell * 0.16f, base.y - stack * cell * 0.16f)
                    val canTap = seat == mySeat && idx in legalNow
                    val r = cell * 0.34f
                    if (canTap) {
                        drawCircle(Color.White.copy(alpha = 0.30f), r + cell * 0.14f, centre)
                    }
                    drawCircle(Color(0xFF0B0918), r + 2.5f, centre)
                    drawCircle(COLOURS[seat], r, centre)
                    drawCircle(
                        Color.White.copy(alpha = 0.45f),
                        r * 0.32f,
                        Offset(centre.x - r * 0.28f, centre.y - r * 0.30f)
                    )
                }
            }

            // The frame on top, so nothing bleeds over the edge.
            drawRoundRect(
                color = Color.White.copy(alpha = 0.18f),
                topLeft = Offset(0f, 0f),
                size = Size(size.width, size.height),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(cell * 0.8f),
                style = Stroke(width = 2.5f)
            )
        }
    }

    /** A small five point star, used for the safe squares. */
    private fun androidx.compose.ui.graphics.drawscope.DrawScope.star(centre: Offset, radius: Float, colour: Color) {
        val path = Path()
        for (k in 0 until 10) {
            val ang = -Math.PI / 2 + k * Math.PI / 5
            val rr = if (k % 2 == 0) radius else radius * 0.45f
            val x = centre.x + (Math.cos(ang) * rr).toFloat()
            val y = centre.y + (Math.sin(ang) * rr).toFloat()
            if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, colour)
    }

    private fun tokensFor(state: LudoLogic.State, players: Int): Map<Int, List<Int>> =
        (0 until players.coerceAtMost(4)).associateWith { state.tokens[it] }

    @Composable
    private fun DiceRow(
        roll: Int,
        canRoll: Boolean,
        ar: Boolean,
        onRoll: () -> Unit
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            // A real die face: pips, not a number in a box.
            Canvas(
                Modifier
                    .size(66.dp)
                    .clip(RoundedCornerShape(14.dp))
            ) {
                val face = if (roll in 1..6) roll else 0
                drawRoundRect(
                    color = Color(0xFFEFEAF8),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.minDimension * 0.22f)
                )
                drawRoundRect(
                    color = Color(0xFF2A2438),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.minDimension * 0.22f),
                    style = Stroke(width = 2.5f)
                )
                val w = size.width
                val r = w * 0.085f
                val near = w * 0.28f
                val far = w * 0.72f
                val pip = Color(0xFF120E1F)
                val spots = when (face) {
                    1 -> listOf(0.5f to 0.5f)
                    2 -> listOf(0.28f to 0.28f, 0.72f to 0.72f)
                    3 -> listOf(0.28f to 0.28f, 0.5f to 0.5f, 0.72f to 0.72f)
                    4 -> listOf(0.28f to 0.28f, 0.72f to 0.28f, 0.28f to 0.72f, 0.72f to 0.72f)
                    5 -> listOf(0.28f to 0.28f, 0.72f to 0.28f, 0.5f to 0.5f, 0.28f to 0.72f, 0.72f to 0.72f)
                    6 -> listOf(0.28f to 0.28f, 0.72f to 0.28f, 0.28f to 0.5f, 0.72f to 0.5f, 0.28f to 0.72f, 0.72f to 0.72f)
                    else -> emptyList()
                }
                if (spots.isEmpty()) {
                    drawCircle(pip.copy(alpha = 0.35f), r * 0.8f, Offset(w / 2f, w / 2f))
                } else {
                    spots.forEach { (fx, fy) -> drawCircle(pip, r, Offset(w * fx, w * fy)) }
                }
            }
            Spacer(Modifier.size(12.dp))
            TiltCard(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (canRoll) Mint.copy(alpha = 0.26f) else CardBg.copy(alpha = 0.5f)),
                tilt = false,
                onClick = { if (canRoll) onRoll() }
            ) {
                Box(Modifier.fillMaxWidth().padding(vertical = 18.dp), contentAlignment = Alignment.Center) {
                    Text(
                        if (roll in 1..6) (if (ar) "اختار قطعة" else "Pick a token")
                        else (if (ar) "ارمي الزهر" else "Roll the die"),
                        style = Type.body,
                        color = if (canRoll) Ink else Muted,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    @Composable
    override fun Screen(t: Txt, vm: AppViewModel, room: Room, myUid: String?) {
        val ar = t.isAr
        val players = room.ordered().take(4)
        val n = players.size.coerceAtLeast(1)
        val mySeat = players.indexOfFirst { it.uid == myUid }
        val logs = players.map { LudoLogic.decode(it.get("ludo"), players.indexOf(it)) }
        val state = LudoLogic.replay(n, LudoLogic.merge(logs))
        var roll by remember { mutableStateOf(0) }
        val myTurn = state.winner < 0 && state.turn == mySeat

        fun play(token: Int) {
            if (!myTurn || roll !in 1..6) return
            val mine = logs.getOrNull(mySeat) ?: emptyList()
            val next = mine + LudoLogic.Move(mySeat, roll, token, state.moves)
            vm.setMyField("ludo", LudoLogic.encode(next))
            roll = 0
            Sound.tap()
        }

        GameShell(
            title = if (ar) "لودو" else "Ludo",
            subtitle = when {
                state.winner >= 0 -> if (ar) "خلصت" else "Match over"
                myTurn -> if (ar) "دورك" else "Your turn"
                else -> if (ar) "دور ${players.getOrNull(state.turn)?.name ?: ""}" else "${players.getOrNull(state.turn)?.name ?: ""}'s turn"
            },
            onExit = vm::leave,
            accent = Mint,
            rules = if (ar) info.rulesAr else info.rulesEn
        ) {
            PlayerBar(players, myUid, players.getOrNull(state.turn)?.uid)
            Spacer(Modifier.height(12.dp))

            if (state.winner >= 0) {
                val w = players.getOrNull(state.winner)
                GameResult(
                    title = w?.name ?: (if (ar) "خلصت" else "Finished"),
                    detail = if (ar) "وصّل الأربع قطع" else "All four tokens home",
                    accent = Mint,
                    canRematch = room.host == myUid,
                    onRematch = {
                        players.forEach { p -> if (p.uid == myUid) vm.setMyField("ludo", "") }
                        vm.backToLobby()
                    },
                    onExit = vm::leave,
                    ar = ar,
                    style = "tokens"
                )
            } else {
                Board(
                    state = state,
                    players = n,
                    mySeat = if (myTurn) mySeat else -1,
                    roll = roll,
                    onToken = { play(it) }
                )
                Spacer(Modifier.height(12.dp))
                DiceRow(
                    roll = roll,
                    canRoll = myTurn && roll == 0,
                    ar = ar
                ) {
                    roll = Random.nextInt(1, 7)
                    Sound.dice()
                }
                if (!myTurn) {
                    WaitLine(if (ar) "استنى دورك" else "Waiting for your turn")
                } else if (roll in 1..6 && LudoLogic.legal(state.tokens[mySeat], roll).isEmpty()) {
                    WaitLine(if (ar) "مفيش قطعة تتحرك بالرقم ده، ارمي تاني" else "Nothing can move on that, roll again")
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
        val state = LudoLogic.replay(players, log)
        val myTurn = state.winner < 0

        fun play(token: Int) {
            if (roll !in 1..6) return
            val mv = LudoLogic.Move(state.turn, roll, token, state.moves)
            log = log + mv
            roll = 0
            Sound.tap()
        }

        GameShell(
            title = if (ar) "لودو" else "Ludo",
            subtitle = when {
                state.winner >= 0 -> if (ar) "خلصت" else "Match over"
                else -> if (ar) "دور اللاعب ${state.turn + 1}" else "Player ${state.turn + 1}'s turn"
            },
            onExit = onExit,
            accent = Mint,
            rules = if (ar) info.rulesAr else info.rulesEn
        ) {
            if (state.winner >= 0) {
                GameResult(
                    title = if (ar) "اللاعب ${state.winner + 1} كسب" else "Player ${state.winner + 1} wins",
                    detail = if (ar) "وصّل الأربع قطع" else "All four tokens home",
                    accent = Mint,
                    canRematch = true,
                    onRematch = {
                        log = emptyList()
                        roll = 0
                    },
                    onExit = onExit,
                    ar = ar,
                    style = "tokens"
                )
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 3, 4).forEach { k ->
                        Box(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (players == k) Mint.copy(alpha = 0.22f) else CardBg.copy(alpha = 0.45f))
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
                Board(
                    state = state,
                    players = players,
                    mySeat = state.turn,
                    roll = roll,
                    onToken = { play(it) }
                )
                Spacer(Modifier.height(12.dp))
                DiceRow(roll = roll, canRoll = roll == 0, ar = ar) {
                    roll = Random.nextInt(1, 7)
                    Sound.dice()
                }
                WaitLine(
                    if (ar) "لاعبين على نفس الموبايل" else "Pass the phone between players"
                )
            }
        }
    }
}

package com.hero3mk.playzo.games.c4

import com.hero3mk.playzo.ui.a

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import com.hero3mk.playzo.AppViewModel
import com.hero3mk.playzo.Player
import com.hero3mk.playzo.Room
import com.hero3mk.playzo.Txt
import com.hero3mk.playzo.games.GameCategory
import com.hero3mk.playzo.games.GameInfo
import com.hero3mk.playzo.games.PlayzoGame
import com.hero3mk.playzo.ui.Cyan
import com.hero3mk.playzo.ui.GameResult
import com.hero3mk.playzo.ui.GameShell
import com.hero3mk.playzo.ui.GlassCard
import com.hero3mk.playzo.ui.Mint
import com.hero3mk.playzo.ui.Muted
import com.hero3mk.playzo.ui.NeonPurple
import com.hero3mk.playzo.ui.PlayerBar
import com.hero3mk.playzo.ui.TiltCard
import com.hero3mk.playzo.ui.Type
import com.hero3mk.playzo.ui.WaitLine
import kotlinx.coroutines.delay

/** Connect Four: drop a disc, four in a row wins. Online or against the phone. */
object ConnectFourGame : PlayzoGame {

    override val info = GameInfo(
        id = "c4",
        nameAr = "أربعة في صف",
        nameEn = "Connect Four",
        descAr = "اضغط عمود ونزّل قرصك. أول واحد يعمل أربعة في صف بيكسب.",
        descEn = "Tap a column to drop your disc. First to line up four wins.",
        category = GameCategory.Classic,
        minPlayers = 2,
        maxPlayers = 2,
        accent = NeonPurple,
        rulesAr = listOf("اختار عمود، القرص بينزل لآخر خانة فاضية فيه.", "أول واحد يوصّل ٤ أقراص في صف أو عمود أو قطر يكسب.", "لو اتملت اللوحة ومحدش كسب، تعادل."),
        rulesEn = listOf("Pick a column and your disc drops to the lowest free slot.", "First to line up four in any direction wins.", "If the board fills with no line, it is a draw.")
    )

    private fun moves(p: Player?): List<Int> =
        p?.get("mv")?.split(",")?.mapNotNull { it.trim().toIntOrNull() } ?: emptyList()

    @Composable
    override fun Screen(t: Txt, vm: AppViewModel, room: Room, myUid: String?) {
        val ar = t.isAr
        val p0 = room.playerBySeat(0)
        val p1 = room.playerBySeat(1)
        val mine = room.player(myUid)
        val board = ConnectFourLogic.board(ConnectFourLogic.sequence(moves(p0), moves(p1)))
        val won = ConnectFourLogic.winner(board)
        val full = ConnectFourLogic.full(board)
        val turn = ConnectFourLogic.turn(moves(p0).size, moves(p1).size)
        val myMark = if (mine?.seat == 0) 1 else 2
        val myTurn = room.phase == "play" && won == 0 && !full && turn == myMark
        val isHost = room.host == myUid
        val over = won != 0 || full

        LaunchedEffect(won, full, room.phase) {
            if (over && room.phase == "play" && isHost) {
                vm.setMeta("winner", if (won == 0) "draw" else if (won == 1) p0?.uid ?: "draw" else p1?.uid ?: "draw")
                vm.setMeta("phase", "result")
            }
        }

        GameShell(
            title = if (ar) "أربعة في صف" else "Connect Four",
            subtitle = when {
                room.phase == "result" -> if (ar) "خلصت" else "Match over"
                myTurn -> if (ar) "دورك" else "Your turn"
                else -> if (ar) "استنى التاني" else "Waiting for the other player"
            },
            onExit = vm::leave,
            accent = info.accent,
            rules = if (ar) info.rulesAr else info.rulesEn
        ) {
            PlayerBar(room.ordered(), myUid, if (turn == 1) p0?.uid else p1?.uid)
            Spacer(Modifier.height(14.dp))
            if (room.phase == "result") {
                val title = when {
                    won == 0 -> if (ar) "تعادل" else "Draw"
                    won == 1 -> p0?.name ?: "?"
                    else -> p1?.name ?: "?"
                }
                GameResult(
                    title = title,
                    detail = if (won == myMark) (if (ar) "إنت كسبت" else "You win")
                    else if (won == 0) (if (ar) "الطبق مليان" else "Board is full")
                    else (if (ar) "الجولة الجاية" else "Next round is yours"),
                    accent = if (won == myMark) Mint else Cyan,
                    canRematch = isHost,
                    onRematch = vm::backToLobby,
                    onExit = vm::leave,
            ar = ar,
            style = "discs"
        )
            } else {
                C4Board(board, myTurn) { col ->
                    if (myTurn && ConnectFourLogic.canPlay(board, col)) {
                        vm.setMyField("mv", (moves(mine) + col).joinToString(","))
                    }
                }
                if (!myTurn) WaitLine(if (ar) "مش دورك لسه" else "It is not your turn yet")
            }
        }
    }

    @Composable
    override fun Solo(t: Txt, onExit: () -> Unit) {
        val ar = t.isAr
        var board by remember { mutableStateOf(ConnectFourLogic.empty()) }
        var thinking by remember { mutableStateOf(false) }
        var round by remember { mutableStateOf(0) }
        var wins by remember { mutableStateOf(0) }
        var losses by remember { mutableStateOf(0) }
        val won = ConnectFourLogic.winner(board)
        val full = ConnectFourLogic.full(board)

        LaunchedEffect(round, won, full) {
            if (won == 1) wins += 1
            if (won == 2) losses += 1
        }

        LaunchedEffect(thinking) {
            if (thinking) {
                delay(360)
                val col = ConnectFourLogic.aiMove(board, 2, 1)
                if (col >= 0) {
                    val copy = Array(ConnectFourLogic.ROWS) { board[it].copyOf() }
                    ConnectFourLogic.drop(copy, col, 2)
                    board = copy
                }
                thinking = false
            }
        }

        GameShell(
            title = if (ar) "أربعة في صف" else "Connect Four",
            subtitle = if (ar) "ضد التليفون · إنت الأول" else "Against the phone · you start",
            onExit = onExit,
            accent = info.accent,
            rules = if (ar) info.rulesAr else info.rulesEn
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassCard(Modifier.weight(1f)) {
                    Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$wins", style = Type.number, color = Mint)
                        Text(if (ar) "فوز" else "wins", style = Type.caption, color = Muted)
                    }
                }
                GlassCard(Modifier.weight(1f)) {
                    Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$losses", style = Type.number, color = NeonPurple)
                        Text(if (ar) "خسارة" else "losses", style = Type.caption, color = Muted)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            if (won != 0 || full) {
                GameResult(
                    title = when {
                        won == 1 -> if (ar) "كسبت" else "You win"
                        won == 2 -> if (ar) "خسرت" else "You lost"
                        else -> if (ar) "تعادل" else "Draw"
                    },
                    detail = if (ar) "جولة تانية؟" else "Another round?",
                    accent = if (won == 1) Mint else Cyan,
                    canRematch = true,
                    onRematch = {
                        board = ConnectFourLogic.empty()
                        thinking = false
                        round += 1
                    },
                    onExit = onExit,
            ar = ar,
            style = "discs"
        )
            } else {
                C4Board(board, !thinking) { col ->
                    if (ConnectFourLogic.canPlay(board, col)) {
                        val copy = Array(ConnectFourLogic.ROWS) { board[it].copyOf() }
                        ConnectFourLogic.drop(copy, col, 1)
                        board = copy
                        if (ConnectFourLogic.winner(copy) == 0 && !ConnectFourLogic.full(copy)) thinking = true
                    }
                }
            }
        }
    }
}

@Composable
private fun C4Board(board: Array<IntArray>, enabled: Boolean, onColumn: (Int) -> Unit) {
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (c in 0 until ConnectFourLogic.COLS) {
                    Box(Modifier.weight(1f)) {
                        TiltCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Cyan.a(if (enabled) 0.18f else 0.06f)),
                            onClick = { onColumn(c) },
                            tilt = false,
                            scaleTo = 0.9f
                        ) {
                            Text(
                                "▼",
                                style = Type.caption,
                                color = if (enabled) Cyan else Muted,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Canvas(Modifier.fillMaxWidth().aspectRatio(ConnectFourLogic.COLS / ConnectFourLogic.ROWS.toFloat())) {
                val cell = size.width / ConnectFourLogic.COLS
                val r = cell * 0.40f
                for (row in 0 until ConnectFourLogic.ROWS) {
                    for (col in 0 until ConnectFourLogic.COLS) {
                        val cx = col * cell + cell / 2f
                        val cy = size.height - (row * cell + cell / 2f)
                        drawCircle(
                            color = when (board[row][col]) {
                                1 -> Cyan
                                2 -> NeonPurple
                                else -> androidx.compose.ui.graphics.Color(0x33000000)
                            },
                            radius = r,
                            center = Offset(cx, cy)
                        )
                    }
                }
            }
        }
    }
}

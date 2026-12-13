package com.hero3mk.playzo.games.ttt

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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.hero3mk.playzo.ui.Ink
import com.hero3mk.playzo.ui.Mint
import com.hero3mk.playzo.ui.Muted
import com.hero3mk.playzo.ui.NeonPurple
import com.hero3mk.playzo.ui.PlayerBar
import com.hero3mk.playzo.ui.Purple
import com.hero3mk.playzo.ui.TiltCard
import com.hero3mk.playzo.ui.Type
import com.hero3mk.playzo.ui.WaitLine
import kotlinx.coroutines.delay

/** Tic Tac Toe: online in a room, or practice against the phone. */
object TicTacToeGame : PlayzoGame {

    override val info = GameInfo(
        id = "ttt",
        nameAr = "إكس أو",
        nameEn = "Tic Tac Toe",
        descAr = "٣ في صف واحد. أول لاعب X. اضغط مربع فاضي في دورك.",
        descEn = "Three in a row. The first player is X. Tap an empty square on your turn.",
        category = GameCategory.Classic,
        minPlayers = 2,
        maxPlayers = 2,
        accent = Cyan,
        rulesAr = listOf("الدور بالتبادل، إنت X والتاني O.", "أول واحد يكمّل ٣ في صف أو عمود أو قطر يكسب.", "لو اتملت التسع خانات ومحدش كسب، تعادل."),
        rulesEn = listOf("Turns alternate, you are X and they are O.", "First to fill three in a row, column or diagonal wins.", "If the board fills with no line, it is a draw.")
    )

    private fun moves(p: Player?): List<Int> =
        p?.get("mv")?.split(",")?.mapNotNull { it.trim().toIntOrNull() } ?: emptyList()

    @Composable
    override fun Screen(t: Txt, vm: AppViewModel, room: Room, myUid: String?) {
        val ar = t.isAr
        val p0 = room.playerBySeat(0)
        val p1 = room.playerBySeat(1)
        val mine = room.player(myUid)
        val board = TicTacToeLogic.board(TicTacToeLogic.sequence(moves(p0), moves(p1)))
        val result = TicTacToeLogic.winner(board)
        val turn = TicTacToeLogic.turn(moves(p0).size, moves(p1).size)
        val myMark = if (mine?.seat == 0) 1 else 2
        val myTurn = room.phase == "play" && result == 0 && turn == myMark
        val isHost = room.host == myUid

        LaunchedEffect(result, room.phase) {
            if (result != 0 && room.phase == "play" && isHost) {
                vm.setMeta(
                    "winner",
                    if (result == -1) "draw" else if (result == 1) p0?.uid ?: "draw" else p1?.uid ?: "draw"
                )
                vm.setMeta("phase", "result")
            }
        }

        GameShell(
            title = if (ar) "إكس أو" else "Tic Tac Toe",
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
            Spacer(Modifier.height(16.dp))

            if (room.phase == "result") {
                val title = when (result) {
                    -1 -> if (ar) "تعادل" else "Draw"
                    1 -> p0?.name ?: "?"
                    2 -> p1?.name ?: "?"
                    else -> if (ar) "خلصت" else "Over"
                }
                val won = result == myMark
                GameResult(
                    title = title,
                    detail = if (result == -1) {
                        if (ar) "محدش كسب" else "Nobody wins this one"
                    } else if (won) {
                        if (ar) "إنت كسبت" else "You win"
                    } else {
                        if (ar) "الجولة الجاية" else "Next round is yours"
                    },
                    accent = if (won) Mint else NeonPurple,
                    canRematch = isHost,
                    onRematch = vm::backToLobby,
                    onExit = vm::leave,
            ar = ar,
            style = "line"
        )
            } else {
                TttBoard(board, TicTacToeLogic.winningCells(board), myTurn) { cell ->
                    if (myTurn && TicTacToeLogic.legal(board, cell)) {
                        vm.setMyField("mv", (moves(mine) + cell).joinToString(","))
                    }
                }
                if (!myTurn && room.phase == "play") {
                    WaitLine(if (ar) "مش دورك لسه" else "It is not your turn yet")
                }
            }
        }
    }

    @Composable
    override fun Solo(t: Txt, onExit: () -> Unit) {
        val ar = t.isAr
        var board by remember { mutableStateOf(IntArray(9)) }
        var thinking by remember { mutableStateOf(false) }
        var wins by remember { mutableStateOf(0) }
        var losses by remember { mutableStateOf(0) }
        var round by remember { mutableStateOf(0) }
        val result = TicTacToeLogic.winner(board)

        LaunchedEffect(round, result) {
            when (result) {
                TicTacToeLogic.P1 -> wins += 1
                TicTacToeLogic.P2 -> losses += 1
            }
        }

        LaunchedEffect(thinking) {
            if (thinking) {
                delay(320)
                val cell = TicTacToeLogic.aiMove(board, TicTacToeLogic.P2, TicTacToeLogic.P1)
                if (cell >= 0) {
                    val next = board.copyOf()
                    next[cell] = TicTacToeLogic.P2
                    board = next
                }
                thinking = false
            }
        }

        GameShell(
            title = if (ar) "إكس أو" else "Tic Tac Toe",
            subtitle = if (ar) "ضد التليفون · إنت X" else "Against the phone · you are X",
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

            if (result != 0) {
                GameResult(
                    title = when (result) {
                        TicTacToeLogic.P1 -> if (ar) "كسبت" else "You win"
                        TicTacToeLogic.P2 -> if (ar) "خسرت" else "You lost"
                        else -> if (ar) "تعادل" else "Draw"
                    },
                    detail = if (ar) "جولة تانية؟" else "Another round?",
                    accent = if (result == TicTacToeLogic.P1) Mint else NeonPurple,
                    canRematch = true,
                    onRematch = {
                        board = IntArray(9)
                        thinking = false
                        round += 1
                    },
                    onExit = onExit,
            ar = ar,
            style = "line"
        )
            } else {
                TttBoard(board, TicTacToeLogic.winningCells(board), !thinking) { cell ->
                    if (TicTacToeLogic.legal(board, cell)) {
                        val next = board.copyOf()
                        next[cell] = TicTacToeLogic.P1
                        board = next
                        if (TicTacToeLogic.winner(next) == 0) thinking = true
                    }
                }
            }
        }
    }
}

@Composable
private fun TttBoard(board: IntArray, winning: IntArray?, enabled: Boolean, onCell: (Int) -> Unit) {
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            for (row in 0 until 3) {
                Row(Modifier.fillMaxWidth()) {
                    for (col in 0 until 3) {
                        val cell = row * 3 + col
                        Box(Modifier.weight(1f).aspectRatio(1f).padding(5.dp)) {
                            val canTap = enabled && board[cell] == 0
                            val content: @Composable () -> Unit = {
                                Canvas(Modifier.fillMaxSize()) {
                                    val w = size.minDimension
                                    val pad = w * 0.26f
                                    when (board[cell]) {
                                        1 -> {
                                            drawLine(Cyan, Offset(pad, pad), Offset(w - pad, w - pad), strokeWidth = w * 0.085f)
                                            drawLine(Cyan, Offset(w - pad, pad), Offset(pad, w - pad), strokeWidth = w * 0.085f)
                                        }
                                        2 -> drawCircle(
                                            color = NeonPurple,
                                            radius = w * 0.27f,
                                            center = Offset(w / 2f, w / 2f),
                                            style = Stroke(width = w * 0.085f)
                                        )
                                    }
                                    if (winning?.contains(cell) == true) {
                                        drawRoundRect(
                                            color = Mint.copy(alpha = 0.9f),
                                            cornerRadius = CornerRadius(w * 0.16f),
                                            style = Stroke(width = w * 0.04f)
                                        )
                                    }
                                }
                            }
                            val shape = RoundedCornerShape(16.dp)
                            if (canTap) {
                                TiltCard(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(shape)
                                        .background(Purple.copy(alpha = 0.10f)),
                                    onClick = { onCell(cell) },
                                    tilt = false,
                                    scaleTo = 0.94f
                                ) { content() }
                            } else {
                                Box(
                                    Modifier
                                        .fillMaxSize()
                                        .clip(shape)
                                        .background(Purple.copy(alpha = 0.05f))
                                ) { content() }
                            }
                        }
                    }
                }
            }
        }
    }
}

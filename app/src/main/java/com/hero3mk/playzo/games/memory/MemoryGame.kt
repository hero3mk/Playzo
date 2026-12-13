package com.hero3mk.playzo.games.memory

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hero3mk.playzo.AppViewModel
import com.hero3mk.playzo.Room
import com.hero3mk.playzo.Txt
import com.hero3mk.playzo.games.GameCategory
import com.hero3mk.playzo.games.GameInfo
import com.hero3mk.playzo.games.PlayzoGame
import com.hero3mk.playzo.ui.CardBg
import com.hero3mk.playzo.ui.Cyan
import com.hero3mk.playzo.ui.GameResult
import com.hero3mk.playzo.ui.GameShell
import com.hero3mk.playzo.ui.GlassCard
import com.hero3mk.playzo.ui.Ink
import com.hero3mk.playzo.ui.Mint
import com.hero3mk.playzo.ui.Muted
import com.hero3mk.playzo.ui.NeonPurple
import com.hero3mk.playzo.ui.PlayerBar
import com.hero3mk.playzo.ui.TiltCard
import com.hero3mk.playzo.ui.Type
import com.hero3mk.playzo.ui.WaitLine
import kotlinx.coroutines.delay

/** Memory match: flip two, keep the pair, most pairs wins. */
object MemoryGame : PlayzoGame {

    override val info = GameInfo(
        id = "memory",
        nameAr = "لعبة الذاكرة",
        nameEn = "Memory Match",
        descAr = "اقلبت كرتين. لو الاتنين زي بعض خدتهم وكمل، غير كده الدور على اللي بعدك.",
        descEn = "Flip two cards. Match and they stay; miss and the turn passes.",
        category = GameCategory.Classic,
        minPlayers = 2,
        maxPlayers = 4,
        accent = Cyan,
        rulesAr = listOf("اقلب كرتين في دورك.", "لو الكرتين زي بعض، بيقوا مكشوفين وتاخد زوج.", "اللي يجمع أكتر أزواج يكسب."),
        rulesEn = listOf("Flip two cards on your turn.", "A matching pair stays face up and scores you a point.", "Most pairs when the board clears wins.")
    )

    @Composable
    private fun Board(
        deck: List<String>,
        state: MemoryLogic.State,
        accent: Color,
        enabled: Boolean,
        onFlip: (Int) -> Unit
    ) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (row in 0 until 4) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (col in 0 until 4) {
                        val i = row * 4 + col
                        val up = i in state.matched || i == state.faceUp
                        TiltCard(
                            modifier = Modifier
                                .weight(1f)
                                .height(78.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (up) accent.copy(alpha = 0.22f) else CardBg.copy(alpha = 0.6f))
                                .border(
                                    1.dp,
                                    if (i in state.matched) accent.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.08f),
                                    RoundedCornerShape(16.dp)
                                ),
                            tilt = false,
                            onClick = { if (enabled && !up) onFlip(i) }
                        ) {
                            Box(Modifier.fillMaxWidth().padding(6.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    if (up) deck[i] else "•",
                                    fontSize = if (up) 30.sp else 20.sp,
                                    color = if (up) Ink else Muted,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun Scores(players: List<com.hero3mk.playzo.Player>, state: MemoryLogic.State, accent: Color) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            players.forEachIndexed { seat, p ->
                Row(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(CardBg.copy(alpha = 0.5f))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(p.name, style = Type.caption, color = Muted, modifier = Modifier.weight(1f))
                    Text("${state.score(seat)}", style = Type.number, color = accent)
                }
            }
        }
    }

    @Composable
    override fun Screen(t: Txt, vm: AppViewModel, room: Room, myUid: String?) {
        val ar = t.isAr
        val players = room.ordered()
        val isHost = room.host == myUid
        val seed = room.letter.toIntOrNull() ?: 0
        val deck = MemoryLogic.deck(seed)
        val perSeat = players.map { MemoryLogic.parse(it.get("log")) }
        val state = MemoryLogic.state(deck, perSeat)
        val mySeat = players.indexOfFirst { it.uid == myUid }
        val turn = MemoryLogic.turn(state, players.size)
        val myLog = if (mySeat >= 0) perSeat[mySeat] else emptyList()

        LaunchedEffect(room.phase, room.letter) {
            if (room.phase == "play" && room.letter.isBlank() && isHost) {
                vm.setMeta("letter", ((System.currentTimeMillis() / 1000) % 90000).toInt())
            }
        }
        LaunchedEffect(state.done, room.phase) {
            if (room.phase == "play" && state.done && isHost) {
                val w = MemoryLogic.winner(state, players.size)
                vm.setMeta("winner", if (w >= 0) players[w].uid else "draw")
                vm.setMeta("phase", "result")
            }
        }

        GameShell(
            title = if (ar) "لعبة الذاكرة" else "Memory Match",
            subtitle = when {
                room.phase == "result" -> if (ar) "خلصت" else "Match over"
                room.letter.isBlank() -> if (ar) "بنجهز الكروت" else "Dealing the cards"
                turn == mySeat -> if (ar) "دورك" else "Your turn"
                else -> if (ar) "دور ${players.getOrNull(turn)?.name ?: ""}" else "${players.getOrNull(turn)?.name ?: ""}'s turn"
            },
            onExit = vm::leave,
            accent = info.accent,
            rules = if (ar) info.rulesAr else info.rulesEn
        ) {
            PlayerBar(players, myUid, players.getOrNull(turn)?.uid)
            Spacer(Modifier.height(12.dp))

            if (room.phase == "result") {
                val w = MemoryLogic.winner(state, players.size)
                GameResult(
                    title = when {
                        w >= 0 -> players[w].name
                        else -> if (ar) "تعادل" else "Draw"
                    },
                    detail = if (ar) "أزواج: ${state.matched.size / 2}" else "Pairs found: ${state.matched.size / 2}",
                    accent = Cyan,
                    canRematch = isHost,
                    onRematch = vm::backToLobby,
                    onExit = vm::leave,
            ar = ar
        )
                Spacer(Modifier.height(10.dp))
                Scores(players, state, Cyan)
            } else {
                GlassCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                        Scores(players, state, Cyan)
                        Spacer(Modifier.height(12.dp))
                        Board(deck, state, Cyan, room.letter.isNotBlank() && turn == mySeat) { i ->
                            vm.setMyField("log", (myLog + i).joinToString(","))
                        }
                    }
                }
                if (room.letter.isBlank()) {
                    WaitLine(if (ar) "لحظة…" else "One moment…")
                } else if (turn != mySeat) {
                    WaitLine(if (ar) "استنى دورك" else "Waiting for your turn")
                } else if (state.faceUp >= 0) {
                    WaitLine(if (ar) "اقلب كرتة تانية" else "Flip a second card")
                } else {
                    WaitLine(if (ar) "اقلب كرتين" else "Flip two cards")
                }
            }
        }
    }

    @Composable
    override fun Solo(t: Txt, onExit: () -> Unit) {
        val ar = t.isAr
        var seed by remember { mutableStateOf(((System.currentTimeMillis() / 1000) % 90000).toInt()) }
        var mineLog by remember { mutableStateOf(emptyList<Int>()) }
        var aiLog by remember { mutableStateOf(emptyList<Int>()) }
        var seen by remember { mutableStateOf(mapOf<Int, String>()) }
        val deck = MemoryLogic.deck(seed)
        val perSeat = listOf(mineLog, aiLog)
        val state = MemoryLogic.state(deck, perSeat)
        val turn = MemoryLogic.turn(state, 2)

        // The phone answers on its own turn, and forgets what it has seen when a new game starts.
        LaunchedEffect(turn, state.moves, seed) {
            if (turn == 1 && !state.done) {
                delay(650)
                val unknown = (0 until MemoryLogic.CARDS).filter { it !in state.matched && it != state.faceUp }
                if (unknown.isNotEmpty()) {
                    val first = MemoryLogic.aiPick(unknown, seen)
                    val rest = unknown.filter { it != first }
                    val second = MemoryLogic.aiPick(rest, seen)
                    aiLog = aiLog + listOfNotNull(first, second.takeIf { it >= 0 })
                }
            }
        }
        LaunchedEffect(state.moves, seed) {
            val up = (0 until MemoryLogic.CARDS).filter { it in state.matched || it == state.faceUp }
            seen = seen + up.associateWith { deck[it] }
        }

        GameShell(
            title = if (ar) "لعبة الذاكرة" else "Memory Match",
            subtitle = if (state.done) (if (ar) "خلصت" else "Board cleared")
            else if (ar) "إنت ${state.score(0)} · الموبايل ${state.score(1)}"
            else "You ${state.score(0)} · Phone ${state.score(1)}",
            onExit = onExit,
            accent = info.accent,
            rules = if (ar) info.rulesAr else info.rulesEn
        ) {
            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    Board(deck, state, Mint, !state.done && turn == 0) { i ->
                        mineLog = mineLog + i
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            if (state.done) {
                GameResult(
                    title = when {
                        state.score(0) > state.score(1) -> if (ar) "كسبت" else "You win"
                        state.score(0) < state.score(1) -> if (ar) "خسرت" else "The phone won"
                        else -> if (ar) "تعادل" else "Draw"
                    },
                    detail = "${state.score(0)} - ${state.score(1)}",
                    accent = Mint,
                    canRematch = true,
                    onRematch = {
                        seed = ((System.currentTimeMillis() / 1000) % 90000).toInt()
                        mineLog = emptyList(); aiLog = emptyList(); seen = emptyMap()
                    },
                    onExit = onExit,
            ar = ar
        )
            } else {
                WaitLine(
                    when {
                        turn == 0 -> if (ar) "دورك" else "Your turn"
                        else -> if (ar) "الموبايل بيلعب" else "The phone is playing"
                    }
                )
            }
        }
    }
}

package com.hero3mk.playzo.games.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import com.hero3mk.playzo.Sound
import com.hero3mk.playzo.Txt
import com.hero3mk.playzo.games.GameCategory
import com.hero3mk.playzo.games.GameInfo
import com.hero3mk.playzo.games.PlayzoGame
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

/** Card Clash: an UNO-style shedding game. */
object CardGame : PlayzoGame {

    override val info = GameInfo(
        id = "cards",
        nameAr = "كوتشينة",
        nameEn = "Card Clash",
        descAr = "٧ كروت في إيدك. العب على اللون أو الرقم، وأول واحد يخلّص كروته يكسب.",
        descEn = "Seven cards in hand. Match the colour or the number, and first to shed them all wins.",
        category = GameCategory.Classic,
        minPlayers = 2,
        maxPlayers = 4,
        accent = Rose,
        rulesAr = listOf(
            "العب كارت بنفس اللون أو نفس الرقم.",
            "لو مفيش عندك، اسحب كارت، ولو ينفع تلعبه العب فورًا.",
            "+2 و +4 بيدّوا كروت للاعب اللي بعدك، والـ skip بيعدّيه، والـ reverse بيقلب الاتجاه.",
            "الكارت الأبيض (wild) بتختار لونه.",
            "أول واحد يخلص كروته يكسب."
        ),
        rulesEn = listOf(
            "Play a card that matches the colour or the number on the pile.",
            "If you cannot, draw one, and play it straight away if it fits.",
            "+2 and +4 give cards to the next player, skip passes them, reverse turns the order.",
            "A wild card lets you choose the colour.",
            "First player to empty their hand wins."
        )
    )

    @Composable
    private fun CardFace(
        card: CardLogic.Card,
        playable: Boolean,
        onClick: () -> Unit
    ) {
        val colour = Color(CardLogic.uiColour(card.colour))
        TiltCard(
            modifier = Modifier
                .size(width = 62.dp, height = 88.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (playable) colour.copy(alpha = 0.85f) else colour.copy(alpha = 0.32f))
                .border(
                    if (playable) 2.dp else 1.dp,
                    if (playable) Color.White.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.12f),
                    RoundedCornerShape(10.dp)
                ),
            tilt = false,
            onClick = onClick
        ) {
            Box(Modifier.size(width = 62.dp, height = 88.dp), contentAlignment = Alignment.Center) {
                Text(
                    card.label(),
                    color = if (playable) Color(0xFF0B0912) else Color.White.copy(alpha = 0.75f),
                    fontSize = if (card.face >= 10) 13.sp else 22.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }

    @Composable
    private fun Table(
        state: CardLogic.State,
        mySeat: Int,
        ar: Boolean,
        onPlay: (Int) -> Unit,
        onDraw: () -> Unit
    ) {
        val legal = CardLogic.legalIndexes(state, mySeat)
        val top = state.top()
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(width = 78.dp, height = 108.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(CardBg.copy(alpha = 0.9f))
                        .border(1.dp, Color(CardLogic.uiColour(state.colour)).copy(alpha = 0.7f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        top?.label() ?: "—",
                        color = Color(CardLogic.uiColour(state.colour)),
                        fontSize = if ((top?.face ?: 0) >= 10) 15.sp else 28.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (ar) "اللون الحالي" else "Current colour",
                        style = Type.caption,
                        color = Muted
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        when (state.colour) {
                            CardLogic.Colour.Red -> if (ar) "أحمر" else "Red"
                            CardLogic.Colour.Yellow -> if (ar) "أصفر" else "Yellow"
                            CardLogic.Colour.Green -> if (ar) "أخضر" else "Green"
                            CardLogic.Colour.Blue -> if (ar) "أزرق" else "Blue"
                            CardLogic.Colour.Wild -> if (ar) "أي لون" else "Any"
                        },
                        style = Type.title,
                        color = Color(CardLogic.uiColour(state.colour))
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (ar) "في السحب: ${state.deck.size}" else "In the pile: ${state.deck.size}",
                        style = Type.caption,
                        color = Muted
                    )
                }
                TiltCard(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (legal.isEmpty()) Cyan.copy(alpha = 0.24f) else CardBg.copy(alpha = 0.5f)),
                    tilt = false,
                    onClick = { if (legal.isEmpty()) onDraw() }
                ) {
                    Box(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
                        Text(
                            if (ar) "اسحب" else "Draw",
                            style = Type.caption,
                            color = if (legal.isEmpty()) Ink else Muted,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.hand(mySeat).forEachIndexed { i, c ->
                    CardFace(c, i in legal) { if (i in legal) onPlay(i) }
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
        val seed = room.letter.toIntOrNull() ?: 0
        val isHost = room.host == myUid
        val logs = players.map { CardLogic.decode(it.get("cards"), players.indexOf(it)) }
        val state = CardLogic.replay(n, seed, CardLogic.merge(logs))
        var wildIndex by remember { mutableStateOf(-1) }
        val myTurn = state.winner < 0 && state.turn == mySeat

        LaunchedEffect(room.phase, room.letter) {
            if (room.phase == "play" && room.letter.isBlank() && isHost) {
                vm.setMeta("letter", (Random.nextInt(1000, 999999)))
            }
        }

        fun commit(index: Int, colour: String) {
            if (mySeat < 0) return
            val mine = logs.getOrNull(mySeat) ?: emptyList()
            vm.setMyField("cards", CardLogic.encode(mine + CardLogic.Move(mySeat, index, state.moves, colour)))
            Sound.flip()
        }

        GameShell(
            title = if (ar) "كوتشينة" else "Card Clash",
            subtitle = when {
                state.winner >= 0 -> if (ar) "خلصت" else "Match over"
                room.letter.isBlank() -> if (ar) "بنجهز الكروت" else "Dealing"
                myTurn -> if (ar) "دورك" else "Your turn"
                else -> if (ar) "دور ${players.getOrNull(state.turn)?.name ?: ""}" else "${players.getOrNull(state.turn)?.name ?: ""}'s turn"
            },
            onExit = vm::leave,
            accent = Rose,
            rules = if (ar) info.rulesAr else info.rulesEn
        ) {
            PlayerBar(players, myUid, players.getOrNull(state.turn)?.uid)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                players.forEachIndexed { seat, p ->
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(CardBg.copy(alpha = 0.45f))
                            .padding(8.dp)
                    ) {
                        Text(p.name, style = Type.caption, color = Muted)
                        Text("${state.hand(seat).size}", style = Type.number, color = Rose)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            if (state.winner >= 0) {
                GameResult(
                    title = players.getOrNull(state.winner)?.name ?: (if (ar) "خلصت" else "Finished"),
                    detail = if (ar) "خلّص كروته" else "Emptied their hand",
                    accent = Rose,
                    canRematch = isHost,
                    onRematch = {
                        if (mySeat >= 0) vm.setMyField("cards", "")
                        vm.backToLobby()
                    },
                    onExit = vm::leave,
                    ar = ar,
                    style = "cards"
                )
            } else if (room.letter.isBlank() || mySeat < 0) {
                WaitLine(if (ar) "لحظة…" else "One moment…")
            } else {
                Table(
                    state = state,
                    mySeat = mySeat,
                    ar = ar,
                    onPlay = { idx ->
                        val card = state.hand(mySeat).getOrNull(idx)
                        if (card != null && card.isWild()) wildIndex = idx else commit(idx, "")
                    },
                    onDraw = { commit(-1, "") }
                )
                if (wildIndex >= 0) {
                    Spacer(Modifier.height(10.dp))
                    Text(if (ar) "اختار لون" else "Pick a colour", style = Type.caption, color = Muted)
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CardLogic.COLOURS.forEach { c ->
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(CardLogic.uiColour(c)).copy(alpha = 0.85f))
                                    .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                TiltCard(
                                    modifier = Modifier.fillMaxWidth().height(44.dp),
                                    tilt = false,
                                    onClick = {
                                        val idx = wildIndex
                                        wildIndex = -1
                                        if (idx >= 0) commit(idx, c.name)
                                    }
                                ) {
                                    Box(Modifier.fillMaxWidth().height(44.dp))
                                }
                            }
                        }
                    }
                }
                if (!myTurn) WaitLine(if (ar) "استنى دورك" else "Waiting for your turn")
            }
        }
    }

    @Composable
    override fun Solo(t: Txt, onExit: () -> Unit) {
        val ar = t.isAr
        var players by remember { mutableStateOf(2) }
        var seed by remember { mutableStateOf(4242) }
        var log by remember { mutableStateOf(emptyList<CardLogic.Move>()) }
        var wildIndex by remember { mutableStateOf(-1) }
        val state = CardLogic.replay(players, seed, log)
        val mySeat = 0

        fun commit(index: Int, colour: String) {
            log = log + CardLogic.Move(state.turn, index, state.moves, colour)
            Sound.flip()
        }

        // The phone plays its own turns.
        LaunchedEffect(state.moves, state.turn, state.winner) {
            if (state.winner < 0 && state.turn != mySeat) {
                kotlinx.coroutines.delay(700)
                val legal = CardLogic.legalIndexes(state, state.turn)
                if (legal.isEmpty()) {
                    commit(-1, "")
                } else {
                    val pick = legal.random()
                    val card = state.hand(state.turn)[pick]
                    commit(pick, if (card.isWild()) CardLogic.COLOURS.random().name else "")
                }
            }
        }

        GameShell(
            title = if (ar) "كوتشينة" else "Card Clash",
            subtitle = when {
                state.winner >= 0 -> if (ar) "خلصت" else "Match over"
                state.turn == mySeat -> if (ar) "دورك" else "Your turn"
                else -> if (ar) "الموبايل بيلعب" else "The phone is playing"
            },
            onExit = onExit,
            accent = Rose,
            rules = if (ar) info.rulesAr else info.rulesEn
        ) {
            if (state.winner >= 0) {
                GameResult(
                    title = if (state.winner == mySeat) (if (ar) "كسبت" else "You win") else (if (ar) "خسرت" else "The phone won"),
                    detail = if (ar) "خلّص الكروت" else "Hand emptied",
                    accent = Rose,
                    canRematch = true,
                    onRematch = {
                        log = emptyList()
                        wildIndex = -1
                        seed = Random.nextInt(1000, 999999)
                    },
                    onExit = onExit,
                    ar = ar,
                    style = "cards"
                )
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 3, 4).forEach { k ->
                        Box(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (players == k) Rose.copy(alpha = 0.22f) else CardBg.copy(alpha = 0.45f))
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            TiltCard(
                                modifier = Modifier.fillMaxWidth(),
                                tilt = false,
                                onClick = {
                                    players = k
                                    log = emptyList()
                                    wildIndex = -1
                                    seed = Random.nextInt(1000, 999999)
                                }
                            ) {
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    Text("$k", style = Type.caption, color = if (players == k) Ink else Muted, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Table(
                    state = state,
                    mySeat = mySeat,
                    ar = ar,
                    onPlay = { idx ->
                        val card = state.hand(mySeat).getOrNull(idx)
                        if (card != null && card.isWild()) wildIndex = idx else commit(idx, "")
                    },
                    onDraw = { commit(-1, "") }
                )
                if (wildIndex >= 0) {
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CardLogic.COLOURS.forEach { c ->
                            TiltCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(CardLogic.uiColour(c)).copy(alpha = 0.85f)),
                                tilt = false,
                                onClick = {
                                    val idx = wildIndex
                                    wildIndex = -1
                                    if (idx >= 0) commit(idx, c.name)
                                }
                            ) {
                                Box(Modifier.fillMaxWidth().height(42.dp))
                            }
                        }
                    }
                }
                if (state.turn != mySeat) WaitLine(if (ar) "استنى الموبايل" else "Waiting for the phone")
            }
        }
    }
}

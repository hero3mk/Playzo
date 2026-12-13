package com.hero3mk.playzo.games.basra

import com.hero3mk.playzo.ui.a

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.unit.Dp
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
import com.hero3mk.playzo.ui.Muted
import com.hero3mk.playzo.ui.PlayerBar
import com.hero3mk.playzo.ui.TiltCard
import com.hero3mk.playzo.ui.Type
import com.hero3mk.playzo.ui.WaitLine
import kotlinx.coroutines.delay
import kotlin.random.Random

/**
 * Basra, the Egyptian fishing game, online in a room or alone against the phone.
 *
 * Nothing here decides a rule: the whole match is [BasraLogic] replayed from the room's seed
 * and the moves each player wrote down, so every phone sees the same table.
 */
object BasraGame : PlayzoGame {

    private val Table = Color(0xFF3BD9A0)
    private val RedSuit = Color(0xFFE2455F)
    private val BlackSuit = Color(0xFF20183A)
    private val Paper = Color(0xFFFBF8F2)

    override val info = GameInfo(
        id = "basra",
        nameAr = "باصرة",
        nameEn = "Basra",
        descAr = "٤ كروت في إيدك و٤ على الأرض. امسح الأرض كلها وخد بصرة، وأول واحد يوصل ١٢١.",
        descEn = "Four cards each and four on the ground. Sweep the table for a basra, first to 121.",
        category = GameCategory.Classic,
        minPlayers = 2,
        maxPlayers = 4,
        accent = Table,
        rulesAr = listOf(
            "٤ كروت لكل لاعب و٤ على الأرض، وأول أرض ما بتبدأيش بشايب ولا بسبعة الديناري.",
            "الكارت الرقمي (الإكة = ١) بياخد كل كارت من نفس رقمه، وكل مجموعة أرقام على الأرض مجموعها قد رقمه، كله في ضربة واحدة.",
            "الشايب بياخد الشياب، والبنت بتاخد البنات، ومش بيدخلوا في أي مجموع.",
            "الشايب بياخد الأرض كلها، بس أخده مش بصرة. الشايب على شايب لوحده بصرة مزدوجة ٢٠.",
            "سبعة الديناري (الكومي) بتاخد الأرض كلها، وبتتحسب بصرة بـ١٠ بس لو الأرض أرقام مجموعها ١٠ أو أقل.",
            "لو نضّفت الأرض بكارت رقم أو شايب أو بنت دي بصرة بـ١٠ نقطة.",
            "لو الأرض فاضية، أي كارت يتلعب عليها بيفضل عليها، حتى الشايب والكومي.",
            "لما الكروت تخلص، اللي فاضل على الأرض بيروح لآخر واحد أخد، ومش بصرة.",
            "حساب الجولة: ٣٠ لأكتر ورق، و١ لكل شايب وإكة، و٢ لاثنين السباتي، و٣ لعشرة الديناري، و١٠ لكل بصرة، و٢٠ للبصرة المزدوجة. لو الورق اتساوى، الـ٣٠ بتترحّل للجولة اللي بعدها.",
            "أول واحد يوصل ١٢١ نقطة يكسب."
        ),
        rulesEn = listOf(
            "Four cards each and four face up on the ground. The first ground never starts with a jack or the seven of diamonds.",
            "A number card (ace counts one) takes every ground card of its own rank and every group of ground numbers adding up to its value, all in one play.",
            "The jack takes jacks and the queen takes queens, and pictures never enter a total.",
            "The jack takes the whole ground, but a jack capture is never a basra. A jack on a lone jack is a double basra, twenty points.",
            "The komi, the seven of diamonds, takes the whole ground, and only counts as a basra when the ground is numbers totalling ten or less.",
            "Clearing the ground with a number card, a queen or a king is a basra, ten points.",
            "A card played on an empty ground stays there, even a jack or the komi.",
            "When the deck runs out the cards left on the ground go to whoever captured last, and that is never a basra.",
            "A hand scores thirty for the most cards, one for each jack and ace, two for the two of clubs, three for the ten of diamonds, ten a basra and twenty a double. On a tie the thirty carries to the next hand.",
            "First to 121 wins the match."
        )
    )

    // ---- the card itself ----

    private fun isRed(card: BasraLogic.Card): Boolean =
        card.suit == BasraLogic.HEARTS || card.suit == BasraLogic.DIAMONDS

    /**
     * One card. [takes] is how many ground cards this one would take right now, drawn as a
     * small badge so a player can see the haul before tapping, and [sweeps] marks the play
     * that would clear the ground.
     */
    @Composable
    private fun Face(
        card: BasraLogic.Card,
        w: Dp,
        h: Dp,
        takes: Int = 0,
        sweeps: Boolean = false,
        dim: Boolean = false,
        onClick: (() -> Unit)? = null
    ) {
        val tint = if (isRed(card)) RedSuit else BlackSuit
        val body: @Composable () -> Unit = {
            Box(
                Modifier
                    .size(width = w, height = h)
                    .clip(RoundedCornerShape(w * 0.16f))
                    .background(if (dim) Paper.a(0.55f) else Paper)
                    .border(
                        if (sweeps) 2.dp else 1.dp,
                        if (sweeps) Table else BlackSuit.a(0.28f),
                        RoundedCornerShape(w * 0.16f)
                    )
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = w * 0.10f, top = w * 0.06f)
                ) {
                    Text(
                        card.label(),
                        color = tint,
                        fontSize = (w.value * 0.36f).sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        card.suitGlyph(),
                        color = tint,
                        fontSize = (w.value * 0.30f).sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (takes > 0) {
                    Box(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .padding(w * 0.05f)
                            .clip(RoundedCornerShape(50))
                            .background(if (sweeps) Table else CardBg.a(0.85f))
                            .padding(horizontal = w * 0.07f, vertical = 1.dp)
                    ) {
                        Text(
                            (if (sweeps) "★ " else "+") + "$takes",
                            color = if (sweeps) Color(0xFF06231B) else Ink,
                            fontSize = (w.value * 0.20f).sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
        if (onClick == null) body() else TiltCard(tilt = false, onClick = onClick, content = body)
    }

    // ---- the table ----

    @Composable
    private fun Ground(state: BasraLogic.State, ar: Boolean) {
        Text(
            (if (ar) "الأرض · " else "Ground · ") + "${state.ground.size}",
            style = Type.caption,
            color = Muted
        )
        Spacer(Modifier.height(6.dp))
        if (state.ground.isEmpty()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(CardBg.a(0.30f))
                    .border(1.dp, Muted.a(0.25f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (ar) "الأرض فاضية — أي كارت هيفضل عليها" else "Empty ground — anything you play stays",
                    style = Type.caption,
                    color = Muted
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                state.ground.chunked(5).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { c -> Face(c, 44.dp, 62.dp) }
                    }
                }
            }
        }
    }

    @Composable
    private fun ScoreStrip(state: BasraLogic.State, names: List<String>, mySeat: Int, ar: Boolean) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (s in 0 until state.players) {
                val active = state.turn == s && !state.over()
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) Table.a(0.16f) else CardBg.a(0.45f))
                        .padding(8.dp)
                ) {
                    Text(
                        (names.getOrNull(s) ?: "—") + if (s == mySeat) " ·" else "",
                        style = Type.caption,
                        color = if (active) Ink else Muted,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                    )
                    Text("${state.totals[s]}", style = Type.number, color = if (active) Table else Ink)
                    Text(
                        (if (ar) "ورق ${state.pile(s)}" else "${state.pile(s)} cards") +
                            (if (state.basras[s] > 0) " · ★${state.basras[s]}" else ""),
                        style = Type.section,
                        color = Muted
                    )
                }
            }
        }
    }

    /** What the last play did, in words. Kept on screen so a screenshot explains the table. */
    private fun lastLine(state: BasraLogic.State, names: List<String>, ar: Boolean): String {
        val last = state.last ?: return if (ar) "ابدأ بلعب كارت" else "Play a card to start"
        val who = names.getOrNull(last.seat) ?: ""
        val card = last.card.label() + last.card.suitGlyph()
        return when {
            last.taken == 0 -> if (ar) "$who رمى $card وماخدش حاجة" else "$who played $card and took nothing"
            last.basra >= 20 -> if (ar) "$who عمل بصرة مزدوجة بالـ$card · ٢٠ نقطة" else "$who made a double basra with $card · 20"
            last.basra >= 10 -> if (ar) "$who مسح الأرض بالـ$card · بصرة ١٠" else "$who swept the table with $card · basra 10"
            else -> if (ar) "$who لعب $card وخد ${last.taken}" else "$who played $card and took ${last.taken}"
        }
    }

    @Composable
    private fun Hand(state: BasraLogic.State, mySeat: Int, myTurn: Boolean, ar: Boolean, onPlay: (BasraLogic.Card) -> Unit) {
        Text(if (ar) "كروتك" else "Your hand", style = Type.caption, color = Muted)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            state.hand(mySeat).forEach { card ->
                val takes = BasraLogic.preview(state, card)
                val sweeps = takes > 0 && takes == state.ground.size
                Box(Modifier.weight(1f)) {
                    Face(
                        card = card,
                        w = 58.dp,
                        h = 82.dp,
                        takes = takes,
                        sweeps = sweeps,
                        dim = !myTurn,
                        onClick = if (myTurn) ({ onPlay(card) }) else null
                    )
                }
            }
        }
        if (myTurn) {
            Spacer(Modifier.height(6.dp))
            Text(
                if (ar) "اضغط الكارت اللي عايز تلعبه. اللي جنبه رقم بيقول هتاخد كام."
                else "Tap the card you want to play. The number on it says how many it takes.",
                style = Type.section,
                color = Muted
            )
        }
    }

    // ---- online ----

    @Composable
    override fun Screen(t: Txt, vm: AppViewModel, room: Room, myUid: String?) {
        val ar = t.isAr
        val players = room.ordered().take(4)
        val n = players.size.coerceAtLeast(2)
        val names = players.map { it.name }
        val mySeat = players.indexOfFirst { it.uid == myUid }
        // The room's letter is mixed with the game's own name, so a room that played something
        // else first does not deal the same shuffle again, and every phone still agrees.
        val seed = (room.letter.ifBlank { "0" } + "-basra").hashCode()
        val isHost = room.host == myUid
        val logs = players.map { BasraLogic.decode(it.get("basra"), players.indexOf(it)) }
        val state = BasraLogic.replay(n, seed, BasraLogic.merge(logs))
        val myTurn = !state.over() && state.turn == mySeat

        // The host picks the shuffle, and every phone replays it.
        LaunchedEffect(room.phase, room.letter) {
            if (room.phase == "play" && room.letter.isBlank() && isHost) {
                vm.setMeta("letter", Random.nextInt(1000, 999999))
            }
        }

        fun commit(card: BasraLogic.Card) {
            if (mySeat < 0) return
            val mine = logs.getOrNull(mySeat) ?: emptyList()
            vm.setMyField("basra", BasraLogic.encode(mine + BasraLogic.Move(mySeat, card.rank, card.suit, state.moves)))
            Sound.flip()
        }

        GameShell(
            title = if (ar) "باصرة" else "Basra",
            subtitle = when {
                state.over() -> if (ar) "خلص الماتش" else "Match over"
                room.letter.isBlank() -> if (ar) "بنجهز الكروت" else "Dealing"
                myTurn -> if (ar) "دورك" else "Your turn"
                else -> if (ar) "دور ${names.getOrNull(state.turn) ?: ""}" else "${names.getOrNull(state.turn) ?: ""}'s turn"
            },
            onExit = vm::leave,
            accent = Table,
            rules = if (ar) info.rulesAr else info.rulesEn
        ) {
            PlayerBar(players, myUid, players.getOrNull(state.turn)?.uid)
            Spacer(Modifier.height(10.dp))
            ScoreStrip(state, names, mySeat, ar)
            Spacer(Modifier.height(12.dp))

            if (state.over()) {
                val w = state.winner
                GameResult(
                    title = names.getOrNull(w) ?: (if (ar) "خلصت" else "Finished"),
                    detail = (if (ar) "${state.totals.getOrElse(w) { 0 }} نقطة" else "${state.totals.getOrElse(w) { 0 }} points"),
                    accent = Table,
                    canRematch = isHost,
                    onRematch = {
                        if (mySeat >= 0) vm.setMyField("basra", "")
                        vm.setMeta("letter", "")
                        vm.backToLobby()
                    },
                    onExit = vm::leave,
                    won = w == mySeat,
                    ar = ar,
                    style = "cards"
                )
            } else if (room.letter.isBlank() || mySeat < 0) {
                WaitLine(if (ar) "لحظة…" else "One moment…")
            } else {
                Ground(state, ar)
                Spacer(Modifier.height(10.dp))
                Text(lastLine(state, names, ar), style = Type.caption, color = if (myTurn) Table else Muted)
                Spacer(Modifier.height(12.dp))
                Hand(state, mySeat, myTurn, ar) { commit(it) }
                if (!myTurn) {
                    WaitLine(
                        if (ar) "دور ${names.getOrNull(state.turn) ?: ""}"
                        else "Waiting for ${names.getOrNull(state.turn) ?: "the next player"}"
                    )
                }
            }
        }
    }

    // ---- alone against the phone ----

    /** What the phone plays: the biggest haul when it can take, the most disposable card when it cannot. */
    private fun botCard(state: BasraLogic.State): BasraLogic.Card? {
        val hand = state.hand(state.turn)
        if (hand.isEmpty()) return null
        val best = hand.maxByOrNull { BasraLogic.preview(state, it) }
        if (best != null && BasraLogic.preview(state, best) > 0) return best
        // Nothing to take: throw away the card that is worth least to keep.
        return hand.minByOrNull { c ->
            when {
                c.isKomi -> 100
                c.isJack -> 90
                BasraLogic.pointValue(c) > 0 -> 50 + BasraLogic.pointValue(c)
                c.isPicture -> 30
                else -> c.rank
            }
        }
    }

    @Composable
    override fun Solo(t: Txt, onExit: () -> Unit) {
        val ar = t.isAr
        var players by remember { mutableStateOf(2) }
        var seed by remember { mutableStateOf(4242) }
        var log by remember { mutableStateOf(emptyList<BasraLogic.Move>()) }
        val state = BasraLogic.replay(players, seed, log)
        val mySeat = 0
        val names = List(players) { if (it == mySeat) (if (ar) "انت" else "You") else (if (ar) "الموبايل" else "Phone") }

        fun commit(card: BasraLogic.Card) {
            log = log + BasraLogic.Move(state.turn, card.rank, card.suit, state.moves)
            Sound.flip()
        }

        // The phone takes its own turns, one at a time, so the table can be followed.
        LaunchedEffect(state.moves, state.turn, state.winner) {
            if (state.over() || state.turn == mySeat) return@LaunchedEffect
            delay(700)
            botCard(state)?.let { commit(it) }
        }

        GameShell(
            title = if (ar) "باصرة" else "Basra",
            subtitle = when {
                state.over() -> if (ar) "خلص الماتش" else "Match over"
                state.turn == mySeat -> if (ar) "دورك" else "Your turn"
                else -> if (ar) "الموبايل بيلعب" else "The phone is playing"
            },
            onExit = onExit,
            accent = Table,
            rules = if (ar) info.rulesAr else info.rulesEn
        ) {
            if (state.over()) {
                GameResult(
                    title = if (state.winner == mySeat) (if (ar) "كسبت" else "You win") else (if (ar) "خسرت" else "The phone won"),
                    detail = (if (ar) "${state.totals.getOrElse(mySeat) { 0 }} — ${state.totals.getOrElse(state.winner) { 0 }}"
                    else "${state.totals.getOrElse(mySeat) { 0 }} — ${state.totals.getOrElse(state.winner) { 0 }}"),
                    accent = Table,
                    canRematch = true,
                    onRematch = {
                        log = emptyList()
                        seed = Random.nextInt(1000, 999999)
                    },
                    onExit = onExit,
                    won = state.winner == mySeat,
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
                                .background(if (players == k) Table.a(0.22f) else CardBg.a(0.45f))
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            TiltCard(
                                modifier = Modifier.fillMaxWidth(),
                                tilt = false,
                                onClick = {
                                    players = k
                                    log = emptyList()
                                    seed = Random.nextInt(1000, 999999)
                                }
                            ) {
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    Text(
                                        "$k",
                                        style = Type.caption,
                                        color = if (players == k) Ink else Muted,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                ScoreStrip(state, names, mySeat, ar)
                Spacer(Modifier.height(12.dp))
                Ground(state, ar)
                Spacer(Modifier.height(10.dp))
                Text(lastLine(state, names, ar), style = Type.caption, color = if (state.turn == mySeat) Table else Muted)
                Spacer(Modifier.height(12.dp))
                Hand(state, mySeat, state.turn == mySeat, ar) { commit(it) }
                if (state.turn != mySeat) WaitLine(if (ar) "استنى الموبايل" else "Waiting for the phone")
            }
        }
    }
}

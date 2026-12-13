package com.hero3mk.playzo.games.nhie

import com.hero3mk.playzo.ui.a

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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

/** Never Have I Ever: the room admits things, and the one who admits most wins. */
object NhieGame : PlayzoGame {

    override val info = GameInfo(
        id = "nhie",
        nameAr = "أنا عمري ما",
        nameEn = "Never Have I Ever",
        descAr = "جملة على الشاشة، وكل واحد يقول عملها ولا لأ. اللي عمل أكتر حاجات يكسب.",
        descEn = "One statement at a time and everyone answers. The most experienced wins.",
        category = GameCategory.Party,
        minPlayers = 2,
        maxPlayers = 8,
        accent = NeonPurple,
        rulesAr = listOf("جملة بتظهر على الشاشة، وكل واحد يقول عملها ولا لأ.", "الإجابات بتظهر مع بعض لما الكل يجاوب.", "اللي عمل أكتر حاجات في الآخر يكسب."),
        rulesEn = listOf("One statement at a time, and everyone answers honestly.", "Answers reveal together once everyone has voted.", "Whoever has done the most things wins.")
    )

    @Composable
    override fun Screen(t: Txt, vm: AppViewModel, room: Room, myUid: String?) {
        val ar = t.isAr
        val players = room.ordered()
        val isHost = room.host == myUid
        val mine = room.player(myUid)
        val rounds = if (room.rounds > 0) room.rounds else 6
        val round = room.round.coerceIn(1, rounds)
        val seed = round * 13 + 5
        val myVote = mine?.get("h$round") ?: ""
        val votes = players.associate { it.uid to (it.get("h$round") ?: "") }
        val allIn = players.isNotEmpty() && votes.values.all { it == "y" || it == "n" }
        val admitted = players.count { votes[it.uid] == "y" }
        val totals = players.associate { p -> p.uid to (1..rounds).count { r -> NhieLogic.yes(p.get("h$r")) } }

        LaunchedEffect(round, allIn, room.phase) {
            if (room.phase == "play" && allIn && isHost && room.marks[round] == null) {
                players.forEach { p -> vm.setMark(round, p.uid, listOf(if (NhieLogic.yes(p.get("h$round"))) 1 else 0)) }
                if (round >= rounds) vm.setMeta("phase", "result") else vm.setMeta("round", round + 1)
            }
        }

        GameShell(
            title = if (ar) "أنا عمري ما" else "Never Have I Ever",
            subtitle = if (room.phase == "result") (if (ar) "خلصت" else "Round over")
            else if (ar) "جملة $round من $rounds" else "Statement $round of $rounds",
            onExit = vm::leave,
            onEndMatch = if (isHost) ({ vm.setMeta("phase", "result") }) else null,
            ar = ar,
            accent = info.accent,
            rules = if (ar) info.rulesAr else info.rulesEn
        ) {
            PlayerBar(players, myUid, null)
            Spacer(Modifier.height(12.dp))

            if (room.phase == "result") {
                val best = totals.values.maxOrNull() ?: 0
                val winners = players.filter { (totals[it.uid] ?: 0) == best }
                GameResult(
                    title = if (winners.size == 1) winners.first().name else (if (ar) "تعادل" else "Draw"),
                    detail = if (ar) "$best حاجة عملها" else "$best things done",
                    accent = NeonPurple,
                    canRematch = isHost,
                    onRematch = vm::backToLobby,
                    onExit = vm::leave,
            ar = ar
        )
            } else {
                GlassCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (ar) "أنا عمري ما…" else "Never have I ever…", style = Type.caption, color = Muted)
                        Spacer(Modifier.height(8.dp))
                        Text(NhieLogic.statement(seed, ar), style = Type.title, color = Ink)
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (myVote.isBlank()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TiltCard(
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(Mint.a(0.22f)),
                            tilt = false,
                            onClick = { vm.setMyField("h$round", "y") }
                        ) {
                            Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                                Text(if (ar) "عملتها" else "I have", style = Type.body, color = Ink, fontWeight = FontWeight.Bold)
                            }
                        }
                        TiltCard(
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(CardBg.a(0.6f)),
                            tilt = false,
                            onClick = { vm.setMyField("h$round", "n") }
                        ) {
                            Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                                Text(if (ar) "عمري ما" else "Never", style = Type.body, color = Ink, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else if (!allIn) {
                    WaitLine(if (ar) "استنى الباقي" else "Waiting for the rest")
                } else {
                    WaitLine(if (ar) "$admitted من ${players.size} عملوها" else "$admitted of ${players.size} have done it")
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    players.forEach { p ->
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(CardBg.a(0.45f)).padding(8.dp)
                        ) {
                            Text(p.name, style = Type.caption, color = Muted)
                            Text(
                                when (votes[p.uid]) {
                                    "y" -> "✓"
                                    "n" -> "—"
                                    else -> "…"
                                },
                                style = Type.number,
                                color = if (votes[p.uid] == "y") Mint else Muted
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    override fun Solo(t: Txt, onExit: () -> Unit) {
        val ar = t.isAr
        val total = 10
        var round by remember { mutableStateOf(1) }
        var yes by remember { mutableStateOf(0) }
        var answered by remember { mutableStateOf(false) }
        val done = round > total

        GameShell(
            title = if (ar) "أنا عمري ما" else "Never Have I Ever",
            subtitle = if (done) (if (ar) "خلصت" else "Done")
            else if (ar) "$round من $total · $yes عملتها" else "$round of $total · $yes done",
            onExit = onExit,
            accent = info.accent,
            rules = if (ar) info.rulesAr else info.rulesEn
        ) {
            if (done) {
                GameResult(
                    title = if (ar) "$yes من $total" else "$yes of $total",
                    detail = if (ar) "ده رقمك" else "That is your number",
                    accent = NeonPurple,
                    canRematch = true,
                    onRematch = { round = 1; yes = 0; answered = false },
                    onExit = onExit,
            ar = ar
        )
            } else {
                GlassCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (ar) "أنا عمري ما…" else "Never have I ever…", style = Type.caption, color = Muted)
                        Spacer(Modifier.height(8.dp))
                        Text(NhieLogic.statement(round * 13 + 5, ar), style = Type.title, color = Ink)
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (!answered) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TiltCard(
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(Mint.a(0.22f)),
                            tilt = false,
                            onClick = { yes += 1; answered = true }
                        ) {
                            Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                                Text(if (ar) "عملتها" else "I have", style = Type.body, color = Ink, fontWeight = FontWeight.Bold)
                            }
                        }
                        TiltCard(
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(CardBg.a(0.6f)),
                            tilt = false,
                            onClick = { answered = true }
                        ) {
                            Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                                Text(if (ar) "عمري ما" else "Never", style = Type.body, color = Ink, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    TiltCard(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Cyan.a(0.24f)),
                        tilt = false,
                        onClick = { round += 1; answered = false }
                    ) {
                        Box(Modifier.fillMaxWidth().padding(vertical = 13.dp), contentAlignment = Alignment.Center) {
                            Text(if (ar) "اللي بعدها" else "Next", style = Type.body, color = Ink, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

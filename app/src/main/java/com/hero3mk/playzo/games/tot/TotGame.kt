package com.hero3mk.playzo.games.tot

import com.hero3mk.playzo.ui.a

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

/** This or That: quick pairs, and the point goes to the side the room mostly picked. */
object TotGame : PlayzoGame {

    override val info = GameInfo(
        id = "tot",
        nameAr = "ده ولا ده",
        nameEn = "This or That",
        descAr = "اختيار سريع بين حاجتين. النقطة للجهة اللي معظم الروم اختارتها.",
        descEn = "A quick pick between two things. The point goes to the side most of the room chose.",
        category = GameCategory.Party,
        minPlayers = 2,
        maxPlayers = 8,
        accent = Mint,
        rulesAr = listOf("اختيار سريع بين حاجتين كل جولة.", "النقطة للجهة اللي معظم الروم اختارتها.", "تعادل الأصوات مش بيدي نقط لحد."),
        rulesEn = listOf("A quick pick between two things each round.", "The point goes to the side most of the room chose.", "A tie scores nobody.")
    )

    @Composable
    private fun Option(text: String, chosen: Boolean, count: Int, revealed: Boolean, accent: Color, modifier: Modifier, onClick: () -> Unit) {
        TiltCard(
            modifier = modifier
                .clip(RoundedCornerShape(20.dp))
                .background(if (chosen) accent.a(0.24f) else CardBg.a(0.6f))
                .border(1.dp, if (chosen) accent.a(0.5f) else Color.White.a(0.07f), RoundedCornerShape(20.dp)),
            tilt = false,
            onClick = onClick
        ) {
            Column(
                Modifier.fillMaxWidth().padding(vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text, style = Type.title, color = Ink, fontWeight = FontWeight.Bold)
                if (revealed) Text("$count", style = Type.number, color = accent)
            }
        }
    }

    @Composable
    override fun Screen(t: Txt, vm: AppViewModel, room: Room, myUid: String?) {
        val ar = t.isAr
        val players = room.ordered()
        val isHost = room.host == myUid
        val mine = room.player(myUid)
        val rounds = if (room.rounds > 0) room.rounds else 6
        val round = room.round.coerceIn(1, rounds)
        val pair = TotLogic.pair(round)
        val myPick = mine?.get("t$round") ?: ""
        val votes = players.associate { it.uid to (it.get("t$round") ?: "") }
        val allIn = players.isNotEmpty() && votes.values.all { it == "a" || it == "b" }
        val counts = TotLogic.counts(votes.filterValues { it == "a" || it == "b" })
        val totals = players.associate { p -> p.uid to room.totalFor(p.uid) }

        LaunchedEffect(round, allIn, room.phase) {
            if (room.phase == "play" && allIn && isHost && room.marks[round] == null) {
                val pts = TotLogic.majorityPoints(votes.filterValues { it == "a" || it == "b" })
                players.forEach { p -> vm.setMark(round, p.uid, listOf(pts[p.uid] ?: 0)) }
                if (round >= rounds) vm.setMeta("phase", "result") else vm.setMeta("round", round + 1)
            }
        }

        GameShell(
            title = if (ar) "ده ولا ده" else "This or That",
            subtitle = if (room.phase == "result") (if (ar) "خلصت" else "Round over")
            else if (ar) "جولة $round من $rounds" else "Round $round of $rounds",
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
                    detail = if (ar) "$best نقطة" else "$best points",
                    accent = Mint,
                    canRematch = isHost,
                    onRematch = vm::backToLobby,
                    onExit = vm::leave,
            ar = ar
        )
            } else {
                GlassCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Option(if (ar) pair.aAr else pair.aEn, myPick == "a", counts.first, allIn, NeonPurple, Modifier.weight(1f)) {
                                if (myPick.isBlank()) vm.setMyField("t$round", "a")
                            }
                            Option(if (ar) pair.bAr else pair.bEn, myPick == "b", counts.second, allIn, Cyan, Modifier.weight(1f)) {
                                if (myPick.isBlank()) vm.setMyField("t$round", "b")
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    players.forEach { p ->
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(CardBg.a(0.45f)).padding(8.dp)
                        ) {
                            Text(p.name, style = Type.caption, color = Muted)
                            Text("${totals[p.uid] ?: 0}", style = Type.number, color = Mint)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (myPick.isBlank()) {
                    WaitLine(if (ar) "اختار واحد" else "Pick one")
                } else if (!allIn) {
                    WaitLine(if (ar) "استنى الباقي" else "Waiting for the rest")
                } else {
                    WaitLine(if (ar) "${counts.first} - ${counts.second}" else "${counts.first} - ${counts.second}")
                }
            }
        }
    }

    @Composable
    override fun Solo(t: Txt, onExit: () -> Unit) {
        val ar = t.isAr
        val total = 8
        var round by remember { mutableStateOf(1) }
        var mine by remember { mutableStateOf(0) }
        var phone by remember { mutableStateOf(0) }
        var myPick by remember { mutableStateOf("") }
        var theirPick by remember { mutableStateOf("") }
        val pair = TotLogic.pair(round)
        val done = round > total

        GameShell(
            title = if (ar) "ده ولا ده" else "This or That",
            subtitle = if (done) (if (ar) "خلصت" else "Match over")
            else if (ar) "$round من $total · إنت $mine والموبايل $phone" else "$round of $total · you $mine, phone $phone",
            onExit = onExit,
            accent = info.accent,
            rules = if (ar) info.rulesAr else info.rulesEn
        ) {
            if (done) {
                GameResult(
                    title = when {
                        mine > phone -> if (ar) "كسبت" else "You win"
                        mine < phone -> if (ar) "خسرت" else "The phone won"
                        else -> if (ar) "تعادل" else "Draw"
                    },
                    detail = "$mine - $phone",
                    accent = Mint,
                    canRematch = true,
                    onRematch = { round = 1; mine = 0; phone = 0; myPick = ""; theirPick = "" },
                    onExit = onExit,
            ar = ar
        )
            } else {
                GlassCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Option(if (ar) pair.aAr else pair.aEn, myPick == "a", 0, false, NeonPurple, Modifier.weight(1f)) {
                            if (myPick.isBlank()) {
                                myPick = "a"
                                theirPick = if (Math.random() < 0.5) "a" else "b"
                                TotLogic.majorityPoints(mapOf("me" to myPick, "phone" to theirPick)).forEach { (who, pts) ->
                                    if (who == "me") mine += pts else phone += pts
                                }
                            }
                        }
                        Option(if (ar) pair.bAr else pair.bEn, myPick == "b", 0, false, Cyan, Modifier.weight(1f)) {
                            if (myPick.isBlank()) {
                                myPick = "b"
                                theirPick = if (Math.random() < 0.5) "a" else "b"
                                TotLogic.majorityPoints(mapOf("me" to myPick, "phone" to theirPick)).forEach { (who, pts) ->
                                    if (who == "me") mine += pts else phone += pts
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (myPick.isBlank()) {
                    WaitLine(if (ar) "اختار واحد" else "Pick one")
                } else {
                    TiltCard(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Cyan.a(0.24f)),
                        tilt = false,
                        onClick = { round += 1; myPick = ""; theirPick = "" }
                    ) {
                        Box(Modifier.fillMaxWidth().padding(vertical = 13.dp), contentAlignment = Alignment.Center) {
                            Text(
                                if (round >= total) (if (ar) "شوف النتيجة" else "See the result") else (if (ar) "اللي بعدها" else "Next"),
                                style = Type.body, color = Ink, fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

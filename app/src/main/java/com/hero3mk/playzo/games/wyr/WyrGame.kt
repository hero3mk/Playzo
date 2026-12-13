package com.hero3mk.playzo.games.wyr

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

/** Would you rather: the room splits, the minority takes the point. */
object WyrGame : PlayzoGame {

    override val info = GameInfo(
        id = "wyr",
        nameAr = "تختار إيه",
        nameEn = "Would You Rather",
        descAr = "سؤال، اختيارين، والروم بتنقسم. الأقلية هي اللي بتاخد النقطة.",
        descEn = "One question, two answers, and the room splits. The minority scores.",
        category = GameCategory.Social,
        minPlayers = 2,
        maxPlayers = 8,
        accent = NeonPurple,
        rulesAr = listOf("سؤال واختيارين، وكل واحد يختار في السر.", "الأقلية هي اللي بتاخد النقطة، مش الأغلبية.", "تعادل الأصوات أو اتفاق الكل مش بيدي نقط لحد."),
        rulesEn = listOf("One question, two answers, and everyone picks in secret.", "The minority takes the point, not the majority.", "A tie or a unanimous room scores nobody.")
    )

    @Composable
    private fun Choice(text: String, chosen: Boolean, count: Int, revealed: Boolean, accent: androidx.compose.ui.graphics.Color, onClick: () -> Unit) {
        TiltCard(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(if (chosen) accent.a(0.26f) else CardBg.a(0.6f))
                .border(1.dp, if (chosen) accent.a(0.6f) else androidx.compose.ui.graphics.Color.White.a(0.08f), RoundedCornerShape(20.dp)),
            tilt = false,
            onClick = onClick
        ) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(text, style = Type.body, color = Ink, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (revealed) Text("$count", style = Type.number, color = accent)
            }
        }
    }

    @Composable
    override fun Screen(t: Txt, vm: AppViewModel, room: Room, myUid: String?) {
        val ar = t.isAr
        val players = room.ordered()
        val isHost = room.host == myUid
        val rounds = if (room.rounds > 0) room.rounds else 5
        val round = room.round.coerceIn(1, rounds)
        val prompt = WyrLogic.prompt(round)
        val votes = players.mapIndexed { seat, p -> seat to (p.get("pick$round") ?: "") }.toMap()
        val decided = votes.filterValues { it == "a" || it == "b" }
        val allIn = players.isNotEmpty() && decided.size == players.size
        val mine = votes[players.indexOfFirst { it.uid == myUid }] ?: ""
        val counts = WyrLogic.counts(decided)

        LaunchedEffect(round, allIn, room.phase) {
            if (room.phase == "play" && allIn && isHost && room.marks[round] == null) {
                val points = WyrLogic.minorityPoints(decided)
                players.forEachIndexed { seat, p -> vm.setMark(round, p.uid, listOf(points[seat] ?: 0)) }
                if (round >= rounds) vm.setMeta("phase", "result") else vm.setMeta("round", round + 1)
            }
        }

        GameShell(
            title = if (ar) "تختار إيه" else "Would You Rather",
            subtitle = if (ar) "جولة $round من $rounds" else "Round $round of $rounds",
            onExit = vm::leave,
            onEndMatch = if (isHost) ({ vm.setMeta("phase", "result") }) else null,
            ar = ar,
            accent = info.accent,
            rules = if (ar) info.rulesAr else info.rulesEn
        ) {
            PlayerBar(players, myUid, null)
            Spacer(Modifier.height(12.dp))

            if (room.phase == "result") {
                val best = players.maxOfOrNull { p -> room.totalFor(p.uid) } ?: 0
                val winners = players.filter { room.totalFor(it.uid) == best }
                GameResult(
                    title = if (winners.size == 1) winners.first().name else if (ar) "تعادل" else "Draw",
                    detail = if (ar) "$best نقطة" else "$best points",
                    accent = NeonPurple,
                    canRematch = isHost,
                    onRematch = vm::backToLobby,
                    onExit = vm::leave,
            ar = ar
        )
            } else {
                GlassCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            if (ar) "تحب إيه أكتر؟" else "Which would you rather?",
                            style = Type.caption, color = Muted
                        )
                        Spacer(Modifier.height(8.dp))
                        Choice(if (ar) prompt.aAr else prompt.aEn, mine == "a", counts.first, allIn, NeonPurple) {
                            if (mine.isBlank()) vm.setMyField("pick$round", "a")
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(if (ar) "ولا" else "or", style = Type.caption, color = Muted)
                        Spacer(Modifier.height(10.dp))
                        Choice(if (ar) prompt.bAr else prompt.bEn, mine == "b", counts.second, allIn, Cyan) {
                            if (mine.isBlank()) vm.setMyField("pick$round", "b")
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    players.forEach { p ->
                        val pts = room.totalFor(p.uid)
                        Box(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(CardBg.a(0.45f))
                                .padding(8.dp)
                        ) {
                            Column {
                                Text(p.name, style = Type.caption, color = Muted)
                                Text("$pts", style = Type.number, color = Mint)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (mine.isBlank()) {
                    WaitLine(if (ar) "اختار واحد" else "Pick one")
                } else if (!allIn) {
                    WaitLine(if (ar) "استنى الباقي" else "Waiting for the rest")
                } else {
                    val small = if (counts.first < counts.second) counts.first else counts.second
                    WaitLine(if (ar) "الأقلية خدت النقطة ($small)" else "The minority took the point ($small)")
                }
            }
        }
    }

    @Composable
    override fun Solo(t: Txt, onExit: () -> Unit) {
        val ar = t.isAr
        val rounds = 5
        var round by remember { mutableStateOf(1) }
        var mine by remember { mutableStateOf(0) }
        var phone by remember { mutableStateOf(0) }
        var myPick by remember { mutableStateOf("") }
        var theirPick by remember { mutableStateOf("") }
        val prompt = WyrLogic.prompt(round)
        val done = round > rounds
        val counts = WyrLogic.counts(mapOf(0 to myPick, 1 to theirPick).filterValues { it.isNotEmpty() })

        GameShell(
            title = if (ar) "تختار إيه" else "Would You Rather",
            subtitle = if (done) (if (ar) "خلصت" else "Match over")
            else if (ar) "جولة $round من $rounds · إنت $mine والموبايل $phone" else "Round $round of $rounds · you $mine, phone $phone",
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
                    accent = NeonPurple,
                    canRematch = true,
                    onRematch = {
                        round = 1; mine = 0; phone = 0; myPick = ""; theirPick = ""
                    },
                    onExit = onExit,
            ar = ar
        )
            } else {
                GlassCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (ar) "تحب إيه أكتر؟" else "Which would you rather?", style = Type.caption, color = Muted)
                        Spacer(Modifier.height(8.dp))
                        Choice(if (ar) prompt.aAr else prompt.aEn, myPick == "a", counts.first, myPick.isNotEmpty(), NeonPurple) {
                            if (myPick.isEmpty()) {
                                myPick = "a"
                                theirPick = if (Math.random() < 0.5) "a" else "b"
                                WyrLogic.minorityPoints(mapOf(0 to myPick, 1 to theirPick)).forEach { (seat, pts) ->
                                    if (seat == 0) mine += pts else phone += pts
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(if (ar) "ولا" else "or", style = Type.caption, color = Muted)
                        Spacer(Modifier.height(10.dp))
                        Choice(if (ar) prompt.bAr else prompt.bEn, myPick == "b", counts.second, myPick.isNotEmpty(), Cyan) {
                            if (myPick.isEmpty()) {
                                myPick = "b"
                                theirPick = if (Math.random() < 0.5) "a" else "b"
                                WyrLogic.minorityPoints(mapOf(0 to myPick, 1 to theirPick)).forEach { (seat, pts) ->
                                    if (seat == 0) mine += pts else phone += pts
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (myPick.isEmpty()) {
                    WaitLine(if (ar) "اختار واحد" else "Pick one")
                } else {
                    WaitLine(
                        if (ar) "الموبايل اختار ${WyrLogic.label(true, prompt, theirPick)}"
                        else "The phone picked ${WyrLogic.label(false, prompt, theirPick)}"
                    )
                    Spacer(Modifier.height(10.dp))
                    TiltCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(NeonPurple.a(0.3f)),
                        tilt = false,
                        onClick = { round += 1; myPick = ""; theirPick = "" }
                    ) {
                        Box(Modifier.fillMaxWidth().padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                            Text(
                                if (round >= rounds) (if (ar) "شوف النتيجة" else "See the result") else (if (ar) "الجولة اللي بعدها" else "Next round"),
                                style = Type.body, color = Ink, fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

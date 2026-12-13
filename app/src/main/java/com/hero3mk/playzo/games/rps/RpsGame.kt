package com.hero3mk.playzo.games.rps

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
import androidx.compose.foundation.shape.RoundedCornerShape
import com.hero3mk.playzo.AppViewModel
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
import com.hero3mk.playzo.ui.TiltCard
import com.hero3mk.playzo.ui.Type
import com.hero3mk.playzo.ui.WaitLine

/** Rock, paper, scissors: best of five, online or against the phone. */
object RpsGame : PlayzoGame {

    private const val ROUNDS = 3

    override val info = GameInfo(
        id = "rps",
        nameAr = "حجر ورقة مقص",
        nameEn = "Rock Paper Scissors",
        descAr = "٣ جولات. اختار في السر، وأول ما الاتنين يختاروا النتيجة تظهر.",
        descEn = "Three rounds. Pick in secret; the round resolves when you have both chosen.",
        category = GameCategory.Classic,
        minPlayers = 2,
        maxPlayers = 2,
        accent = Mint,
        rulesAr = listOf("٣ جولات، وكل واحد يختار في السر.", "الحجر يكسر المقص، المقص يقص الورقة، الورقة تغطي الحجر.", "أكتر واحد يكسب جولات يكسب الماتش."),
        rulesEn = listOf("Three rounds, and each pick stays secret until both are in.", "Rock beats scissors, scissors beats paper, paper beats rock.", "Whoever wins more rounds takes the match.")
    )

    private fun glyph(pick: String, ar: Boolean): String = when (pick) {
        "r" -> if (ar) "✊" else "✊"
        "p" -> "✋"
        "s" -> "✌️"
        else -> "…"
    }

    @Composable
    override fun Screen(t: Txt, vm: AppViewModel, room: Room, myUid: String?) {
        val ar = t.isAr
        val p0 = room.playerBySeat(0)
        val p1 = room.playerBySeat(1)
        val mine = room.player(myUid)
        val round = room.round.coerceIn(1, ROUNDS)
        val myPick = mine?.get("pick$round") ?: ""
        val theirPick = (if (mine?.seat == 0) p1 else p0)?.get("pick$round") ?: ""
        val bothIn = myPick.isNotEmpty() && theirPick.isNotEmpty()
        val isHost = room.host == myUid
        val myScore = room.marks.values.sumOf { it[myUid]?.firstOrNull() ?: 0 }
        val theirScore = room.marks.values.sumOf { it[(if (mine?.seat == 0) p1 else p0)?.uid ?: ""]?.firstOrNull() ?: 0 }

        // The host resolves the round once both picks are in.
        LaunchedEffect(myPick, theirPick, round, room.phase) {
            if (room.phase == "play" && bothIn && isHost && room.marks[round] == null) {
                val mineFirst = if (mine?.seat == 0) myPick else theirPick
                val other = if (mine?.seat == 0) theirPick else myPick
                val outcome = RpsLogic.compare(mineFirst, other)
                val p0Score = if (outcome == 1) 1 else 0
                val p1Score = if (outcome == -1) 1 else 0
                vm.setMark(round, p0?.uid, listOf(p0Score))
                vm.setMark(round, p1?.uid, listOf(p1Score))
                if (round >= ROUNDS) vm.setMeta("phase", "result") else vm.setMeta("round", round + 1)
            }
        }

        GameShell(
            title = if (ar) "حجر ورقة مقص" else "Rock Paper Scissors",
            subtitle = if (ar) "الجولة $round من $ROUNDS" else "Round $round of $ROUNDS",
            onExit = vm::leave,
            onEndMatch = if (isHost) ({ vm.setMeta("phase", "result") }) else null,
            ar = ar,
            accent = info.accent,
            rules = if (ar) info.rulesAr else info.rulesEn
        ) {
            PlayerBar(room.ordered(), myUid, null)
            Spacer(Modifier.height(14.dp))

            if (room.phase == "result") {
                val won = myScore > theirScore
                GameResult(
                    title = when {
                        myScore > theirScore -> if (ar) "كسبت" else "You win"
                        myScore < theirScore -> if (ar) "خسرت" else "You lost"
                        else -> if (ar) "تعادل" else "Draw"
                    },
                    detail = "$myScore - $theirScore",
                    accent = if (won) Mint else NeonPurple,
                    canRematch = isHost,
                    onRematch = vm::backToLobby,
                    onExit = vm::leave,
            ar = ar
        )
            } else {
                GlassCard(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(glyph(myPick, ar), fontSize = 40.sp)
                            Text(if (ar) "إنت" else "you", style = Type.caption, color = Cyan)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(glyph(theirPick, ar), fontSize = 40.sp)
                            Text(if (ar) "التاني" else "them", style = Type.caption, color = NeonPurple)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    RpsLogic.PICKS.forEach { pick ->
                        TiltCard(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    if (myPick == pick) Purple() else com.hero3mk.playzo.ui.CardBg.a(0.6f)
                                ),
                            onClick = { vm.setMyField("pick$round", pick) },
                            tilt = false
                        ) {
                            Column(
                                Modifier.fillMaxWidth().padding(vertical = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(glyph(pick, ar), fontSize = 26.sp)
                            }
                        }
                    }
                }
                if (myPick.isEmpty()) {
                    WaitLine(if (ar) "اختار في السر" else "Pick in secret")
                } else if (!bothIn) {
                    WaitLine(if (ar) "استنى التاني يختار" else "Waiting for the other pick")
                }
            }
        }
    }

    @Composable
    override fun Solo(t: Txt, onExit: () -> Unit) {
        val ar = t.isAr
        var round by remember { mutableStateOf(1) }
        var myPick by remember { mutableStateOf("") }
        var theirPick by remember { mutableStateOf("") }
        var mine by remember { mutableStateOf(0) }
        var theirs by remember { mutableStateOf(0) }
        val done = round > ROUNDS

        GameShell(
            title = if (ar) "حجر ورقة مقص" else "Rock Paper Scissors",
            subtitle = if (done) (if (ar) "خلصت" else "Match over")
            else if (ar) "الجولة $round من $ROUNDS" else "Round $round of $ROUNDS",
            onExit = onExit,
            accent = info.accent,
            rules = if (ar) info.rulesAr else info.rulesEn
        ) {
            GlassCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(glyph(myPick, ar), fontSize = 40.sp)
                        Text("$mine", style = Type.number, color = Cyan)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(glyph(theirPick, ar), fontSize = 40.sp)
                        Text("$theirs", style = Type.number, color = NeonPurple)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            if (done) {
                GameResult(
                    title = when {
                        mine > theirs -> if (ar) "كسبت" else "You win"
                        mine < theirs -> if (ar) "خسرت" else "You lost"
                        else -> if (ar) "تعادل" else "Draw"
                    },
                    detail = "$mine - $theirs",
                    accent = if (mine > theirs) Mint else NeonPurple,
                    canRematch = true,
                    onRematch = {
                        round = 1; mine = 0; theirs = 0; myPick = ""; theirPick = ""
                    },
                    onExit = onExit,
            ar = ar
        )
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    RpsLogic.PICKS.forEach { pick ->
                        TiltCard(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(com.hero3mk.playzo.ui.CardBg.a(0.6f)),
                            onClick = {
                                myPick = pick
                                theirPick = RpsLogic.aiPick(pick)
                                when (RpsLogic.compare(pick, theirPick)) {
                                    1 -> mine += 1
                                    -1 -> theirs += 1
                                }
                                round += 1
                            },
                            tilt = false
                        ) {
                            Column(
                                Modifier.fillMaxWidth().padding(vertical = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) { Text(glyph(pick, ar), fontSize = 26.sp) }
                        }
                    }
                }
            }
        }
    }
}

private fun Purple() = com.hero3mk.playzo.ui.Purple.a(0.35f)

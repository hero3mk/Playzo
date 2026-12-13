package com.hero3mk.playzo.games.trivia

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

/** Trivia Quiz: five questions, four choices, most correct answers wins. */
object TriviaGame : PlayzoGame {

    override val info = GameInfo(
        id = "trivia",
        nameAr = "أسئلة",
        nameEn = "Trivia Quiz",
        descAr = "٥ أسئلة و٤ اختيارات. اللي يجيب أكتر إجابات صح يكسب.",
        descEn = "Five questions, four choices. Most correct answers wins.",
        category = GameCategory.Quiz,
        minPlayers = 2,
        maxPlayers = 8,
        accent = Cyan,
        rulesAr = listOf("٥ أسئلة، ٤ اختيارات لكل سؤال.", "كل واحد بيختار إجابة واحدة، والإجابة بتظهر لما الكل يجاوب.", "أكتر واحد يجيب إجابات صح يكسب."),
        rulesEn = listOf("Five questions with four choices each.", "Everyone answers, and the right one shows once all are in.", "Most correct answers wins.")
    )

    @Composable
    private fun Choice(
        text: String,
        picked: Boolean,
        revealed: Boolean,
        right: Boolean,
        accent: androidx.compose.ui.graphics.Color,
        onClick: () -> Unit
    ) {
        TiltCard(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    when {
                        revealed && right -> Mint.a(0.26f)
                        picked -> accent.a(0.22f)
                        else -> CardBg.a(0.6f)
                    }
                )
                .border(
                    1.dp,
                    when {
                        revealed && right -> Mint.a(0.5f)
                        picked -> accent.a(0.45f)
                        else -> androidx.compose.ui.graphics.Color.White.a(0.07f)
                    },
                    RoundedCornerShape(16.dp)
                ),
            tilt = false,
            onClick = onClick
        ) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(text, style = Type.body, color = Ink, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (revealed && right) Text("✓", style = Type.body, color = Mint)
            }
        }
    }

    @Composable
    override fun Screen(t: Txt, vm: AppViewModel, room: Room, myUid: String?) {
        val ar = t.isAr
        val players = room.ordered()
        val isHost = room.host == myUid
        val mine = room.player(myUid)
        val seed = room.letter.toIntOrNull() ?: 0
        val rounds = TriviaLogic.ROUNDS
        val round = room.round.coerceIn(1, rounds)
        val q = TriviaLogic.question(seed, round)
        val opts = TriviaLogic.options(q, ar)
        val myPick = mine?.get("a$round") ?: ""
        val allIn = players.isNotEmpty() && players.all { (it.get("a$round") ?: "").isNotBlank() }
        val totals = players.associate { p -> p.uid to (0 until rounds).count { r -> TriviaLogic.isRight(TriviaLogic.question(seed, r + 1), p.get("a${r + 1}")) } }

        LaunchedEffect(room.phase, room.letter) {
            if (room.phase == "play" && room.letter.isBlank() && isHost) {
                vm.setMeta("letter", ((System.currentTimeMillis() / 1000) % 90000).toInt())
            }
        }
        LaunchedEffect(round, allIn, room.phase) {
            if (room.phase == "play" && allIn && isHost && room.marks[round] == null) {
                players.forEach { p ->
                    vm.setMark(round, p.uid, listOf(if (TriviaLogic.isRight(q, p.get("a$round"))) 1 else 0))
                }
                if (round >= rounds) vm.setMeta("phase", "result") else vm.setMeta("round", round + 1)
            }
        }

        GameShell(
            title = if (ar) "أسئلة" else "Trivia Quiz",
            subtitle = if (room.phase == "result") (if (ar) "خلصت" else "Match over")
            else if (ar) "سؤال $round من $rounds" else "Question $round of $rounds",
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
                    detail = if (ar) "$best إجابة صح" else "$best correct",
                    accent = Cyan,
                    canRematch = isHost,
                    onRematch = vm::backToLobby,
                    onExit = vm::leave,
            ar = ar
        )
            } else if (room.letter.isBlank()) {
                WaitLine(if (ar) "بنجهز الأسئلة" else "Dealing the questions")
            } else {
                GlassCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text(if (ar) q.ar else q.en, style = Type.title, color = Ink)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    opts.forEachIndexed { i, text ->
                        Choice(
                            text = text,
                            picked = myPick == i.toString(),
                            revealed = room.marks[round] != null,
                            right = i == q.correct,
                            accent = Cyan,
                            onClick = { if (myPick.isBlank()) vm.setMyField("a$round", i.toString()) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (myPick.isBlank()) {
                    WaitLine(if (ar) "اختار إجابة" else "Pick an answer")
                } else if (!allIn) {
                    WaitLine(if (ar) "استنى الباقي" else "Waiting for the rest")
                } else {
                    WaitLine(
                        if (TriviaLogic.isRight(q, myPick)) (if (ar) "إجابة صح" else "That is right")
                        else (if (ar) "غلط" else "Wrong")
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    players.forEach { p ->
                        Column(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(CardBg.a(0.45f))
                                .padding(8.dp)
                        ) {
                            Text(p.name, style = Type.caption, color = Muted)
                            Text("${totals[p.uid] ?: 0}", style = Type.number, color = Mint)
                        }
                    }
                }
            }
        }
    }

    @Composable
    override fun Solo(t: Txt, onExit: () -> Unit) {
        val ar = t.isAr
        val total = 8
        var round by remember { mutableStateOf(1) }
        var score by remember { mutableStateOf(0) }
        var picked by remember { mutableStateOf("") }
        var seed by remember { mutableStateOf(5) }
        val q = TriviaLogic.question(seed, round)
        val opts = TriviaLogic.options(q, ar)
        val done = round > total

        GameShell(
            title = if (ar) "أسئلة" else "Trivia Quiz",
            subtitle = if (done) (if (ar) "خلصت" else "Round over")
            else if (ar) "سؤال $round من $total · $score صح" else "Question $round of $total · $score right",
            onExit = onExit,
            accent = info.accent,
            rules = if (ar) info.rulesAr else info.rulesEn
        ) {
            if (done) {
                GameResult(
                    title = if (ar) "$score من $total" else "$score of $total",
                    detail = if (ar) "خلصت الأسئلة" else "All questions played",
                    accent = Cyan,
                    canRematch = true,
                    onRematch = { round = 1; score = 0; picked = ""; seed = 5 },
                    onExit = onExit,
            ar = ar
        )
            } else {
                GlassCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text(if (ar) q.ar else q.en, style = Type.title, color = Ink)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    opts.forEachIndexed { i, text ->
                        Choice(
                            text = text,
                            picked = picked == i.toString(),
                            revealed = picked.isNotBlank(),
                            right = i == q.correct,
                            accent = NeonPurple,
                            onClick = {
                                if (picked.isBlank()) {
                                    picked = i.toString()
                                    if (i == q.correct) score += 1
                                }
                            }
                        )
                    }
                }
                if (picked.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    TiltCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Cyan.a(0.26f)),
                        tilt = false,
                        onClick = { round += 1; picked = "" }
                    ) {
                        Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                            Text(
                                if (round >= total) (if (ar) "شوف النتيجة" else "See the result")
                                else (if (ar) "السؤال اللي بعده" else "Next question"),
                                style = Type.body, color = Ink, fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    WaitLine(if (ar) "اختار إجابة" else "Pick an answer")
                }
            }
        }
    }
}

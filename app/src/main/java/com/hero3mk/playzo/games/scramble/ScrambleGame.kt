package com.hero3mk.playzo.games.scramble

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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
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

/** Word scramble: the letters are shuffled, first correct answer takes the round. */
object ScrambleGame : PlayzoGame {

    override val info = GameInfo(
        id = "scramble",
        nameAr = "الكلمة المبعترة",
        nameEn = "Word Scramble",
        descAr = "حروف مبعترة. أول واحد يكتب الكلمة الصح ياخد الجولة.",
        descEn = "The letters are shuffled. First correct answer wins the round.",
        category = GameCategory.Words,
        minPlayers = 2,
        maxPlayers = 4,
        accent = NeonPurple,
        rulesAr = listOf("الحروف مبعترة، اكتب الكلمة الصح.", "أول واحد يبعت الإجابة الصح ياخد الجولة.", "الإجابة مش بتفرق بين حروف كبيرة وصغيرة."),
        rulesEn = listOf("The letters are shuffled; type the word you think it is.", "First correct answer takes the round.", "Case and spaces do not matter.")
    )

    @Composable
    private fun AnswerBox(value: String, enabled: Boolean, onChange: (String) -> Unit, onSubmit: () -> Unit, accent: androidx.compose.ui.graphics.Color) {
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardBg.copy(alpha = 0.65f))
                .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            if (value.isEmpty()) {
                Text("…", style = Type.body, color = Muted)
            }
            BasicTextField(
                value = value,
                onValueChange = { if (enabled) onChange(it.take(24)) },
                enabled = enabled,
                singleLine = true,
                textStyle = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    @Composable
    override fun Screen(t: Txt, vm: AppViewModel, room: Room, myUid: String?) {
        val ar = t.isAr
        val players = room.ordered()
        val isHost = room.host == myUid
        val answer = room.letter
        val mine = room.player(myUid)
        var typed by remember(answer) { mutableStateOf("") }

        LaunchedEffect(room.phase, answer) {
            if (room.phase == "play" && answer.isBlank() && isHost) vm.setMeta("letter", ScrambleLogic.pick(ar, (System.currentTimeMillis() / 1000).toInt()))
        }
        LaunchedEffect(answer, players.map { it.uid + it.get("guess") }, room.phase) {
            if (room.phase == "play" && answer.isNotBlank() && isHost) {
                val winner = players.firstOrNull { ScrambleLogic.solved(answer, it.get("guess")) }
                if (winner != null) {
                    vm.setMeta("winner", winner.uid)
                    vm.setMeta("phase", "result")
                }
            }
        }

        GameShell(
            title = if (ar) "الكلمة المبعترة" else "Word Scramble",
            subtitle = when {
                room.phase == "result" -> if (ar) "خلصت" else "Round over"
                answer.isBlank() -> if (ar) "بنجهز كلمة" else "Picking a word"
                else -> if (ar) "أول إجابة صح تاخد الجولة" else "First correct answer wins"
            },
            onExit = vm::leave,
            accent = info.accent,
            rules = if (ar) info.rulesAr else info.rulesEn
        ) {
            PlayerBar(players, myUid, null)
            Spacer(Modifier.height(12.dp))

            if (room.phase == "result") {
                val winner = players.firstOrNull { ScrambleLogic.solved(answer, it.get("guess")) }
                GameResult(
                    title = winner?.name ?: (if (ar) "محدش" else "Nobody"),
                    detail = if (ar) "الكلمة كانت $answer" else "The word was $answer",
                    accent = NeonPurple,
                    canRematch = isHost,
                    onRematch = vm::backToLobby,
                    onExit = vm::leave,
            ar = ar
        )
            } else if (answer.isBlank()) {
                WaitLine(if (ar) "لحظة…" else "One moment…")
            } else {
                GlassCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            ScrambleLogic.scramble(answer, answer.hashCode()).toList().joinToString(" "),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Black,
                            color = Ink
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (ar) "${answer.length} حروف" else "${answer.length} letters",
                            style = Type.caption,
                            color = Muted
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                AnswerBox(
                    value = typed,
                    enabled = mine != null && mine.get("guess").isNullOrBlank(),
                    onChange = { typed = it },
                    onSubmit = { vm.setMyField("guess", typed) },
                    accent = NeonPurple
                )
                Spacer(Modifier.height(10.dp))
                val submitted = mine?.get("guess") ?: ""
                if (submitted.isBlank()) {
                    TiltCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(NeonPurple.copy(alpha = 0.3f)),
                        tilt = false,
                        onClick = { if (typed.isNotBlank()) vm.setMyField("guess", typed) }
                    ) {
                        Box(Modifier.fillMaxWidth().padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                            Text(if (ar) "إرسال" else "Send", style = Type.body, color = Ink, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    WaitLine(
                        if (ScrambleLogic.solved(answer, submitted)) (if (ar) "إجابتك صح" else "That is right")
                        else (if (ar) "إجابتك: $submitted" else "Your answer: $submitted")
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    players.forEach { p ->
                        Text(
                            if ((p.get("guess") ?: "").isBlank()) "·" else "✓",
                            style = Type.caption,
                            color = if ((p.get("guess") ?: "").isBlank()) Muted else Mint
                        )
                        Text(p.name, style = Type.caption, color = Muted)
                    }
                }
            }
        }
    }

    @Composable
    override fun Solo(t: Txt, onExit: () -> Unit) {
        val ar = t.isAr
        var round by remember { mutableStateOf(1) }
        var score by remember { mutableStateOf(0) }
        var answer by remember { mutableStateOf(ScrambleLogic.pick(ar, round * 7919)) }
        var typed by remember { mutableStateOf("") }
        var lastOk by remember { mutableStateOf(false) }
        val rounds = 5

        GameShell(
            title = if (ar) "الكلمة المبعترة" else "Word Scramble",
            subtitle = if (ar) "جولة $round من $rounds · $score نقطة" else "Round $round of $rounds · $score points",
            onExit = onExit,
            accent = info.accent,
            rules = if (ar) info.rulesAr else info.rulesEn
        ) {
            if (round > rounds) {
                GameResult(
                    title = if (ar) "$score من $rounds" else "$score of $rounds",
                    detail = if (ar) "خلصت الجولات" else "All rounds played",
                    accent = NeonPurple,
                    canRematch = true,
                    onRematch = { round = 1; score = 0; typed = ""; lastOk = false; answer = ScrambleLogic.pick(ar, 7919) },
                    onExit = onExit,
            ar = ar
        )
            } else {
                GlassCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            ScrambleLogic.scramble(answer, answer.hashCode()).toList().joinToString(" "),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Black,
                            color = Ink
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(if (ar) "${answer.length} حروف" else "${answer.length} letters", style = Type.caption, color = Muted)
                    }
                }
                Spacer(Modifier.height(12.dp))
                AnswerBox(typed, true, { typed = it }, {
                    lastOk = ScrambleLogic.solved(answer, typed)
                    if (lastOk) score += 1
                    round += 1
                    typed = ""
                    answer = ScrambleLogic.pick(ar, round * 7919)
                }, NeonPurple)
                Spacer(Modifier.height(10.dp))
                TiltCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(NeonPurple.copy(alpha = 0.3f)),
                    tilt = false,
                    onClick = {
                        lastOk = ScrambleLogic.solved(answer, typed)
                        if (lastOk) score += 1
                        round += 1
                        typed = ""
                        answer = ScrambleLogic.pick(ar, round * 7919)
                    }
                ) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                        Text(if (ar) "تحقق" else "Check", style = Type.body, color = Ink, fontWeight = FontWeight.Bold)
                    }
                }
                WaitLine(if (lastOk) (if (ar) "صح" else "Correct") else (if (ar) "اكتب الكلمة واختار تحقق" else "Type the word, then check"))
            }
        }
    }
}

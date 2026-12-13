package com.hero3mk.playzo.games.tod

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
import com.hero3mk.playzo.ui.Purple
import com.hero3mk.playzo.ui.TiltCard
import com.hero3mk.playzo.ui.Type
import com.hero3mk.playzo.ui.WaitLine

/** Truth or Dare: turns pass around the room, the phone hands out the prompt. */
object TodGame : PlayzoGame {

    override val info = GameInfo(
        id = "tod",
        nameAr = "صراحة أو تحدي",
        nameEn = "Truth or Dare",
        descAr = "الدور بيلف على الروم. تختار صراحة أو تحدي والموبايل بيسأل.",
        descEn = "Turns go round the room. Pick truth or dare and the phone sets it.",
        category = GameCategory.Party,
        minPlayers = 2,
        maxPlayers = 8,
        accent = NeonPurple,
        rulesAr = listOf("الدور بيلف على اللاعبين بالترتيب.", "اللي عليه الدور يختار صراحة أو تحدي.", "الموبايل بيدّي السؤال أو التحدي، وبعد ما تخلص الدور بيعدّي."),
        rulesEn = listOf("Turns go round the room in order.", "The player whose turn it is picks truth or dare.", "The phone sets the question, and done passes the turn.")
    )

    @Composable
    private fun KindCard(
        text: String,
        glyph: String,
        accent: androidx.compose.ui.graphics.Color,
        enabled: Boolean,
        modifier: Modifier = Modifier,
        onClick: () -> Unit
    ) {
        TiltCard(
            modifier = modifier
                .clip(RoundedCornerShape(20.dp))
                .background(if (enabled) accent.a(0.22f) else CardBg.a(0.45f)),
            tilt = false,
            onClick = { if (enabled) onClick() }
        ) {
            Column(
                Modifier.fillMaxWidth().padding(vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(glyph, fontSize = 24.sp)
                Spacer(Modifier.height(6.dp))
                Text(text, style = Type.body, color = Ink, fontWeight = FontWeight.Bold)
            }
        }
    }

    @Composable
    override fun Screen(t: Txt, vm: AppViewModel, room: Room, myUid: String?) {
        val ar = t.isAr
        val players = room.ordered()
        val isHost = room.host == myUid
        val round = room.round.coerceAtLeast(1)
        val turnSeat = TodLogic.turn(round, players.size)
        val current = players.getOrNull(turnSeat)
        val mineTurn = current?.uid == myUid
        val mine = room.player(myUid)
        val kind = TodLogic.kindOf(mine?.get("pick$round"))
        val seed = (round * 37 + (current?.seat ?: 0) * 11)
        val done = (mine?.get("done$round") ?: "").isNotBlank()

        // The round ends when the player whose turn it is finishes, and only the host may write
        // that. Watching the host's own flag instead stalled the game whenever somebody else
        // held the turn.
        val turnDone = (current?.get("done$round") ?: "").isNotBlank()
        LaunchedEffect(round, turnDone, room.phase) {
            if (room.phase == "play" && turnDone && isHost) vm.setMeta("round", round + 1)
        }

        GameShell(
            title = if (ar) "صراحة أو تحدي" else "Truth or Dare",
            subtitle = when {
                room.phase == "result" -> if (ar) "خلصت" else "Match over"
                current == null -> if (ar) "بنجهز اللعبة" else "Setting up"
                mineTurn -> if (ar) "دورك إنت" else "Your turn"
                else -> if (ar) "دور ${current.name}" else "${current.name}'s turn"
            },
            onExit = vm::leave,
            accent = info.accent,
            rules = if (ar) info.rulesAr else info.rulesEn
        ) {
            PlayerBar(players, myUid, current?.uid)
            Spacer(Modifier.height(14.dp))

            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        when {
                            kind == "truth" -> if (ar) "صراحة" else "Truth"
                            kind == "dare" -> if (ar) "تحدي" else "Dare"
                            else -> if (ar) "اختار" else "Choose"
                        },
                        style = Type.caption,
                        color = if (kind == "dare") Cyan else NeonPurple
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (kind.isBlank()) {
                            if (ar) "صراحة ولا تحدي؟" else "Truth or dare?"
                        } else {
                            TodLogic.prompt(kind, seed, ar)
                        },
                        style = Type.title,
                        color = Ink
                    )
                }
            }
            Spacer(Modifier.height(14.dp))

            if (mineTurn) {
                if (kind.isBlank()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KindCard(if (ar) "صراحة" else "Truth", "✋", NeonPurple, true, Modifier.weight(1f)) {
                            vm.setMyField("pick$round", "truth")
                        }
                        KindCard(if (ar) "تحدي" else "Dare", "⚡", Cyan, true, Modifier.weight(1f)) {
                            vm.setMyField("pick$round", "dare")
                        }
                    }
                } else if (!done) {
                    TiltCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Mint.a(0.24f)),
                        tilt = false,
                        onClick = { vm.setMyField("done$round", "1") }
                    ) {
                        Box(Modifier.fillMaxWidth().padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                            Text(if (ar) "عملتها، الدور اللي بعدي" else "Done, next turn", style = Type.body, color = Ink, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    WaitLine(if (ar) "مستنيين الدور الجاي" else "Waiting for the next turn")
                }
            } else {
                WaitLine(
                    if (current == null) (if (ar) "لحظة" else "One moment")
                    else if (ar) "${current.name} بيختار" else "${current.name} is choosing"
                )
            }

            Spacer(Modifier.height(12.dp))
            TiltCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CardBg.a(0.45f)),
                tilt = false,
                onClick = { if (isHost) vm.setMeta("round", round + 1) }
            ) {
                Box(Modifier.fillMaxWidth().padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                    Text(
                        if (ar) "دور جديد" else "New turn",
                        style = Type.caption,
                        color = if (isHost) Muted else Muted.a(0.4f)
                    )
                }
            }
        }
    }

    @Composable
    override fun Solo(t: Txt, onExit: () -> Unit) {
        val ar = t.isAr
        var round by remember { mutableStateOf(1) }
        var players by remember { mutableStateOf(3) }
        var kind by remember { mutableStateOf("") }
        val turnSeat = TodLogic.turn(round, players)
        val seed = round * 37 + turnSeat * 11

        GameShell(
            title = if (ar) "صراحة أو تحدي" else "Truth or Dare",
            subtitle = if (ar) "الدور على اللاعب ${turnSeat + 1}" else "Player ${turnSeat + 1}'s turn",
            onExit = onExit,
            accent = info.accent,
            rules = if (ar) info.rulesAr else info.rulesEn
        ) {
            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (kind.isBlank()) (if (ar) "صراحة ولا تحدي؟" else "Truth or dare?")
                        else TodLogic.prompt(kind, seed, ar),
                        style = Type.title,
                        color = Ink
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            if (kind.isBlank()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KindCard(if (ar) "صراحة" else "Truth", "✋", NeonPurple, true, Modifier.weight(1f)) { kind = "truth" }
                    KindCard(if (ar) "تحدي" else "Dare", "⚡", Cyan, true, Modifier.weight(1f)) { kind = "dare" }
                }
            } else {
                TiltCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Mint.a(0.24f)),
                    tilt = false,
                    onClick = {
                        round += 1
                        kind = ""
                    }
                ) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                        Text(if (ar) "عملتها، الدور اللي بعدي" else "Done, next turn", style = Type.body, color = Ink, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(2, 3, 4).forEach { n ->
                    TiltCard(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (players == n) Purple.a(0.3f) else CardBg.a(0.45f)),
                        tilt = false,
                        onClick = {
                            players = n
                            round = 1
                            kind = ""
                        }
                    ) {
                        Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                            Text("$n", style = Type.caption, color = if (players == n) Ink else Muted, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            WaitLine(if (ar) "لاعبين على نفس الموبايل" else "Players share this phone")
        }
    }
}

package com.hero3mk.playzo.games.hangman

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
import com.hero3mk.playzo.ui.TiltCard
import com.hero3mk.playzo.ui.Type
import com.hero3mk.playzo.ui.WaitLine

/** Hangman: six wrong letters and you are out. The host picks the word. */
object HangmanGame : PlayzoGame {

    private val ALPHABET_EN = "ABCDEFGHIJKLMNOPQRSTUVWXYZ".toList()
    private val ALPHABET_AR = "ابتثجحخدذرزسشصضطظعغفقكلمنهوي".uppercase().toList()

    override val info = GameInfo(
        id = "hangman",
        nameAr = "المشنقة",
        nameEn = "Hangman",
        descAr = "٦ حروف غلط وتخرج. اللي يخلص الكلمة الأول بيكسب.",
        descEn = "Six wrong letters and you are out. First to finish the word wins.",
        category = GameCategory.Words,
        minPlayers = 2,
        maxPlayers = 4,
        accent = Mint,
        rulesAr = listOf("صاحب الروم بيختار كلمة، وإنت بتخمّن حرف حرف.", "٦ حروف غلط وتخرج من الجولة.", "اللي يخلّص الكلمة الأول يكسب."),
        rulesEn = listOf("The host picks a word and you guess it letter by letter.", "Six wrong letters and you are out.", "First to finish the word wins.")
    )

    @Composable
    override fun Screen(t: Txt, vm: AppViewModel, room: Room, myUid: String?) {
        val ar = t.isAr
        val mine = room.player(myUid)
        val word = room.letter
        val isHost = room.host == myUid
        val letters = mine?.get("letters") ?: ""

        // The host sets the word as soon as the match starts.
        LaunchedEffect(room.phase, word) {
            if (room.phase == "play" && word.isBlank() && isHost) {
                vm.setMeta("letter", HangmanLogic.pick(ar))
            }
        }

        val solved = word.isNotBlank() && HangmanLogic.solved(word, letters)
        val lost = word.isNotBlank() && HangmanLogic.lost(word, letters)

        // Whoever solves the word first wins, but only the host's phone may write the result.
        // The host therefore watches every seat, not just its own: checking its own letters
        // alone left the match hanging whenever somebody else got there first.
        val solver = if (word.isBlank()) null else
            room.players.firstOrNull { HangmanLogic.solved(word, it.get("letters")) }
        val everyoneOut = word.isNotBlank() && room.players.all { HangmanLogic.lost(word, it.get("letters")) }

        LaunchedEffect(solver?.uid, everyoneOut, room.phase) {
            if (room.phase == "play" && isHost) {
                if (solver != null) {
                    vm.setMeta("winner", solver.uid)
                    vm.setMeta("phase", "result")
                } else if (everyoneOut) {
                    vm.setMeta("winner", "draw")
                    vm.setMeta("phase", "result")
                }
            }
        }

        GameShell(
            title = if (ar) "المشنقة" else "Hangman",
            subtitle = when {
                room.phase == "result" -> if (ar) "خلصت" else "Match over"
                word.isBlank() -> if (ar) "صاحب الروم بيختار كلمة" else "The host is picking a word"
                else -> if (ar) "٦ غلطات وتخرج" else "Six wrong letters and you are out"
            },
            onExit = vm::leave,
            accent = info.accent,
            rules = if (ar) info.rulesAr else info.rulesEn
        ) {
            PlayerBar(room.ordered(), myUid, null)
            Spacer(Modifier.height(14.dp))

            if (room.phase == "result") {
                val winner = room.players.firstOrNull { it.uid == (room.players.firstOrNull { p -> HangmanLogic.solved(word, p.get("letters")) }?.uid ?: "") }
                GameResult(
                    title = winner?.name ?: (if (ar) "محدش" else "Nobody"),
                    detail = if (ar) "الكلمة كانت $word" else "The word was $word",
                    accent = Mint,
                    canRematch = isHost,
                    onRematch = vm::backToLobby,
                    onExit = vm::leave,
            ar = ar
        )
            } else {
                GlassCard(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.fillMaxWidth().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            if (word.isBlank()) "· · ·" else HangmanLogic.revealed(word, letters),
                            style = Type.display,
                            color = Ink
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "${HangmanLogic.MAX_WRONG - HangmanLogic.wrongCount(word, letters)} / ${HangmanLogic.MAX_WRONG}",
                            style = Type.caption,
                            color = if (lost) NeonPurple else Cyan
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (solved || lost) {
                    WaitLine(
                        if (solved) (if (ar) "خلّصت الكلمة، استنى الباقي" else "You finished it, waiting for the others")
                        else (if (ar) "خرجت، استنى الباقي" else "You are out, waiting for the others")
                    )
                } else {
                    val alphabet = if (ar) ALPHABET_AR else ALPHABET_EN
                    alphabet.chunked(7).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { ch ->
                                val used = ch in HangmanLogic.normalise(letters)
                                TiltCard(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (used) CardBg.a(0.3f) else CardBg.a(0.7f)),
                                    onClick = {
                                        if (!used && word.isNotBlank()) {
                                            vm.setMyField("letters", HangmanLogic.normalise(letters + ch))
                                        }
                                    },
                                    tilt = false,
                                    scaleTo = 0.92f
                                ) {
                                    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            ch.toString(),
                                            style = Type.body,
                                            color = if (used) Muted.a(0.5f) else Ink,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
            }
        }
    }

    @Composable
    override fun Solo(t: Txt, onExit: () -> Unit) {
        val ar = t.isAr
        var word by remember { mutableStateOf(HangmanLogic.pick(ar)) }
        var letters by remember { mutableStateOf("") }
        var wins by remember { mutableStateOf(0) }
        val solved = HangmanLogic.solved(word, letters)
        val lost = HangmanLogic.lost(word, letters)

        GameShell(
            title = if (ar) "المشنقة" else "Hangman",
            subtitle = if (ar) "كلمة عشوائية · ٦ غلطات" else "A random word · six mistakes",
            onExit = onExit,
            accent = info.accent,
            rules = if (ar) info.rulesAr else info.rulesEn
        ) {
            GlassCard(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.fillMaxWidth().padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(HangmanLogic.revealed(word, letters), style = Type.display, color = Ink)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "${HangmanLogic.MAX_WRONG - HangmanLogic.wrongCount(word, letters)} / ${HangmanLogic.MAX_WRONG}",
                        style = Type.caption,
                        color = if (lost) NeonPurple else Cyan
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            if (solved || lost) {
                GameResult(
                    title = if (solved) (if (ar) "كسبت" else "You got it") else (if (ar) "خسرت" else "Out of tries"),
                    detail = if (ar) "الكلمة كانت $word" else "The word was $word",
                    accent = if (solved) Mint else NeonPurple,
                    canRematch = true,
                    onRematch = {
                        if (solved) wins += 1
                        word = HangmanLogic.pick(ar)
                        letters = ""
                    },
                    onExit = onExit,
            ar = ar
        )
            } else {
                val alphabet = if (ar) ALPHABET_AR else ALPHABET_EN
                alphabet.chunked(7).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { ch ->
                            val used = ch in HangmanLogic.normalise(letters)
                            TiltCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (used) CardBg.a(0.3f) else CardBg.a(0.7f)),
                                onClick = { if (!used) letters = HangmanLogic.normalise(letters + ch) },
                                tilt = false,
                                scaleTo = 0.92f
                            ) {
                                Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        ch.toString(),
                                        style = Type.body,
                                        color = if (used) Muted.a(0.5f) else Ink,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }
        }
    }
}

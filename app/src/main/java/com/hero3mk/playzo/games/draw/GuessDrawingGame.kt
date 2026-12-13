package com.hero3mk.playzo.games.draw

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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

/** Guess the Drawing: the host draws, the room guesses, first correct answer takes it. */
object GuessDrawingGame : PlayzoGame {

    override val info = GameInfo(
        id = "draw",
        nameAr = "ارسم وخمّن",
        nameEn = "Guess the Drawing",
        descAr = "صاحب الروم بيرسم كلمة والروم بتخمّن. أول واحد يكتبها صح يكسب.",
        descEn = "The host draws a word and the room guesses. First correct answer wins.",
        category = GameCategory.Drawing,
        minPlayers = 2,
        maxPlayers = 8,
        accent = Cyan,
        rulesAr = listOf("صاحب الروم بيرسم كلمة على الشاشة.", "الباقي بيخمّنوا في السر، وأول إجابة صح تاخد الجولة.", "الرسم بيتنقل لكل الأجهزة stroke بشرة."),
        rulesEn = listOf("The host draws a word on the board.", "Everyone else guesses in secret; the first correct answer wins.", "Strokes travel to every phone as they are drawn.")
    )

    @Composable
    private fun Board(
        strokes: List<List<DrawLogic.Pt>>,
        accent: Color,
        modifier: Modifier = Modifier,
        onStroke: ((List<DrawLogic.Pt>) -> Unit)? = null
    ) {
        val live = remember { mutableStateListOf<List<Offset>>() }
        var current by remember { mutableStateOf(emptyList<Offset>()) }
        Box(
            modifier
                .aspectRatio(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(CardBg.copy(alpha = 0.55f))
                .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
                .then(
                    if (onStroke == null) Modifier else Modifier.pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { current = listOf(it) },
                            onDrag = { change, _ ->
                                change.consume()
                                current = current + change.position
                            },
                            onDragEnd = {
                                if (current.size > 1) {
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val h = size.height.toFloat().coerceAtLeast(1f)
                                    live.add(current)
                                    onStroke(current.map { DrawLogic.Pt(it.x / w, it.y / h) })
                                }
                                current = emptyList()
                            }
                        )
                    }
                )
        ) {
            Canvas(Modifier.fillMaxSize()) {
                fun path(points: List<Offset>) {
                    for (i in 1 until points.size) {
                        drawLine(
                            color = Ink,
                            start = points[i - 1],
                            end = points[i],
                            strokeWidth = 7f,
                            cap = StrokeCap.Round
                        )
                    }
                }
                strokes.forEach { stroke ->
                    val pts = stroke.map { Offset(it.x * size.width, it.y * size.height) }
                    path(pts)
                }
                live.forEach { path(it) }
                path(current)
            }
        }
    }

    @Composable
    override fun Screen(t: Txt, vm: AppViewModel, room: Room, myUid: String?) {
        val ar = t.isAr
        val players = room.ordered()
        val isHost = room.host == myUid
        val mine = room.player(myUid)
        val word = room.letter
        val strokes = remember(room.draw) { DrawLogic.decode(room.draw) }
        var typed by remember(word) { mutableStateOf("") }

        LaunchedEffect(room.phase, word) {
            if (room.phase == "play" && word.isBlank() && isHost) {
                vm.setMeta("letter", DrawLogic.pick(ar, (System.currentTimeMillis() / 1000).toInt()))
            }
        }
        LaunchedEffect(word, players.map { it.uid + (it.get("guess") ?: "") }, room.phase) {
            if (room.phase == "play" && word.isNotBlank() && isHost) {
                val winner = players.firstOrNull { DrawLogic.solved(word, it.get("guess")) }
                if (winner != null) {
                    vm.setMeta("winner", winner.uid)
                    vm.setMeta("phase", "result")
                }
            }
        }

        GameShell(
            title = if (ar) "ارسم وخمّن" else "Guess the Drawing",
            subtitle = when {
                room.phase == "result" -> if (ar) "خلصت" else "Round over"
                word.isBlank() -> if (ar) "بنجهز كلمة" else "Picking a word"
                isHost -> if (ar) "إنت اللي بترسم: $word" else "You are drawing: $word"
                else -> if (ar) "الكلمة ${word.length} حروف" else "${word.length} letters"
            },
            onExit = vm::leave,
            accent = info.accent,
            rules = if (ar) info.rulesAr else info.rulesEn
        ) {
            PlayerBar(players, myUid, null)
            Spacer(Modifier.height(12.dp))

            if (room.phase == "result") {
                val winner = players.firstOrNull { DrawLogic.solved(word, it.get("guess")) }
                GameResult(
                    title = winner?.name ?: (if (ar) "محدش" else "Nobody"),
                    detail = if (ar) "الكلمة كانت $word" else "The word was $word",
                    accent = Cyan,
                    canRematch = isHost,
                    onRematch = vm::backToLobby,
                    onExit = vm::leave,
            ar = ar,
            style = "brush"
        )
            } else {
                GlassCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                        Board(
                            strokes = strokes,
                            accent = Cyan,
                            onStroke = if (isHost) {
                                { s: List<DrawLogic.Pt> ->
                                    val all = ArrayList<List<DrawLogic.Pt>>(strokes)
                                    all.add(s)
                                    vm.setMeta("draw", DrawLogic.encode(all))
                                }
                            } else null
                        )
                        if (isHost) {
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TiltCard(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(CardBg.copy(alpha = 0.5f)),
                                    tilt = false,
                                    onClick = { vm.setMeta("draw", "") }
                                ) {
                                    Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                        Text(if (ar) "امسح" else "Clear", style = Type.caption, color = Muted)
                                    }
                                }
                                TiltCard(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(NeonPurple.copy(alpha = 0.28f)),
                                    tilt = false,
                                    onClick = {
                                        vm.setMeta("letter", DrawLogic.pick(ar, (System.currentTimeMillis() / 1000).toInt()))
                                        vm.setMeta("draw", "")
                                    }
                                ) {
                                    Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                        Text(if (ar) "كلمة تانية" else "New word", style = Type.caption, color = Ink)
                                    }
                                }
                            }
                        } else {
                            Spacer(Modifier.height(10.dp))
                            val submitted = mine?.get("guess") ?: ""
                            if (submitted.isBlank()) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(CardBg.copy(alpha = 0.65f))
                                        .border(1.dp, Cyan.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                                        .padding(horizontal = 14.dp, vertical = 14.dp)
                                ) {
                                    if (typed.isEmpty()) Text("…", style = Type.body, color = Muted)
                                    BasicTextField(
                                        value = typed,
                                        onValueChange = { typed = it.take(24) },
                                        singleLine = true,
                                        textStyle = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = {
                                            if (typed.isNotBlank()) vm.setMyField("guess", typed)
                                        }),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                TiltCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Cyan.copy(alpha = 0.26f)),
                                    tilt = false,
                                    onClick = { if (typed.isNotBlank()) vm.setMyField("guess", typed) }
                                ) {
                                    Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                                        Text(if (ar) "خمّن" else "Guess", style = Type.body, color = Ink, fontWeight = FontWeight.Bold)
                                    }
                                }
                            } else {
                                WaitLine(if (ar) "خمّنت: $submitted" else "Your guess: $submitted")
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    override fun Solo(t: Txt, onExit: () -> Unit) {
        val ar = t.isAr
        val rounds = 5
        var round by remember { mutableStateOf(1) }
        var score by remember { mutableStateOf(0) }
        var seed by remember { mutableStateOf(3) }
        var chosen by remember { mutableStateOf("") }
        val glyph = DrawLogic.glyph(seed)
        val options = DrawLogic.options(glyph, seed, ar)
        val answer = DrawLogic.name(glyph, ar)
        val done = round > rounds

        GameShell(
            title = if (ar) "ارسم وخمّن" else "Guess the Drawing",
            subtitle = if (done) (if (ar) "خلصت" else "Match over")
            else if (ar) "جولة $round من $rounds · $score صح" else "Round $round of $rounds · $score right",
            onExit = onExit,
            accent = info.accent,
            rules = if (ar) info.rulesAr else info.rulesEn
        ) {
            if (done) {
                GameResult(
                    title = if (ar) "$score من $rounds" else "$score of $rounds",
                    detail = if (ar) "خلصت الجولات" else "All rounds played",
                    accent = Cyan,
                    canRematch = true,
                    onRematch = { round = 1; score = 0; chosen = ""; seed = 3 },
                    onExit = onExit,
            ar = ar,
            style = "brush"
        )
            } else {
                GlassCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                        Board(strokes = glyph.strokes, accent = Mint)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    options.chunked(2).forEach { pair ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { opt ->
                                val picked = chosen == opt
                                val right = picked && opt == answer
                                val wrong = picked && opt != answer
                                TiltCard(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            when {
                                                right -> Mint.copy(alpha = 0.3f)
                                                wrong -> NeonPurple.copy(alpha = 0.25f)
                                                else -> CardBg.copy(alpha = 0.6f)
                                            }
                                        ),
                                    tilt = false,
                                    onClick = {
                                        if (chosen.isEmpty()) {
                                            chosen = opt
                                            if (opt == answer) score += 1
                                        }
                                    }
                                ) {
                                    Box(Modifier.fillMaxWidth().padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                                        Text(opt, style = Type.body, color = Ink, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
                if (chosen.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    TiltCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Cyan.copy(alpha = 0.26f)),
                        tilt = false,
                        onClick = {
                            round += 1
                            chosen = ""
                            seed += 2
                        }
                    ) {
                        Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                            Text(
                                if (round >= rounds) (if (ar) "شوف النتيجة" else "See the result")
                                else (if (ar) "اللي بعدها" else "Next"),
                                style = Type.body, color = Ink, fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

package com.hero3mk.playzo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hero3mk.playzo.CATS
import com.hero3mk.playzo.ROUND_SECONDS
import com.hero3mk.playzo.Room
import com.hero3mk.playzo.StopLogic
import com.hero3mk.playzo.Words
import com.hero3mk.playzo.Txt
import kotlinx.coroutines.delay

@Composable
fun StopScreen(
    t: Txt,
    room: Room,
    myUid: String?,
    onSubmit: (List<String>) -> Unit,
    onFinish: () -> Unit,
    onNext: () -> Unit,
    onAgain: () -> Unit,
    onLeave: () -> Unit
) {
    val isHost = myUid != null && room.host == myUid
    when (room.phase) {
        "review" -> ReviewPhase(t, room, myUid, isHost, onNext)
        "result" -> ResultPhase(t, room, myUid, isHost, onAgain, onLeave)
        else -> InputPhase(t, room, myUid, isHost, onSubmit, onFinish)
    }
}

@Composable
private fun InputPhase(
    t: Txt,
    room: Room,
    myUid: String?,
    isHost: Boolean,
    onSubmit: (List<String>) -> Unit,
    onFinish: () -> Unit
) {
    var now by remember(room.round) { mutableStateOf(System.currentTimeMillis()) }
    var sent by remember(room.round) { mutableStateOf(false) }
    val values = remember(room.round) { mutableStateListOf("", "", "", "", "") }

    LaunchedEffect(room.round, room.endsAt) {
        while (true) {
            now = System.currentTimeMillis()
            if (room.endsAt > 0L && now >= room.endsAt) break
            delay(200L)
        }
    }

    val over = room.endsAt > 0L && now >= room.endsAt
    val left = if (room.endsAt <= 0L) ROUND_SECONDS else ((room.endsAt - now) / 1000L).toInt().coerceAtLeast(0)
    val already = sent || (myUid != null && room.answers.containsKey(myUid))

    LaunchedEffect(over, isHost, room.round) {
        if (over && isHost) onFinish()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(t.roundLabel + " " + room.round + "/" + room.rounds, color = Muted, fontSize = 14.sp)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(CardBg)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    t.letterLabel + "  " + room.letter,
                    color = Gold,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                "" + left + t.secs,
                color = if (left <= 10) MaterialTheme.colorScheme.error else Mint,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(18.dp))

        var anyBad = false
        for (i in 0 until CATS) {
            val prob = StopLogic.problem(values[i], room.letter, i) { c, w -> Words.has(c, w) }
            if (prob != null) anyBad = true
            OutlinedTextField(
                value = values[i],
                onValueChange = { if (!already && !over) values[i] = it },
                label = { Text(t.cats[i]) },
                singleLine = true,
                enabled = !already && !over,
                isError = prob != null,
                modifier = Modifier.fillMaxWidth()
            )
            if (prob != null) {
                Text(
                    problemText(t, prob, i),
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 12.sp
                )
            }
            Spacer(Modifier.height(10.dp))
        }

        Spacer(Modifier.height(6.dp))
        if (already) {
            Text(t.submitted, color = Mint, fontSize = 15.sp)
            Spacer(Modifier.height(4.dp))
            Text(t.waitingOthers, color = Muted, fontSize = 13.sp)
        } else {
            Button(
                onClick = {
                    sent = true
                    onSubmit(values.toList())
                },
                enabled = !over && !anyBad,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Mint,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(t.submit, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ReviewPhase(t: Txt, room: Room, myUid: String?, isHost: Boolean, onNext: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp)
    ) {
        Text(t.roundDone, color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(t.letterLabel + " " + room.letter, color = Gold, fontSize = 14.sp)
        Spacer(Modifier.height(16.dp))

        room.players.forEach { p ->
            val marks = room.marksFor(room.round, p.uid)
            val answers = room.answers[p.uid] ?: List(CATS) { "" }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (p.uid == myUid) CardHi else CardBg)
                    .padding(14.dp)
            ) {
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(p.name, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("+" + marks.sum(), color = Mint, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(8.dp))
                    for (i in 0 until CATS) {
                        val answer = answers.getOrNull(i) ?: ""
                        val shown = if (answer.isBlank()) t.emptyAnswer else answer
                        val pts = marks.getOrNull(i) ?: 0
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                t.cats[i] + ": " + shown,
                                color = if (answer.isBlank()) Muted else Ink,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "" + pts,
                                color = if (pts > 0) Mint else Muted,
                                fontSize = 13.sp
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        if (isHost) {
            Button(
                onClick = onNext,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Mint,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(if (room.round >= room.rounds) t.seeResults else t.nextRound, fontWeight = FontWeight.Bold)
            }
        } else {
            Text(t.waitingHost, color = Muted, fontSize = 14.sp)
        }
    }
}

@Composable
private fun ResultPhase(
    t: Txt,
    room: Room,
    myUid: String?,
    isHost: Boolean,
    onAgain: () -> Unit,
    onLeave: () -> Unit
) {
    val ranked = room.players.sortedByDescending { room.totalFor(it.uid) }
    val pop = punch(1)
    Box(Modifier.fillMaxSize()) {
        Confetti(Modifier.fillMaxSize(), trigger = 1)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 28.dp)
    ) {
        Text(
            t.finalTitle,
            color = Ink,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.graphicsLayer {
                scaleX = pop
                scaleY = pop
            }
        )
        Spacer(Modifier.height(18.dp))
        ranked.forEachIndexed { index, p ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (p.uid == myUid) CardHi else CardBg)
                    .padding(16.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        "" + (index + 1) + ". " + p.name,
                        color = if (index == 0) Gold else Ink,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        countUp(room.totalFor(p.uid)).toString() + " " + t.points,
                        color = Mint,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(Modifier.height(22.dp))
        if (isHost) {
            Button(
                onClick = onAgain,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Mint,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(t.playAgain, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onLeave) { Text(t.leave, color = Muted) }
    }
    }
}

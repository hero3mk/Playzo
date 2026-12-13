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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hero3mk.playzo.CATS
import com.hero3mk.playzo.ROUNDS
import com.hero3mk.playzo.ROUND_SECONDS
import com.hero3mk.playzo.StopLogic
import com.hero3mk.playzo.Words
import com.hero3mk.playzo.Txt
import kotlinx.coroutines.delay

/**
 * One training round on this phone, no room and no network.
 * Lets the player feel the timer and the scoring before four phones are involved.
 */
@Composable
fun SoloScreen(t: Txt, onExit: () -> Unit) {
    var phase by remember { mutableStateOf("input") }
    var round by remember { mutableStateOf(1) }
    var letter by remember { mutableStateOf(StopLogic.pickLetter()) }
    var endsAt by remember { mutableStateOf(System.currentTimeMillis() + ROUND_SECONDS * 1000L) }
    var total by remember { mutableStateOf(0) }
    var marks by remember { mutableStateOf(List(CATS) { 0 }) }
    var saved by remember { mutableStateOf(List(CATS) { "" }) }
    val values = remember(round) { mutableStateListOf("", "", "", "", "") }
    var now by remember(round) { mutableStateOf(System.currentTimeMillis()) }

    fun finish() {
        val m = (0 until CATS).map { i ->
            val ok = StopLogic.problem(values[i], letter, i) { c, w -> Words.has(c, w) } == null
            if (ok && values[i].isNotBlank()) 10 else 0
        }
        marks = m
        saved = values.toList()
        total += m.sum()
        phase = if (round >= ROUNDS) "result" else "review"
    }

    LaunchedEffect(round, endsAt) {
        while (true) {
            now = System.currentTimeMillis()
            if (now >= endsAt) break
            delay(200L)
        }
    }

    val left = ((endsAt - now) / 1000L).toInt().coerceAtLeast(0)
    val over = now >= endsAt

    LaunchedEffect(over, phase, round) {
        if (over && phase == "input") finish()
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
            Text(t.practice, color = Muted, fontSize = 14.sp)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(CardBg)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    t.letterLabel + "  " + letter,
                    color = Gold,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                if (phase == "input") "" + left + t.secs else t.roundLabel + " " + round + "/" + ROUNDS,
                color = if (left <= 10 && phase == "input") MaterialTheme.colorScheme.error else Mint,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(18.dp))

        if (phase == "input") {
            var anyBad = false
            for (i in 0 until CATS) {
                val prob = StopLogic.problem(values[i], letter, i) { c, w -> Words.has(c, w) }
                if (prob != null) anyBad = true
                OutlinedTextField(
                    value = values[i],
                    onValueChange = { if (!over) values[i] = it },
                    label = { Text(t.cats[i]) },
                    singleLine = true,
                    enabled = !over,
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
            Button(
                onClick = { finish() },
                enabled = !over && !anyBad,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Mint,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(t.submit, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
        } else {
            saved.forEachIndexed { i, answer ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        t.cats[i] + ": " + (if (answer.isBlank()) t.emptyAnswer else answer),
                        color = if (answer.isBlank()) Muted else Ink,
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "" + (marks.getOrNull(i) ?: 0),
                        color = if ((marks.getOrNull(i) ?: 0) > 0) Mint else Muted,
                        fontSize = 14.sp
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(CardBg)
                    .padding(16.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(t.total, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(
                        total.toString() + " " + t.points,
                        color = Mint,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            if (phase == "review") {
                Button(
                    onClick = {
                        round += 1
                        letter = StopLogic.pickLetter()
                        endsAt = System.currentTimeMillis() + ROUND_SECONDS * 1000L
                        phase = "input"
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Mint,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(t.nextRound, fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = {
                        round = 1
                        letter = StopLogic.pickLetter()
                        endsAt = System.currentTimeMillis() + ROUND_SECONDS * 1000L
                        total = 0
                        marks = List(CATS) { 0 }
                        saved = List(CATS) { "" }
                        phase = "input"
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Mint,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(t.playAgain, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        TextButton(onClick = onExit) { Text(t.leave, color = Muted) }
    }
}

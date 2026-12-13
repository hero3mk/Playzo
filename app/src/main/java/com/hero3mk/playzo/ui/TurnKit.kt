package com.hero3mk.playzo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hero3mk.playzo.Player
import com.hero3mk.playzo.Txt

/** The frame every game screen shares: a way back, the name, and the state of the match. */
@Composable
fun GameShell(
    title: String,
    subtitle: String,
    onExit: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        TextButton(onClick = onExit) { Text("‹  " + title, style = Type.body, color = NeonPurple) }
        Spacer(Modifier.height(2.dp))
        Text(subtitle, style = Type.caption, color = Muted)
        Spacer(Modifier.height(16.dp))
        content()
        Spacer(Modifier.height(20.dp))
    }
}

/** Who is playing, and whose turn it is. */
@Composable
fun PlayerBar(players: List<Player>, myUid: String?, activeUid: String?) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        players.forEach { p ->
            val active = p.uid == activeUid
            Row(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (active) Purple.copy(alpha = 0.22f) else CardBg.copy(alpha = 0.55f)
                    )
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NameAvatar(p.name, 30.dp)
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        if (p.uid == myUid) p.name + " ·" else p.name,
                        style = Type.caption,
                        color = if (active) Ink else Muted,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                    )
                    if (active) {
                        Text("TURN", style = Type.section, color = Cyan)
                    }
                }
            }
        }
    }
}

/** The end of a match, with the two things you can do about it. */
@Composable
fun GameResult(
    title: String,
    detail: String,
    accent: Color,
    canRematch: Boolean,
    onRematch: () -> Unit,
    onExit: () -> Unit,
    won: Boolean = true
) {
    val pop = punch(1)
    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (won) com.hero3mk.playzo.Sound.win() else com.hero3mk.playzo.Sound.lose()
    }
    Box(Modifier.fillMaxWidth()) {
        Confetti(Modifier.fillMaxWidth().height(220.dp), trigger = 1)
        Column(Modifier.fillMaxWidth()) {
            GlassCard(Modifier.fillMaxWidth(), tint = accent.copy(alpha = 0.12f)) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                        .graphicsLayerScale(pop),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(title, style = Type.display, color = Ink)
                    Spacer(Modifier.height(6.dp))
                    Text(detail, style = Type.body, color = accent)
                }
            }
            Spacer(Modifier.height(14.dp))
            if (canRematch) {
                Button(
                    onClick = onRematch,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Bg)
                ) { Text("↺", style = Type.title, fontWeight = FontWeight.Black) }
                Spacer(Modifier.height(10.dp))
            }
            Button(
                onClick = onExit,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CardBg.copy(alpha = 0.7f), contentColor = Ink)
            ) { Text("←", style = Type.title, fontWeight = FontWeight.Black) }
        }
    }
}

/** Scale helper so a result can land with weight. */
internal fun Modifier.graphicsLayerScale(scale: Float): Modifier =
    this.then(Modifier.graphicsLayer { scaleX = scale; scaleY = scale })

/** A line of text telling you it is not your turn. */
@Composable
fun WaitLine(text: String) {
    Text(text, style = Type.caption, color = Muted, modifier = Modifier.padding(top = 10.dp))
}

/** Big, tappable letter tiles used by the word games. */
@Composable
fun LetterKey(letter: String, used: Boolean, accent: Color, onClick: () -> Unit) {
    TiltCard(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (used) CardBg.copy(alpha = 0.35f) else CardBg.copy(alpha = 0.75f)),
        onClick = { if (!used) onClick() },
        tilt = false,
        scaleTo = 0.92f
    ) {
        Box(Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
            Text(
                letter,
                style = Type.title,
                color = if (used) Muted.copy(alpha = 0.5f) else accent
            )
        }
    }
}

/** Gradient used by every board, so the games feel like one family. */
internal val boardBrush: Brush = Brush.verticalGradient(listOf(CardBg.copy(alpha = 0.72f), Bg2.copy(alpha = 0.72f)))

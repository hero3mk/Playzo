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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

/**
 * The frame every game screen shares: a way back, the name, the state of the match, its own
 * accent, an instructions sheet, an optional clock and an optional scoreboard.
 */
@Composable
fun GameShell(
    title: String,
    subtitle: String,
    onExit: () -> Unit,
    accent: Color = NeonPurple,
    rules: List<String> = emptyList(),
    timerEndsAt: Long? = null,
    /** Host only: end the match where it stands, so a round nobody answers cannot trap the room. */
    onEndMatch: (() -> Unit)? = null,
    ar: Boolean = false,
    scoreboard: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    var showRules by remember { mutableStateOf(false) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var left by remember(timerEndsAt) {
        mutableStateOf(if (timerEndsAt == null) 0L else ((timerEndsAt - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L))
    }
    LaunchedEffect(timerEndsAt) {
        if (timerEndsAt == null) return@LaunchedEffect
        while (true) {
            val s2 = ((timerEndsAt - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
            left = s2
            if (s2 <= 0L) break
            delay(500)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onExit, modifier = Modifier.weight(1f)) {
                Text("‹  " + title, style = Type.body, color = NeonPurple)
            }
            if (timerEndsAt != null) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (left <= 10L) Rose.a(0.22f) else accent.a(0.16f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        String.format("%d:%02d", left / 60L, left % 60L),
                        style = Type.caption,
                        color = if (left <= 10L) Rose else accent,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.width(8.dp))
            }
            // The sound switch sits in every game's header, so it is never a hunt.
            var soundOn by remember { mutableStateOf(!com.hero3mk.playzo.Sound.muted) }
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (soundOn) accent.a(0.18f) else CardBg.a(0.6f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        soundOn = !soundOn
                        com.hero3mk.playzo.Sound.setMuted(ctx, !soundOn)
                        if (soundOn) com.hero3mk.playzo.Sound.tap()
                    }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    if (soundOn) "🔊" else "🔇",
                    style = Type.caption,
                    color = if (soundOn) accent else Muted
                )
            }
            Spacer(Modifier.width(8.dp))
            if (onEndMatch != null) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Rose.a(0.16f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onEndMatch() }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        if (ar) "إنهاء" else "End",
                        style = Type.caption,
                        color = Rose
                    )
                }
                Spacer(Modifier.width(8.dp))
            }
            if (rules.isNotEmpty()) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(CardBg.a(0.6f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            showRules = !showRules
                            com.hero3mk.playzo.Sound.tap()
                        }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("?", style = Type.caption, color = if (showRules) accent else Muted, fontWeight = FontWeight.Black)
                }
            }
        }
        // An empty subtitle used to take a whole line and push the game down the screen.
        if (subtitle.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = Type.caption, color = Muted)
        }
        if (showRules && rules.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            GlassCard(Modifier.fillMaxWidth(), tint = accent.a(0.10f)) {
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    rules.forEach { line ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                            Text("•", style = Type.body, color = accent)
                            Spacer(Modifier.width(8.dp))
                            Text(line, style = Type.body, color = Ink)
                        }
                    }
                }
            }
        }
        if (scoreboard != null) {
            Spacer(Modifier.height(10.dp))
            scoreboard()
        }
        // The gap between the header and the game: 16 dp of empty space here was most of what
        // pushed the board down the screen.
        Spacer(Modifier.height(8.dp))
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
                        if (active) Purple.a(0.22f) else CardBg.a(0.55f)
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
    won: Boolean = true,
    ar: Boolean = false,
    style: String = "confetti"
) {
    val pop = punch(1)
    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (won) com.hero3mk.playzo.Sound.win() else com.hero3mk.playzo.Sound.lose()
    }
    Box(Modifier.fillMaxWidth()) {
        Victory(style, accent, Modifier.fillMaxWidth().height(220.dp))
        Column(Modifier.fillMaxWidth()) {
            GlassCard(Modifier.fillMaxWidth(), tint = accent.a(0.12f)) {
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
                ) {
                    Text("↺  " + (if (ar) "ماتش تاني" else "Rematch"), style = Type.title, fontWeight = FontWeight.Black)
                }
                Spacer(Modifier.height(10.dp))
            }
            Button(
                onClick = onExit,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CardBg.a(0.7f), contentColor = Ink)
            ) {
                Text("←  " + (if (ar) "خروج" else "Exit"), style = Type.title, fontWeight = FontWeight.Black)
            }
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
            .background(if (used) CardBg.a(0.35f) else CardBg.a(0.75f)),
        onClick = { if (!used) onClick() },
        tilt = false,
        scaleTo = 0.92f
    ) {
        Box(Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
            Text(
                letter,
                style = Type.title,
                color = if (used) Muted.a(0.5f) else accent
            )
        }
    }
}

/** Gradient used by every board, so the games feel like one family. */
internal val Rose = Color(0xFFFF6B8A)

internal val boardBrush: Brush = Brush.verticalGradient(listOf(CardBg.a(0.72f), Bg2.a(0.72f)))

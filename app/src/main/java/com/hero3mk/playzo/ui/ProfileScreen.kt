package com.hero3mk.playzo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hero3mk.playzo.AVATAR_COLORS
import com.hero3mk.playzo.AVATAR_FRAMES
import com.hero3mk.playzo.AVATAR_GLYPHS
import com.hero3mk.playzo.GameStat
import com.hero3mk.playzo.MatchEntry
import com.hero3mk.playzo.Profile
import com.hero3mk.playzo.Txt
import com.hero3mk.playzo.games.GameRegistry
import com.hero3mk.playzo.levelFor
import com.hero3mk.playzo.levelProgress
import com.hero3mk.playzo.winRate
import com.hero3mk.playzo.xpForLevel

private fun gameName(id: String, lang: String): String {
    val g = GameRegistry.byId(id) ?: return id
    return if (lang == "ar") g.info.nameAr else g.info.nameEn
}

private fun ago(ms: Long): String {
    val d = System.currentTimeMillis() - ms
    val m = d / 60000
    return when {
        m < 1 -> "now"
        m < 60 -> "$m m"
        m < 1440 -> "${m / 60} h"
        else -> "${m / 1440} d"
    }
}

@Composable
fun ProfileScreen(
    t: Txt,
    lang: String,
    profile: Profile,
    pid: String,
    history: List<MatchEntry>,
    onUsername: (String) -> String?,
    onAvatar: (Int) -> Unit,
    onColor: (Int) -> Unit,
    onFrame: (Int) -> Unit
) {
    var draft by remember(profile.username) { mutableStateOf(profile.username) }
    var problem by remember { mutableStateOf<String?>(null) }
    var savedTick by remember { mutableStateOf(0) }
    val level = levelFor(profile.xp)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Text(t.profileTitle, color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(16.dp))

        // Identity card
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(CardBg, Bg2)))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayerAvatar(profile, 72.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    profile.username.ifBlank { "—" },
                    color = Ink,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Black
                )
                Spacer(Modifier.height(2.dp))
                Text("$pid  ·  ${t.levelLabel} $level", color = Cyan, fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { levelProgress(profile.xp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = NeonPurple,
                    trackColor = CardHi
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "${profile.xp - xpForLevel(level)} / ${xpForLevel(level + 1) - xpForLevel(level)} ${t.xpLabel}",
                    color = Muted,
                    fontSize = 11.sp
                )
            }
        }

        Spacer(Modifier.height(18.dp))
        Text(t.usernameLabel, color = NeonPurple, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it.take(16); problem = null; savedTick = 0 },
                placeholder = { Text(t.usernameHint) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = {
                    val p = onUsername(draft)
                    problem = p
                    if (p == null) savedTick = savedTick + 1
                },
                colors = ButtonDefaults.buttonColors(containerColor = Purple, contentColor = Ink)
            ) { Text(t.save) }
        }
        if (problem != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                when (problem) {
                    "short" -> t.nameShort
                    "long" -> t.nameLong
                    "chars" -> t.nameChars
                    else -> t.nameChars
                },
                color = Color(0xFFFF6B8A),
                fontSize = 12.sp
            )
        } else if (savedTick > 0) {
            Spacer(Modifier.height(6.dp))
            Text(t.saved, color = Mint, fontSize = 12.sp)
        }

        Spacer(Modifier.height(20.dp))
        Text(t.avatarTitle, color = NeonPurple, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        AVATAR_GLYPHS.chunked(6).forEach { rowGlyphs ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowGlyphs.forEach { g ->
                    val i = AVATAR_GLYPHS.indexOf(g)
                    val on = profile.avatar == i
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(if (on) Purple.copy(alpha = 0.35f) else CardBg)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onAvatar(i) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(g, color = if (on) Ink else Muted, fontSize = 16.sp)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        Spacer(Modifier.height(14.dp))
        Text(t.avatarColorTitle, color = NeonPurple, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AVATAR_COLORS.forEachIndexed { i, c ->
                val on = profile.color == i
                Box(
                    Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color(c))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onColor(i) }
                ) {
                    if (on) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .padding(4.dp)
                                .clip(CircleShape)
                                .background(Color(0x22000000))
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Text(t.avatarFrameTitle, color = NeonPurple, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (f in 0 until AVATAR_FRAMES) {
                val on = profile.frame == f
                Box(
                    Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (on) Purple.copy(alpha = 0.22f) else CardBg)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onFrame(f) }
                        .padding(6.dp)
                ) {
                    PlayerAvatar(profile.copy(frame = f), 42.dp)
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        Row(Modifier.fillMaxWidth()) {
            StatBox(t.matchesLabel, "${profile.matches}", Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            StatBox(t.winsLabel, "${profile.wins}", Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            StatBox(t.winRateLabel, "${winRate(profile.wins, profile.matches)}%", Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth()) {
            StatBox(t.pointsLabel, "${profile.points}", Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            StatBox(t.levelLabel, "$level", Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            StatBox(t.xpLabel, "${profile.xp}", Modifier.weight(1f))
        }

        Spacer(Modifier.height(22.dp))
        Text(t.perGameTitle, color = NeonPurple, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        if (profile.perGame.isEmpty()) {
            Text(t.noGames, color = Muted, fontSize = 12.sp)
        } else {
            profile.perGame.entries.sortedByDescending { it.value.matches }.forEach { (id, st) ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(gameName(id, lang), color = Ink, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Text(
                        String.format(t.winOfTmpl, st.wins, st.matches) + "  ·  ${st.points} ${t.pointsLabel}",
                        color = Muted,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        Text(t.historyTitle, color = NeonPurple, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        if (history.isEmpty()) {
            Text(t.noHistory, color = Muted, fontSize = 12.sp)
        } else {
            history.take(10).forEach { h ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(gameName(h.game, lang), color = Ink, fontSize = 13.sp)
                        Text(
                            "${h.code}  ·  ${String.format(t.placeTmpl, h.place)}  ·  ${ago(h.at)}",
                            color = Muted,
                            fontSize = 11.sp
                        )
                    }
                    Text("${h.points}", color = Cyan, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Text(t.profileNote, color = Muted.copy(alpha = 0.7f), fontSize = 11.sp)
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
internal fun StatBox(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(CardBg)
            .padding(vertical = 12.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(2.dp))
        Text(label, color = Muted, fontSize = 10.sp)
    }
}

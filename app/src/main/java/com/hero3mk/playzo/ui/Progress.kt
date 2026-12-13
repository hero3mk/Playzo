package com.hero3mk.playzo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hero3mk.playzo.Challenge
import com.hero3mk.playzo.Challenges
import com.hero3mk.playzo.Friend
import com.hero3mk.playzo.MatchEntry
import com.hero3mk.playzo.Profile
import com.hero3mk.playzo.Txt
import com.hero3mk.playzo.games.GameRegistry
import com.hero3mk.playzo.levelFor

private fun gameNameOf(id: String, ar: Boolean): String {
    val g = GameRegistry.byId(id) ?: return id
    return if (ar) g.info.nameAr else g.info.nameEn
}

/** Daily and weekly challenges, paid once, with the win streak on top. */
@Composable
fun ChallengesCard(
    t: Txt,
    history: List<MatchEntry>,
    isClaimed: (Challenge) -> Boolean,
    onClaim: (Challenge) -> Unit
) {
    val ar = t.isAr
    val now = remember(history) { System.currentTimeMillis() }
    val streak = remember(history) { Challenges.streak(history) }
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (ar) "تحديات اليوم والأسبوع" else "Daily and weekly",
                    style = Type.title,
                    color = Ink,
                    modifier = Modifier.weight(1f)
                )
                Pill(
                    (if (ar) "ستريك " else "streak ") + streak.first + " · " + (if (ar) "أحسن " else "best ") + streak.second,
                    accent = if (streak.first > 0) NeonPurple else Muted
                )
            }
            Spacer(Modifier.height(10.dp))
            Challenges.all.forEach { c ->
                val value = Challenges.value(history, c, now)
                val done = value >= c.goal
                val claimed = isClaimed(c)
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (ar) c.ar else c.en,
                            style = Type.body,
                            color = if (done) Ink else Muted
                        )
                        Spacer(Modifier.height(4.dp))
                        XpBar(
                            progress = (value.toFloat() / c.goal.toFloat()).coerceIn(0f, 1f),
                            height = 4.dp
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        if (done) "✓" else "$value/${c.goal}",
                        style = Type.caption,
                        color = if (done) Mint else Muted
                    )
                    Spacer(Modifier.width(8.dp))
                    if (done && !claimed) {
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Cyan.copy(alpha = 0.18f))
                                .clickable { onClaim(c) }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                "+" + Challenges.reward(c) + " XP",
                                style = Type.caption,
                                color = Cyan,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else if (claimed) {
                        Text(if (ar) "اتاخد" else "paid", style = Type.caption, color = Muted)
                    }
                }
            }
        }
    }
}

/** Friends who are in a room right now, with one tap to join them. */
@Composable
fun LiveNowCard(
    t: Txt,
    friends: List<Friend>,
    onJoin: (Friend) -> Unit
) {
    val ar = t.isAr
    val live = friends.filter { it.online && it.room.isNotBlank() }
    if (live.isEmpty()) return
    Spacer(Modifier.height(14.dp))
    GlassCard(Modifier.fillMaxWidth(), tint = Mint.copy(alpha = 0.10f)) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PresenceDot(online = true, size = 9.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    if (ar) "صحابك بيلعبوا دلوقتي" else "Your friends are playing",
                    style = Type.title,
                    color = Ink
                )
            }
            Spacer(Modifier.height(8.dp))
            live.forEach { f ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NameAvatar(f.name.ifBlank { "?" }, 34.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(f.name.ifBlank { "?" }, style = Type.body, color = Ink, fontWeight = FontWeight.Bold)
                        Text(
                            gameNameOf(f.game, ar) + "  ·  " + f.room + if (f.locked) (if (ar) " · مقفول" else " · locked") else "",
                            style = Type.caption,
                            color = Muted
                        )
                    }
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Cyan.copy(alpha = 0.18f))
                            .clickable { onJoin(f) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(if (ar) "ادخل" else "Join", style = Type.caption, color = Cyan, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/** The leaderboard: overall, and per game, across you and your friends. */
@Composable
fun RanksScreen(
    t: Txt,
    profile: Profile,
    friends: List<Friend>,
    onBack: () -> Unit
) {
    val ar = t.isAr
    var picked by remember { mutableStateOf<String?>(null) }
    val games = (profile.perGame.keys + friends.flatMap { it.perGame.keys }).distinct()
        .filter { GameRegistry.byId(it) != null }

    data class Row2(val name: String, val wins: Int, val points: Int, val matches: Int)

    val rows = ArrayList<Row2>()
    rows.add(
        Row2(
            profile.username.ifBlank { if (ar) "إنت" else "You" },
            if (picked == null) profile.wins else profile.perGame[picked]?.wins ?: 0,
            if (picked == null) profile.points else profile.perGame[picked]?.points ?: 0,
            if (picked == null) profile.matches else profile.perGame[picked]?.matches ?: 0
        )
    )
    friends.forEach { f ->
        val wins = if (picked == null) f.wins else f.perGame[picked] ?: 0
        val matches = if (picked == null) f.matches else 0
        val points = if (picked == null) f.points else 0
        if (picked == null || wins > 0) rows.add(Row2(f.name.ifBlank { "?" }, wins, points, matches))
    }
    val ordered = rows.sortedWith(compareByDescending<Row2> { it.wins }.thenByDescending { it.points })

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        TextButton(onClick = onBack) { Text("‹  " + t.back, style = Type.body, color = NeonPurple) }
        Text(if (ar) "الترتيب" else "Leaderboard", style = Type.display, color = Ink)
        Spacer(Modifier.height(6.dp))
        Text(
            if (ar) "إنت وصحابك، من الماتشات اللي اتلعبت فعلاً"
            else "You and your friends, from matches actually played",
            style = Type.caption,
            color = Muted
        )
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Chip(if (ar) "الكل" else "All", picked == null, Cyan) { picked = null }
            games.take(3).forEach { id ->
                Chip(gameNameOf(id, ar), picked == id, NeonPurple) { picked = id }
            }
        }
        Spacer(Modifier.height(14.dp))
        ordered.forEachIndexed { i, r ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${i + 1}",
                    style = Type.title,
                    color = when (i) {
                        0 -> Cyan
                        1 -> NeonPurple
                        else -> Muted
                    },
                    modifier = Modifier.width(28.dp)
                )
                NameAvatar(r.name, 34.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(r.name, style = Type.body, color = Ink, fontWeight = FontWeight.Bold)
                    Text(
                        r.matches.toString() + " " + t.matchesLabel.lowercase() + "  ·  " + r.points + " " + t.pointsLabel.lowercase(),
                        style = Type.caption,
                        color = Muted
                    )
                }
                Text("${r.wins}", style = Type.number, color = Ink)
            }
            FadeDivider()
        }
        Spacer(Modifier.height(10.dp))
        Text(
            if (ar) "الترتيب بيحسب الانتصارات الأول، وبعدين النقاط."
            else "Ranked by wins first, then points.",
            style = Type.caption,
            color = Muted.copy(alpha = 0.7f)
        )
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun Chip(label: String, active: Boolean, accent: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) accent.copy(alpha = 0.18f) else CardBg.copy(alpha = 0.55f))
            .border(1.dp, if (active) accent.copy(alpha = 0.55f) else GlassBorderTop, RoundedCornerShape(50))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            label,
            style = Type.caption,
            color = if (active) accent else Muted,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

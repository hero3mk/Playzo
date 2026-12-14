package com.hero3mk.playzo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hero3mk.playzo.Challenge
import com.hero3mk.playzo.Diag
import com.hero3mk.playzo.Friend
import com.hero3mk.playzo.MatchEntry
import com.hero3mk.playzo.Profile
import com.hero3mk.playzo.Room
import com.hero3mk.playzo.Txt
import com.hero3mk.playzo.games.GameRegistry
import com.hero3mk.playzo.PlayerStats
import com.hero3mk.playzo.levelFor

@Composable
fun HomeScreen(
    t: Txt,
    lang: String,
    profile: Profile,
    stats: PlayerStats,
    name: String,
    busy: Boolean,
    error: String?,
    detail: String?,
    configured: Boolean,
    room: Room?,
    history: List<MatchEntry>,
    onCreate: () -> Unit,
    onJoin: (String, String) -> Unit,
    onSolo: () -> Unit,
    onLibrary: () -> Unit,
    onLang: (String) -> Unit,
    onClearError: () -> Unit,
    onProfile: () -> Unit,
    onOpenGame: (String) -> Unit,
    onResumeRoom: () -> Unit,
    friends: List<Friend> = emptyList(),
    isClaimed: (Challenge) -> Boolean = { false },
    onClaim: (Challenge) -> Unit = {},
    onJoinFriend: (Friend) -> Unit = {},
    onRanks: () -> Unit = {},
    savedRoom: String? = null,
    onResumeSaved: () -> Unit = {}
) {
    var code by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var showLog by remember { mutableStateOf(false) }
    val ar = lang == "ar"
    val recentIds = history.map { it.game }.distinct().take(3)
    val games = GameRegistry.ready()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        CrashReportCard(ar)

        // Header
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(44.dp)) {
                    val r = size.minDimension / 2f
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(NeonPurple.a(0.28f), Color.Transparent),
                            center = Offset(r, r),
                            radius = r
                        ),
                        radius = r,
                        center = Offset(r, r)
                    )
                }
                PlayzoMark(40.dp)
            }
            Spacer(Modifier.width(8.dp))
            Column(
                Modifier.pointerInput(Unit) {
                    detectTapGestures(onLongPress = { showLog = true })
                }
            ) {
                PlayzoWordmark(19)
                Text(
                    if (name.isBlank()) t.tagline else String.format(t.greetingTmpl, name),
                    style = Type.body,
                    color = if (name.isBlank()) Muted else Ink.a(0.85f)
                )
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { onLang(if (ar) "en" else "ar") }) {
                Text(t.switchLang, style = Type.caption, color = Muted)
            }
            Box(Modifier.clip(CircleShape).clickable { onProfile() }) {
                PlayerAvatar(profile, 38.dp)
            }
        }

        Spacer(Modifier.height(18.dp))

        // Hero: the game you can start right now, with the level riding on it.
        HeroCard(
            title = if (ar) "اسم حيوان نبات" else "Name, Animal, Plant",
            subtitle = t.quickPlayNote,
            accent = Purple,
            level = stats.level,
            xp = stats.xp,
            cta = t.quickPlay,
            onClick = onSolo
        )

        if (name.isBlank()) {
            Spacer(Modifier.height(12.dp))
            GlassCard(Modifier.fillMaxWidth(), onClick = onProfile) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(t.usernameLabel, style = Type.title, color = Ink)
                        Spacer(Modifier.height(2.dp))
                        Text(t.usernameHint, style = Type.caption, color = Muted)
                    }
                    Text("›", color = Cyan, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (room == null && savedRoom != null) {
            Spacer(Modifier.height(12.dp))
            GlassCard(Modifier.fillMaxWidth(), tint = NeonPurple.a(0.10f), onClick = onResumeSaved) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(t.continueRoom, style = Type.title, color = Ink)
                        Text(
                            (if (ar) "الروم اللي كنت فيها: " else "The room you were in: ") + savedRoom,
                            style = Type.caption,
                            color = Muted
                        )
                    }
                    Text("›", color = Cyan, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        val r = room
        if (r != null) {
            Spacer(Modifier.height(12.dp))
            GlassCard(Modifier.fillMaxWidth(), tint = Cyan.a(0.10f), onClick = onResumeRoom) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    PresenceDot(online = true, size = 10.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t.continueRoom, style = Type.title, color = Ink)
                        Text(
                            "${r.code}  ·  ${r.players.size} ${t.playersWord}",
                            style = Type.caption,
                            color = Muted
                        )
                    }
                    Text("›", color = Cyan, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        LiveNowCard(t, friends, onJoinFriend)

        Spacer(Modifier.height(14.dp))
        ChallengesCard(t, history, isClaimed, onClaim)

        Spacer(Modifier.height(14.dp))
        GlassCard(Modifier.fillMaxWidth(), onClick = onRanks) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (ar) "الترتيب" else "Leaderboard", style = Type.title, color = Ink)
                    Text(
                        if (ar) "إنت وصحابك: الانتصارات والنقاط" else "You and your friends: wins and points",
                        style = Type.caption,
                        color = Muted
                    )
                }
                Text("›", color = Cyan, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(22.dp))
        SectionHeader(t.createRoom, accent = Cyan)
        Spacer(Modifier.height(10.dp))
        GlassCard(Modifier.fillMaxWidth(), onClick = onCreate) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Purple, Cyan.a(0.7f)))),
                    contentAlignment = Alignment.Center
                ) { Text("+", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Black) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(t.createRoom, style = Type.title, color = Ink)
                    Text(t.joinRoom, style = Type.caption, color = Muted)
                }
                Text("›", color = Cyan, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = code,
                onValueChange = { v ->
                    // Keep digits as well as letters. The generator only uses letters, but
                    // silently deleting a digit used to turn a typo into a different code that
                    // then failed as "no room", which reads like the app got the code wrong.
                    code = v.uppercase().filter { it.isLetterOrDigit() }.take(4)
                    onClearError()
                },
                label = { Text(t.codeLabel) },
                placeholder = { Text(t.codeHint) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = { onJoin(code, pass) },
                enabled = !busy,
                colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Bg),
                modifier = Modifier.height(54.dp)
            ) { Text(t.join, fontWeight = FontWeight.Bold) }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = pass,
            onValueChange = { pass = it.take(20); onClearError() },
            label = { Text(if (t.isAr) "قفل الروم (لو فيه)" else "Room password (if any)") },
            singleLine = true,
            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Password
            ),
            modifier = Modifier.fillMaxWidth()
        )

        val shown = errorText(t, error)
        if (shown != null) {
            Spacer(Modifier.height(10.dp))
            Text(shown, color = MaterialTheme.colorScheme.error, style = Type.caption)
        }
        if (detail != null) {
            Spacer(Modifier.height(4.dp))
            Text(detail, color = Muted, style = Type.caption)
        }
        if (!configured) {
            Spacer(Modifier.height(10.dp))
            Text(t.offline, color = NeonPurple, style = Type.caption)
        }

        if (recentIds.isNotEmpty()) {
            Spacer(Modifier.height(22.dp))
            SectionHeader(t.recentlyPlayed, accent = NeonPurple)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                recentIds.forEach { id ->
                    val g = GameRegistry.byId(id) ?: return@forEach
                    GlassCard(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        elevation = 8.dp,
                        onClick = { onOpenGame(id) }
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Canvas(Modifier.fillMaxWidth().height(4.dp)) {
                                drawRect(
                                    brush = Brush.horizontalGradient(listOf(g.info.accent, Purple)),
                                    size = size
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                if (ar) g.info.nameAr else g.info.nameEn,
                                style = Type.caption,
                                color = Ink,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        SectionHeader(t.allGames, accent = Cyan) {
            TextButton(onClick = onLibrary) {
                Text(if (ar) "الكل" else "All", style = Type.caption, color = Cyan)
            }
        }
        Spacer(Modifier.height(8.dp))
        games.forEachIndexed { i, g ->
            val appear = staggerIn(i)
            Box(
                Modifier.graphicsLayer {
                    alpha = appear
                    translationY = (1f - appear) * 16f
                }
            ) {
                GameCard(info = g.info, lang = lang, modifier = Modifier.fillMaxWidth()) {
                    onOpenGame(g.info.id)
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        Spacer(Modifier.height(16.dp))
        Text(
            "Play. Connect. Compete.",
            style = Type.caption,
            color = Muted.a(0.5f)
        )
        Spacer(Modifier.height(14.dp))
    }

    if (showLog) {
        AlertDialog(
            onDismissRequest = { showLog = false },
            confirmButton = { TextButton(onClick = { showLog = false }) { Text("OK") } },
            title = { Text("سجل التشخيص / Log  ·  v" + com.hero3mk.playzo.BuildConfig.VERSION_NAME, color = Ink) },
            text = { SelectionContainer { Text(Diag.snapshot(), fontSize = 10.sp, color = Ink) } }
        )
    }
}

/** The hero: one large surface with its own glow, the level, and the action. */
@Composable
private fun HeroCard(
    title: String,
    subtitle: String,
    accent: Color,
    level: Int,
    xp: Int,
    cta: String,
    onClick: () -> Unit
) {
    TiltCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp)),
        onClick = onClick,
        tilt = true
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(Purple.a(0.85f), Color(0xFF3A1D7A), Color(0xFF1B1130))
                    )
                )
        ) {
            Canvas(Modifier.fillMaxWidth().height(150.dp)) {
                val r = size.width * 0.55f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Cyan.a(0.35f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.1f),
                        radius = r
                    ),
                    radius = r,
                    center = Offset(size.width * 0.85f, size.height * 0.1f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color.White.a(0.18f), Color.Transparent),
                        center = Offset(size.width * 0.15f, size.height * 0.9f),
                        radius = r * 0.8f
                    ),
                    radius = r * 0.8f,
                    center = Offset(size.width * 0.15f, size.height * 0.9f)
                )
            }
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Pill(cta, accent = Color.White.a(0.9f))
                    Spacer(Modifier.weight(1f))
                    Pill("LVL $level", accent = Cyan)
                }
                Spacer(Modifier.height(14.dp))
                Text(title, style = Type.hero, color = Ink)
                Spacer(Modifier.height(4.dp))
                Text(subtitle, style = Type.caption, color = Ink.a(0.72f))
                Spacer(Modifier.height(14.dp))
                XpBar(progress = com.hero3mk.playzo.levelProgress(xp), height = 6.dp)
            }
        }
    }
}

/** Deep end of the purple gradient. */
internal val DeepPurple = Color(0xFF2B1B4D)

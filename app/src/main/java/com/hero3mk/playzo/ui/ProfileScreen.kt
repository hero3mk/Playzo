package com.hero3mk.playzo.ui

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.hero3mk.playzo.Photo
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.delay
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hero3mk.playzo.Achievement
import com.hero3mk.playzo.Achievements
import com.hero3mk.playzo.AVATAR_COLORS
import com.hero3mk.playzo.AVATAR_FRAMES
import com.hero3mk.playzo.AVATAR_GLYPHS
import com.hero3mk.playzo.MatchEntry
import com.hero3mk.playzo.Profile
import com.hero3mk.playzo.usernameProblem
import com.hero3mk.playzo.Txt
import com.hero3mk.playzo.games.GameRegistry
import com.hero3mk.playzo.levelFor
import com.hero3mk.playzo.levelProgress
import com.hero3mk.playzo.xpForLevel
import com.hero3mk.playzo.AccountRow
import com.hero3mk.playzo.AuthOutcome
import com.hero3mk.playzo.googleIdTokenFrom
import com.hero3mk.playzo.googleSignInClient
import com.hero3mk.playzo.signOutConfirm
import com.hero3mk.playzo.AccountState
import com.hero3mk.playzo.PlayerStats
import com.hero3mk.playzo.accountRow
import com.hero3mk.playzo.accountRowText
import com.hero3mk.playzo.googleSignInReady
import com.hero3mk.playzo.frameLocked
import com.hero3mk.playzo.frameRequirement
import com.hero3mk.playzo.ui.BANNER_COUNT
import com.hero3mk.playzo.ui.BannerArt

private fun gameName(id: String, lang: String): String {
    val g = GameRegistry.byId(id) ?: return id
    return if (lang == "ar") g.info.nameAr else g.info.nameEn
}

private fun ago(ms: Long): String {
    val m = (System.currentTimeMillis() - ms) / 60000
    return when {
        m < 1 -> "now"
        m < 60 -> "${m}m"
        m < 1440 -> "${m / 60}h"
        else -> "${m / 1440}d"
    }
}

@Composable
fun ProfileScreen(
    t: Txt,
    lang: String,
    profile: Profile,
    stats: PlayerStats,
    account: AccountState = AccountState.Guest,
    accountEmail: String = "",
    onLinkGoogle: (String) -> Unit = {},
    onAuthProblem: (AuthOutcome) -> Unit = {},
    onSignOut: () -> Unit = {},
    pid: String,
    history: List<MatchEntry>,
    onUsername: (String) -> String?,
    onCheckName: (String, (Boolean?) -> Unit) -> Unit = { _, done -> done(null) },
    onAvatar: (Int) -> Unit,
    onColor: (Int) -> Unit,
    onFrame: (Int) -> Unit,
    onBanner: (Int) -> Unit,
    soundOn: Boolean,
    onSound: (Boolean) -> Unit,
    onPhoto: (String) -> Unit = {},
    onBannerPhoto: (String) -> Unit = {},
    onClearPhoto: () -> Unit = {},
    onClearBannerPhoto: () -> Unit = {}
) {
    val ctx = LocalContext.current
    var pendingAvatar by remember { mutableStateOf<Bitmap?>(null) }
    var pendingBanner by remember { mutableStateOf<Bitmap?>(null) }
    var photoNote by remember { mutableStateOf<String?>(null) }

    val pickAvatar = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val src = Photo.load(ctx, uri, Photo.AVATAR * 4, Photo.AVATAR * 4)
        if (src == null) photoNote = Photo.problem(lang == "ar", "read")
        else pendingAvatar = Photo.crop(src, Photo.AVATAR, Photo.AVATAR)
    }
    val pickBanner = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val src = Photo.load(ctx, uri, Photo.BANNER_W, Photo.BANNER_H)
        if (src == null) photoNote = Photo.problem(lang == "ar", "read")
        else pendingBanner = Photo.crop(src, Photo.BANNER_W, Photo.BANNER_H)
    }

    var draft by remember(profile.username) { mutableStateOf(profile.username) }
    var problem by remember { mutableStateOf<String?>(null) }
    var savedTick by remember { mutableStateOf(0) }
    // "" nothing to say, "checking", "free" or "taken". The field tells the player before the
    // button is pressed, and a taken name cannot be saved at all.
    var nameState by remember { mutableStateOf("") }
    LaunchedEffect(draft) {
        val d = draft.trim()
        if (d.isEmpty() || d == profile.username || usernameProblem(d) != null) {
            nameState = ""
            return@LaunchedEffect
        }
        nameState = "checking"
        delay(400)
        onCheckName(d) { free ->
            nameState = when (free) {
                true -> "free"
                false -> "taken"
                else -> ""
            }
        }
    }
    val level = stats.level

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(t.profileTitle, style = Type.display, color = Ink, modifier = Modifier.weight(1f))
            Pill("v" + com.hero3mk.playzo.BuildConfig.VERSION_NAME, accent = Muted)
        }
        Spacer(Modifier.height(14.dp))

        // Identity: the chosen banner sits behind the avatar, the avatar on the front plane.
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))) {
            val bannerBitmap = remember(profile.bannerPhoto) { Photo.bitmap(profile.bannerPhoto) }
            if (bannerBitmap != null) {
                Image(
                    bitmap = bannerBitmap.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            } else {
                BannerArt(profile.banner, Modifier.matchParentSize())
            }
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(84.dp)) {
                        val r = size.minDimension / 2f
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(
                                    Color(AVATAR_COLORS[profile.color.coerceIn(0, AVATAR_COLORS.size - 1)])
                                        .a(0.45f),
                                    Color.Transparent
                                )
                            ),
                            radius = r
                        )
                    }
                    PlayerAvatar(profile, 68.dp)
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        profile.username.ifBlank { "—" },
                        style = Type.hero,
                        color = Ink
                    )
                    Spacer(Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Pill(pid, accent = Cyan)
                        Spacer(Modifier.width(8.dp))
                        Pill("LVL $level", accent = NeonPurple)
                    }
                    Spacer(Modifier.height(10.dp))
                    XpBar(progress = levelProgress(stats.xp))
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${stats.xp - xpForLevel(level)} / ${xpForLevel(level + 1) - xpForLevel(level)} ${t.xpLabel}",
                        style = Type.caption,
                        color = Muted
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        val row = accountRow(account, googleSignInReady())
        var askSignOut by remember { mutableStateOf(false) }
        if (askSignOut) {
            AlertDialog(
                onDismissRequest = { askSignOut = false },
                title = { Text(if (lang == "ar") "تخرج من حساب جوجل؟" else "Sign out of Google?", color = Ink) },
                text = { Text(signOutConfirm(lang == "ar"), style = Type.body, color = Muted) },
                confirmButton = {
                    TextButton(onClick = { askSignOut = false; onSignOut() }) {
                        Text(if (lang == "ar") "خروج" else "Sign out", color = Cyan, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { askSignOut = false }) {
                        Text(if (lang == "ar") "إلغاء" else "Cancel", color = Muted)
                    }
                }
            )
        }
        val google = remember { googleSignInClient(ctx) }
        val linkSheet = rememberLauncherForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { res ->
            val (token, problem) = googleIdTokenFrom(res.data)
            if (token != null) onLinkGoogle(token) else if (problem != null) onAuthProblem(problem)
        }
        GlassCard(Modifier.fillMaxWidth(), tint = Cyan.a(0.08f)) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    accountRowText(row, accountEmail, lang == "ar"),
                    style = Type.caption,
                    color = if (row == AccountRow.Linked) Mint else Muted,
                    modifier = Modifier.weight(1f)
                )
                if (row == AccountRow.Linked) {
                    Spacer(Modifier.width(10.dp))
                    TextButton(onClick = { askSignOut = true }) {
                        Text(if (lang == "ar") "خروج" else "Sign out", color = Muted)
                    }
                }
                if (row == AccountRow.GuestReady && google != null) {
                    Spacer(Modifier.width(10.dp))
                    Button(
                        onClick = { linkSheet.launch(google.signInIntent) },
                        colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Bg)
                    ) { Text(if (lang == "ar") "اربط بجوجل" else "Link Google", fontWeight = FontWeight.Bold) }
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        SectionHeader(t.usernameLabel, accent = Cyan)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it.take(16); problem = null; savedTick = 0; nameState = "" },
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
                enabled = nameState != "taken",
                colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Bg)
            ) { Text(t.save, fontWeight = FontWeight.Bold) }
        }
        if (nameState.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(
                when (nameState) {
                    "free" -> "✓  " + (if (t.nameFree.isBlank()) "Free" else t.nameFree)
                    "taken" -> (if (t.nameTaken.isBlank()) "Taken" else t.nameTaken)
                    else -> if (t.nameChecking.isBlank()) "…" else t.nameChecking
                },
                style = Type.caption,
                color = when (nameState) {
                    "free" -> Mint
                    "taken" -> Rose
                    else -> Muted
                }
            )
        }
        if (problem != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                // A name that is taken is not a name with bad characters, and a write that
                // failed is not the player's spelling. Each one says what actually happened.
                when (problem) {
                    "short" -> t.nameShort
                    "long" -> t.nameLong
                    "chars" -> t.nameChars
                    "taken" -> t.nameTaken
                    else -> t.errNetwork
                },
                color = Color(0xFFFF6B8A),
                style = Type.caption
            )
        } else if (savedTick > 0) {
            Spacer(Modifier.height(6.dp))
            Text(t.saved, color = Mint, style = Type.caption)
        }

        Spacer(Modifier.height(18.dp))
        SectionHeader(if (lang == "ar") "صورتك من الجاليري" else "YOUR OWN PHOTOS", accent = Cyan)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Cyan.a(0.16f))
                    .clickable {
                        photoNote = null
                        pickAvatar.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (lang == "ar") "صورة البروفايل" else "Profile photo",
                    style = Type.body,
                    color = Ink,
                    fontWeight = FontWeight.Bold
                )
            }
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(NeonPurple.a(0.16f))
                    .clickable {
                        photoNote = null
                        pickBanner.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (lang == "ar") "بانر البروفايل" else "Profile banner",
                    style = Type.body,
                    color = Ink,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            photoNote ?: if (lang == "ar") {
                "الصورة: " + Photo.kb(profile.photo) + " ك.ب  ·  البانر: " + Photo.kb(profile.bannerPhoto) +
                    " ك.ب. بتتحفظ على حسابك، من غير أي تخزين مدفوع."
            } else {
                "Photo " + Photo.kb(profile.photo) + " KB  ·  banner " + Photo.kb(profile.bannerPhoto) +
                    " KB. Saved on your own profile, with no paid storage."
            },
            style = Type.caption,
            color = if (photoNote != null) Color(0xFFFF9AA6) else Muted
        )
        if (profile.photo.isNotBlank() || profile.bannerPhoto.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (profile.photo.isNotBlank()) {
                    TextButton(onClick = onClearPhoto) {
                        Text(if (lang == "ar") "شيل الصورة" else "Remove photo", style = Type.caption, color = Muted)
                    }
                }
                if (profile.bannerPhoto.isNotBlank()) {
                    TextButton(onClick = onClearBannerPhoto) {
                        Text(if (lang == "ar") "شيل البانر" else "Remove banner", style = Type.caption, color = Muted)
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        SectionHeader(t.avatarTitle, accent = NeonPurple)
        Spacer(Modifier.height(10.dp))
        AVATAR_GLYPHS.chunked(6).forEach { rowGlyphs ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowGlyphs.forEach { g ->
                    val i = AVATAR_GLYPHS.indexOf(g)
                    val on = profile.avatar == i
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (on) NeonPurple.a(0.28f) else CardBg.a(0.6f))
                            .border(
                                1.dp,
                                if (on) NeonPurple.a(0.8f) else GlassBorderTop,
                                CircleShape
                            )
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

        Spacer(Modifier.height(6.dp))
        SectionHeader(t.avatarColorTitle, accent = NeonPurple)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            AVATAR_COLORS.forEachIndexed { i, c ->
                val on = profile.color == i
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(c))
                        .border(
                            if (on) 2.dp else 1.dp,
                            if (on) Ink else Color.White.a(0.12f),
                            CircleShape
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onColor(i) }
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        SectionHeader(t.avatarFrameTitle, accent = NeonPurple)
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (row in (0 until AVATAR_FRAMES).chunked(5)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (f in row) {
                        val on = profile.frame == f
                        val locked = frameLocked(f, stats)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (on) NeonPurple.a(0.18f) else CardBg.a(0.55f))
                                    .border(
                                        1.dp,
                                        if (on) NeonPurple.a(0.7f) else GlassBorderTop,
                                        RoundedCornerShape(16.dp)
                                    )
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) { if (!locked) onFrame(f) }
                                    .padding(7.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    PlayerAvatar(profile.copy(frame = f), 42.dp)
                                    if (locked) {
                                        Box(
                                            Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(Bg.a(0.72f))
                                                .padding(horizontal = 5.dp, vertical = 2.dp)
                                        ) {
                                            Text("🔒", fontSize = 9.sp)
                                        }
                                    }
                                }
                            }
                            if (locked) {
                                Text(
                                    frameRequirement(f, lang == "ar"),
                                    style = Type.caption,
                                    color = Muted,
                                    modifier = Modifier.padding(top = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        SectionHeader(if (lang == "ar") "الخلفية" else "BANNER", accent = Cyan)
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (row in (0 until BANNER_COUNT).chunked(4)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (b in row) {
                        val on = profile.banner == b
                        Box(
                            Modifier
                                .weight(1f)
                                .height(56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    if (on) 2.dp else 1.dp,
                                    if (on) Cyan else GlassBorderTop,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { onBanner(b) }
                        ) {
                            BannerArt(b, Modifier.fillMaxSize())
                        }
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        SectionHeader(if (t.isAr) "الصوت" else "SOUND", accent = Cyan)
        Spacer(Modifier.height(8.dp))
        GlassCard(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (t.isAr) "أصوات اللعب" else "Game sounds",
                        style = Type.body,
                        color = Ink
                    )
                    Text(
                        if (t.isAr) "تكات، كوتشينة، زهر، فوز وخسارة" else "Taps, cards, dice, win and lose",
                        style = Type.caption,
                        color = Muted
                    )
                }
                androidx.compose.material3.Switch(
                    checked = soundOn,
                    onCheckedChange = onSound,
                    colors = androidx.compose.material3.SwitchDefaults.colors(
                        checkedThumbColor = Bg,
                        checkedTrackColor = Cyan,
                        uncheckedThumbColor = Muted,
                        uncheckedTrackColor = CardBg
                    )
                )
            }
        }

        Spacer(Modifier.height(22.dp))
        SectionHeader(t.matchesLabel, accent = Cyan)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth()) {
            StatTile(t.matchesLabel, "${stats.matches}", Ink, Modifier.weight(1f))
            Spacer(Modifier.width(9.dp))
            StatTile(t.winsLabel, "${stats.wins}", Mint, Modifier.weight(1f))
            Spacer(Modifier.width(9.dp))
            StatTile(t.winRateLabel, "${winRate(stats.wins, stats.matches)}%", Cyan, Modifier.weight(1f))
        }
        Spacer(Modifier.height(9.dp))
        Row(Modifier.fillMaxWidth()) {
            StatTile(t.pointsLabel, "${stats.points}", NeonPurple, Modifier.weight(1f))
            Spacer(Modifier.width(9.dp))
            StatTile(t.levelLabel, "$level", Ink, Modifier.weight(1f))
            Spacer(Modifier.width(9.dp))
            StatTile(t.xpLabel, "${stats.xp}", Gold, Modifier.weight(1f))
        }
        Spacer(Modifier.height(9.dp))
        val streak = com.hero3mk.playzo.Challenges.streak(history)
        Row(Modifier.fillMaxWidth()) {
            StatTile(
                if (lang == "ar") "ستريك" else "Streak",
                "${streak.first}",
                if (streak.first > 0) Cyan else Ink,
                Modifier.weight(1f)
            )
            Spacer(Modifier.width(9.dp))
            StatTile(
                if (lang == "ar") "أحسن ستريك" else "Best streak",
                "${streak.second}",
                NeonPurple,
                Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(22.dp))
        SectionHeader(if (lang == "ar") "الإنجازات" else "Achievements", accent = Gold)
        Spacer(Modifier.height(6.dp))
        Text(
            "${Achievements.count(stats)} / ${Achievements.all.size}",
            style = Type.caption,
            color = Muted
        )
        Spacer(Modifier.height(10.dp))
        Achievements.all.chunked(3).forEach { rowItems ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowItems.forEach { a ->
                    AchievementBadge(a, stats, lang == "ar", Modifier.weight(1f))
                }
                repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
            }
            Spacer(Modifier.height(8.dp))
        }

        Spacer(Modifier.height(22.dp))
        SectionHeader(t.perGameTitle, accent = NeonPurple)
        Spacer(Modifier.height(8.dp))
        if (stats.perGame.isEmpty()) {
            EmptyState(t.noGames, t.noHistory, accent = NeonPurple)
        } else {
            stats.perGame.entries.sortedByDescending { it.value.matches }.forEach { (id, st) ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(gameName(id, lang), style = Type.body, color = Ink, modifier = Modifier.weight(1f))
                    Text(
                        String.format(t.winOfTmpl, st.wins, st.matches) + "  ·  ${st.points}",
                        style = Type.caption,
                        color = Muted
                    )
                }
                FadeDivider()
            }
        }

        Spacer(Modifier.height(22.dp))
        SectionHeader(t.historyTitle, accent = Cyan)
        Spacer(Modifier.height(8.dp))
        if (history.isEmpty()) {
            EmptyState(t.noHistory, t.profileNote, accent = Cyan)
        } else {
            history.take(10).forEach { h ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(gameName(h.game, lang), style = Type.body, color = Ink)
                        Text(
                            "${String.format(t.placeTmpl, h.place)}  ·  ${ago(h.at)}",
                            style = Type.caption,
                            color = Muted
                        )
                    }
                    Text("${h.points}", style = Type.title, color = Cyan)
                }
                FadeDivider()
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(t.profileNote, style = Type.caption, color = Muted.a(0.65f))
        Spacer(Modifier.height(14.dp))
    }

    val avatarPreview = pendingAvatar
    if (avatarPreview != null) {
        AlertDialog(
            onDismissRequest = { pendingAvatar = null },
            confirmButton = {
                TextButton(onClick = {
                    Photo.encode(avatarPreview, Photo.AVATAR_QUALITY)?.let { onPhoto(it) }
                    pendingAvatar = null
                }) { Text(t.save, color = Cyan, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingAvatar = null }) { Text(t.cancel, color = Muted) }
            },
            title = { Text(if (lang == "ar") "كده شكلها هتبان" else "This is how it will look", color = Ink) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        bitmap = avatarPreview.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(120.dp).clip(CircleShape)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (lang == "ar") "مربع، مقصوص من النص" else "Square, cropped from the centre",
                        style = Type.caption,
                        color = Muted
                    )
                }
            }
        )
    }

    val bannerPreview = pendingBanner
    if (bannerPreview != null) {
        AlertDialog(
            onDismissRequest = { pendingBanner = null },
            confirmButton = {
                TextButton(onClick = {
                    Photo.encode(bannerPreview, Photo.BANNER_QUALITY)?.let { onBannerPhoto(it) }
                    pendingBanner = null
                }) { Text(t.save, color = Cyan, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingBanner = null }) { Text(t.cancel, color = Muted) }
            },
            title = { Text(if (lang == "ar") "كده شكل البانر" else "This is how the banner will look", color = Ink) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        bitmap = bannerPreview.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (lang == "ar") "شريط عريض، مقصوص من النص" else "A wide strip, cropped from the centre",
                        style = Type.caption,
                        color = Muted
                    )
                }
            }
        )
    }
}

/** One badge: lit when earned, with the bar to it when not. */
@Composable
private fun AchievementBadge(a: Achievement, s: PlayerStats, ar: Boolean, modifier: Modifier = Modifier) {
    val done = Achievements.done(s, a)
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (done) Gold.a(0.14f) else CardBg.a(0.5f))
            .border(
                1.dp,
                if (done) Gold.a(0.42f) else Color.White.a(0.06f),
                RoundedCornerShape(16.dp)
            )
            .padding(10.dp)
    ) {
        Text(a.glyph, fontSize = 18.sp, color = if (done) Gold else Muted)
        Spacer(Modifier.height(4.dp))
        Text(
            if (ar) a.nameAr else a.nameEn,
            style = Type.caption,
            color = if (done) Ink else Muted,
            fontWeight = FontWeight.Bold,
            maxLines = 2
        )
        if (!done) {
            Spacer(Modifier.height(6.dp))
            XpBar(progress = Achievements.progress(s, a), height = 4.dp)
        }
    }
}

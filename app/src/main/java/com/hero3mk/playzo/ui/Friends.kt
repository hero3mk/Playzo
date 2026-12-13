package com.hero3mk.playzo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hero3mk.playzo.Friend
import com.hero3mk.playzo.FriendRequest
import com.hero3mk.playzo.Profile
import com.hero3mk.playzo.RecentPlayer
import com.hero3mk.playzo.Txt
import com.hero3mk.playzo.levelFor

/**
 * Friends: your player id, requests in and out, the friend list with live presence,
 * and the people you played with. Everything here is real server state.
 */
@Composable
fun FriendsScreen(
    t: Txt,
    profile: Profile,
    pid: String,
    friends: List<Friend>,
    requests: List<FriendRequest>,
    recent: List<RecentPlayer>,
    serverError: String?,
    onAdd: (String, (String?) -> Unit) -> Unit,
    onAccept: (String) -> Unit,
    onDecline: (String) -> Unit,
    onRemove: (String) -> Unit,
    onBlock: (String) -> Unit,
    onInvite: (String) -> Unit
) {
    val clip = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf<Friend?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Text(t.friendsTitle, style = Type.display, color = Ink)
        if (serverError != null) {
            Spacer(Modifier.height(8.dp))
            // The real reason, not a guess about the console. "Accounts are not enabled" is
            // only true when the anonymous sign-in itself is what failed.
            Text(errorText(t, serverError) ?: t.serverOff, style = Type.caption, color = Gold)
        }

        Spacer(Modifier.height(16.dp))
        GlassCard(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                PlayerAvatar(profile, 52.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        profile.username.ifBlank { "—" },
                        style = Type.title,
                        color = Ink
                    )
                    Spacer(Modifier.height(4.dp))
                    Pill(pid, accent = Cyan)
                }
                TextButton(onClick = {
                    clip.setText(AnnotatedString(pid))
                    copied = true
                }) {
                    Text(if (copied) t.copied else t.copyCode, style = Type.caption, color = NeonPurple)
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it.take(20)
                    result = null
                },
                label = { Text(t.addFriend) },
                placeholder = { Text(t.addHint) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = {
                    busy = true
                    result = null
                    onAdd(query) { err ->
                        busy = false
                        result = when (err) {
                            null -> t.requestSent
                            "notfound" -> t.notFoundUser
                            "self" -> t.notFoundUser
                            "taken" -> t.nameTaken
                            else -> errorText(t, err) ?: t.serverOff
                        }
                    }
                },
                enabled = !busy && query.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Bg)
            ) { Text(t.addButton, fontWeight = FontWeight.Bold) }
        }
        if (result != null) {
            Spacer(Modifier.height(6.dp))
            Text(result!!, style = Type.caption, color = Mint)
        }

        if (requests.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            SectionHeader(t.requestsTitle, accent = NeonPurple)
            Spacer(Modifier.height(8.dp))
            requests.forEach { r ->
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    tint = NeonPurple.a(0.10f),
                    elevation = 8.dp
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        NameAvatar(r.name.ifBlank { "?" }, 38.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                r.name.ifBlank { "?" },
                                style = Type.body,
                                color = Ink,
                                fontWeight = FontWeight.Bold
                            )
                            Text(r.pid, style = Type.caption, color = Muted)
                        }
                        TextButton(onClick = { onDecline(r.uid) }) {
                            Text(t.decline, style = Type.caption, color = Muted)
                        }
                        TextButton(onClick = { onAccept(r.uid) }) {
                            Text(t.accept, style = Type.caption, color = Cyan, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }

        Spacer(Modifier.height(20.dp))
        SectionHeader("${t.friendsTitle} · ${friends.size}", accent = Cyan)
        Spacer(Modifier.height(8.dp))
        if (friends.isEmpty()) {
            EmptyState(t.noFriends, t.addHint, accent = Cyan)
        } else {
            friends.forEach { f ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { open = f }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        NameAvatar(f.name.ifBlank { "?" }, 42.dp)
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Bg)
                                .padding(2.dp)
                        ) { PresenceDot(online = f.online, size = 11.dp) }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            f.name.ifBlank { "?" },
                            style = Type.body,
                            color = Ink,
                            fontWeight = FontWeight.Bold
                        )
                        val line = when {
                            f.room.isNotBlank() && f.game.isNotBlank() ->
                                (if (t.isAr) "بيلعب " else "playing ") + gameName(f.game, t.isAr) + "  ·  " + f.room
                            f.online -> t.onlineNow + "  ·  " + f.pid
                            else -> t.offlineNow + "  ·  " + f.pid
                        }
                        Text(line, style = Type.caption, color = if (f.online) Mint else Muted)
                    }
                    if (f.room.isNotBlank()) {
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Cyan.a(0.18f))
                                .clickable { onInvite(f.uid) }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                if (t.isAr) "اعزمه" else "Invite",
                                style = Type.caption,
                                color = Cyan,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                    }
                    Text("›", color = Muted, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                FadeDivider()
            }
        }

        if (recent.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            SectionHeader(t.recentTitle, accent = NeonPurple)
            Spacer(Modifier.height(8.dp))
            recent.take(8).forEach { r ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NameAvatar(r.name, 34.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(r.name, style = Type.body, color = Ink)
                        Text(t.playedWith, style = Type.caption, color = Muted)
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Box(Modifier.fillMaxWidth())
    }

    val shown = open
    if (shown != null) {
        val ar = t.isAr
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { open = null },
            confirmButton = {
                TextButton(onClick = { open = null }) { Text(t.back, color = Cyan) }
            },
            title = { Text(shown.name.ifBlank { "?" }, color = Ink) },
            text = {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NameAvatar(shown.name.ifBlank { "?" }, 46.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Pill(shown.pid, accent = Cyan)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                (if (shown.online) t.onlineNow else t.offlineNow) +
                                    (if (shown.room.isNotBlank()) "  ·  " + gameName(shown.game, ar) + " " + shown.room else ""),
                                style = Type.caption,
                                color = if (shown.online) Mint else Muted
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth()) {
                        StatTile(t.levelLabel, "${levelFor(shown.xp)}", Ink, Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        StatTile(t.matchesLabel, "${shown.matches}", Ink, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth()) {
                        StatTile(t.winsLabel, "${shown.wins}", Mint, Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        StatTile(t.pointsLabel, "${shown.points}", NeonPurple, Modifier.weight(1f))
                    }
                    if (shown.perGame.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        SectionHeader(t.perGameTitle, accent = NeonPurple)
                        Spacer(Modifier.height(6.dp))
                        shown.perGame.entries.sortedByDescending { it.value }.take(6).forEach { (id, wins) ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                                Text(gameName(id, ar), style = Type.body, color = Ink, modifier = Modifier.weight(1f))
                                Text("$wins", style = Type.caption, color = Mint)
                            }
                        }
                    }
                    if (shown.room.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(50))
                                .background(Cyan.a(0.18f))
                                .clickable { onInvite(shown.uid); open = null }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (ar) "اعزمه للروم بتاعتك" else "Invite to my room",
                                style = Type.body,
                                color = Cyan,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { onRemove(shown.uid); open = null }) {
                            Text(t.removeFriend, style = Type.caption, color = Muted)
                        }
                        TextButton(onClick = { onBlock(shown.uid); open = null }) {
                            Text(t.blockUser, style = Type.caption, color = Color(0xFFFF6B8A))
                        }
                    }
                }
            }
        )
    }
}

/** A game's name in the player's language, or its id when the game is gone. */
private fun gameName(id: String, ar: Boolean): String {
    val g = com.hero3mk.playzo.games.GameRegistry.byId(id) ?: return id
    return if (ar) g.info.nameAr else g.info.nameEn
}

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

/**
 * Friends: your player id, requests in and out, the friend list with live presence,
 * and the people you played with. Everything on this screen is read from the server.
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
    onBlock: (String) -> Unit
) {
    val clip = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Text(t.friendsTitle, color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(6.dp))
        Text(t.friendsNote, color = Muted, fontSize = 12.sp)
        if (serverError != null) {
            Spacer(Modifier.height(8.dp))
            Text(t.serverOff, color = Gold, fontSize = 12.sp)
        }

        Spacer(Modifier.height(16.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.verticalGradient(listOf(CardBg, Bg2)))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayerAvatar(profile, 52.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    profile.username.ifBlank { "—" },
                    color = Ink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(2.dp))
                Text(pid, color = Cyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = {
                clip.setText(AnnotatedString(pid))
                copied = true
            }) {
                Text(if (copied) t.copied else t.copyCode, color = NeonPurple, fontSize = 12.sp)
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
                            else -> t.serverOff
                        }
                    }
                },
                enabled = !busy && query.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Purple, contentColor = Ink)
            ) { Text(t.addButton) }
        }
        if (result != null) {
            Spacer(Modifier.height(6.dp))
            Text(result!!, color = Mint, fontSize = 12.sp)
        }

        if (requests.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            Text(t.requestsTitle, color = NeonPurple, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            requests.forEach { r ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(CardBg)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NameAvatar(r.name.ifBlank { "?" }, 38.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            r.name.ifBlank { "?" },
                            color = Ink,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(r.pid, color = Muted, fontSize = 11.sp)
                    }
                    TextButton(onClick = { onDecline(r.uid) }) {
                        Text(t.decline, color = Muted, fontSize = 12.sp)
                    }
                    TextButton(onClick = { onAccept(r.uid) }) {
                        Text(t.accept, color = Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }

        Spacer(Modifier.height(20.dp))
        Text("${t.friendsTitle} · ${friends.size}", color = NeonPurple, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        if (friends.isEmpty()) {
            Text(t.noFriends, color = Muted, fontSize = 12.sp)
        } else {
            friends.forEach { f ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        NameAvatar(f.name.ifBlank { "?" }, 40.dp)
                        Box(
                            Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(if (f.online) Mint else Muted.copy(alpha = 0.6f))
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            f.name.ifBlank { "?" },
                            color = Ink,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            (if (f.online) t.onlineNow else t.offlineNow) + "  ·  " + f.pid,
                            color = if (f.online) Mint else Muted,
                            fontSize = 11.sp
                        )
                    }
                    TextButton(onClick = { onRemove(f.uid) }) {
                        Text(t.removeFriend, color = Muted, fontSize = 11.sp)
                    }
                    TextButton(onClick = { onBlock(f.uid) }) {
                        Text(t.blockUser, color = Color(0xFFFF6B8A), fontSize = 11.sp)
                    }
                }
            }
        }

        if (recent.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            Text(t.recentTitle, color = NeonPurple, fontSize = 13.sp, fontWeight = FontWeight.Bold)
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
                        Text(r.name, color = Ink, fontSize = 13.sp)
                        Text(t.playedWith, color = Muted, fontSize = 11.sp)
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Box(Modifier.fillMaxWidth())
    }
}

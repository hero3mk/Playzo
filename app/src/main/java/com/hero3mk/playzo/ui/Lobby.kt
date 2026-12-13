package com.hero3mk.playzo.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hero3mk.playzo.Room
import com.hero3mk.playzo.Txt
import com.hero3mk.playzo.games.GameRegistry

private fun copyCode(ctx: Context, code: String) {
    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText("room", code))
}

private fun shareCode(ctx: Context, code: String) {
    val text = "Playzo 🎮\nكود الروم: $code\nhttps://github.com/hero3mk/Playzo/releases"
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    val chooser = Intent.createChooser(send, null)
    chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    ctx.startActivity(chooser)
}

@Composable
fun LobbyScreen(
    t: Txt,
    room: Room,
    myUid: String?,
    lang: String,
    onStart: () -> Unit,
    onLeave: () -> Unit,
    onPickGame: (String) -> Unit
) {
    val ctx = LocalContext.current
    val isHost = myUid != null && room.host == myUid
    var copied by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(t.roomCode, color = Muted, fontSize = 14.sp)
        Spacer(Modifier.height(4.dp))
        Text(room.code, color = Cyan, fontSize = 46.sp, fontWeight = FontWeight.Bold, letterSpacing = 10.sp)
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { copyCode(ctx, room.code); copied = true }) {
                Text(if (copied) t.copied else t.copyCode)
            }
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = { shareCode(ctx, room.code) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Purple,
                    contentColor = Ink
                )
            ) {
                Text(t.share)
            }
        }

        Spacer(Modifier.height(26.dp))
        Text(t.players + "  " + room.players.size + "/4", color = Muted, fontSize = 14.sp)
        Spacer(Modifier.height(10.dp))

        for (seat in 0 until 4) {
            val p = room.players.firstOrNull { it.seat == seat }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (p != null) CardBg else CardHi.copy(alpha = 0.4f))
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        if (p == null) "—" else p.name,
                        color = if (p == null) Muted else Ink,
                        fontSize = 16.sp,
                        fontWeight = if (p?.uid == myUid) FontWeight.Bold else FontWeight.Normal
                    )
                    if (p != null && p.uid == room.host) {
                        Text(t.host, color = NeonPurple, fontSize = 12.sp)
                    } else if (p != null && p.uid == myUid) {
                        Text(t.you, color = Cyan, fontSize = 12.sp)
                    }
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        val game = GameRegistry.byId(room.game) ?: GameRegistry.ready().firstOrNull()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(CardBg)
                .padding(16.dp)
        ) {
            Column {
                Text(
                    if (game == null) t.gameName else if (lang == "ar") game.info.nameAr else game.info.nameEn,
                    color = Ink,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (game == null) t.gameDesc else if (lang == "ar") game.info.descAr else game.info.descEn,
                    color = Muted,
                    fontSize = 13.sp
                )
                if (isHost && GameRegistry.ready().size > 1) {
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GameRegistry.ready().forEach { g ->
                            val selected = g.info.id == room.game
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) Purple else CardHi)
                                    .clickable { onPickGame(g.info.id) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    if (lang == "ar") g.info.nameAr else g.info.nameEn,
                                    color = if (selected) Ink else Muted,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        if (isHost) {
            Button(
                onClick = onStart,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Purple,
                    contentColor = Ink
                )
            ) {
                Text(t.start, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
        } else {
            Text(t.waitingHost, color = Muted, fontSize = 14.sp)
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onLeave) { Text(t.leave, color = Muted) }
    }
}

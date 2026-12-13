package com.hero3mk.playzo.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.hero3mk.playzo.Room
import com.hero3mk.playzo.Txt
import com.hero3mk.playzo.games.GameRegistry
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay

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
    onPickGame: (String) -> Unit,
    onReady: (Boolean) -> Unit = {},
    onKick: (String) -> Unit = {},
    onCountdown: () -> Unit = {},
    onPass: (String) -> Unit = {},
    onSolo: (String) -> Unit = {},
    onUnKick: (String) -> Unit = {}
) {
    val ctx = LocalContext.current
    val isHost = myUid != null && room.host == myUid
    var copied by remember { mutableStateOf(false) }
    // Removing a player is permanent for this room code, so it asks first.
    var kickAsk by remember { mutableStateOf<com.hero3mk.playzo.Player?>(null) }
    val me = room.player(myUid)
    val iAmReady = me?.get("ready") == "1"
    val othersReady = room.players.filter { it.uid != room.host }.all { it.get("ready") == "1" }
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    val counting = room.countdown > now
    LaunchedEffect(room.countdown) {
        while (room.countdown > System.currentTimeMillis()) {
            now = System.currentTimeMillis()
            delay(120)
        }
        now = System.currentTimeMillis()
        // The host's phone is the one that actually starts the match.
        if (room.countdown > 0L && isHost) onStart()
    }

    // The room is tall: a code, up to four seats, fifteen games and the lock. On a 720x1560
    // phone that is more than one screen, so the middle scrolls and the controls that start the
    // match are pinned at the bottom where they can never be pushed off the screen.
    val capacity = GameRegistry.byId(room.game)?.info?.maxPlayers ?: 4
    val needed = GameRegistry.byId(room.game)?.info?.minPlayers ?: 2
    val waitingOn = room.players
        .filter { it.uid != room.host && it.get("ready") != "1" }
        .map { it.name }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // ---- the code, always at the top ----
        Spacer(Modifier.height(18.dp))
        Text(t.roomCode, color = Muted, fontSize = 14.sp)
        Spacer(Modifier.height(2.dp))
        Text(room.code, color = Cyan, fontSize = 42.sp, fontWeight = FontWeight.Bold, letterSpacing = 10.sp)
        Spacer(Modifier.height(10.dp))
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

        // ---- everything that can be long: scrolls inside this area ----
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(top = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(t.players + "  " + room.players.size + "/" + capacity, color = Muted, fontSize = 14.sp)
            Spacer(Modifier.height(10.dp))

            for (seat in 0 until capacity) {
                val p = room.players.firstOrNull { it.seat == seat }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (p != null) CardBg else CardHi.a(0.4f))
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (p == null) "—" else p.name,
                            color = if (p == null) Muted else Ink,
                            fontSize = 16.sp,
                            fontWeight = if (p?.uid == myUid) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.weight(1f)
                        )
                        if (p != null && p.uid == room.host) {
                            Text(t.host, color = NeonPurple, fontSize = 12.sp)
                        } else if (p != null && p.uid == myUid) {
                            Text(t.you, color = Cyan, fontSize = 12.sp)
                        }
                        if (p != null && p.uid != room.host) {
                            Spacer(Modifier.width(8.dp))
                            // A dropped connection is shown, not hidden: the seat stays and says
                            // so, instead of the player quietly vanishing from the room.
                            val gone = p.get("online") == "0"
                            Text(
                                when {
                                    gone -> if (lang == "ar") "غير متصل" else "offline"
                                    p.get("ready") == "1" -> "✓"
                                    else -> "…"
                                },
                                color = if (gone) Rose else if (p.get("ready") == "1") Mint else Muted,
                                fontSize = if (gone) 11.sp else 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (isHost && p != null && p.uid != room.host) {
                            // Kept well away from the ready tick and drawn as a quiet button:
                            // a host must not delete a friend's evening with one stray tap.
                            Spacer(Modifier.width(18.dp))
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { kickAsk = p }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("⋯", color = Muted, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (isHost && room.kicked.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    if (lang == "ar") "مشطوبين من الروم" else "Removed from this room",
                    color = Muted,
                    fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth()
                )
                room.kicked.forEach { u ->
                    Row(
                        Modifier.fillMaxWidth().padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            room.kickedNames[u] ?: ((if (lang == "ar") "لاعب " else "Player ") + u.takeLast(4)),
                            color = Ink,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Cyan.a(0.18f))
                                .clickable { onUnKick(u) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                if (lang == "ar") "رجّعه" else "Invite back",
                                color = Cyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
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
                        // Fifteen games will not fit on one line, so they wrap in threes.
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            GameRegistry.ready().chunked(3).forEach { rowGames ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    rowGames.forEach { g ->
                                        val selected = g.info.id == room.game
                                        Box(
                                            Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(if (selected) Purple else CardHi)
                                                .clickable { onPickGame(g.info.id) }
                                                .padding(horizontal = 8.dp, vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                if (lang == "ar") g.info.nameAr else g.info.nameEn,
                                                color = if (selected) Ink else Muted,
                                                fontSize = 12.sp,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    repeat(3 - rowGames.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                }
            }

            if (isHost) {
                Spacer(Modifier.height(14.dp))
                var lock by remember { mutableStateOf("") }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = lock,
                        onValueChange = { lock = it.take(20) },
                        label = { Text(if (lang == "ar") "قفل الروم" else "Room lock") },
                        placeholder = { Text(if (lang == "ar") "سيبه فاضي ومفتوح" else "Leave empty to stay open") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (room.pass.isBlank()) CardHi.a(0.6f) else Mint.a(0.22f))
                            .clickable { onPass(lock) }
                            .padding(horizontal = 14.dp, vertical = 16.dp)
                    ) {
                        Text(
                            if (room.pass.isBlank()) (if (lang == "ar") "اقفل" else "Lock")
                            else (if (lang == "ar") "مقفول" else "Locked"),
                            color = if (room.pass.isBlank()) Muted else Mint,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // A room that is still short of players must not be a dead end: the same game is
            // playable on this phone right now.
            if (room.players.size < needed) {
                Spacer(Modifier.height(14.dp))
                Text(
                    (if (lang == "ar") "محتاج $needed لاعبين على الأقل. تقدر تجربها لوحدك دلوقتي."
                    else "Needs at least $needed players. You can try it on this phone now."),
                    color = Muted,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Cyan.a(0.18f))
                        .clickable { onSolo(room.game) }
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (lang == "ar") "العبها لوحدك دلوقتي" else "Play it on this phone now",
                        color = Cyan,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            // Room for the chat chip that floats in the corner, so the last row of games can
            // always be scrolled clear of it.
            Spacer(Modifier.height(76.dp))
        }

        // ---- the controls that start the match: pinned, never scrolled away ----
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (counting) {
                val left = ((room.countdown - now) / 1000L + 1L).coerceAtLeast(1L)
                Text("$left", color = Cyan, fontSize = 40.sp, fontWeight = FontWeight.Bold)
                Text(if (lang == "ar") "استعد…" else "Get ready…", color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
            } else {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (iAmReady) Mint.a(0.18f) else CardHi.a(0.5f))
                        .clickable { onReady(!iAmReady) }
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (iAmReady) (if (lang == "ar") "جاهز ✓" else "Ready ✓")
                        else (if (lang == "ar") "أنا جاهز" else "I am ready"),
                        color = if (iAmReady) Mint else Ink,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(10.dp))
            }

            if (isHost) {
                val canStart = othersReady && room.players.size >= needed
                Button(
                    onClick = { if (canStart && !counting) onCountdown() },
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (canStart) Purple else CardBg,
                        contentColor = if (canStart) Ink else Muted
                    )
                ) {
                    Text(
                        when {
                            room.players.size < needed ->
                                if (lang == "ar") "محتاج $needed لاعبين" else "Needs $needed players"
                            waitingOn.isNotEmpty() ->
                                if (lang == "ar") "مستني " + waitingOn.joinToString("، ")
                                else "Waiting for " + waitingOn.joinToString(", ")
                            else -> t.start
                        },
                        fontSize = if (waitingOn.isNotEmpty() && room.players.size >= needed) 14.sp else 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            } else {
                Text(
                    if (iAmReady) t.waitingHost else (if (lang == "ar") "اضغط جاهز لما تكون مستعد" else "Tap ready when you are set"),
                    color = Muted,
                    fontSize = 14.sp
                )
            }
            TextButton(onClick = onLeave) { Text(t.leave, color = Muted) }
        }
    }

    val ask = kickAsk
    if (ask != null) {
        Dialog(onDismissRequest = { kickAsk = null }) {
            Column(
                Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(CardBg)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    if (lang == "ar") "شيل ${ask.name} من الروم؟" else "Remove ${ask.name} from the room?",
                    color = Ink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (lang == "ar") "مش هيعرف يرجع بالكود ده تاني."
                    else "They will not be able to come back with this code.",
                    color = Muted,
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(CardHi)
                            .clickable { kickAsk = null }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (lang == "ar") "إلغاء" else "Cancel",
                            color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Rose.a(0.22f))
                            .clickable {
                                onKick(ask.uid)
                                kickAsk = null
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (lang == "ar") "شيل" else "Remove",
                            color = Rose, fontSize = 14.sp, fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

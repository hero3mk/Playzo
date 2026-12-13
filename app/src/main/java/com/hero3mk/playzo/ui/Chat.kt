package com.hero3mk.playzo.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hero3mk.playzo.Room
import com.hero3mk.playzo.Sound

/**
 * Room chat. Every player writes their own messages under their own seat, which is exactly
 * what the room rules already allow, so chat needs no new permissions: nobody can write into
 * anybody else's thread.
 */
@Composable
fun RoomChatOverlay(
    room: Room,
    myUid: String?,
    ar: Boolean,
    barVisible: Boolean,
    onSend: (String) -> Unit,
    /**
     * How far the chip sits above the bottom edge. The room screen pins its own start controls
     * down there, so it lifts the chip clear of them instead of letting it sit on top.
     */
    lift: Dp = 0.dp
) {
    var open by rememberSaveable { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    val messages = room.chat

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = (if (barVisible) 118.dp else 26.dp) + lift),
            horizontalAlignment = Alignment.End
        ) {
            if (open) {
                GlassCard(Modifier.fillMaxWidth(0.94f)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (ar) "شات الروم" else "Room chat",
                                style = Type.title,
                                color = Ink,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        if (messages.isEmpty()) {
                            Text(
                                if (ar) "لسه مفيش كلام. ابدأ إنت." else "Nothing said yet. Start it.",
                                style = Type.caption,
                                color = Muted
                            )
                        } else {
                            messages.takeLast(6).forEach { m ->
                                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                                    Text(
                                        (if (m.uid == myUid) (if (ar) "إنت" else "you") else m.name) + ": ",
                                        style = Type.caption,
                                        color = if (m.uid == myUid) NeonPurple else Cyan,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(m.text, style = Type.body, color = Ink)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(CardBg.a(0.65f))
                                .border(1.dp, Cyan.a(0.28f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 12.dp)
                        ) {
                            if (draft.isEmpty()) {
                                Text(if (ar) "اكتب حاجة…" else "Say something…", style = Type.body, color = Muted)
                            }
                            BasicTextField(
                                value = draft,
                                onValueChange = { draft = it.take(180) },
                                singleLine = true,
                                textStyle = TextStyle(fontSize = 15.sp, color = Ink),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(onSend = {
                                    if (draft.isNotBlank()) {
                                        onSend(draft)
                                        draft = ""
                                    }
                                }),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        TiltCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Cyan.a(0.24f)),
                            tilt = false,
                            onClick = {
                                if (draft.isNotBlank()) {
                                    onSend(draft)
                                    draft = ""
                                    Sound.tap()
                                }
                            }
                        ) {
                            Box(
                                Modifier.fillMaxWidth().padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    if (ar) "إرسال" else "Send",
                                    style = Type.body,
                                    color = Ink,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
            TiltCard(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Cyan.a(0.22f))
                    .border(1.dp, Cyan.a(0.35f), RoundedCornerShape(50)),
                tilt = false,
                onClick = {
                    open = !open
                    Sound.tap()
                }
            ) {
                Row(
                    Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("💬", fontSize = 15.sp)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (messages.isEmpty()) (if (ar) "شات" else "Chat") else "${messages.size}",
                        style = Type.caption,
                        color = Ink,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

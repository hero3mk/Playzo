package com.hero3mk.playzo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hero3mk.playzo.Diag
import com.hero3mk.playzo.Txt
import com.hero3mk.playzo.games.GameRegistry

@Composable
fun HomeScreen(
    t: Txt,
    lang: String,
    name: String,
    busy: Boolean,
    error: String?,
    detail: String?,
    configured: Boolean,
    onName: (String) -> Unit,
    onCreate: () -> Unit,
    onJoin: (String) -> Unit,
    onSolo: () -> Unit,
    onLibrary: () -> Unit,
    onLang: (String) -> Unit,
    onClearError: () -> Unit
) {
    var code by remember { mutableStateOf("") }
    var showLog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        // Brand header. Long-press the wordmark for the diagnostic log.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            PlayzoMark(36.dp)
            Spacer(Modifier.width(10.dp))
            Column(
                Modifier.pointerInput(Unit) {
                    detectTapGestures(onLongPress = { showLog = true })
                }
            ) {
                PlayzoWordmark(20)
                Text(
                    if (name.isBlank()) t.tagline else String.format(t.greetingTmpl, name),
                    color = Muted,
                    fontSize = 11.sp
                )
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { onLang(if (lang == "ar") "en" else "ar") }) {
                Text(t.switchLang, color = Muted, fontSize = 12.sp)
            }
            Avatar(name, 36.dp)
        }

        Spacer(Modifier.height(20.dp))

        if (name.isBlank()) {
            OutlinedTextField(
                value = name,
                onValueChange = { onName(it); onClearError() },
                label = { Text(t.nameLabel) },
                placeholder = { Text(t.nameHint) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(14.dp))
        }

        // Quick play: practice, on this phone only.
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.linearGradient(listOf(Purple, DeepPurple)))
                .clickable { onSolo() }
                .padding(18.dp)
        ) {
            Column {
                Text(t.quickPlay, color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(4.dp))
                Text(t.quickPlayNote, color = Ink.copy(alpha = 0.78f), fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(12.dp))

        // Online room.
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(CardBg)
                .clickable { onCreate() }
                .padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(t.createRoom, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(3.dp))
                    Text(t.joinRoom, color = Muted, fontSize = 12.sp)
                }
                Text("›", color = Cyan, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = code,
                onValueChange = { v ->
                    code = v.uppercase().filter { it.isLetter() }.take(4)
                    onClearError()
                },
                label = { Text(t.codeLabel) },
                placeholder = { Text(t.codeHint) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = { onJoin(code) },
                enabled = !busy,
                colors = ButtonDefaults.buttonColors(containerColor = Purple, contentColor = Ink),
                modifier = Modifier.height(54.dp)
            ) { Text(t.join) }
        }

        val shown = errorText(t, error)
        if (shown != null) {
            Spacer(Modifier.height(12.dp))
            Text(shown, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
        }
        if (detail != null) {
            Spacer(Modifier.height(4.dp))
            Text(detail, color = Muted, fontSize = 11.sp)
        }
        if (!configured) {
            Spacer(Modifier.height(12.dp))
            Text(t.offline, color = NeonPurple, fontSize = 12.sp)
        }

        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(t.library, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onLibrary) {
                Text(if (lang == "ar") "الكل" else "All", color = Cyan, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.height(4.dp))
        GameRegistry.ready().forEach { g ->
            GameCard(info = g.info, lang = lang, modifier = Modifier.fillMaxWidth()) { onLibrary() }
            Spacer(Modifier.height(10.dp))
        }

        Spacer(Modifier.height(10.dp))
        Text("Play. Connect. Compete.", color = Muted.copy(alpha = 0.55f), fontSize = 11.sp)
        Spacer(Modifier.height(16.dp))
    }

    if (showLog) {
        AlertDialog(
            onDismissRequest = { showLog = false },
            confirmButton = { TextButton(onClick = { showLog = false }) { Text("OK") } },
            title = { Text("سجل التشخيص / Log", color = Ink) },
            text = { SelectionContainer { Text(Diag.snapshot(), fontSize = 10.sp, color = Ink) } }
        )
    }
}

/** Deep end of the purple gradient. */
internal val DeepPurple = Color(0xFF2B1B4D)

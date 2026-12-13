package com.hero3mk.playzo.ui

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hero3mk.playzo.Diag
import com.hero3mk.playzo.Txt

@Composable
fun HomeScreen(
    t: Txt,
    lang: String,
    name: String,
    busy: Boolean,
    error: String?,
    configured: Boolean,
    detail: String?,
    onName: (String) -> Unit,
    onCreate: () -> Unit,
    onJoin: (String) -> Unit,
    onSolo: () -> Unit,
    onLang: (String) -> Unit,
    onClearError: () -> Unit
) {
    var code by remember { mutableStateOf("") }
    var showLog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Spacer(Modifier.height(24.dp))
        Text(
            "Playzo",
            color = Mint,
            fontSize = 46.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.pointerInput(Unit) {
                detectTapGestures(onLongPress = { showLog = true })
            }
        )
        Spacer(Modifier.height(6.dp))
        Text(t.tagline, color = Muted, fontSize = 15.sp)
        Spacer(Modifier.height(32.dp))

        OutlinedTextField(
            value = name,
            onValueChange = { onName(it); onClearError() },
            label = { Text(t.nameLabel) },
            placeholder = { Text(t.nameHint) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(18.dp))

        Button(
            onClick = onCreate,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Mint,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Text(t.createRoom, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(26.dp))
        Text(t.joinRoom, color = Muted, fontSize = 14.sp)
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = code,
            onValueChange = { v ->
                code = v.uppercase().filter { it.isLetter() }.take(4)
                onClearError()
            },
            label = { Text(t.codeLabel) },
            placeholder = { Text(t.codeHint) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = { onJoin(code) },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text(t.join)
        }

        val shown = errorText(t, error)
        if (shown != null) {
            Spacer(Modifier.height(14.dp))
            Text(shown, color = MaterialTheme.colorScheme.error, fontSize = 14.sp)
        }
        if (detail != null) {
            Spacer(Modifier.height(4.dp))
            Text(detail, color = Muted, fontSize = 11.sp)
        }
        if (!configured) {
            Spacer(Modifier.height(14.dp))
            Text(t.offline, color = Gold, fontSize = 13.sp)
        }

        Spacer(Modifier.height(22.dp))
        OutlinedButton(
            onClick = onSolo,
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text(t.practice)
        }
        Spacer(Modifier.height(6.dp))
        Text(t.practiceNote, color = Muted, fontSize = 12.sp)

        Spacer(Modifier.height(24.dp))
        Text(t.soon, color = Muted, fontSize = 13.sp)
        Spacer(Modifier.height(10.dp))
        TextButton(onClick = { onLang(if (lang == "ar") "en" else "ar") }) {
            Text(t.switchLang, color = Mint)
        }
    }

    if (showLog) {
        AlertDialog(
            onDismissRequest = { showLog = false },
            confirmButton = {
                TextButton(onClick = { showLog = false }) { Text("OK") }
            },
            title = { Text("سجل التشخيص / Log") },
            text = {
                SelectionContainer {
                    Text(Diag.snapshot(), fontSize = 10.sp, color = Ink)
                }
            }
        )
    }
}

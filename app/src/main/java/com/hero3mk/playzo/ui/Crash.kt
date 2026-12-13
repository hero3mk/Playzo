package com.hero3mk.playzo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import com.hero3mk.playzo.Diag

/**
 * If the last run died, the next run says so instead of pretending nothing happened.
 * The app writes the stack trace to a file before it goes; this puts it on screen so the
 * tester can photograph it, which is the only log we get back from a phone.
 */
@Composable
fun CrashReportCard(ar: Boolean) {
    var text by remember { mutableStateOf(Diag.crashes()) }
    var open by remember { mutableStateOf(false) }
    val shown = text
    if (shown == null) return

    Box(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x33FF6B8A))
            .clickable { open = true }
            .padding(14.dp)
    ) {
        Column {
            Text(
                if (ar) "آخر مرة التطبيق وقع" else "The app crashed last time",
                color = Color(0xFFFF9AA6),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                shown.lines().takeLast(3).joinToString("\n"),
                color = Muted,
                fontSize = 10.sp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                if (ar) "اضغط تشوف التفاصيل" else "Tap for the details",
                color = Cyan,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }

    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = { open = false }) { Text("OK", color = Cyan) }
            },
            dismissButton = {
                TextButton(onClick = {
                    Diag.clearCrashes()
                    text = null
                    open = false
                }) { Text(if (ar) "امسح" else "Clear", color = Muted) }
            },
            title = { Text(if (ar) "تفاصيل الوقعة" else "Crash details", color = Ink) },
            text = {
                Box(Modifier.fillMaxWidth().height(300.dp).verticalScroll(rememberScrollState())) {
                    Text(shown, fontSize = 10.sp, color = Ink)
                }
            }
        )
    }
}

/** A plain full screen for the worst case: something failed and nothing else can draw. */
@Composable
fun CrashScreen(error: Throwable?, ar: Boolean, onRetry: () -> Unit) {
    Box(Modifier.fillMaxWidth().background(Bg)) {
        Column(Modifier.fillMaxWidth().padding(22.dp)) {
            Text(
                if (ar) "حصلت مشكلة" else "Something went wrong",
                color = Ink,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black
            )
            Spacer(Modifier.height(10.dp))
            Text(
                (error?.message ?: "") + "\n" + (error?.stackTrace?.take(5)?.joinToString("\n") { "at " + it } ?: ""),
                color = Color(0xFFFF9AA6),
                fontSize = 10.sp
            )
            Spacer(Modifier.height(16.dp))
            TextButton(onClick = onRetry) { Text(if (ar) "جرّب تاني" else "Try again", color = Cyan) }
        }
    }
}

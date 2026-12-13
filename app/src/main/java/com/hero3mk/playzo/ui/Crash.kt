package com.hero3mk.playzo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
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
 * A screen in front of a failure, instead of a closed app. Whatever throws while a screen is
 * being composed lands here, is written to the crash file, and the player can carry on.
 */
@Composable
fun CrashGuard(ar: Boolean = true, content: @Composable () -> Unit) {
    var error by remember { mutableStateOf<Throwable?>(null) }
    val shown = error
    if (shown != null) {
        CrashScreen(shown, ar) { error = null }
        return
    }
    try {
        content()
    } catch (t: Throwable) {
        Diag.crash(t)
        error = t
    }
}

@Composable
private fun CrashScreen(error: Throwable, ar: Boolean, onRetry: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Bg)) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(22.dp)
        ) {
            Spacer(Modifier.height(60.dp))
            Text(
                if (ar) "حصلت مشكلة في الشاشة دي" else "Something went wrong here",
                color = Ink,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black
            )
            Spacer(Modifier.height(8.dp))
            Text(
                if (ar) "التطبيق شغال، الشاشة دي بس اللي وقعت. التفاصيل تحت، وابعتلي صورة منها."
                else "The app is still running, only this screen failed. The details are below.",
                color = Muted,
                fontSize = 13.sp
            )
            Spacer(Modifier.height(16.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CardBg)
                    .padding(12.dp)
            ) {
                Text(
                    (error.message ?: error.javaClass.simpleName) + "\n\n" +
                        error.stackTrace.take(6).joinToString("\n") { "at " + it },
                    color = Color(0xFFFF9AA6),
                    fontSize = 10.sp
                )
            }
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onRetry,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Bg)
            ) {
                Text(if (ar) "جرّب تاني" else "Try again", fontWeight = FontWeight.Black)
            }
        }
    }
}

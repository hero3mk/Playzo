package com.hero3mk.playzo.ui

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hero3mk.playzo.Txt
import com.hero3mk.playzo.games.GameCategory
import com.hero3mk.playzo.games.GameInfo
import com.hero3mk.playzo.games.GameRegistry

fun categoryName(c: GameCategory, lang: String): String {
    val ar = lang == "ar"
    return when (c) {
        GameCategory.Classic -> if (ar) "كلاسيك" else "Classic"
        GameCategory.Party -> if (ar) "حفلات" else "Party"
        GameCategory.Quiz -> if (ar) "أسئلة" else "Quiz"
        GameCategory.Words -> if (ar) "كلمات" else "Words"
        GameCategory.Arcade -> if (ar) "أركيد" else "Arcade"
        GameCategory.Drawing -> if (ar) "رسم" else "Drawing"
        GameCategory.Strategy -> if (ar) "استراتيجية" else "Strategy"
        GameCategory.Social -> if (ar) "اجتماعي" else "Social"
        GameCategory.Solo -> if (ar) "فردي" else "Solo"
    }
}

@Composable
fun GameCard(
    info: GameInfo,
    lang: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(
                    listOf(CardBg, Bg2)
                )
            )
            .clickable { onClick() }
            .padding(16.dp)
    ) {
        Column {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(info.accent, Purple))),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (lang == "ar") info.nameAr.take(1) else info.nameEn.take(1),
                    color = Bg,
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                if (lang == "ar") info.nameAr else info.nameEn,
                color = Ink,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                if (info.minPlayers == info.maxPlayers) "${info.minPlayers}" else "${info.minPlayers}-${info.maxPlayers}",
                color = Muted,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
fun LibraryScreen(
    t: Txt,
    lang: String,
    onBack: () -> Unit,
    onCreateRoom: (String) -> Unit,
    onPlaySolo: () -> Unit
) {
    var picked by remember { mutableStateOf<GameInfo?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                t.library,
                color = Ink,
                fontSize = 26.sp,
                fontWeight = FontWeight.Black
            )
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onBack) { Text(t.back, color = NeonPurple) }
        }
        Spacer(Modifier.height(6.dp))
        Text(t.libraryNote, color = Muted, fontSize = 13.sp)
        Spacer(Modifier.height(18.dp))

        GameRegistry.categories().forEach { cat ->
            val games = GameRegistry.byCategory(cat)
            if (games.isNotEmpty()) {
                Text(
                    categoryName(cat, lang),
                    color = NeonPurple,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                games.forEach { g ->
                    GameCard(
                        info = g.info,
                        lang = lang,
                        modifier = Modifier.fillMaxWidth()
                    ) { picked = g.info }
                    Spacer(Modifier.height(10.dp))
                }
                Spacer(Modifier.height(14.dp))
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(t.libraryMore, color = Muted, fontSize = 12.sp)
    }

    val info = picked
    if (info != null) {
        AlertDialog(
            onDismissRequest = { picked = null },
            confirmButton = {
                Button(
                    onClick = {
                        picked = null
                        onCreateRoom(info.id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Purple,
                        contentColor = Ink
                    )
                ) { Text(t.createRoom) }
            },
            dismissButton = {
                TextButton(onClick = { picked = null }) { Text(t.cancel, color = Muted) }
            },
            title = { Text(if (lang == "ar") info.nameAr else info.nameEn, color = Ink) },
            text = {
                Column {
                    Text(if (lang == "ar") info.descAr else info.descEn, color = Muted, fontSize = 13.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "${info.minPlayers}-${info.maxPlayers} " + t.playersWord,
                        color = Muted,
                        fontSize = 12.sp
                    )
                    if (info.id == "stop") {
                        Spacer(Modifier.height(10.dp))
                        TextButton(onClick = { picked = null; onPlaySolo() }) {
                            Text(t.practice, color = Cyan)
                        }
                    }
                }
            }
        )
    }
}

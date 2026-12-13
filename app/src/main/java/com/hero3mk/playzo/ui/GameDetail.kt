package com.hero3mk.playzo.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hero3mk.playzo.GameStat
import com.hero3mk.playzo.Txt
import com.hero3mk.playzo.games.GameInfo
import com.hero3mk.playzo.winRate

/** One game's own screen: what it is, who it is for, your record, and the ways in. */
@Composable
fun GameDetailScreen(
    t: Txt,
    lang: String,
    info: GameInfo,
    stat: GameStat?,
    onBack: () -> Unit,
    onSolo: () -> Unit,
    onCreate: () -> Unit
) {
    val ar = lang == "ar"
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹  " + t.back, color = NeonPurple, fontSize = 14.sp) }
        }
        Spacer(Modifier.height(10.dp))

        Box(
            Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(info.accent, Purple))),
            contentAlignment = Alignment.Center
        ) {
            Text(
                if (ar) info.nameAr.take(1) else info.nameEn.take(1),
                color = Bg,
                fontSize = 34.sp,
                fontWeight = FontWeight.Black
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            if (ar) info.nameAr else info.nameEn,
            color = Ink,
            fontSize = 26.sp,
            fontWeight = FontWeight.Black
        )
        Spacer(Modifier.height(8.dp))
        Text(
            if (info.minPlayers == info.maxPlayers) "${info.minPlayers} ${t.playersWord}"
            else "${info.minPlayers}-${info.maxPlayers} ${t.playersWord}",
            color = Cyan,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(18.dp))
        Text(t.howToPlay, color = NeonPurple, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(if (ar) info.descAr else info.descEn, color = Ink.copy(alpha = 0.86f), fontSize = 14.sp)

        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth()) {
            StatBox(t.matchesLabel, "${stat?.matches ?: 0}", Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            StatBox(t.winsLabel, "${stat?.wins ?: 0}", Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            StatBox(t.winRateLabel, "${winRate(stat?.wins ?: 0, stat?.matches ?: 0)}%", Modifier.weight(1f))
        }

        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onCreate,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Purple, contentColor = Ink)
        ) { Text(t.openRoom, fontSize = 16.sp, fontWeight = FontWeight.Bold) }

        Spacer(Modifier.height(10.dp))
        Button(
            onClick = onSolo,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CardBg, contentColor = Ink)
        ) { Text(t.practice, fontSize = 15.sp, fontWeight = FontWeight.Bold) }

        Spacer(Modifier.height(16.dp))
    }
}

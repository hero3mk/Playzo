package com.hero3mk.playzo.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹  " + t.back, style = Type.body, color = NeonPurple) }
        }
        Spacer(Modifier.height(6.dp))

        // The glyph sits in its own glow, above the surface it belongs to.
        Box(contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(150.dp)) {
                val r = size.minDimension / 2f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(info.accent.copy(alpha = 0.38f), Purple.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(r, r),
                        radius = r
                    ),
                    radius = r,
                    center = Offset(r, r)
                )
            }
            Box(
                Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(info.accent, Purple))),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (ar) info.nameAr.take(1) else info.nameEn.take(1),
                    color = Bg,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            if (ar) info.nameAr else info.nameEn,
            style = Type.display,
            color = Ink
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Pill(
                if (info.minPlayers == info.maxPlayers) "${info.minPlayers} ${t.playersWord}"
                else "${info.minPlayers}-${info.maxPlayers} ${t.playersWord}",
                accent = info.accent
            )
            Spacer(Modifier.width(8.dp))
            Pill(categoryName(info.category, lang), accent = NeonPurple)
        }

        Spacer(Modifier.height(20.dp))
        SectionHeader(t.howToPlay, accent = Cyan)
        Spacer(Modifier.height(8.dp))
        GlassCard(Modifier.fillMaxWidth()) {
            Text(
                if (ar) info.descAr else info.descEn,
                style = Type.body,
                color = Ink.copy(alpha = 0.88f),
                modifier = Modifier.padding(16.dp)
            )
        }

        Spacer(Modifier.height(18.dp))
        SectionHeader(t.matchesLabel, accent = NeonPurple)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth()) {
            StatTile(t.matchesLabel, "${stat?.matches ?: 0}", Ink, Modifier.weight(1f))
            Spacer(Modifier.width(9.dp))
            StatTile(t.winsLabel, "${stat?.wins ?: 0}", Mint, Modifier.weight(1f))
            Spacer(Modifier.width(9.dp))
            StatTile(
                t.winRateLabel,
                "${winRate(stat?.wins ?: 0, stat?.matches ?: 0)}%",
                Cyan,
                Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(22.dp))
        Button(
            onClick = onCreate,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Bg)
        ) { Text(t.openRoom, style = Type.title, fontWeight = FontWeight.Black) }

        Spacer(Modifier.height(10.dp))
        Button(
            onClick = onSolo,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = CardBg.copy(alpha = 0.7f),
                contentColor = Ink
            )
        ) { Text(t.practice, style = Type.body, fontWeight = FontWeight.Bold) }

        Spacer(Modifier.height(16.dp))
    }
}

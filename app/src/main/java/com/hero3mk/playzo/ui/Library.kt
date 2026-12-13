package com.hero3mk.playzo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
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
    TiltCard(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.verticalGradient(listOf(CardBg, Bg2))),
        onClick = onClick
    ) {
        Column(Modifier.padding(14.dp)) {
            Box(
                Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(info.accent, Purple))),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (lang == "ar") info.nameAr.take(1) else info.nameEn.take(1),
                    color = Bg,
                    fontWeight = FontWeight.Black,
                    fontSize = 17.sp
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                if (lang == "ar") info.nameAr else info.nameEn,
                color = Ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(3.dp))
            Text(
                if (info.minPlayers == info.maxPlayers) "${info.minPlayers}"
                else "${info.minPlayers}-${info.maxPlayers}",
                color = Muted,
                fontSize = 11.sp
            )
        }
    }
}

/** The library: category chips and a grid. Every card opens that game's own screen. */
@Composable
fun LibraryScreen(
    t: Txt,
    lang: String,
    onOpenGame: (String) -> Unit
) {
    val ar = lang == "ar"
    var picked by remember { mutableStateOf<GameCategory?>(null) }
    val cats = GameRegistry.categories()
    val games = if (picked == null) GameRegistry.ready().map { it.info }
    else GameRegistry.byCategory(picked!!).map { it.info }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 18.dp)
    ) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            Text(t.library, color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(6.dp))
            Text(t.libraryNote, color = Muted, fontSize = 12.sp)
        }

        Spacer(Modifier.height(14.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Chip(
                label = if (ar) "الكل" else "All",
                active = picked == null
            ) { picked = null }
            cats.forEach { c ->
                Chip(
                    label = categoryName(c, lang),
                    active = picked == c
                ) { picked = c }
            }
        }

        Spacer(Modifier.height(16.dp))
        games.chunked(2).forEachIndexed { rowIndex, rowGames ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowGames.forEachIndexed { colIndex, g ->
                    val appear = staggerIn(rowIndex * 2 + colIndex)
                    Box(
                        Modifier
                            .weight(1f)
                            .graphicsLayer {
                                alpha = appear
                                translationY = (1f - appear) * 16f
                            }
                    ) {
                        GameCard(
                            info = g,
                            lang = lang,
                            modifier = Modifier.fillMaxWidth()
                        ) { onOpenGame(g.id) }
                    }
                }
                if (rowGames.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
        }

        Spacer(Modifier.height(8.dp))
        Text(
            t.libraryMore,
            color = Muted,
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun Chip(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) Purple else CardBg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            label,
            color = if (active) Ink else Muted,
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
        )
    }
}

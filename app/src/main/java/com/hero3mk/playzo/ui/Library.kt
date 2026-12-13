package com.hero3mk.playzo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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

/** A game on the shelf: its own thumbnail plane, its glyph, and the facts that matter. */
@Composable
fun GameCard(
    info: GameInfo,
    lang: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        elevation = 12.dp,
        onClick = onClick
    ) {
        Column {
            // Thumbnail plane, its own gradient so the card has two levels, not one.
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(96.dp)
                    .background(
                        Brush.linearGradient(
                            listOf(info.accent.copy(alpha = 0.55f), Purple.copy(alpha = 0.35f), Color(0xFF1B1130))
                        )
                    )
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val r = size.minDimension * 0.85f
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                            center = Offset(size.width * 0.78f, size.height * 0.18f),
                            radius = r
                        ),
                        radius = r,
                        center = Offset(size.width * 0.78f, size.height * 0.18f)
                    )
                }
                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0x33000000)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (lang == "ar") info.nameAr.take(1) else info.nameEn.take(1),
                        color = Ink,
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp
                    )
                }
            }
            Column(Modifier.padding(14.dp)) {
                Text(
                    if (lang == "ar") info.nameAr else info.nameEn,
                    style = Type.title,
                    color = Ink
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Pill(
                        if (info.minPlayers == info.maxPlayers) "${info.minPlayers}"
                        else "${info.minPlayers}-${info.maxPlayers}",
                        accent = info.accent
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(categoryName(info.category, lang), style = Type.caption, color = Muted)
                }
            }
        }
    }
}

/** The library: category chips and a two-column shelf. Every card opens that game's screen. */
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
            .padding(vertical = 16.dp)
    ) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            Text(t.library, style = Type.display, color = Ink)
            Spacer(Modifier.height(6.dp))
            Text(t.libraryNote, style = Type.caption, color = Muted)
        }

        Spacer(Modifier.height(14.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Chip(label = if (ar) "الكل" else "All", active = picked == null, accent = Cyan) { picked = null }
            cats.forEach { c ->
                Chip(
                    label = categoryName(c, lang),
                    active = picked == c,
                    accent = Cyan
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
                                translationY = (1f - appear) * 18f
                            }
                    ) {
                        GameCard(info = g, lang = lang, modifier = Modifier.fillMaxWidth()) {
                            onOpenGame(g.id)
                        }
                    }
                }
                if (rowGames.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
        }

        Spacer(Modifier.height(8.dp))
        Column(Modifier.padding(horizontal = 20.dp)) {
            ComingShelf(
                labels = if (ar) listOf("تيك تاك تو", "كونكت فور", "حجر ورقة مقص", "هانجمان")
                else listOf("Tic Tac Toe", "Connect Four", "Rock Paper Scissors", "Hangman")
            )
            Spacer(Modifier.height(10.dp))
            Text(t.libraryMore, style = Type.caption, color = Muted)
        }
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun Chip(label: String, active: Boolean, accent: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) accent.copy(alpha = 0.18f) else CardBg.copy(alpha = 0.55f))
            .border(
                1.dp,
                if (active) accent.copy(alpha = 0.55f) else GlassBorderTop,
                RoundedCornerShape(50)
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            label,
            style = Type.caption,
            color = if (active) accent else Muted,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
        )
    }
}

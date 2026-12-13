package com.hero3mk.playzo.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hero3mk.playzo.Tab
import com.hero3mk.playzo.Txt

private fun DrawScope.homeIcon(c: Color, w: Float) {
    val p = Path()
    val h = size.height
    p.moveTo(size.width * 0.5f, h * 0.12f)
    p.lineTo(size.width * 0.92f, h * 0.48f)
    p.lineTo(size.width * 0.78f, h * 0.48f)
    p.lineTo(size.width * 0.78f, h * 0.88f)
    p.lineTo(size.width * 0.22f, h * 0.88f)
    p.lineTo(size.width * 0.22f, h * 0.48f)
    p.lineTo(size.width * 0.08f, h * 0.48f)
    p.close()
    drawPath(p, color = c, style = Stroke(width = w))
}

private fun DrawScope.gridIcon(c: Color, w: Float) {
    val s = size.width * 0.34f
    val g = size.width * 0.14f
    drawRoundRect(c, Offset(0f, 0f), Size(s, s), cornerRadius = androidx.compose.ui.geometry.CornerRadius(s * 0.28f), style = Stroke(width = w))
    drawRoundRect(c, Offset(s + g, 0f), Size(s, s), cornerRadius = androidx.compose.ui.geometry.CornerRadius(s * 0.28f), style = Stroke(width = w))
    drawRoundRect(c, Offset(0f, s + g), Size(s, s), cornerRadius = androidx.compose.ui.geometry.CornerRadius(s * 0.28f), style = Stroke(width = w))
    drawRoundRect(c, Offset(s + g, s + g), Size(s, s), cornerRadius = androidx.compose.ui.geometry.CornerRadius(s * 0.28f), style = Stroke(width = w))
}

private fun DrawScope.peopleIcon(c: Color, w: Float) {
    val r = size.width * 0.20f
    drawCircle(c, radius = r, center = Offset(size.width * 0.32f, size.height * 0.30f), style = Stroke(width = w))
    drawCircle(c, radius = r * 0.8f, center = Offset(size.width * 0.72f, size.height * 0.34f), style = Stroke(width = w))
    drawRoundRect(
        c,
        topLeft = Offset(size.width * 0.10f, size.height * 0.56f),
        size = Size(size.width * 0.44f, size.height * 0.34f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.width * 0.22f),
        style = Stroke(width = w)
    )
    drawRoundRect(
        c,
        topLeft = Offset(size.width * 0.56f, size.height * 0.60f),
        size = Size(size.width * 0.34f, size.height * 0.28f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.width * 0.17f),
        style = Stroke(width = w)
    )
}

private fun DrawScope.personIcon(c: Color, w: Float) {
    drawCircle(c, radius = size.width * 0.22f, center = Offset(size.width * 0.5f, size.height * 0.30f), style = Stroke(width = w))
    drawRoundRect(
        c,
        topLeft = Offset(size.width * 0.18f, size.height * 0.56f),
        size = Size(size.width * 0.64f, size.height * 0.34f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.width * 0.32f),
        style = Stroke(width = w)
    )
}

@Composable
private fun tabIcon(tab: Tab, color: Color) {
    Canvas(Modifier.size(21.dp)) {
        val w = size.width * 0.085f
        when (tab) {
            Tab.Home -> homeIcon(color, w)
            Tab.Library -> gridIcon(color, w)
            Tab.Friends -> peopleIcon(color, w)
            Tab.Profile -> personIcon(color, w)
        }
    }
}

@Composable
private fun RowScope.TabItem(tab: Tab, label: String, active: Boolean, badge: Int = 0, onPick: () -> Unit) {
    val scale by animateFloatAsState(if (active) 1f else 0.94f, Springs.press, label = "tabscale")
    val tint = if (active) NeonPurple else Muted
    Column(
        Modifier
            .weight(1f)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(18.dp))
            .background(if (active) Purple.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onPick
            )
            .padding(vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            tabIcon(tab, tint)
            if (badge > 0) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Mint)
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        if (badge > 9) "9+" else "$badge",
                        color = Bg,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            color = tint,
            fontSize = 10.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
        )
    }
}

/** The persistent bottom navigation: four real tabs, spring feedback, purple when active. */
@Composable
fun PlayzoBottomBar(tab: Tab, t: Txt, requests: Int = 0, onPick: (Tab) -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .shadow(18.dp, RoundedCornerShape(24.dp), clip = false)
                .clip(RoundedCornerShape(24.dp))
                .background(CardBg.copy(alpha = 0.72f))
                .background(Brush.verticalGradient(listOf(GlassTop, GlassBottom)))
                .border(1.dp, Brush.verticalGradient(listOf(GlassBorderTop, GlassBorderBottom)), RoundedCornerShape(24.dp))
                .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TabItem(Tab.Home, t.tabHome, tab == Tab.Home) { onPick(Tab.Home) }
            TabItem(Tab.Library, t.tabLibrary, tab == Tab.Library) { onPick(Tab.Library) }
            TabItem(Tab.Friends, t.tabFriends, tab == Tab.Friends, requests) { onPick(Tab.Friends) }
            TabItem(Tab.Profile, t.tabProfile, tab == Tab.Profile) { onPick(Tab.Profile) }
        }
    }
}

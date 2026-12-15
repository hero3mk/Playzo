package com.hero3mk.playzo

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import com.hero3mk.playzo.games.ludo.LudoArt
import com.hero3mk.playzo.games.ludo.LudoBottomCard
import com.hero3mk.playzo.games.ludo.LudoDieFace
import com.hero3mk.playzo.games.ludo.LudoLogic
import com.hero3mk.playzo.games.ludo.LudoSeatCard
import com.hero3mk.playzo.games.ludo.conceptCBoard
import com.hero3mk.playzo.games.ludo.ludoPawn
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Draws the whole Ludo screen on the JVM: the seat cards, the board with pawns on it, the die and
 * the bottom card, in the order the game stacks them. The board alone cannot be judged, and this
 * is the only way anyone here can see the screen without a phone.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w360dp-h780dp-xhdpi")
class LudoScreenShotTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun player(seat: Int, name: String) = Player("uid-$seat", name, seat)

    /** Pawns where a real match has them: some in the yard, some out, one nearly home. */
    private val tokens = listOf(
        listOf(6, 13, 27, LudoLogic.BASE),
        listOf(3, 20, 40, LudoLogic.BASE),
        listOf(1, 33, LudoLogic.BASE, LudoLogic.BASE),
        listOf(9, 18, 44, LudoLogic.BASE)
    )

    @Composable
    private fun BoardWithPawns(active: Int) {
        Canvas(Modifier.fillMaxWidth().aspectRatio(1f)) {
            val cell = size.width / 15f
            conceptCBoard(cell, active, 4, 0)
            for (seat in 0 until 4) {
                tokens[seat].forEachIndexed { idx, pos ->
                    val c = LudoLogic.cellFor(seat, pos, idx) ?: return@forEachIndexed
                    val yard = pos == LudoLogic.BASE
                    val h = cell * (if (yard) 0.7328f else 0.7845f)
                    val lift = cell * (if (yard) 0.0647f else 0.0698f)
                    ludoPawn(
                        Offset((c.first + 0.5f) * cell, (c.second + 0.5f) * cell + lift),
                        h,
                        LudoArt.seats[seat],
                        1f,
                        !yard,
                        1f
                    )
                }
            }
        }
    }

    @Test
    fun theScreenDraws() {
        // The board and the seat cards animate forever, so the test clock is driven by hand: with
        // auto-advance on, the capture waits for an idle frame that never comes.
        rule.setContent {
            Column(
                Modifier
                    .fillMaxSize()
                    .background(Color(0xFF06050E))
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.weight(1f)) {
                        LudoSeatCard(player(0, "bost"), 0, null, true, tokens[0], false)
                    }
                    Row(Modifier.weight(1f)) {
                        LudoSeatCard(player(1, "karzz"), 1, null, false, tokens[1], false)
                    }
                }
                Spacer(Modifier.height(6.dp))
                BoardWithPawns(0)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.weight(1f)) {
                        LudoSeatCard(player(3, "moh"), 3, null, false, tokens[3], false)
                    }
                    Row(Modifier.weight(1f)) {
                        LudoSeatCard(player(2, "sara"), 2, null, false, tokens[2], false)
                    }
                }
                Spacer(Modifier.height(6.dp))
                LudoBottomCard(face = 4, canRoll = true, tumbling = false, status = "Your turn", ar = false) {}
            }
        }
        rule.waitForIdle()
        // The compose test's own capture never returns here, so the decor view is drawn into a
        // bitmap by hand. Same pixels, no test-clock wait.
        val view = rule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bitmap))
        val dir = File("build/reports/shots").apply { mkdirs() }
        FileOutputStream(File(dir, "ludo-screen.png")).use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}

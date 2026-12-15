package com.hero3mk.playzo

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.hero3mk.playzo.games.ludo.conceptCBoard
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Draws the Ludo board on the JVM and writes PNGs, so the art can be looked at without a phone.
 * It draws the board composable's own DrawScope function directly instead of going through a
 * Compose UI rule: the UI test clock never settles here and the capture times out.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w360dp-h780dp-xhdpi")
class LudoBoardShotTest {

    private fun shot(name: String, active: Int, players: Int, rot: Int) {
        val px = 1080
        // Room around the board for its own rim glow and drop shadow: drawn edge to edge, both
        // fell outside the bitmap and the slab read as a flat fill.
        val margin = 40
        val side = px + margin * 2
        val image = ImageBitmap(side, side)
        val canvas = Canvas(image)
        val cell = px / 15f
        CanvasDrawScope().draw(
            Density(2f),
            LayoutDirection.Ltr,
            canvas,
            Size(side.toFloat(), side.toFloat())
        ) {
            translate(margin.toFloat(), margin.toFloat()) {
                conceptCBoard(cell, active, players, rot)
            }
        }
        val dir = File("build/reports/shots").apply { mkdirs() }
        FileOutputStream(File(dir, "$name.png")).use {
            image.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test
    fun theBoardDraws() {
        // Every seat, so the colours can be compared against the sheet at a glance.
        shot("board-seat0", 0, 4, 0)
        shot("board-seat1", 1, 4, 0)
        shot("board-seat2", 2, 4, 0)
        shot("board-seat3", 3, 4, 0)
    }
}

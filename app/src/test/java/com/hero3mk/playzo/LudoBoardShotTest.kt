package com.hero3mk.playzo

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.hero3mk.playzo.games.ludo.conceptCBoard
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Draws the Ludo board on the JVM and writes a PNG, so the screen can be looked at without a
 * phone. This is not a correctness test: it is the only way anybody here can see the art.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w360dp-h780dp-xhdpi")
class LudoBoardShotTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun theBoardDraws() {
        rule.setContent {
            Box(Modifier.size(360.dp).background(Color(0xFF06050E))) {
                Canvas(Modifier.fillMaxSize()) {
                    conceptCBoard(size.width / 15f, 0, 4, 0)
                }
            }
        }
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val dir = File("build/reports/shots").apply { mkdirs() }
        FileOutputStream(File(dir, "board-seat0.png")).use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}

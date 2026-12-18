package com.hero3mk.playzo

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.hero3mk.playzo.games.ludo.LudoGame
import com.hero3mk.playzo.games.ludo.LudoLogic
import com.hero3mk.playzo.games.ludo.ludoNow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Films the board's own animations: it renders the real composables frame by frame, driving the
 * clock the board reads, and writes the frames out for ffmpeg to assemble. It is not a mock-up:
 * the drawing, the beats, the rings and the dots are the app's.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w360dp-h640dp-xxhdpi")
class LudoAnimationFilmTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var clock = 1_000_000L
    private var frames = 0
    private val dir = File("build/reports/shots/frames").apply { mkdirs() }
    private val beats = StringBuilder()

    private fun grab() {
        val view = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bmp))
        FileOutputStream(File(dir, String.format("f%04d.jpg", frames))).use {
            bmp.compress(Bitmap.CompressFormat.JPEG, 85, it)
        }
        frames++
    }

    /** Hold the current picture for [n] frames of 33 ms. */
    private fun hold(n: Int) {
        repeat(n) {
            clock += 33
            rule.mainClock.advanceTimeBy(33)
            rule.waitForIdle()
            grab()
        }
    }

    private fun beat(name: String, n: Int) {
        val from = frames
        hold(n)
        beats.append(from).append(',').append(frames - 1).append(',').append(name).append('\n')
    }

    private fun state(
        tokens: List<List<Int>>,
        turn: Int = 0,
        lastRoll: Int = 0,
        moves: Int = 0,
        places: List<Int> = emptyList()
    ) = LudoLogic.State(
        tokens = tokens,
        turn = turn,
        winner = if (places.isEmpty()) -1 else places.first(),
        lastRoll = lastRoll,
        moves = moves,
        places = places
    )

    private fun tokens(
        s0: List<Int>,
        s1: List<Int> = List(LudoLogic.TOKENS) { LudoLogic.BASE },
        s2: List<Int> = List(LudoLogic.TOKENS) { LudoLogic.BASE },
        s3: List<Int> = List(LudoLogic.TOKENS) { LudoLogic.BASE }
    ): List<List<Int>> = listOf(s0, s1, s2, s3)

    private val base = listOf(
        listOf(LudoLogic.BASE, LudoLogic.BASE, LudoLogic.BASE, LudoLogic.BASE),
        listOf(LudoLogic.BASE, LudoLogic.BASE, LudoLogic.BASE, LudoLogic.BASE),
        listOf(LudoLogic.BASE, LudoLogic.BASE, LudoLogic.BASE, LudoLogic.BASE),
        listOf(LudoLogic.BASE, LudoLogic.BASE, LudoLogic.BASE, LudoLogic.BASE)
    )

    @Test
    fun theAnimationsFilm() {
        rule.mainClock.autoAdvance = false
        ludoNow = { clock }
        val st = mutableStateOf(state(base))
        val roll = mutableStateOf(0)
        val showMoves = mutableStateOf(false)

        val phase = mutableStateOf(0)
        // The throw is an animation, not a state: it has to be started on camera, or the clock
        // settles it before the first frame is grabbed.
        val tumbling = mutableStateOf(false)
        rule.setContent {
            Box(Modifier.fillMaxSize().background(Color(0xFF06050E))) {
                if (phase.value == 0) {
                    Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                        com.hero3mk.playzo.games.ludo.LudoDieFace(
                            face = 5,
                            enabled = true,
                            tumbling = tumbling.value,
                            ar = false
                        ) {}
                    }
                } else if (phase.value == 2) {
                    LudoGame.ConceptResult(
                        places = listOf(0, 1, 2, 3),
                        names = listOf("bost", "karzz", "sara", "moh"),
                        scores = listOf(48, 31, 22, 9),
                        mySeat = 0,
                        ar = false,
                        canRematch = true,
                        onRematch = {},
                        onExit = {}
                    )
                } else LudoGame.Board(
                    state = st.value,
                    players = 4,
                    mySeat = 0,
                    roll = roll.value,
                    showMoves = showMoves.value,
                    onToken = {},
                    arText = false
                )
            }
        }
        rule.waitForIdle()
        tumbling.value = true
        rule.waitForIdle()
        beat("1. the die: thrown, two turns, a landing squash", 24)
        phase.value = 1
        rule.waitForIdle()
        beat("2. the board at rest", 12)

        // 2. a pawn leaving the yard: seat 0 brings its first pawn out on a six.
        roll.value = 6
        hold(2)
        st.value = state(tokens(listOf(0, LudoLogic.BASE, LudoLogic.BASE, LudoLogic.BASE)), lastRoll = 6, moves = 1)
        beat("3. a pawn leaves the yard", 24)

        // 3. the cell-by-cell hop with the landing flash.
        roll.value = 5
        hold(2)
        st.value = state(tokens(listOf(5, LudoLogic.BASE, LudoLogic.BASE, LudoLogic.BASE)), lastRoll = 5, moves = 2)
        beat("4. the hop, one cell at a time", 45)

        // 4. a capture: seat 1 is on its start cell and seat 0 lands on it.
        st.value = state(
            tokens(listOf(12, LudoLogic.BASE, LudoLogic.BASE, LudoLogic.BASE), s1 = listOf(0, LudoLogic.BASE, LudoLogic.BASE, LudoLogic.BASE)),
            lastRoll = 6,
            moves = 3
        )
        hold(6)
        // seat 0 steps onto seat 1's pawn: seat 1 goes back to its yard, and the rings go out
        st.value = state(
            tokens(listOf(13, LudoLogic.BASE, LudoLogic.BASE, LudoLogic.BASE), s1 = listOf(LudoLogic.BASE, LudoLogic.BASE, LudoLogic.BASE, LudoLogic.BASE)),
            lastRoll = 1,
            moves = 4
        )
        beat("5. a capture: the board drops back, shards", 34)

        // 5. entering the home column, with the per-cell flash and the ring.
        st.value = state(
            tokens(listOf(50, LudoLogic.BASE, LudoLogic.BASE, LudoLogic.BASE)),
            lastRoll = 1,
            moves = 5
        )
        hold(4)
        st.value = state(
            tokens(listOf(53, LudoLogic.BASE, LudoLogic.BASE, LudoLogic.BASE)),
            lastRoll = 3,
            moves = 6
        )
        beat("6. into the home column", 30)

        // 6. the legal-move dot: a roll with moves to play, so the dot pops in and breathes.
        st.value = state(
            tokens(listOf(5, LudoLogic.BASE, LudoLogic.BASE, LudoLogic.BASE)),
            lastRoll = 4,
            moves = 7
        )
        hold(4)
        roll.value = 4
        showMoves.value = true
        beat("7. the legal-move dot", 36)

        // 7. the win: the column lights, the centre rings, the motes.
        showMoves.value = false
        st.value = state(
            tokens(listOf(LudoLogic.HOME, LudoLogic.HOME, LudoLogic.HOME, LudoLogic.HOME)),
            lastRoll = 4,
            moves = 8,
            places = listOf(0, 1, 2, 3)
        )
        beat("8. the win sequence", 96)
        phase.value = 2
        rule.waitForIdle()
        beat("9. the result card: it rises in, rows follow", 28)

        File(dir, "beats.txt").writeText(beats.toString())
    }
}

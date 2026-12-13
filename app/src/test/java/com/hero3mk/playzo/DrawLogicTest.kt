package com.hero3mk.playzo

import com.hero3mk.playzo.games.draw.DrawLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DrawLogicTest {

    @Test
    fun strokesSurviveTheRoundTrip() {
        val strokes = listOf(
            listOf(DrawLogic.Pt(0.1f, 0.2f), DrawLogic.Pt(0.5f, 0.6f)),
            listOf(DrawLogic.Pt(0.9f, 0.1f), DrawLogic.Pt(0.3f, 0.3f), DrawLogic.Pt(0.7f, 0.8f))
        )
        val back = DrawLogic.decode(DrawLogic.encode(strokes))
        assertEquals(2, back.size)
        assertEquals(2, back[0].size)
        assertEquals(3, back[1].size)
        assertEquals(0.5f, back[0][1].x, 0.002f)
        assertEquals(0.8f, back[1][2].y, 0.002f)
    }

    @Test
    fun emptyAndBrokenInputIsSafe() {
        assertTrue(DrawLogic.decode(null).isEmpty())
        assertTrue(DrawLogic.decode("").isEmpty())
        assertTrue(DrawLogic.decode("bad|worse;still").isEmpty())
    }

    @Test
    fun guessesIgnoreCaseAndSpaces() {
        assertTrue(DrawLogic.solved("sun", " Sun "))
        assertTrue(DrawLogic.solved("بيت", "بيت"))
        assertFalse(DrawLogic.solved("sun", "moon"))
    }

    @Test
    fun everyGlyphHasStrokesAndAFourWayChoice() {
        DrawLogic.GLYPHS.forEachIndexed { i, g ->
            assertTrue("glyph $i has no strokes", g.strokes.isNotEmpty())
            g.strokes.forEach { assertTrue(it.size > 1) }
            val opts = DrawLogic.options(g, i + 5, ar = true)
            assertEquals(4, opts.size)
            assertEquals(4, opts.toSet().size)
            assertTrue(opts.contains(g.nameAr))
        }
    }

    @Test
    fun theSameSeedDrawsTheSameShape() {
        assertEquals(DrawLogic.glyph(7), DrawLogic.glyph(7))
        assertEquals(DrawLogic.options(DrawLogic.glyph(2), 2, false), DrawLogic.options(DrawLogic.glyph(2), 2, false))
    }
}

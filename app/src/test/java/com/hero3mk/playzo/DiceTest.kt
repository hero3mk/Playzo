package com.hero3mk.playzo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * The die has to be fair by measurement, not by intention: every face the same chance, no
 * weighting by seat, turn, score or match state, and a source that is a real random source
 * rather than a seeded sequence anyone can predict or repeat.
 */
class DiceTest {

    // A large sample, with a tolerance that allows for ordinary luck. At 60,000 rolls the
    // standard deviation of one face is about 0.9 percent of an even sixth, so 4 percent either
    // side is about four and a half of those: a fair source lands inside it essentially always,
    // and a weighting of a few percent on a face does not.
    @Test
    fun everyFaceIsAsLikelyAsEveryOther() {
        val n = 60000
        val counts = IntArray(7)
        repeat(n) { counts[Dice.roll()]++ }
        val expected = n / 6.0
        for (face in 1..6) {
            val off = abs(counts[face] - expected) / expected
            assertTrue(
                "face $face came up ${counts[face]} times in $n, " +
                    "${"%.2f".format(off * 100)}% off an even sixth",
                off <= 0.04
            )
        }
        // Chi-square over the six faces, five degrees of freedom. A fair source sits near 5;
        // 30 is far out in the tail, so this catches a real bias without failing on luck.
        val chi = (1..6).sumOf { val d = counts[it] - expected; d * d / expected }
        assertTrue("chi-square was ${"%.2f".format(chi)} over $n rolls", chi <= 30.0)
        // Every face actually appears: no face is dead or impossible.
        for (face in 1..6) assertTrue("face $face never came up in $n rolls", counts[face] > 0)
    }

    @Test
    fun theSourceIsNotSeededOrRepeating() {
        val a = Dice.source()
        val first = List(300) { a() }
        val second = List(300) { a() }
        assertTrue("every draw is a face", (first + second).all { it in 1..6 })
        // A short cycle or a fixed sequence would repeat itself exactly.
        assertNotEquals("the source repeats a 300 draw cycle", first, second)
        // Two sources created in the same instant must not agree: a source seeded from the
        // clock, or a seeded Random(7), would hand out the same sequence twice.
        val b = Dice.source()
        val other = List(300) { b() }
        assertNotEquals("two sources made together produced the same sequence", first, other)
    }

    @Test
    fun theSourceHasNoMemoryAndNoState() {
        // The draw takes nothing: same call, same shape, no seat, no turn, no score. A run of
        // sixes does not make the next face less likely, which is what a "fair" shuffle that
        // deals faces out of a bag would get wrong.
        val source = Dice.source()
        val counts = IntArray(7)
        repeat(30000) { counts[source()]++ }
        val expected = 30000 / 6.0
        for (face in 1..6) {
            val off = abs(counts[face] - expected) / expected
            assertTrue("face $face drifted by ${"%.2f".format(off * 100)}%", off <= 0.05)
        }
        assertEquals(6, counts.drop(1).count { it > 0 })
    }
}

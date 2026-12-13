package com.hero3mk.playzo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileTest {

    @Test
    fun levelOneStartsAtZero() {
        assertEquals(1, levelFor(0))
        assertEquals(0, xpForLevel(1))
    }

    @Test
    fun levelBoundariesAreExact() {
        assertEquals(100, xpForLevel(2))
        assertEquals(1, levelFor(99))
        assertEquals(2, levelFor(100))
        assertEquals(2, levelFor(239))
        assertEquals(3, levelFor(240))
    }

    @Test
    fun progressStaysInsideTheLevel() {
        assertEquals(0f, levelProgress(0), 0.0001f)
        assertEquals(0.5f, levelProgress(50), 0.01f)
        assertEquals(0f, levelProgress(100), 0.0001f)
        val p = levelProgress(300)
        assertTrue(p >= 0f && p <= 1f)
    }

    @Test
    fun playerIdIsStableAndReadable() {
        val a = playerId("abc123")
        val b = playerId("abc123")
        assertEquals(a, b)
        assertTrue(a.startsWith("PZ-"))
        assertEquals(7, a.length)
        assertTrue(playerId("").startsWith("PZ-"))
        assertTrue(playerId("abc123") != playerId("abc124"))
    }

    @Test
    fun usernamesAreChecked() {
        assertEquals("short", usernameProblem("ab"))
        assertEquals("long", usernameProblem("abcdefghijklmnopq"))
        assertEquals("chars", usernameProblem("has space"))
        assertEquals("chars", usernameProblem("emoji😀"))
        assertNull(usernameProblem("youssef"))
        assertNull(usernameProblem("youssef_12"))
    }

    @Test
    fun matchXpRewardsWinning() {
        val first = xpForMatch(120, 1)
        val second = xpForMatch(120, 2)
        assertTrue(first > second)
        assertTrue(xpForMatch(0, 4) > 0)
    }
}

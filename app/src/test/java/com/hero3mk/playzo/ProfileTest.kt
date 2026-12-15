package com.hero3mk.playzo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        assertEquals("chars", usernameProblem("emoji😀"))
        assertEquals("chars", usernameProblem("dash-name"))
        assertEquals("chars", usernameProblem("dot.name"))
        assertNull(usernameProblem("youssef"))
        assertNull(usernameProblem("youssef_12"))
        // A real name has a space in it. That is a name, not a spelling mistake, and the app
        // used to tell a correct name it had characters that are not allowed.
        assertNull(usernameProblem("Youssef Emad"))
        assertNull(usernameProblem("يوسف عماد"))
        assertNull("extra spaces around a name are trimmed, not refused", usernameProblem("  Youssef   Emad  "))
    }

    @Test
    fun oneNameHasOneSpelling() {
        // The claim and every lookup use the same key, so nobody can hold two names that look
        // alike, and a name typed with different spacing still finds the same player.
        assertEquals("youssef emad", usernameKey("  Youssef   Emad  "))
        assertEquals(usernameKey("Youssef Emad"), usernameKey("youssef  emad"))
        assertEquals(usernameKey("يوسف عماد"), usernameKey("يوسف   عماد"))
        assertEquals("youssef_12", usernameKey(" Youssef_12 "))
    }

    @Test
    fun matchXpRewardsWinning() {
        val first = xpForMatch(120, 1)
        val second = xpForMatch(120, 2)
        assertTrue(first > second)
        assertTrue(xpForMatch(0, 4) > 0)
    }

    @Test
    fun aProfileWriteKnowsWhenItHasBeenOvertaken() {
        // Two writes can overlap: the newest profile must be the one the database keeps, so an
        // overtaken write re-sends it instead of leaving two names, one on the phone and one
        // in the database.
        assertTrue(profileIsStale(1, 2))
        assertTrue(profileIsStale(2, 3))
        assertFalse(profileIsStale(3, 3))
        assertFalse(profileIsStale(1, 1))
    }

}

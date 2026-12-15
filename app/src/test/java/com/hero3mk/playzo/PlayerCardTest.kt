package com.hero3mk.playzo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A player card is built from the profile and the public summary only. The history is not part of
 * it on purpose: a stranger may see the summary numbers, the match history stays friends-only.
 */
class PlayerCardTest {

    @Test
    fun aCardCarriesWhatAStrangerMaySee() {
        val profile = mapOf(
            "username" to "Youssef Emad",
            "pid" to "PZ-7K2M",
            "avatar" to 3,
            "color" to 2,
            "frame" to 5,
            "photo" to "abc",
            "banner" to 1,
            "bannerPhoto" to ""
        )
        val summary = mapOf("xp" to 420L, "matches" to 12L, "wins" to 7L, "points" to 880L)
        val card = playerCardOf("uid-1", profile, summary, friend = false)
        assertEquals("uid-1", card.uid)
        assertEquals("Youssef Emad", card.name)
        assertEquals("PZ-7K2M", card.pid)
        assertEquals(7, card.stats.wins)
        assertEquals(12, card.stats.matches)
        assertEquals(880, card.stats.points)
        assertEquals(420, card.stats.xp)
        assertEquals(card.stats.level, card.level)
        assertFalse(card.friend)
        // The avatar is drawn from the same record the player chose for themselves.
        val look = card.look()
        assertEquals(3, look.avatar)
        assertEquals(2, look.color)
        assertEquals(5, look.frame)
        assertEquals("abc", look.photo)
    }

    @Test
    fun aCardIsNeverNameless() {
        // No profile at all: the player id stands in, so a search result is never a blank row.
        val byPid = playerCardOf("uid-2", null, null, friend = false)
        assertEquals("uid-2".take(6), byPid.name)
        assertEquals(0, byPid.stats.wins)
        val withPid = playerCardOf("uid-3", mapOf("pid" to "PZ-AAAA"), null, friend = false)
        assertEquals("PZ-AAAA", withPid.name)
    }

    @Test
    fun aCardKnowsWhenItIsYou() {
        // Adding yourself used to come back as a network error, because the refusal was a code
        // the screen did not know. The card says it is you, and the request button is not shown.
        val mine = playerCardOf("uid-9", mapOf("username" to "me"), null, friend = false, self = true)
        assertTrue(mine.self)
        val other = playerCardOf("uid-10", mapOf("username" to "them"), null, friend = false)
        assertFalse(other.self)
    }

    @Test
    fun numbersWrittenAsTextStillCount() {
        val summary = mapOf("xp" to "100", "matches" to "4", "wins" to "2", "points" to "30")
        val card = playerCardOf("uid-4", null, summary, friend = true)
        assertEquals(100, card.stats.xp)
        assertEquals(4, card.stats.matches)
        assertEquals(2, card.stats.wins)
        assertEquals(30, card.stats.points)
        assertTrue("a friend is marked as one", card.friend)
    }
}

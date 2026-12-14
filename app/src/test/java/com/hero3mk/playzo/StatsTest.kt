package com.hero3mk.playzo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * XP, wins, matches, points and the per-game record are not stored anywhere: they are worked out
 * from the match history. These tests pin the arithmetic, and the shape a history row has to be.
 */
class StatsTest {

    private fun m(code: String, game: String = "ludo", points: Int = 0, place: Int, players: Int = 4, at: Long = 1_000L) =
        MatchEntry(code, game, points, place, players, at)

    @Test
    fun noHistoryIsAnEmptyRecord() {
        val s = statsFrom(emptyList())
        assertEquals(0, s.xp)
        assertEquals(0, s.matches)
        assertEquals(0, s.wins)
        assertEquals(0, s.points)
        assertTrue(s.perGame.isEmpty())
        assertEquals(1, s.level)
    }

    @Test
    fun everyMatchAddsItsXpOnce() {
        val one = m("AAAA", points = 40, place = 2)
        val two = m("BBBB", points = 90, place = 1)
        val s = statsFrom(listOf(one, two))
        assertEquals(xpForMatch(40, 2) + xpForMatch(90, 1), s.xp)
        assertEquals(2, s.matches)
        assertEquals(1, s.wins)
        assertEquals(130, s.points)
    }

    @Test
    fun onlyFirstPlaceCountsAsAWin() {
        val s = statsFrom(listOf(m("AAAA", place = 1), m("BBBB", place = 2), m("CCCC", place = 1)))
        assertEquals(2, s.wins)
        assertEquals(3, s.matches)
    }

    @Test
    fun perGameSplitsByGame() {
        val s = statsFrom(
            listOf(
                m("AAAA", game = "ludo", points = 10, place = 1),
                m("BBBB", game = "ludo", points = 20, place = 3),
                m("CCCC", game = "stop", points = 5, place = 1)
            )
        )
        assertEquals(2, s.perGame["ludo"]?.matches)
        assertEquals(1, s.perGame["ludo"]?.wins)
        assertEquals(30, s.perGame["ludo"]?.points)
        assertEquals(1, s.perGame["stop"]?.matches)
        assertEquals(1, s.perGame["stop"]?.wins)
        assertNull(s.perGame["basra"])
    }

    @Test
    fun levelComesFromTheDerivedXp() {
        val s = statsFrom(List(3) { m("C$it", points = 120, place = 1) })
        assertEquals(levelFor(s.xp), s.level)
        assertTrue(s.level >= 2)
    }

    @Test
    fun theKeyIsTheSameForOneRoomAndCarriesNoCode() {
        val a = historyKey("uid-one", "ABCD")
        assertEquals(a, historyKey("uid-one", "ABCD"))
        assertTrue(a != historyKey("uid-one", "ABCE"))
        assertTrue(a != historyKey("uid-two", "ABCD"))
        assertTrue("the key must not contain the room code", !a.contains("ABCD"))
        assertEquals(16, a.length)
    }

    @Test
    fun replayingTheSameRoomAddsOneRowAndOneCredit() {
        val first = m(historyKey("uid-one", "ABCD"), points = 30, place = 1)
        val replay = m(historyKey("uid-one", "ABCD"), points = 30, place = 1)
        val afterFirst = recordOnce(emptyList(), first)
        val afterReplay = recordOnce(afterFirst, replay)
        assertEquals(1, afterReplay.size)
        assertEquals(xpForMatch(30, 1), statsFrom(afterReplay).xp)
        assertEquals(1, statsFrom(afterReplay).wins)
    }

    @Test
    fun aBrokenHistoryRowIsNotAMatch() {
        assertNull(matchEntry("", "ludo", 10, 1, 4, 5))
        assertNull(matchEntry("AAAA", null, 10, 1, 4, 5))
        assertNull(matchEntry("AAAA", "ludo", 10, null, 4, 5))
        assertNull(matchEntry("AAAA", "ludo", 10, 0, 4, 5))
        val ok = matchEntry("AAAA", "ludo", 10, 2, 4, 5)
        assertEquals(2, ok?.place)
        assertEquals(10, ok?.points)
    }
}

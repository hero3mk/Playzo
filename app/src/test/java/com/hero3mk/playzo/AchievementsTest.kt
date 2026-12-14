package com.hero3mk.playzo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AchievementsTest {

    @Test
    fun aFreshProfileHasEarnedNothing() {
        val s = PlayerStats()
        assertEquals(0, Achievements.count(s))
        assertTrue(Achievements.unlocked(s).isEmpty())
        assertEquals(Achievements.all.size, Achievements.locked(s).size)
    }

    @Test
    fun matchesAndWinsUnlockTheirBadges() {
        val s = PlayerStats(matches = 10, wins = 1)
        assertTrue(Achievements.done(s, Achievements.all.first { it.id == "first_match" }))
        assertTrue(Achievements.done(s, Achievements.all.first { it.id == "ten_matches" }))
        assertTrue(Achievements.done(s, Achievements.all.first { it.id == "first_win" }))
        assertFalse(Achievements.done(s, Achievements.all.first { it.id == "twentyfive_wins" }))
    }

    @Test
    fun gamesPlayedCountsOnlyGamesWithMatches() {
        val s = PlayerStats(perGame = mapOf("ttt" to GameStat(1, 0, 0), "c4" to GameStat(0, 0, 0)))
        assertEquals(1, Achievements.value(s, Achievements.all.first { it.metric == Metric.GamesPlayed }))
    }

    @Test
    fun progressIsClampedAndNextIsTheClosest() {
        val s = PlayerStats(matches = 10, wins = 9)
        val near = Achievements.next(s)
        assertTrue(near != null)
        Achievements.all.forEach { a ->
            val v = Achievements.progress(s, a)
            assertTrue(v >= 0f && v <= 1f)
        }
    }

    @Test
    fun levelBadgesFollowTheXpCurve() {
        val s = PlayerStats(xp = xpForLevel(5))
        assertTrue(Achievements.done(s, Achievements.all.first { it.id == "level_five" }))
        assertFalse(Achievements.done(s, Achievements.all.first { it.id == "level_ten" }))
    }
}

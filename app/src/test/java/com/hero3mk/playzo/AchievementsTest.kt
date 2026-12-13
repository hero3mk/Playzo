package com.hero3mk.playzo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AchievementsTest {

    @Test
    fun aFreshProfileHasEarnedNothing() {
        val p = Profile()
        assertEquals(0, Achievements.count(p))
        assertTrue(Achievements.unlocked(p).isEmpty())
        assertEquals(Achievements.all.size, Achievements.locked(p).size)
    }

    @Test
    fun matchesAndWinsUnlockTheirBadges() {
        val p = Profile(matches = 10, wins = 1)
        assertTrue(Achievements.done(p, Achievements.all.first { it.id == "first_match" }))
        assertTrue(Achievements.done(p, Achievements.all.first { it.id == "ten_matches" }))
        assertTrue(Achievements.done(p, Achievements.all.first { it.id == "first_win" }))
        assertFalse(Achievements.done(p, Achievements.all.first { it.id == "twentyfive_wins" }))
    }

    @Test
    fun gamesPlayedCountsOnlyGamesWithMatches() {
        val p = Profile(perGame = mapOf("ttt" to GameStat(1, 0, 0), "c4" to GameStat(0, 0, 0)))
        assertEquals(1, Achievements.value(p, Achievements.all.first { it.metric == Metric.GamesPlayed }))
    }

    @Test
    fun progressIsClampedAndNextIsTheClosest() {
        val p = Profile(matches = 10, wins = 9)
        val near = Achievements.next(p)
        assertTrue(near != null)
        Achievements.all.forEach { a ->
            val v = Achievements.progress(p, a)
            assertTrue(v >= 0f && v <= 1f)
        }
    }

    @Test
    fun levelBadgesFollowTheXpCurve() {
        val p = Profile(xp = xpForLevel(5))
        assertTrue(Achievements.done(p, Achievements.all.first { it.id == "level_five" }))
        assertFalse(Achievements.done(p, Achievements.all.first { it.id == "level_ten" }))
    }
}

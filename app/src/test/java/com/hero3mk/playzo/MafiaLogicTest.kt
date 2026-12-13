package com.hero3mk.playzo

import com.hero3mk.playzo.games.mafia.MafiaLogic
import com.hero3mk.playzo.games.mafia.MafiaLogic.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * One test per line of the in-game rules text for Mafia. The rules text is the contract; if a
 * rule changes, the test changes with it.
 */
class MafiaLogicTest {

    // "Five to eight players. Roles: mafia, doctor, detective (from six players), and citizens."
    @Test
    fun aTableOfFiveHasOneMafiaADoctorAndCitizens() {
        val roles = MafiaLogic.roles(seed = 7, players = 5)
        assertEquals(5, roles.size)
        assertEquals(1, roles.count { it == Role.Mafia })
        assertEquals(1, roles.count { it == Role.Doctor })
        assertEquals(0, roles.count { it == Role.Detective })
        assertEquals(3, roles.count { it == Role.Citizen })
    }

    @Test
    fun aTableOfSixAddsADetective() {
        val roles = MafiaLogic.roles(seed = 3, players = 6)
        assertEquals(1, roles.count { it == Role.Mafia })
        assertEquals(1, roles.count { it == Role.Doctor })
        assertEquals(1, roles.count { it == Role.Detective })
        assertEquals(3, roles.count { it == Role.Citizen })
    }

    // "Two mafia from seven players up."
    @Test
    fun aTableOfSevenOrMoreHasTwoMafia() {
        for (n in 7..8) {
            val roles = MafiaLogic.roles(seed = 11, players = n)
            assertEquals("players $n", 2, roles.count { it == Role.Mafia })
            assertEquals("players $n", 1, roles.count { it == Role.Doctor })
            assertEquals("players $n", 1, roles.count { it == Role.Detective })
            assertEquals("players $n", n - 4, roles.count { it == Role.Citizen })
        }
    }

    // Every phone at the table has to work out the same deal from the same seed.
    @Test
    fun theSameSeedGivesTheSameTableEverywhere() {
        assertEquals(MafiaLogic.roles(42, 6), MafiaLogic.roles(42, 6))
        assertFalse(MafiaLogic.roles(42, 6) == MafiaLogic.roles(43, 6))
    }

    // "At night the mafia picks a victim." With two mafia, the majority wins.
    @Test
    fun theMafiaKillThePlayerMostOfThemPicked() {
        val mafia = listOf(0, 1)
        assertEquals(4, MafiaLogic.nightTarget(mapOf(0 to 4, 1 to 4), mafia))
        assertEquals(4, MafiaLogic.nightTarget(mapOf(0 to 4, 1 to 5), mafia))
        // a majority wins, and a real tie goes to the lower seat so the result never depends
        // on which phone wrote last
        assertEquals(5, MafiaLogic.nightTarget(mapOf(0 to 4, 1 to 5, 2 to 5), listOf(0, 1, 2)))
        assertNull(MafiaLogic.nightTarget(emptyMap(), mafia))
    }

    // "If the doctor saved the same player the mafia picked, nobody dies."
    @Test
    fun theDoctorCanSaveTheVictim() {
        assertTrue(MafiaLogic.saved(3, 3))
        assertFalse(MafiaLogic.saved(3, 4))
        assertFalse(MafiaLogic.saved(null, 3))
        assertFalse(MafiaLogic.saved(3, null))
    }

    // "The player with the most votes is out. A tied vote removes nobody."
    @Test
    fun theVoteRemovesTheMostVotedAndATieRemovesNobody() {
        val alive = listOf(0, 1, 2, 3, 4)
        assertEquals(2, MafiaLogic.voteOut(mapOf(0 to 2, 1 to 2, 2 to 3), alive))
        assertNull(MafiaLogic.voteOut(mapOf(0 to 2, 1 to 3), alive))
        assertNull(MafiaLogic.voteOut(emptyMap(), alive))
        // votes from players who are already out do not count
        assertEquals(2, MafiaLogic.voteOut(mapOf(0 to 2, 1 to 2, 4 to 3), listOf(0, 1, 2)))
    }

    // "The mafia win when they are at least as many as the rest; the town wins when every
    // mafia is out."
    @Test
    fun theTownWinsWhenEveryMafiaIsOut() {
        val seed = 5
        val roles = MafiaLogic.roles(seed, 6)
        val mafia = roles.indices.filter { roles[it] == Role.Mafia }
        assertEquals(2, MafiaLogic.winner(seed, 6, mafia.toSet()))
    }

    @Test
    fun theMafiaWinWhenTheyMatchTheRest() {
        val seed = 9
        val roles = MafiaLogic.roles(seed, 5)
        val mafia = roles.indices.filter { roles[it] == Role.Mafia }
        val others = roles.indices.filter { roles[it] != Role.Mafia }
        // kill everyone except the mafia and one citizen: one against one is a mafia win
        val dead = others.drop(1).toSet()
        assertEquals(1, MafiaLogic.winner(seed, 5, dead))
        assertEquals(0, MafiaLogic.winner(seed, 5, emptySet()))
        assertTrue(mafia.isNotEmpty())
    }

    // "The host moves the phases", and a player who is out stops being able to act.
    @Test
    fun theDeadAreOutOfTheNightAndTheVote() {
        assertEquals(listOf(0, 2, 4), MafiaLogic.alive(5, setOf(1, 3)))
        assertEquals(emptyList<Int>(), MafiaLogic.alive(4, setOf(0, 1, 2, 3)))
    }

    @Test
    fun theDetectiveSeesTheTruthAboutASeat() {
        val seed = 21
        val roles = MafiaLogic.roles(seed, 7)
        for (seat in roles.indices) {
            assertEquals(roles[seat] == Role.Mafia, MafiaLogic.isMafia(seed, 7, seat))
        }
    }
}

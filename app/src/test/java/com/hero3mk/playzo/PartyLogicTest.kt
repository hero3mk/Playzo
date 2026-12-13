package com.hero3mk.playzo

import com.hero3mk.playzo.games.nhie.NhieLogic
import com.hero3mk.playzo.games.tot.TotLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PartyLogicTest {

    @Test
    fun nhieStatementsAreStableAndTranslated() {
        assertEquals(NhieLogic.statement(3, true), NhieLogic.statement(3, true))
        assertTrue(NhieLogic.statement(3, true).isNotBlank())
        assertTrue(NhieLogic.statement(3, false).isNotBlank())
        assertEquals(NhieLogic.STATEMENTS_AR.size, NhieLogic.STATEMENTS_EN.size)
    }

    @Test
    fun nhieOnlyCountsAYes() {
        assertTrue(NhieLogic.yes("y"))
        assertFalse(NhieLogic.yes("n"))
        assertFalse(NhieLogic.yes(null))
        assertEquals(2, NhieLogic.tally(mapOf("a" to "y", "b" to "n", "c" to "y")))
    }

    @Test
    fun thisOrThatCyclesThroughThePairs() {
        val first = TotLogic.pair(1)
        assertEquals(first, TotLogic.pair(1 + TotLogic.PAIRS.size))
        assertTrue(first.aAr.isNotBlank() && first.bEn.isNotBlank())
    }

    @Test
    fun theCrowdTakesThePoint() {
        assertEquals(mapOf("a" to 1, "b" to 1), TotLogic.majorityPoints(mapOf("a" to "a", "b" to "a", "c" to "b")))
        assertTrue(TotLogic.majorityPoints(mapOf("a" to "a", "b" to "b")).isEmpty())
        assertTrue(TotLogic.majorityPoints(mapOf("a" to "a", "b" to "a")).isEmpty())
    }

    @Test
    fun countsIgnoreBlankVotes() {
        assertEquals(2 to 1, TotLogic.counts(mapOf("a" to "a", "b" to "b", "c" to "a", "d" to "")))
    }
}

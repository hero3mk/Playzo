package com.hero3mk.playzo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * One function builds a room code and the same one reads it. This file exists because a player
 * ID and a room code look alike, and a letter-only sanitiser once turned a correct answer into
 * a wrong one.
 */
class RoomCodeTest {

    @Test
    fun aCodeIsFourCharactersWithNoDigitsAndNoLookAlikes() {
        val r = Random(7)
        repeat(200) {
            val code = RoomCode.generate(r)
            assertEquals(4, code.length)
            code.forEach { ch ->
                assertTrue("$code has $ch", ch in RoomCode.ALPHABET)
                assertFalse("$code has a digit", ch.isDigit())
            }
        }
    }

    @Test
    fun thePrefixAndTheDashAreIgnoredWhenReadingACode() {
        // the exact string that was reported: with the prefix, with the dash, lower case, padded
        assertEquals("3SAJ", RoomCode.normalise("PZ-3SAJ"))
        assertEquals("3SAJ", RoomCode.normalise("pz-3saj"))
        assertEquals("3SAJ", RoomCode.normalise("3SAJ"))
        assertEquals("3SAJ", RoomCode.normalise(" 3saj "))
        assertEquals("3SAJ", RoomCode.normalise("3-S-A-J"))
        // digits survive, because a code that contains one must not lose it
        assertEquals("A1B2", RoomCode.normalise("a1b2"))
    }

    @Test
    fun aPlayerIdIsRecognisedAsOneAndNotAsACode() {
        assertTrue(RoomCode.looksLikePlayerId("PZ-3SAJ"))
        assertTrue(RoomCode.looksLikePlayerId("pz-3saj"))
        assertTrue(RoomCode.looksLikePlayerId("PZ-XXXX"))
        assertTrue(RoomCode.looksLikePlayerId("ABCDE"))
        // a real room code is not mistaken for one
        assertFalse(RoomCode.looksLikePlayerId("JPYL"))
        assertFalse(RoomCode.looksLikePlayerId(" jpyl "))
    }

    @Test
    fun whatIsBuiltCanBeReadBack() {
        val r = Random(11)
        repeat(50) {
            val code = RoomCode.generate(r)
            assertEquals(code, RoomCode.normalise(code))
            assertFalse(RoomCode.looksLikePlayerId(code))
        }
    }

    // The add-a-friend field has to find a player however the ID was written down.
    @Test
    fun aPlayerIdIsReadTheSameWayHoweverItIsTyped() {
        assertEquals("PZ-3SAJ", RoomCode.normalisePid("PZ-3SAJ"))
        assertEquals("PZ-3SAJ", RoomCode.normalisePid("pz-3saj"))
        assertEquals("PZ-3SAJ", RoomCode.normalisePid("PZ3SAJ"))
        assertEquals("PZ-3SAJ", RoomCode.normalisePid("3saj"))
        assertEquals("PZ-3SAJ", RoomCode.normalisePid("  3-S-A-J "))
        assertEquals("", RoomCode.normalisePid("ab"))
        assertEquals("", RoomCode.normalisePid(""))
    }
}

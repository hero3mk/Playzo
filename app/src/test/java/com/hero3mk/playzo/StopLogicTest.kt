package com.hero3mk.playzo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StopLogicTest {

    // A tiny stand-in for the bundled lists, so the rules can be tested without Android assets.
    private val dict = mapOf(
        0 to setOf("صبحي", "صالح", "احمد", "اسد"),
        1 to setOf("اسد", "بقره"),
        2 to setOf("بلح", "بصل"),
        3 to setOf("باب", "ابريق"),
        4 to setOf("بيروت", "اسكندريه")
    )

    private val known: (Int, String) -> Boolean = { c, w ->
        dict[c]?.contains(StopLogic.normalize(w)) == true
    }

    private fun problem(raw: String, letter: String, cat: Int) = StopLogic.problem(raw, letter, cat, known)

    private val uids = listOf("a", "b")

    private fun answers(a: String, b: String): Map<String, List<String>> =
        mapOf(
            "a" to listOf(a, "", "", "", ""),
            "b" to listOf(b, "", "", "", "")
        )

    @Test
    fun junkIsRefusedInEveryCategory() {
        for (cat in 0 until CATS) {
            assertEquals("junk", problem("صص", "ص", cat))
            assertEquals("junk", problem("بببب", "ب", cat))
            assertEquals("junk", problem("ص ص", "ص", cat))
        }
    }

    @Test
    fun shortAnswerIsRefused() {
        assertEquals("short", problem("ص", "ص", 0))
    }

    @Test
    fun digitsAndSymbolsAreRefused() {
        assertEquals("junk", problem("ص1", "ص", 0))
        assertEquals("junk", problem("ص-ص", "ص", 0))
        assertEquals("junk", problem("ص@", "ص", 0))
    }

    @Test
    fun wrongLetterIsRefused() {
        assertEquals("letter", problem("باب", "ص", 3))
    }

    @Test
    fun realWordsPass() {
        assertNull(problem("صبحي", "ص", 0))
        assertNull(problem("أسد", "ا", 1))
        assertNull(problem("بلح", "ب", 2))
        assertNull(problem("باب", "ب", 3))
        assertNull(problem("بيروت", "ب", 4))
    }

    @Test
    fun unknownWordIsRefused() {
        assertEquals("unknown", problem("زيتون", "ز", 2))
    }

    @Test
    fun blankAnswerIsAllowed() {
        assertNull(problem("", "ص", 0))
        assertNull(problem("   ", "ص", 0))
    }

    @Test
    fun junkScoresNothing() {
        val marks = StopLogic.scoreRound(uids, answers("صص", "صبحي"), "ص", known)
        assertEquals(0, marks["a"]!![0])
        assertEquals(10, marks["b"]!![0])
    }

    @Test
    fun duplicateAnswerScoresFiveEach() {
        val marks = StopLogic.scoreRound(uids, answers("أسد", "اسد"), "ا", known)
        assertEquals(5, marks["a"]!![0])
        assertEquals(5, marks["b"]!![0])
    }

    @Test
    fun uniqueAnswerScoresTen() {
        val marks = StopLogic.scoreRound(uids, answers("احمد", "صبحي"), "ا", known)
        assertEquals(10, marks["a"]!![0])
        assertEquals(0, marks["b"]!![0])
    }

    @Test
    fun leadingAlefLamStillMatches() {
        assertTrue(StopLogic.matchesLetter("السلام", "س"))
        assertTrue(StopLogic.matchesLetter("سلم", "س"))
    }

    @Test
    fun normalizationFoldsVariantsAndSpaces() {
        assertEquals("احمد", StopLogic.normalize("  أحمَد "))
        assertEquals("مدرسه", StopLogic.normalize("مدرسة"))
        assertEquals("علي", StopLogic.normalize("على"))
        assertEquals("a b", StopLogic.normalize("A   B"))
    }
}

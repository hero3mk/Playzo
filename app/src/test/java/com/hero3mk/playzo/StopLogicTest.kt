package com.hero3mk.playzo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StopLogicTest {

    private val uids = listOf("a", "b")

    private fun answers(a: String, b: String): Map<String, List<String>> =
        mapOf(
            "a" to listOf(a, "", "", "", ""),
            "b" to listOf(b, "", "", "", "")
        )

    @Test
    fun uniqueValidAnswerScoresTen() {
        val marks = StopLogic.scoreRound(uids, answers("احمد", "باسم"), "ا")
        assertEquals(10, marks["a"]!![0])
        assertEquals(0, marks["b"]!![0])
    }

    @Test
    fun duplicateAnswerScoresFiveEach() {
        val marks = StopLogic.scoreRound(uids, answers("اسد", "أسد"), "ا")
        assertEquals(5, marks["a"]!![0])
        assertEquals(5, marks["b"]!![0])
    }

    @Test
    fun wrongLetterScoresZero() {
        val marks = StopLogic.scoreRound(uids, answers("باسم", ""), "ا")
        assertEquals(0, marks["a"]!![0])
        assertEquals(0, marks["b"]!![0])
    }

    @Test
    fun emptyAnswerScoresZero() {
        val marks = StopLogic.scoreRound(uids, answers("", ""), "ا")
        assertEquals(0, marks["a"]!![0])
        assertEquals(0, marks["b"]!![0])
    }

    @Test
    fun leadingAlefLamStillMatches() {
        assertTrue(StopLogic.matchesLetter("السلام", "س"))
        assertTrue(StopLogic.matchesLetter("سلم", "س"))
        assertFalse(StopLogic.matchesLetter("باسم", "س"))
    }

    @Test
    fun normalizationFoldsVariantsAndSpaces() {
        assertEquals("احمد", StopLogic.normalize("  أحمَد "))
        assertEquals("مدرسه", StopLogic.normalize("مدرسة"))
        assertEquals("علي", StopLogic.normalize("على"))
        assertEquals("a b", StopLogic.normalize("A   B"))
    }

    @Test
    fun eachCategoryScoredIndependently() {
        val full = mapOf(
            "a" to listOf("احمد", "اسد", "ارنب", "ابريق", "اسكندرية"),
            "b" to listOf("احمد", "بقرة", "بصل", "باب", "باريس")
        )
        val marks = StopLogic.scoreRound(uids, full, "ا")
        assertEquals(5, marks["a"]!![0])
        assertEquals(5, marks["b"]!![0])
        assertEquals(10, marks["a"]!![1])
        assertEquals(0, marks["b"]!![1])
        assertEquals(10, marks["a"]!![4])
        assertEquals(10, marks["b"]!![4])
        assertEquals(45, marks["a"]!!.sum())
        assertEquals(15, marks["b"]!!.sum())
    }
}

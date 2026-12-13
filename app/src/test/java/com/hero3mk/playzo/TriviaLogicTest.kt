package com.hero3mk.playzo

import com.hero3mk.playzo.games.trivia.TriviaLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TriviaLogicTest {

    @Test
    fun everyQuestionHasFourOptionsAndAValidAnswer() {
        TriviaLogic.QUESTIONS.forEach { q ->
            assertEquals(4, q.optionsAr.size)
            assertEquals(4, q.optionsEn.size)
            assertTrue(q.correct in 0..3)
            assertTrue(q.ar.isNotBlank() && q.en.isNotBlank())
        }
    }

    @Test
    fun aSetIsFiveDifferentQuestionsAndStableForASeed() {
        val set = TriviaLogic.set(4)
        assertEquals(5, set.size)
        assertEquals(5, set.toSet().size)
        assertEquals(set, TriviaLogic.set(4))
        assertEquals(TriviaLogic.question(4, 1), set[0])
    }

    @Test
    fun scoringCountsOnlyRightAnswers() {
        val seed = 3
        val picks = mapOf(
            1 to TriviaLogic.question(seed, 1).correct.toString(),
            2 to ((TriviaLogic.question(seed, 2).correct + 1) % 4).toString(),
            3 to TriviaLogic.question(seed, 3).correct.toString()
        )
        assertEquals(2, TriviaLogic.score(seed, picks))
    }

    @Test
    fun aMissingAnswerIsNeverRight() {
        assertFalse(TriviaLogic.isRight(TriviaLogic.question(1, 1), null))
        assertFalse(TriviaLogic.isRight(TriviaLogic.question(1, 1), ""))
        assertFalse(TriviaLogic.isRight(TriviaLogic.question(1, 1), "9"))
    }

    @Test
    fun theWinnerIsOnlyNamedWhenOnePlayerIsAhead() {
        assertEquals("a", TriviaLogic.winner(mapOf("a" to 4, "b" to 2)))
        assertEquals(null, TriviaLogic.winner(mapOf("a" to 3, "b" to 3)))
        assertEquals(null, TriviaLogic.winner(emptyMap()))
    }
}

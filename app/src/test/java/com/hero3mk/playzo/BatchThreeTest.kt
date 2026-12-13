package com.hero3mk.playzo

import com.hero3mk.playzo.games.hangman.HangmanLogic
import com.hero3mk.playzo.games.memory.MemoryLogic
import com.hero3mk.playzo.games.scramble.ScrambleLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Rules for the three games that had no test of their own: memory match, hangman and the
 * word scramble. One test per rule the game actually relies on, so a change in the logic
 * that breaks the game breaks a test here first.
 */
class BatchThreeTest {

    // ---- Memory match ----

    @Test
    fun theDeckIsSixteenCardsInEightPairs() {
        val deck = MemoryLogic.deck(4242)
        assertEquals(MemoryLogic.CARDS, deck.size)
        assertEquals(8, deck.toSet().size)
        deck.groupBy { it }.forEach { (face, cards) -> assertEquals("pair of $face", 2, cards.size) }
        // the same seed deals the same board on every phone
        assertEquals(deck, MemoryLogic.deck(4242))
    }

    @Test
    fun aMatchingPairScoresAndLeavesTheBoard() {
        val deck = MemoryLogic.deck(7)
        val first = 0
        val mate = deck.indices.first { it != first && deck[it] == deck[first] }
        val st = MemoryLogic.state(deck, listOf(listOf(first, mate), emptyList()))
        assertTrue(st.matched.contains(first))
        assertTrue(st.matched.contains(mate))
        assertEquals(1, st.score(0))
        assertEquals(0, st.score(1))
        assertEquals(-1, st.faceUp)
    }

    @Test
    fun aWrongPairScoresNothingAndTurnsBackOver() {
        val deck = MemoryLogic.deck(11)
        val a = 0
        val b = deck.indices.first { deck[it] != deck[a] }
        val st = MemoryLogic.state(deck, listOf(listOf(a, b), emptyList()))
        assertTrue(st.matched.isEmpty())
        assertEquals(0, st.score(0))
        // both cards are face down again, so nothing is left showing
        assertEquals(-1, st.faceUp)
        // one card turned up on its own is the only thing that shows
        val one = MemoryLogic.state(deck, listOf(listOf(a), emptyList()))
        assertEquals(a, one.faceUp)
    }

    @Test
    fun flippingTheSameCardTwiceIsNotAMatch() {
        val deck = MemoryLogic.deck(3)
        val st = MemoryLogic.state(deck, listOf(listOf(0, 0), emptyList()))
        assertTrue(st.matched.isEmpty())
        assertEquals(0, st.score(0))
    }

    @Test
    fun theBoardIsDoneOnlyWhenEveryCardIsMatched() {
        val deck = MemoryLogic.deck(5)
        val half = MemoryLogic.state(deck, listOf(listOf(0, deck.indices.first { it != 0 && deck[it] == deck[0] }), emptyList()))
        assertFalse(half.done)
        // one pair per turn pair, covering the whole board
        val turns = (0 until 8).map { n ->
            val first = (0 until MemoryLogic.CARDS).first { it !in usedBefore(deck, n) }
            val mate = (0 until MemoryLogic.CARDS).first { it != first && deck[it] == deck[first] && it !in usedBefore(deck, n) }
            listOf(first, mate)
        }
        // flatten the eight turns into the four seats' logs, two flips per turn
        val perSeat = List(4) { seat -> turns.filterIndexed { i, _ -> i % 4 == seat }.flatten() }
        val st = MemoryLogic.state(deck, perSeat)
        assertTrue(st.done)
        assertEquals(MemoryLogic.CARDS, st.matched.size)
        assertEquals(8, (0 until 4).sumOf { st.score(it) })
    }

    /** Every card used by the first [n] pairs, so each pair picks fresh cards. */
    private fun usedBefore(deck: List<String>, n: Int): Set<Int> {
        val used = HashSet<Int>()
        repeat(n) {
            val first = (0 until MemoryLogic.CARDS).first { it !in used }
            val mate = (0 until MemoryLogic.CARDS).first { it != first && deck[it] == deck[first] && it !in used }
            used.add(first)
            used.add(mate)
        }
        return used
    }

    // ---- Hangman ----

    @Test
    fun onlyDistinctWrongLettersCount() {
        // "planet": p and l are in the word, x and z are not
        assertEquals(0, HangmanLogic.wrongCount("PLANET", "pl"))
        assertEquals(2, HangmanLogic.wrongCount("PLANET", "xxzz"))
        // the same wrong letter twice is still one mistake
        assertEquals(1, HangmanLogic.wrongCount("PLANET", "xx"))
    }

    @Test
    fun sixWrongLettersLoseAndFiveDoNot() {
        // E is in PLANET, so it is not one of the wrong ones
        assertEquals(4, HangmanLogic.wrongCount("PLANET", "BCDEG"))
        assertFalse(HangmanLogic.lost("PLANET", "BCDFG"))
        assertTrue(HangmanLogic.lost("PLANET", "BCDFGH"))
        assertEquals(6, HangmanLogic.MAX_WRONG)
    }

    @Test
    fun theWordIsSolvedOnlyWhenEveryLetterIsTried() {
        assertFalse(HangmanLogic.solved("PLANET", "PLANE"))
        assertTrue(HangmanLogic.solved("PLANET", "planet"))
        // a wrong letter alongside the right ones does not stop the solve
        assertTrue(HangmanLogic.solved("PLANET", "PLANETX"))
        assertEquals("P L _ _ _ _", HangmanLogic.revealed("PLANET", "p l x"))
    }

    // ---- Word scramble ----

    @Test
    fun theScrambleIsNeverTheWordItselfAndKeepsEveryLetter() {
        for (seed in 0 until 20) {
            val word = ScrambleLogic.pick(false, seed)
            val mixed = ScrambleLogic.scramble(word, seed)
            assertNotEquals("seed $seed", word.uppercase(), mixed)
            assertEquals("seed $seed", word.uppercase().toList().sorted(), mixed.toList().sorted())
        }
    }

    @Test
    fun theSameSeedScramblesTheSameWayOnEveryPhone() {
        assertEquals(ScrambleLogic.scramble("PLANET", 99), ScrambleLogic.scramble("PLANET", 99))
        assertEquals(ScrambleLogic.pick(true, 3), ScrambleLogic.pick(true, 3))
    }

    @Test
    fun anAnswerIsJudgedWithoutCaseOrSpaces() {
        assertTrue(ScrambleLogic.solved("PLANET", "planet"))
        assertTrue(ScrambleLogic.solved("PLANET", "  Planet "))
        assertFalse(ScrambleLogic.solved("PLANET", "planett"))
        assertFalse(ScrambleLogic.solved("PLANET", ""))
    }
}

package com.hero3mk.playzo

import com.hero3mk.playzo.games.memory.MemoryLogic
import com.hero3mk.playzo.games.scramble.ScrambleLogic
import com.hero3mk.playzo.games.wyr.WyrLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BatchTwoTest {

    // ---- Memory ----

    @Test
    fun deckIsEightPairs() {
        val deck = MemoryLogic.deck(42)
        assertEquals(16, deck.size)
        assertEquals(MemoryLogic.FACES.toSet(), deck.toSet())
        assertEquals(deck, MemoryLogic.deck(42))
    }

    @Test
    fun movesInterleaveInSeatOrder() {
        val seq = MemoryLogic.moves(listOf(listOf(0, 2, 5, 6), listOf(1, 3)))
        assertEquals(listOf(0, 2, 1, 3, 5, 6), seq.map { it.card })
        assertEquals(listOf(0, 0, 1, 1, 0, 0), seq.map { it.seat })
    }

    @Test
    fun matchedPairScoresForTheFlipper() {
        val deck = MemoryLogic.deck(7)
        // find the two positions of one face
        val face = deck[0]
        val other = (1 until MemoryLogic.CARDS).first { deck[it] == face }
        val state = MemoryLogic.state(deck, listOf(listOf(0, other), emptyList()))
        assertTrue(state.matched.contains(0))
        assertTrue(state.matched.contains(other))
        assertEquals(1, state.score(0))
        assertEquals(0, state.score(1))
    }

    @Test
    fun aMissLeavesTheCardFaceUpAndPassesTheTurn() {
        val deck = MemoryLogic.deck(3)
        val a = 0
        val state = MemoryLogic.state(deck, listOf(listOf(a), emptyList()))
        assertEquals(a, state.faceUp)
        assertEquals(1, state.moves)
        // one flip is still the same player's turn
        assertEquals(0, MemoryLogic.turn(state, 2))
    }

    @Test
    fun clearingTheBoardNamesOneWinnerOrADraw() {
        val deck = MemoryLogic.deck(11)
        val mine = ArrayList<Int>()
        val theirs = ArrayList<Int>()
        val seen = HashSet<String>()
        for (i in 0 until 16) {
            val face = deck[i]
            if (!seen.add(face)) continue
            val other = deck.indexOfLast { it == face }
            if (mine.size <= theirs.size) { mine.add(i); mine.add(other) } else { theirs.add(i); theirs.add(other) }
        }
        val state = MemoryLogic.state(deck, listOf(mine, theirs))
        assertTrue(state.done)
        assertEquals(8, state.matched.size / 2)
        assertEquals(8, state.score(0) + state.score(1))
        val w = MemoryLogic.winner(state, 2)
        assertTrue(w == 0 || w == 1 || w == -1)
        // an unfinished board has no winner yet
        assertEquals(-2, MemoryLogic.winner(MemoryLogic.state(deck, listOf(mine.take(2), emptyList())), 2))
    }

    // ---- Scramble ----

    @Test
    fun scrambleKeepsTheLettersAndChangesTheOrder() {
        val word = "planet"
        val out = ScrambleLogic.scramble(word, 5)
        assertEquals(word.uppercase().toList().sorted(), out.toList().sorted())
        assertFalse(out == word.uppercase())
    }

    @Test
    fun solvedIgnoresCaseAndSpaces() {
        assertTrue(ScrambleLogic.solved("planet", " Planet "))
        assertFalse(ScrambleLogic.solved("planet", "plant"))
        assertTrue(ScrambleLogic.solved("مدرسة", "مدرسة"))
    }

    // ---- Would You Rather ----

    @Test
    fun minorityTakesThePoint() {
        val votes = mapOf(0 to "a", 1 to "a", 2 to "b")
        assertEquals(mapOf(2 to 1), WyrLogic.minorityPoints(votes))
    }

    @Test
    fun evenSplitAndUnanimousScoreNobody() {
        assertTrue(WyrLogic.minorityPoints(mapOf(0 to "a", 1 to "b")).isEmpty())
        assertTrue(WyrLogic.minorityPoints(mapOf(0 to "a", 1 to "a")).isEmpty())
    }

    @Test
    fun promptsCoverEveryRound() {
        val first = WyrLogic.prompt(1)
        assertEquals(first, WyrLogic.prompt(1 + WyrLogic.PROMPTS.size))
        assertEquals(1 to 1, WyrLogic.counts(mapOf(0 to "a", 1 to "b")))
    }
}

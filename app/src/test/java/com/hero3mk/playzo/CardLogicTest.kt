package com.hero3mk.playzo

import com.hero3mk.playzo.games.cards.CardLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CardLogicTest {

    @Test
    fun theDeckIsTheFullOneHundredAndEight() {
        val d = CardLogic.deck(7)
        assertEquals(108, d.size)
        assertEquals(d, CardLogic.deck(7))
    }

    @Test
    fun aFreshTableDealsSevenEachAndTurnsUpANumber() {
        val st = CardLogic.fresh(3, 11)
        assertEquals(3, st.hands.size)
        st.hands.forEach { assertEquals(7, it.size) }
        assertEquals(1, st.discard.size)
        assertTrue(st.discard.first().face < 10)
        assertEquals(st.discard.first().colour, st.colour)
        assertEquals(0, st.turn)
    }

    @Test
    fun aCardMatchesOnColourOrNumber() {
        val st = CardLogic.fresh(2, 3)
        val top = st.top()!!
        assertTrue(CardLogic.playable(CardLogic.Card(top.colour, (top.face + 1) % 10), st))
        assertTrue(CardLogic.playable(CardLogic.Card(CardLogic.Colour.Wild, CardLogic.WILD), st))
        val other = CardLogic.Colour.values().first { it != top.colour && it != CardLogic.Colour.Wild }
        assertFalse(CardLogic.playable(CardLogic.Card(other, (top.face + 1) % 10), st))
    }

    @Test
    fun anIllegalOrOutOfTurnMoveChangesNothing() {
        val st = CardLogic.fresh(2, 5)
        val outOfTurn = CardLogic.apply(st, CardLogic.Move(1, 0, 0))
        assertEquals(st, outOfTurn)
        val badIndex = CardLogic.apply(st, CardLogic.Move(0, 99, 0))
        assertEquals(st, badIndex)
    }

    @Test
    fun drawingPassesTheTurnWhenTheCardDoesNotFit() {
        val st = CardLogic.fresh(2, 9)
        val after = CardLogic.apply(st, CardLogic.Move(0, -1, 0))
        assertEquals(8, after.hand(0).size)
        assertEquals(1, after.moves)
    }

    @Test
    fun aWildTakesTheColourItIsGiven() {
        val st = CardLogic.fresh(2, 13)
        val hand = st.hand(0).toMutableList()
        hand.add(0, CardLogic.Card(CardLogic.Colour.Wild, CardLogic.WILD))
        val withWild = st.copy(hands = listOf(hand, st.hand(1)))
        val after = CardLogic.apply(withWild, CardLogic.Move(0, 0, 0, "Green"))
        assertEquals(CardLogic.Colour.Green, after.colour)
    }

    @Test
    fun emptyingTheHandWins() {
        val st = CardLogic.fresh(2, 17)
        val top = st.top()!!
        val hand = mutableListOf(CardLogic.Card(top.colour, top.face))
        val almost = st.copy(hands = listOf(hand, st.hand(1)))
        val after = CardLogic.apply(almost, CardLogic.Move(0, 0, 0))
        assertEquals(0, after.winner)
    }

    @Test
    fun theLogRebuildsTheSameTable() {
        val log = listOf(CardLogic.Move(0, -1, 0), CardLogic.Move(1, -1, 1))
        val a = CardLogic.replay(2, 21, log)
        val b = CardLogic.replay(2, 21, log)
        assertEquals(a, b)
        val back = CardLogic.decode(CardLogic.encode(log), 0)
        assertEquals(2, back.size)
        assertEquals(-1, back[0].index)
    }

    // A long match must not stop dead: when the deck runs out, everything under the top card
    // goes back in, so there is always something to draw.
    @Test
    fun theDeckIsRecycledInsteadOfRunningDry() {
        val top = CardLogic.Card(CardLogic.Colour.Red, 5)
        val st = CardLogic.State(
            hands = listOf(listOf(CardLogic.Card(CardLogic.Colour.Blue, 9))),
            discard = listOf(CardLogic.Card(CardLogic.Colour.Red, 3), top),
            deck = emptyList(),
            turn = 0,
            dir = 1,
            colour = CardLogic.Colour.Red,
            winner = -1,
            moves = 4
        )
        val after = CardLogic.apply(st, CardLogic.Move(0, -1, 1))
        assertEquals(2, after.hands[0].size)
        assertEquals(top, after.discard.last())
        assertEquals(1, after.discard.size)
        // the same seed recycles the same way on every phone
        val again = CardLogic.apply(st, CardLogic.Move(0, -1, 1))
        assertEquals(after.hands[0], again.hands[0])
        assertEquals(after.deck, again.deck)
    }
}

package com.hero3mk.playzo

import com.hero3mk.playzo.games.basra.BasraLogic
import com.hero3mk.playzo.games.basra.BasraLogic.Card
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The rules of Basra, one at a time. Every test names the rule it pins down, so a change that
 * breaks the game fails here before it reaches a phone.
 */
class BasraLogicTest {

    private fun c(rank: Int, suit: Int = BasraLogic.SPADES) = Card(rank, suit)

    /** A state with a ground, a hand each and nothing else, so a test only sets what it means. */
    private fun st(
        ground: List<Card>,
        hands: List<List<Card>>,
        deck: List<Card> = emptyList(),
        turn: Int = 0,
        carry: Int = 0,
        totals: List<Int> = List(hands.size) { 0 }
    ): BasraLogic.State {
        val base = BasraLogic.fresh(hands.size, 1)
        return base.copy(
            ground = ground,
            hands = hands,
            deck = deck,
            turn = turn,
            carry = carry,
            totals = totals
        )
    }

    // ---- the deck and the deal ----

    @Test
    fun theDeckIsFiftyTwoDifferentCardsAndTheSameForTheSameSeed() {
        val d = BasraLogic.deck(42)
        assertEquals(52, d.size)
        assertEquals(52, d.map { "${it.rank}/${it.suit}" }.toSet().size)
        assertEquals(d, BasraLogic.deck(42))
        assertTrue(d.any { it.isKomi })
        assertTrue(d.count { it.isJack } == 4)
    }

    @Test
    fun aFreshTableDealsFourEachAndFourOnTheGround() {
        val s = BasraLogic.fresh(2, 7)
        assertEquals(4, s.ground.size)
        assertEquals(4, s.hand(0).size)
        assertEquals(4, s.hand(1).size)
        assertEquals(52 - 4 - 8, s.deck.size)
        assertEquals(1, s.turn)
        assertEquals(0, s.totals.sum())
    }

    @Test
    fun theFirstGroundNeverStartsWithASweeper() {
        // Every seed, because this is a rule about the deal and not about one shuffle.
        for (seed in 1..200) {
            for (n in 2..4) {
                val s = BasraLogic.fresh(n, seed)
                assertFalse("seed $seed", s.ground.any { it.isJack || it.isKomi })
            }
        }
    }

    // ---- taking by rank and by sum ----

    @Test
    fun aNumberCardTakesEveryCardOfItsOwnRank() {
        val ground = listOf(c(5, BasraLogic.HEARTS), c(5, BasraLogic.CLUBS), c(9))
        val taken = BasraLogic.takenBy(c(5, BasraLogic.SPADES), ground)
        assertEquals(2, taken.size)
        assertTrue(taken.all { it.rank == 5 })
    }

    @Test
    fun aNumberCardTakesEveryGroupThatAddsUpToItAtOnce() {
        // The worked example from the rules: a nine on a ground of 9, 5, 4, a jack, 6 and 3
        // takes the nine, the five and four, and the six and three, and leaves the jack.
        val ground = listOf(
            c(9, BasraLogic.HEARTS), c(5), c(4), c(BasraLogic.JACK), c(6), c(3)
        )
        val taken = BasraLogic.takenBy(c(9, BasraLogic.CLUBS), ground)
        assertEquals(5, taken.size)
        assertFalse(taken.any { it.isJack })
        assertTrue(taken.contains(c(5)))
        assertTrue(taken.contains(c(4)))
        assertTrue(taken.contains(c(6)))
        assertTrue(taken.contains(c(3)))
    }

    @Test
    fun theAceCountsOneAndTakesOnlyAnAce() {
        val taken = BasraLogic.takenBy(c(1, BasraLogic.HEARTS), listOf(c(1), c(9)))
        assertEquals(1, taken.size)
        assertTrue(taken[0].rank == 1)
        assertEquals(0, BasraLogic.takenBy(c(1, BasraLogic.HEARTS), listOf(c(9))).size)
    }

    @Test
    fun picturesNeverEnterATotal() {
        // 5 + 6 would be 11, and no number card may use a picture to make its value.
        val ground = listOf(c(BasraLogic.JACK), c(BasraLogic.QUEEN), c(BasraLogic.KING))
        assertEquals(0, BasraLogic.takenBy(c(10), ground).size)
        assertEquals(0, BasraLogic.takenBy(c(3), ground).size)
    }

    @Test
    fun theQueenTakesQueensOnlyAndTheKingTakesKingsOnly() {
        val ground = listOf(c(BasraLogic.QUEEN, BasraLogic.HEARTS), c(BasraLogic.QUEEN), c(BasraLogic.KING), c(2))
        assertEquals(2, BasraLogic.takenBy(c(BasraLogic.QUEEN, BasraLogic.CLUBS), ground).size)
        assertEquals(1, BasraLogic.takenBy(c(BasraLogic.KING, BasraLogic.CLUBS), ground).size)
    }

    @Test
    fun theJackTakesTheWholeGround() {
        val ground = listOf(c(4), c(BasraLogic.QUEEN), c(BasraLogic.JACK, BasraLogic.HEARTS), c(9))
        assertEquals(4, BasraLogic.takenBy(c(BasraLogic.JACK), ground).size)
    }

    @Test
    fun theKomiTakesTheWholeGround() {
        val ground = listOf(c(4), c(BasraLogic.KING), c(9))
        assertEquals(3, BasraLogic.takenBy(c(7, BasraLogic.DIAMONDS), ground).size)
    }

    @Test
    fun onTheGroundTheKomiIsJustASeven() {
        // It is taken by a seven like any other seven, and it adds up as a seven.
        val ground = listOf(c(7, BasraLogic.DIAMONDS))
        assertEquals(1, BasraLogic.takenBy(c(7, BasraLogic.SPADES), ground).size)
        assertEquals(2, BasraLogic.takenBy(c(9), listOf(c(7, BasraLogic.DIAMONDS), c(2))).size)
    }

    // ---- the basra ----

    @Test
    fun clearingTheGroundWithANumberCardIsABasra() {
        val s = st(listOf(c(6)), listOf(listOf(c(6, BasraLogic.HEARTS)), listOf(c(9))))
        val after = BasraLogic.apply(s, BasraLogic.Move(0, 6, BasraLogic.HEARTS, 0))
        assertEquals(1, after.basras[0])
        assertEquals(10, after.last?.basra)
        assertEquals(2, after.pile(0))
    }

    @Test
    fun clearingTheGroundWithAQueenIsABasra() {
        val s = st(listOf(c(BasraLogic.QUEEN)), listOf(listOf(c(BasraLogic.QUEEN, BasraLogic.HEARTS)), listOf(c(9))))
        val after = BasraLogic.apply(s, BasraLogic.Move(0, BasraLogic.QUEEN, BasraLogic.HEARTS, 0))
        assertEquals(1, after.basras[0])
    }

    @Test
    fun aJackSweepIsNeverABasra() {
        val s = st(listOf(c(4), c(9)), listOf(listOf(c(BasraLogic.JACK)), listOf(c(2))))
        val after = BasraLogic.apply(s, BasraLogic.Move(0, BasraLogic.JACK, BasraLogic.SPADES, 0))
        assertEquals(0, after.basras[0])
        assertEquals(0, after.last?.basra)
        assertEquals(3, after.pile(0))
    }

    @Test
    fun aJackOnALoneJackIsADoubleBasra() {
        val s = st(listOf(c(BasraLogic.JACK, BasraLogic.HEARTS)), listOf(listOf(c(BasraLogic.JACK)), listOf(c(2))))
        val after = BasraLogic.apply(s, BasraLogic.Move(0, BasraLogic.JACK, BasraLogic.SPADES, 0))
        assertEquals(1, after.doubles[0])
        assertEquals(20, after.last?.basra)
    }

    @Test
    fun theKomiIsABasraOnlyOnNumbersTotallingTenOrLess() {
        val small = st(listOf(c(3), c(4)), listOf(listOf(c(7, BasraLogic.DIAMONDS)), listOf(c(9))))
        assertEquals(1, BasraLogic.apply(small, BasraLogic.Move(0, 7, BasraLogic.DIAMONDS, 0)).basras[0])

        val ten = st(listOf(c(4), c(6)), listOf(listOf(c(7, BasraLogic.DIAMONDS)), listOf(c(9))))
        assertEquals(1, BasraLogic.apply(ten, BasraLogic.Move(0, 7, BasraLogic.DIAMONDS, 0)).basras[0])

        val eleven = st(listOf(c(5), c(6)), listOf(listOf(c(7, BasraLogic.DIAMONDS)), listOf(c(9))))
        assertEquals(0, BasraLogic.apply(eleven, BasraLogic.Move(0, 7, BasraLogic.DIAMONDS, 0)).basras[0])

        val picture = st(listOf(c(3), c(BasraLogic.QUEEN)), listOf(listOf(c(7, BasraLogic.DIAMONDS)), listOf(c(9))))
        assertEquals(0, BasraLogic.apply(picture, BasraLogic.Move(0, 7, BasraLogic.DIAMONDS, 0)).basras[0])
    }

    // ---- playing on an empty ground, and the turn order ----

    @Test
    fun aCardPlayedOnAnEmptyGroundStaysThereEvenAJack() {
        val s = st(emptyList(), listOf(listOf(c(BasraLogic.JACK)), listOf(c(2))))
        val after = BasraLogic.apply(s, BasraLogic.Move(0, BasraLogic.JACK, BasraLogic.SPADES, 0))
        assertEquals(1, after.ground.size)
        assertEquals(0, after.pile(0))
        assertEquals(0, after.basras[0])
    }

    @Test
    fun theTurnGoesRoundInOrderAndAMoveOutOfTurnIsIgnored() {
        val s = BasraLogic.fresh(3, 5)
        val outOfTurn = BasraLogic.apply(s, BasraLogic.Move(0, s.hand(0)[0].rank, s.hand(0)[0].suit, 0))
        assertEquals(s, outOfTurn)
        val card = s.hand(s.turn)[0]
        val after = BasraLogic.apply(s, BasraLogic.Move(s.turn, card.rank, card.suit, 0))
        assertEquals(Math.floorMod(s.turn + 1, 3), after.turn)
    }

    @Test
    fun aCardThatIsNotInTheHandIsIgnored() {
        val s = BasraLogic.fresh(2, 3)
        // A card from the other player's hand, played as if it were the turn player's.
        val notMine = s.hand(1 - s.turn)[0]
        val after = BasraLogic.apply(s, BasraLogic.Move(s.turn, notMine.rank, notMine.suit, 0))
        assertEquals(s, after)
    }

    // ---- the deal between hands ----

    @Test
    fun whenTheHandsAreEmptyFourMoreAreDealtAndTheGroundIsLeftAlone() {
        val ground = listOf(c(4), c(9))
        val s = st(
            ground,
            listOf(listOf(c(2)), listOf(c(3, BasraLogic.HEARTS))),
            deck = (1..20).map { c(it % 10 + 1, BasraLogic.HEARTS) },
            turn = 0
        )
        var cur = BasraLogic.apply(s, BasraLogic.Move(0, 2, BasraLogic.SPADES, 0))
        // Nothing was taken, so both cards are on the ground and no new deal has happened yet.
        assertEquals(ground.size + 1, cur.ground.size)
        assertEquals(1, cur.hand(1).size)
        cur = BasraLogic.apply(cur, BasraLogic.Move(1, 3, BasraLogic.HEARTS, 1))
        assertEquals(4, cur.hand(0).size)
        assertEquals(4, cur.hand(1).size)
        assertEquals(20 - 8, cur.deck.size)
        // The ground is only what the players threw on it: a new deal adds nothing.
        assertEquals(ground.size + 2, cur.ground.size)
    }

    // ---- scoring the hand ----

    @Test
    fun theGroundLeftAtTheEndGoesToTheLastPlayerWhoCapturedAndIsNotABasra() {
        val s = st(
            listOf(c(5, BasraLogic.CLUBS), c(8)),
            listOf(listOf(c(5, BasraLogic.HEARTS), c(3)), listOf(c(9), c(10, BasraLogic.DIAMONDS))),
            deck = emptyList(),
            turn = 0
        )
        var cur = s
        cur = BasraLogic.apply(cur, BasraLogic.Move(0, 5, BasraLogic.HEARTS, 0)) // takes the five
        cur = BasraLogic.apply(cur, BasraLogic.Move(1, 9, BasraLogic.SPADES, 1)) // takes nothing
        cur = BasraLogic.apply(cur, BasraLogic.Move(0, 3, BasraLogic.SPADES, 2)) // takes nothing
        assertEquals(0, cur.basras[0])
        cur = BasraLogic.apply(cur, BasraLogic.Move(1, 10, BasraLogic.DIAMONDS, 3)) // last card, hand over
        // Seat 0 took two cards early, then collected the four left on the ground, one of which
        // is the ten of diamonds, worth three. Thirty for the most cards plus those three.
        // Had the leftovers gone to seat 1 it would be the one scoring them.
        assertEquals(33, cur.handPoints[0])
        assertEquals(0, cur.handPoints[1])
        assertEquals(33, cur.totals[0])
        assertEquals(0, cur.totals[1])
        // No basra was scored by anyone: the ground went at the end, which never counts.
        assertEquals(0, cur.basras[0])
        assertEquals(0, cur.basras[1])
        // A new hand was dealt, so the piles start empty again.
        assertEquals(1, cur.handNo)
        assertEquals(4, cur.ground.size)
        assertEquals(0, cur.pile(0))
    }

    @Test
    fun thePointCardsAreAJackAndAnAceOneTheTwoOfClubsTwoAndTheTenOfDiamondsThree() {
        assertEquals(1, BasraLogic.pointValue(c(BasraLogic.JACK, BasraLogic.HEARTS)))
        assertEquals(1, BasraLogic.pointValue(c(1, BasraLogic.HEARTS)))
        assertEquals(2, BasraLogic.pointValue(c(2, BasraLogic.CLUBS)))
        assertEquals(3, BasraLogic.pointValue(c(10, BasraLogic.DIAMONDS)))
        assertEquals(0, BasraLogic.pointValue(c(2, BasraLogic.HEARTS)))
        assertEquals(0, BasraLogic.pointValue(c(10, BasraLogic.CLUBS)))
        assertEquals(0, BasraLogic.pointValue(c(BasraLogic.QUEEN)))
        // The whole set of point cards in the deck is thirteen.
        assertEquals(13, BasraLogic.deck(1).sumOf { BasraLogic.pointValue(it) })
    }

    @Test
    fun aTiedHandCarriesTheThirtyToTheNextHand() {
        // First hand: nobody takes anything, so the thirty is carried.
        val tied = st(
            listOf(c(2)),
            listOf(listOf(c(3)), listOf(c(4))),
            deck = emptyList(),
            turn = 0
        )
        var cur = BasraLogic.apply(tied, BasraLogic.Move(0, 3, BasraLogic.SPADES, 0))
        cur = BasraLogic.apply(cur, BasraLogic.Move(1, 4, BasraLogic.SPADES, 1))
        assertEquals(30, cur.carry)
        assertEquals(0, cur.handPoints[0])
        assertEquals(0, cur.handPoints[1])

        // Second hand: seat 0 takes the most cards and collects both thirties.
        val next = cur.copy(
            ground = listOf(c(5, BasraLogic.CLUBS)),
            hands = listOf(listOf(c(5, BasraLogic.HEARTS)), listOf(c(2, BasraLogic.SPADES))),
            deck = emptyList(),
            turn = 0,
            carry = cur.carry
        )
        var second = BasraLogic.apply(next, BasraLogic.Move(0, 5, BasraLogic.HEARTS, 2))
        second = BasraLogic.apply(second, BasraLogic.Move(1, 2, BasraLogic.SPADES, 3))
        assertEquals(0, second.carry)
        // Sixty for the most cards plus ten for the basra.
        assertEquals(70, second.handPoints[0])
    }

    @Test
    fun reachingOneHundredAndTwentyOneWinsTheMatch() {
        val s = st(
            listOf(c(6)),
            listOf(listOf(c(6, BasraLogic.HEARTS)), listOf(c(2))),
            deck = emptyList(),
            turn = 0,
            totals = listOf(115, 0)
        )
        var cur = BasraLogic.apply(s, BasraLogic.Move(0, 6, BasraLogic.HEARTS, 0))
        cur = BasraLogic.apply(cur, BasraLogic.Move(1, 2, BasraLogic.SPADES, 1))
        assertEquals(0, cur.winner)
        assertTrue(cur.over())
        assertTrue(cur.totals[0] >= BasraLogic.TARGET)
    }

    // ---- the log every phone replays ----

    @Test
    fun theLogRoundTripsAndReplaysToTheSameBoard() {
        val s = BasraLogic.fresh(2, 99)
        val moves = ArrayList<BasraLogic.Move>()
        var cur = s
        repeat(12) {
            if (cur.over()) return@repeat
            val seat = cur.turn
            val card = cur.hand(seat).firstOrNull() ?: return@repeat
            val mv = BasraLogic.Move(seat, card.rank, card.suit, cur.moves)
            moves.add(mv)
            cur = BasraLogic.apply(cur, mv)
        }
        val raw = BasraLogic.encode(moves)
        val decoded = moves.map { BasraLogic.decode("${it.at}:${it.rank}:${it.suit}", it.seat) }.flatten()
        assertEquals(raw, BasraLogic.encode(decoded))
        val replayed = BasraLogic.replay(2, 99, BasraLogic.merge(moves.map { listOf(it) }))
        assertEquals(cur.ground, replayed.ground)
        assertEquals(cur.hands, replayed.hands)
        assertEquals(cur.turn, replayed.turn)
        assertEquals(cur.totals, replayed.totals)
    }

    @Test
    fun aWholeMatchPlaysToAWinnerWithoutGettingStuck() {
        for (seed in listOf(1, 17, 2024)) {
            var cur = BasraLogic.fresh(3, seed)
            var guard = 0
            while (!cur.over() && guard < 2000) {
                val seat = cur.turn
                val hand = cur.hand(seat)
                if (hand.isEmpty()) break
                // Always take the biggest haul; otherwise throw the card that takes nothing.
                val best = hand.maxByOrNull { BasraLogic.preview(cur, it) } ?: break
                cur = BasraLogic.apply(cur, BasraLogic.Move(seat, best.rank, best.suit, cur.moves))
                guard++
            }
            assertTrue("seed $seed never finished", cur.over())
            assertTrue((cur.totals.maxOrNull() ?: 0) >= BasraLogic.TARGET)
            assertTrue("seed $seed left no record of the last play", cur.last != null)
        }
    }

    @Test
    fun everyCardInTheDeckIsTakenBySomethingOrNothingWithoutThrowing() {
        // A guard against a subset search that explodes or loops on a crowded ground.
        val ground = listOf(c(1), c(2), c(3), c(4), c(5), c(6), c(7), c(8), c(9), c(10))
        for (card in BasraLogic.deck(3)) {
            val taken = BasraLogic.takenBy(card, ground)
            assertTrue(taken.size <= ground.size)
            assertTrue(taken.all { ground.contains(it) })
        }
    }
}

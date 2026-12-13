package com.hero3mk.playzo.games.cards

import kotlin.random.Random

/**
 * Card Clash: an UNO-style shedding game for two to four players.
 *
 * The whole match is a seed plus a log of moves, so every phone rebuilds the same hands and
 * the same discard pile without any of them being the authority.
 */
object CardLogic {

    enum class Colour { Red, Yellow, Green, Blue, Wild }

    /** face: 0..9 for numbers, 10 skip, 11 reverse, 12 draw two, 13 wild, 14 wild draw four. */
    data class Card(val colour: Colour, val face: Int) {
        fun label(): String = when (face) {
            10 -> "S"
            11 -> "R"
            12 -> "+2"
            13 -> "W"
            14 -> "+4"
            else -> "$face"
        }

        fun isWild(): Boolean = colour == Colour.Wild
    }

    const val SKIP = 10
    const val REVERSE = 11
    const val DRAW_TWO = 12
    const val WILD = 13
    const val WILD_FOUR = 14
    const val HAND = 7

    val COLOURS = listOf(Colour.Red, Colour.Yellow, Colour.Green, Colour.Blue)

    /** A stable 108 card deck for a seed. */
    fun deck(seed: Int): List<Card> {
        val cards = ArrayList<Card>(108)
        COLOURS.forEach { c ->
            cards.add(Card(c, 0))
            for (n in 1..9) {
                cards.add(Card(c, n))
                cards.add(Card(c, n))
            }
            for (f in listOf(SKIP, REVERSE, DRAW_TWO)) {
                cards.add(Card(c, f))
                cards.add(Card(c, f))
            }
        }
        repeat(4) { cards.add(Card(Colour.Wild, WILD)) }
        repeat(4) { cards.add(Card(Colour.Wild, WILD_FOUR)) }
        val r = Random(seed)
        for (i in cards.indices.reversed()) {
            val j = r.nextInt(i + 1)
            val t = cards[i]; cards[i] = cards[j]; cards[j] = t
        }
        return cards
    }

    /** One turn: play the card at [index] from the hand, or draw (index -1). */
    data class Move(val seat: Int, val index: Int, val at: Int, val colour: String = "")

    data class State(
        val hands: List<List<Card>>,
        val discard: List<Card>,
        val deck: List<Card>,
        val turn: Int,
        val dir: Int,
        val colour: Colour,
        val winner: Int,
        val moves: Int
    ) {
        fun top(): Card? = discard.lastOrNull()
        fun hand(seat: Int): List<Card> = hands.getOrElse(seat) { emptyList() }
    }

    fun fresh(players: Int, seed: Int): State {
        val n = players.coerceIn(1, 4)
        val d = deck(seed).toMutableList()
        val hands = ArrayList<List<Card>>()
        repeat(n) {
            hands.add(d.take(HAND))
            repeat(HAND) { d.removeAt(0) }
        }
        // The first card must not be a wild or a special, so nobody starts with an effect.
        var first = d.removeAt(0)
        var guard = 0
        while ((first.face >= 10) && guard < d.size) {
            d.add(first)
            first = d.removeAt(0)
            guard++
        }
        return State(hands, listOf(first), d, 0, 1, first.colour, -1, 0)
    }

    fun playable(card: Card, state: State): Boolean {
        val top = state.top() ?: return true
        if (card.isWild()) return true
        if (card.colour == state.colour) return true
        return card.face == top.face
    }

    fun legalIndexes(state: State, seat: Int): List<Int> =
        state.hand(seat).indices.filter { playable(state.hand(seat)[it], state) }

    /**
     * Apply one move. A move that breaks the rules is ignored and the state comes back
     * unchanged, which is what keeps a tampered log from corrupting anyone's board.
     */
    fun apply(state: State, move: Move): State {
        if (state.winner >= 0) return state
        if (move.seat != state.turn) return state
        val hand = state.hand(move.seat).toMutableList()
        val discard = state.discard.toMutableList()
        val deck = state.deck.toMutableList()
        var turn = state.turn
        var dir = state.dir
        var colour = state.colour

        if (move.index < 0) {
            // Draw one, then the turn passes unless that card was playable.
            if (deck.isEmpty()) {
                // A real deck never runs dry: everything under the top card goes back in,
                // shuffled by the move count so every phone does exactly the same thing.
                // Without this a long match simply stopped, with nothing to draw and no card
                // to play.
                if (discard.size < 2) return state
                val top = discard.removeAt(discard.size - 1)
                val recycled = ArrayList(discard)
                discard.clear()
                discard.add(top)
                deck.addAll(recycled.shuffled(Random(state.moves * 31 + 7)))
                if (deck.isEmpty()) return state
            }
            val c = deck.removeAt(0)
            hand.add(c)
            val nextHands = state.hands.toMutableList().also { it[move.seat] = hand }
            val after = State(nextHands, discard, deck, turn, dir, colour, state.winner, state.moves + 1)
            if (!playable(c, after)) turn = nextSeat(turn, dir, nextHands.size)
            return State(nextHands, discard, deck, turn, dir, colour, state.winner, state.moves + 1)
        }

        if (move.index !in hand.indices) return state
        val card = hand[move.index]
        if (!playable(card, state)) return state

        hand.removeAt(move.index)
        discard.add(card)
        colour = if (card.isWild()) {
            val picked = COLOURS.firstOrNull { it.name == move.colour } ?: COLOURS.random(Random(state.moves))
            picked
        } else card.colour

        val nextHands = state.hands.toMutableList().also { it[move.seat] = hand }
        val won = hand.isEmpty()
        var extraDraw = 0
        when (card.face) {
            SKIP -> turn = nextSeat(turn, dir, nextHands.size)
            REVERSE -> {
                dir = -dir
                if (nextHands.size == 2) turn = nextSeat(turn, dir, nextHands.size)
            }
            DRAW_TWO -> extraDraw = 2
            WILD_FOUR -> extraDraw = 4
        }
        turn = nextSeat(turn, dir, nextHands.size)
        if (extraDraw > 0 && nextHands.size > 1) {
            val victim = turn
            val vHand = nextHands[victim].toMutableList()
            repeat(extraDraw) { if (deck.isNotEmpty()) vHand.add(deck.removeAt(0)) }
            nextHands[victim] = vHand
            turn = nextSeat(turn, dir, nextHands.size)
        }
        return State(
            nextHands, discard, deck, if (won) turn else turn, dir, colour,
            if (won) move.seat else -1, state.moves + 1
        )
    }

    private fun nextSeat(seat: Int, dir: Int, players: Int): Int {
        if (players <= 0) return 0
        return Math.floorMod(seat + dir, players)
    }

    fun merge(perSeat: List<List<Move>>): List<Move> =
        perSeat.flatten().sortedBy { it.at }.distinctBy { it.at }

    fun replay(players: Int, seed: Int, log: List<Move>): State =
        log.fold(fresh(players, seed)) { acc, mv -> apply(acc, mv) }

    fun encode(log: List<Move>): String =
        log.joinToString(",") { "${it.at}:${it.index}:${it.colour}" }

    fun decode(raw: String?, seat: Int): List<Move> =
        (raw ?: "").split(",").mapNotNull { part ->
            val bits = part.trim().split(":")
            val at = bits.getOrNull(0)?.toIntOrNull()
            val index = bits.getOrNull(1)?.toIntOrNull()
            if (at == null || index == null) null else Move(seat, index, at, bits.getOrNull(2) ?: "")
        }

    /** Colour of a card as the UI shows it. */
    fun uiColour(c: Colour): Long = when (c) {
        Colour.Red -> 0xFFFF5C6C
        Colour.Yellow -> 0xFFFFC24B
        Colour.Green -> 0xFF3BD9A0
        Colour.Blue -> 0xFF3BA9FF
        Colour.Wild -> 0xFF873BFF
    }
}

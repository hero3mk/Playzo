package com.hero3mk.playzo.games.basra

import kotlin.random.Random

/**
 * Basra (باصرة): the Egyptian fishing game, two to four players, one 52 card deck.
 *
 * The whole match is a seed plus a log of moves, so every phone rebuilds the same hands,
 * the same ground and the same score without any of them being the authority.
 *
 * The rules implemented here, all of them shown to the player in the game's rules screen:
 *  - Four cards each, four face up on the ground. The first ground never starts with a jack
 *    or the seven of diamonds: that card goes back into the deck and another is drawn.
 *  - A number card (ace counts one) takes every ground card of its own rank and every group
 *    of ground number cards whose total equals its value, all in the same play. Pictures
 *    never enter a total.
 *  - The queen takes queens, the king takes kings, and nothing else.
 *  - The jack takes the whole ground, but a jack capture is never a basra. A jack taken by a
 *    jack that was alone on the ground is a double basra, twenty points.
 *  - The komi, the seven of diamonds, takes the whole ground too, and counts as a basra only
 *    when the ground is number cards totalling ten or less. On the ground it is just a seven.
 *  - Clearing the ground with a number card, a queen or a king is a basra, ten points.
 *  - A card played on an empty ground stays there, even a jack or the komi.
 *  - When the deck runs out and the hands are empty the ground goes to whoever captured last,
 *    and that is never a basra. A hand is worth thirty for the most cards, one for each jack
 *    and each ace, two for the two of clubs, three for the ten of diamonds, and ten a basra.
 *  - First to 121 wins the match.
 */
object BasraLogic {

    const val SPADES = 0
    const val HEARTS = 1
    const val CLUBS = 2
    const val DIAMONDS = 3

    const val JACK = 11
    const val QUEEN = 12
    const val KING = 13

    /** The match target. */
    const val TARGET = 121

    /** One card. rank 1 is the ace, 11 the jack, 12 the queen, 13 the king. */
    data class Card(val rank: Int, val suit: Int) {
        val isJack: Boolean get() = rank == JACK
        val isQueen: Boolean get() = rank == QUEEN
        val isKing: Boolean get() = rank == KING
        val isPicture: Boolean get() = rank >= JACK
        val isNumber: Boolean get() = rank in 1..10
        /** The komi: the seven of diamonds sweeps the ground like a jack when it is played. */
        val isKomi: Boolean get() = rank == 7 && suit == DIAMONDS
        fun label(): String = when (rank) {
            1 -> "A"
            JACK -> "J"
            QUEEN -> "Q"
            KING -> "K"
            else -> "$rank"
        }
        fun suitGlyph(): String = when (suit) {
            SPADES -> "♠"
            HEARTS -> "♥"
            CLUBS -> "♣"
            else -> "♦"
        }
    }

    /** A full deck, shuffled from [seed]. Every phone shuffles it the same way. */
    fun deck(seed: Int): List<Card> {
        val cards = ArrayList<Card>(52)
        for (s in 0..3) for (r in 1..13) cards.add(Card(r, s))
        val rnd = Random(seed)
        for (i in cards.indices.reversed()) {
            val j = rnd.nextInt(i + 1)
            val t = cards[i]
            cards[i] = cards[j]
            cards[j] = t
        }
        return cards
    }

    /** One play. The seat is known from whose log it came, so it is not encoded. */
    data class Move(val seat: Int, val rank: Int, val suit: Int, val at: Int)

    /** What the last play did, so the board can say it in the player's own language. */
    data class Last(val seat: Int, val card: Card, val taken: Int, val basra: Int, val handEnded: Boolean)

    data class State(
        val players: Int,
        val seed: Int,
        val handNo: Int,
        val ground: List<Card>,
        val hands: List<List<Card>>,
        val deck: List<Card>,
        val turn: Int,
        val captured: List<List<Card>>,
        val basras: List<Int>,
        val doubles: List<Int>,
        val totals: List<Int>,
        val handPoints: List<Int>,
        val carry: Int,
        val lastTaker: Int,
        val last: Last?,
        val moves: Int,
        val winner: Int
    ) {
        fun hand(seat: Int): List<Card> = hands.getOrElse(seat) { emptyList() }
        fun pile(seat: Int): Int = captured.getOrElse(seat) { emptyList() }.size
        fun over(): Boolean = winner >= 0
    }

    private class Deal(
        val ground: List<Card>,
        val hands: List<List<Card>>,
        val deck: List<Card>,
        val turn: Int
    )

    private fun deal(players: Int, seed: Int, handNo: Int): Deal {
        val rest = deck(seed + handNo * 7919).toMutableList()
        val ground = ArrayList<Card>(4)
        // The first ground never starts with a sweeper: a jack or the komi goes back into the
        // deck and another card is drawn in its place.
        var guard = 0
        while (ground.size < 4 && rest.isNotEmpty() && guard < 200) {
            val c = rest.removeAt(0)
            if (c.isJack || c.isKomi) rest.add(c) else ground.add(c)
            guard++
        }
        val hands = ArrayList<List<Card>>()
        repeat(players) {
            val h = ArrayList<Card>(4)
            repeat(4) { if (rest.isNotEmpty()) h.add(rest.removeAt(0)) }
            hands.add(h)
        }
        // The dealer changes every hand and the player after the dealer starts.
        val dealer = Math.floorMod(handNo, players)
        return Deal(ground, hands, rest, Math.floorMod(dealer + 1, players))
    }

    fun fresh(players: Int, seed: Int): State {
        val n = players.coerceIn(2, 4)
        val d = deal(n, seed, 0)
        return State(
            players = n,
            seed = seed,
            handNo = 0,
            ground = d.ground,
            hands = d.hands,
            deck = d.deck,
            turn = d.turn,
            captured = List(n) { emptyList() },
            basras = List(n) { 0 },
            doubles = List(n) { 0 },
            totals = List(n) { 0 },
            handPoints = List(n) { 0 },
            carry = 0,
            lastTaker = -1,
            last = null,
            moves = 0,
            winner = -1
        )
    }

    /**
     * Everything [card] takes from [ground], played by a hand. A card that takes nothing comes
     * back empty and then stays on the ground.
     */
    fun takenBy(card: Card, ground: List<Card>): List<Card> {
        if (ground.isEmpty()) return emptyList()
        if (card.isJack) return ground
        if (card.isKomi) return ground
        if (card.isPicture) return ground.filter { it.rank == card.rank }
        val same = ground.filter { it.rank == card.rank }
        // Pictures never enter a total, and neither does the card's own rank, which is already
        // taken by matching.
        val numbers = ground.filter { it.isNumber && it.rank != card.rank }
        return same + bestGroups(numbers, card.rank)
    }

    /** How many cards [card] would take right now, for the hint on the card. */
    fun preview(state: State, card: Card): Int = takenBy(card, state.ground).size

    /**
     * Every group of number cards that adds up to [value], taken together. Groups are formed
     * smallest card first, so the play takes as many groups as the ground allows, which is how
     * the game is played at a table: all the possible groups go in one sweep.
     */
    fun bestGroups(numbers: List<Card>, value: Int): List<Card> {
        if (numbers.isEmpty() || value <= 0) return emptyList()
        val pool = numbers.sortedBy { it.rank }.toMutableList()
        val out = ArrayList<Card>()
        var guard = 0
        while (guard < 20) {
            val group = bestSubset(pool, value) ?: break
            out.addAll(group)
            group.forEach { pool.remove(it) }
            guard++
        }
        return out
    }

    /** The subset of [pool] adding up to [value] with the most cards, or null if there is none. */
    private fun bestSubset(pool: List<Card>, value: Int): List<Card>? {
        var best: List<Card>? = null
        val n = pool.size
        val acc = ArrayList<Card>()
        fun walk(from: Int, sum: Int) {
            if (sum == value) {
                if (best == null || acc.size > best!!.size) best = acc.toList()
                return
            }
            if (from >= n || sum > value) return
            var k = from
            while (k < n && sum + pool[k].rank <= value) {
                acc.add(pool[k])
                walk(k + 1, sum + pool[k].rank)
                acc.removeAt(acc.size - 1)
                k++
            }
        }
        walk(0, 0)
        return best
    }

    /**
     * Apply one move. A move from the wrong seat, or a card that is not in that hand, is
     * ignored and the state comes back unchanged, so a tampered log cannot corrupt a board.
     */
    fun apply(state: State, move: Move): State {
        if (state.over()) return state
        if (move.seat !in 0 until state.players) return state
        if (move.seat != state.turn) return state
        val hand = state.hand(move.seat).toMutableList()
        val index = hand.indexOfFirst { it.rank == move.rank && it.suit == move.suit }
        if (index < 0) return state
        val card = hand.removeAt(index)

        val taken = takenBy(card, state.ground)
        val ground = state.ground.toMutableList()
        val captured = state.captured.map { it.toMutableList() }.toMutableList()
        val basras = state.basras.toMutableList()
        val doubles = state.doubles.toMutableList()
        if (taken.isEmpty()) {
            ground.add(card)
        } else {
            taken.forEach { ground.remove(it) }
            captured[move.seat].addAll(taken)
            captured[move.seat].add(card)
        }

        // A basra is clearing the ground. The jack never is, except on a lone jack. The komi
        // only when the ground was number cards totalling ten or less.
        var points = 0
        if (taken.isNotEmpty() && taken.size == state.ground.size) {
            when {
                card.isJack -> if (state.ground.size == 1 && state.ground[0].isJack) {
                    doubles[move.seat] = doubles[move.seat] + 1
                    points = 20
                }
                card.isKomi -> {
                    val allNumbers = state.ground.all { it.isNumber }
                    if (allNumbers && state.ground.sumOf { it.rank } <= 10) {
                        basras[move.seat] = basras[move.seat] + 1
                        points = 10
                    }
                }
                else -> {
                    basras[move.seat] = basras[move.seat] + 1
                    points = 10
                }
            }
        }

        val hands = state.hands.toMutableList().also { it[move.seat] = hand }
        val deck = state.deck.toMutableList()
        val lastTaker = if (taken.isNotEmpty()) move.seat else state.lastTaker
        var turn = Math.floorMod(move.seat + 1, state.players)

        // Hands empty: deal the next four each. Nothing is added to the ground.
        if (hands.all { it.isEmpty() } && deck.isNotEmpty()) {
            repeat(state.players) { s ->
                val h = hands[s].toMutableList()
                repeat(4) { if (deck.isNotEmpty()) h.add(deck.removeAt(0)) }
                hands[s] = h
            }
        }

        val after = state.copy(
            ground = ground,
            hands = hands,
            deck = deck,
            turn = turn,
            captured = captured,
            basras = basras,
            doubles = doubles,
            lastTaker = lastTaker,
            last = Last(move.seat, card, taken.size, points, false),
            moves = state.moves + 1
        )

        // The deck is empty and every hand is empty: the hand is over.
        if (after.hands.all { it.isEmpty() } && after.deck.isEmpty()) return endHand(after)
        return after
    }

    private fun endHand(state: State): State {
        val n = state.players
        val captured = state.captured.map { it.toMutableList() }.toMutableList()
        val ground = state.ground.toMutableList()
        // Whatever is left on the ground goes to the last player who captured, and it is never
        // a basra.
        if (ground.isNotEmpty() && state.lastTaker in 0 until n) {
            captured[state.lastTaker].addAll(ground)
            ground.clear()
        }

        val points = List(n) { s -> captured[s].sumOf { pointValue(it) } }
        val sizes = List(n) { s -> captured[s].size }
        val top = sizes.maxOrNull() ?: 0
        val leaders = (0 until n).filter { sizes[it] == top && top > 0 }
        val mostCards = if (leaders.size == 1) 30 + state.carry else 0
        val carry = if (leaders.size == 1) 0 else state.carry + 30
        val handPoints = List(n) { s ->
            points[s] +
                state.basras[s] * 10 +
                state.doubles[s] * 20 +
                (if (leaders.size == 1 && leaders[0] == s) mostCards else 0)
        }
        val totals = List(n) { state.totals[it] + handPoints[it] }

        val reached = (0 until n).filter { totals[it] >= TARGET }
        var winner = -1
        if (reached.isNotEmpty()) {
            val best = reached.maxOf { totals[it] }
            val top2 = reached.filter { totals[it] == best }
            // Two players over the target with the same total play another hand.
            if (top2.size == 1) winner = top2[0]
        }

        val scored = state.copy(
            ground = emptyList(),
            captured = captured,
            handPoints = handPoints,
            totals = totals,
            carry = carry,
            winner = winner,
            last = state.last?.copy(handEnded = true)
        )
        if (winner >= 0) return scored

        // Next hand: the same deck rules, the next dealer, a fresh ground.
        val nextNo = state.handNo + 1
        val d = deal(n, state.seed, nextNo)
        return scored.copy(
            handNo = nextNo,
            ground = d.ground,
            hands = d.hands,
            deck = d.deck,
            turn = d.turn,
            captured = List(n) { emptyList() },
            basras = List(n) { 0 },
            doubles = List(n) { 0 },
            lastTaker = -1,
            last = scored.last
        )
    }

    /** One for a jack, one for an ace, two for the two of clubs, three for the ten of diamonds. */
    fun pointValue(card: Card): Int = when {
        card.isJack -> 1
        card.rank == 1 -> 1
        card.rank == 2 && card.suit == CLUBS -> 2
        card.rank == 10 && card.suit == DIAMONDS -> 3
        else -> 0
    }

    fun merge(perSeat: List<List<Move>>): List<Move> =
        perSeat.flatten().sortedBy { it.at }.distinctBy { it.at }

    fun replay(players: Int, seed: Int, log: List<Move>): State =
        log.fold(fresh(players, seed)) { acc, mv -> apply(acc, mv) }

    fun encode(log: List<Move>): String =
        log.joinToString(",") { "${it.at}:${it.rank}:${it.suit}" }

    fun decode(raw: String?, seat: Int): List<Move> =
        (raw ?: "").split(",").mapNotNull { part ->
            val bits = part.trim().split(":")
            val at = bits.getOrNull(0)?.toIntOrNull()
            val rank = bits.getOrNull(1)?.toIntOrNull()
            val suit = bits.getOrNull(2)?.toIntOrNull()
            if (at == null || rank == null || suit == null) null else Move(seat, rank, suit, at)
        }
}

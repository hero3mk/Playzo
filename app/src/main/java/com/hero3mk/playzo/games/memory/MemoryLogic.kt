package com.hero3mk.playzo.games.memory

import kotlin.random.Random

/**
 * Memory match: sixteen cards, eight pairs. The board is derived from a seed and the
 * move log each player keeps in their own seat, so every phone agrees without anyone
 * writing to a shared board.
 */
object MemoryLogic {

    const val CARDS = 16
    val FACES = listOf("🍕", "🚀", "🌙", "🎧", "🐳", "🔥", "🌵", "⚡")

    fun deck(seed: Int): List<String> {
        val cards = ArrayList<String>(CARDS)
        FACES.forEach { f -> cards.add(f); cards.add(f) }
        val r = Random(seed)
        for (i in cards.indices.reversed()) {
            val j = r.nextInt(i + 1)
            val t = cards[i]; cards[i] = cards[j]; cards[j] = t
        }
        return cards
    }

    fun parse(raw: String?): List<Int> =
        (raw ?: "").split(',')
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 0 until CARDS }

    data class Move(val seat: Int, val card: Int)

    /**
     * Interleave each seat's own log into the one global order of play. A turn is two flips,
     * so a seat plays both of its cards before the turn passes on.
     */
    fun moves(perSeat: List<List<Int>>): List<Move> {
        val out = ArrayList<Move>()
        val turns = perSeat.maxOfOrNull { (it.size + 1) / 2 } ?: 0
        for (n in 0 until turns) {
            perSeat.forEachIndexed { seat, mine ->
                for (k in 2 * n until minOf(2 * n + 2, mine.size)) out.add(Move(seat, mine[k]))
            }
        }
        return out
    }

    data class State(
        val matched: Set<Int>,
        val faceUp: Int,
        val scores: Map<Int, Int>,
        val moves: Int
    ) {
        val done: Boolean get() = matched.size == CARDS
        fun score(seat: Int): Int = scores[seat] ?: 0
    }

    fun state(deck: List<String>, perSeat: List<List<Int>>): State {
        val seq = moves(perSeat)
        val matched = LinkedHashSet<Int>()
        val scores = HashMap<Int, Int>()
        var i = 0
        while (i + 1 < seq.size) {
            val a = seq[i]
            val b = seq[i + 1]
            val usable = a.card != b.card && a.card !in matched && b.card !in matched
            if (usable && deck[a.card] == deck[b.card]) {
                matched.add(a.card)
                matched.add(b.card)
                scores[a.seat] = (scores[a.seat] ?: 0) + 1
            }
            i += 2
        }
        var faceUp = -1
        if (seq.size % 2 == 1) {
            val last = seq.last()
            if (last.card !in matched) faceUp = last.card
        }
        return State(matched, faceUp, scores, seq.size)
    }

    /** Whose turn it is, or -1 when the board is finished. */
    fun turn(state: State, players: Int): Int =
        if (players <= 0 || state.done) -1 else (state.moves / 2) % players

    fun winner(state: State, players: Int): Int {
        if (!state.done) return -2
        val best = (0 until players).maxOfOrNull { state.score(it) } ?: 0
        val top = (0 until players).filter { state.score(it) == best }
        return if (top.size == 1) top.first() else -1
    }

    /** The phone's move: take a pair it has seen, otherwise turn something new over. */
    fun aiPick(unknown: List<Int>, seen: Map<Int, String>): Int {
        val known = unknown.filter { seen[it] != null }.groupBy { seen[it] }
        known.values.firstOrNull { it.size >= 2 }?.let { return it.first() }
        return unknown.randomOrNull() ?: -1
    }
}

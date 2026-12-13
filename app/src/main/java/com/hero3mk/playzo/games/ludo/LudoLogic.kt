package com.hero3mk.playzo.games.ludo

/**
 * Rules and board geometry for Ludo. Pure Kotlin so the rules can be unit tested.
 *
 * Position of one token:
 *   BASE (-1)          still in its yard
 *   0..50              on the shared 52-cell track, counting from the colour's own start
 *   51..56             in the colour's six-cell home column
 *   HOME (57)          finished
 */
object LudoLogic {

    const val TRACK = 52
    const val BASE = -1
    const val HOME = 57
    const val TOKENS = 4
    const val COLOURS = 4

    /** Track index each colour starts from. */
    val STARTS = listOf(0, 13, 26, 39)

    /** The eight squares nobody can be captured on. */
    val SAFE = setOf(0, 8, 13, 21, 26, 34, 39, 47)

    /** The 52 track cells as (x, y) on a 15x15 board, clockwise. */
    val TRACK_CELLS: List<Pair<Int, Int>> = listOf(
        1 to 6, 2 to 6, 3 to 6, 4 to 6, 5 to 6,
        6 to 5, 6 to 4, 6 to 3, 6 to 2, 6 to 1, 6 to 0,
        7 to 0,
        8 to 0, 8 to 1, 8 to 2, 8 to 3, 8 to 4, 8 to 5,
        9 to 6, 10 to 6, 11 to 6, 12 to 6, 13 to 6, 14 to 6,
        14 to 7,
        14 to 8, 13 to 8, 12 to 8, 11 to 8, 10 to 8, 9 to 8,
        8 to 9, 8 to 10, 8 to 11, 8 to 12, 8 to 13, 8 to 14,
        7 to 14,
        6 to 14, 6 to 13, 6 to 12, 6 to 11, 6 to 10, 6 to 9,
        5 to 8, 4 to 8, 3 to 8, 2 to 8, 1 to 8, 0 to 8,
        0 to 7,
        0 to 6
    )

    /** Six home-column cells per colour, outermost first. */
    val HOME_COLUMNS: List<List<Pair<Int, Int>>> = listOf(
        listOf(1 to 7, 2 to 7, 3 to 7, 4 to 7, 5 to 7, 6 to 7),
        listOf(7 to 1, 7 to 2, 7 to 3, 7 to 4, 7 to 5, 7 to 6),
        listOf(13 to 7, 12 to 7, 11 to 7, 10 to 7, 9 to 7, 8 to 7),
        listOf(7 to 13, 7 to 12, 7 to 11, 7 to 10, 7 to 9, 7 to 8)
    )

    /** The four yard squares, one 6x6 block per colour. */
    fun yardCells(colour: Int): List<Pair<Int, Int>> {
        val ox = if (colour == 0 || colour == 3) 0 else 9
        val oy = if (colour == 0 || colour == 1) 0 else 9
        return listOf(
            (ox + 1) to (oy + 1), (ox + 4) to (oy + 1),
            (ox + 1) to (oy + 4), (ox + 4) to (oy + 4)
        )
    }

    fun absolute(colour: Int, pos: Int): Int? =
        if (pos in 0..50) (STARTS[colour] + pos) % TRACK else null

    fun cellFor(colour: Int, pos: Int, tokenIndex: Int): Pair<Int, Int>? = when {
        pos == BASE -> yardCells(colour).getOrNull(tokenIndex)
        pos in 0..50 -> TRACK_CELLS[(STARTS[colour] + pos) % TRACK]
        pos in 51..56 -> HOME_COLUMNS[colour].getOrNull(pos - 51)
        else -> null
    }

    /** Token indexes the current player may move with this roll. */
    fun legal(tokens: List<Int>, roll: Int): List<Int> =
        tokens.indices.filter { i ->
            val p = tokens[i]
            when {
                p == HOME -> false
                p == BASE -> roll == 6
                else -> p + roll <= HOME
            }
        }

    fun move(tokens: List<Int>, index: Int, roll: Int): List<Int> {
        val out = tokens.toMutableList()
        out[index] = if (tokens[index] == BASE) 0 else tokens[index] + roll
        return out
    }

    /**
     * Opponent tokens sent back to their yard by a token of [colour] landing on [pos].
     * Safe squares and home columns never capture.
     */
    fun captured(
        colour: Int,
        pos: Int,
        all: Map<Int, List<Int>>
    ): List<Pair<Int, Int>> {
        val abs = absolute(colour, pos) ?: return emptyList()
        if (abs in SAFE) return emptyList()
        val hits = ArrayList<Pair<Int, Int>>()
        for ((other, tokens) in all) {
            if (other == colour) continue
            tokens.forEachIndexed { i, p ->
                if (absolute(other, p) == abs) hits.add(other to i)
            }
        }
        return hits
    }

    fun hasWon(tokens: List<Int>): Boolean = tokens.all { it == HOME }

    /** Next colour in play order that still has a token to move. */
    fun nextColour(current: Int, all: Map<Int, List<Int>>): Int {
        var c = current
        repeat(COLOURS) {
            c = (c + 1) % COLOURS
            val tokens = all[c]
            if (tokens != null && !hasWon(tokens)) return c
        }
        return current
    }

    // ---- a match as a log of moves, so every phone rebuilds the same board ----

    /** One turn: which seat rolled, what it rolled, which token moved, and when. */
    data class Move(val seat: Int, val roll: Int, val token: Int, val at: Int)

    data class State(
        val tokens: List<List<Int>>,
        val turn: Int,
        val winner: Int,
        val lastRoll: Int,
        val moves: Int
    )

    fun fresh(players: Int): State =
        State(List(players.coerceAtLeast(1)) { List(TOKENS) { BASE } }, 0, -1, 0, 0)

    /** Each seat keeps its own log; the play order is carried on every move. */
    fun merge(perSeat: List<List<Move>>): List<Move> =
        perSeat.flatten().sortedBy { it.at }.distinctBy { it.at }

    /**
     * Rebuild the board by replaying the log. A move that breaks the rules is skipped, so a
     * tampered log cannot produce an illegal board on anyone else's phone.
     */
    fun replay(players: Int, log: List<Move>): State {
        if (players <= 0) return fresh(1)
        var tokens = List(players) { List(TOKENS) { BASE } }
        var turn = 0
        var winner = -1
        var lastRoll = 0
        var count = 0
        log.forEach { mv ->
            if (winner >= 0) return@forEach
            if (mv.seat != turn) return@forEach
            if (mv.roll !in 1..6) return@forEach
            val mine = tokens[turn]
            if (mv.token !in legal(mine, mv.roll)) return@forEach
            val moved = move(mine, mv.token, mv.roll)
            val all = tokens.toMutableList()
            all[turn] = moved
            val map = all.withIndex().associate { it.index to it.value }
            val hits = captured(turn, moved[mv.token], map)
            hits.forEach { (other, idx) ->
                val row = all[other].toMutableList()
                row[idx] = BASE
                all[other] = row
            }
            tokens = all
            lastRoll = mv.roll
            count++
            if (hasWon(moved)) {
                winner = turn
            } else if (mv.roll != 6 && hits.isEmpty()) {
                turn = nextColour(turn, all.withIndex().associate { it.index to it.value })
            }
        }
        return State(tokens, turn, winner, lastRoll, count)
    }

    fun encode(log: List<Move>): String = log.joinToString(",") { "${it.at}:${it.roll}:${it.token}" }

    fun decode(raw: String?, seat: Int): List<Move> =
        (raw ?: "").split(",").mapNotNull { part ->
            val bits = part.trim().split(":")
            val at = bits.getOrNull(0)?.toIntOrNull()
            val roll = bits.getOrNull(1)?.toIntOrNull()
            val token = bits.getOrNull(2)?.toIntOrNull()
            if (at == null || roll == null || token == null) null else Move(seat, roll, token, at)
        }
}

package com.hero3mk.playzo.games.ludo

/**
 * Rules and board geometry for Ludo. Pure Kotlin so every rule can be unit tested.
 *
 * Position of one token, counted for the colour that owns it:
 *   BASE (-1)          still in its yard
 *   0..50              the track this colour walks, 0 being its own start cell and 50 the cell
 *                      beside its column, which is where it turns off
 *   51..55             its own five-cell home column
 *   56 (HOME)          the centre: finished
 *
 * The shared ring is 52 cells; every colour starts exactly 13 cells after the one before it. A
 * pawn of one colour walks 51 of them: from its start, all the way round, to the cell beside its
 * own column, and then turns in. The cell before its start belongs to the colour coming round
 * behind it, which is why the turn is at 50 and not one step later.
 */
object LudoLogic {

    const val TRACK = 52
    const val BASE = -1
    /** The first home-column position: the step after the cell beside the column. */
    const val COLUMN = 51

    const val HOME = 56
    const val TOKENS = 4
    const val COLOURS = 4

    /** The token value of a move that only passes the turn because nothing could move. */
    const val PASS = -1

    /** Track index each colour starts from, exactly 13 apart. */
    val STARTS = listOf(0, 13, 26, 39)

    /** The eight squares nobody can be captured on, including the four coloured starts. */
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

    /** Exactly five home-column cells per colour, on the inner edge of its arm. */
    val HOME_COLUMNS: List<List<Pair<Int, Int>>> = listOf(
        listOf(1 to 7, 2 to 7, 3 to 7, 4 to 7, 5 to 7),
        listOf(7 to 1, 7 to 2, 7 to 3, 7 to 4, 7 to 5),
        listOf(13 to 7, 12 to 7, 11 to 7, 10 to 7, 9 to 7),
        listOf(7 to 13, 7 to 12, 7 to 11, 7 to 10, 7 to 9)
    )

    /** Where a finished token sits: the centre cell facing its own arm. */
    val HOME_CELLS: List<Pair<Int, Int>> = listOf(6 to 7, 7 to 6, 8 to 7, 7 to 8)

    /** The four yard sockets, one centred 2x2 block per colour. */
    fun yardCells(colour: Int): List<Pair<Int, Int>> {
        // Corners run clockwise in seat order: 0 top left, 1 top right, 2 bottom right,
        // 3 bottom left. Each seat's yard has to sit beside its own home column, which is why
        // seat 2 is on the right and seat 3 at the bottom.
        val ox = if (colour == 1 || colour == 2) 9 else 0
        val oy = if (colour == 2 || colour == 3) 9 else 0
        return listOf(
            (ox + 1) to (oy + 1), (ox + 4) to (oy + 1),
            (ox + 1) to (oy + 4), (ox + 4) to (oy + 4)
        )
    }

    /** The shared track index a token of [colour] at [pos] stands on, or null off the track. */
    fun absolute(colour: Int, pos: Int): Int? =
        if (pos in 0..50) Math.floorMod(STARTS[colour] + pos, TRACK) else null

    fun cellFor(colour: Int, pos: Int, tokenIndex: Int): Pair<Int, Int>? = when {
        pos == BASE -> yardCells(colour).getOrNull(tokenIndex)
        pos in 0..50 -> absolute(colour, pos)?.let { TRACK_CELLS[it] }
        pos in COLUMN..55 -> HOME_COLUMNS[colour].getOrNull(pos - COLUMN)
        pos == HOME -> HOME_CELLS.getOrNull(colour)
        else -> null
    }

    /**
     * Token indexes that may move with [roll], ignoring other players. Used for the simple
     * checks; the board uses [legalFor], which also knows about blocks.
     */
    fun legal(tokens: List<Int>, roll: Int): List<Int> =
        tokens.indices.filter { i ->
            val p = tokens[i]
            when {
                p == HOME -> false
                p == BASE -> roll == 6
                else -> p + roll <= HOME
            }
        }

    /**
     * How many tokens of other colours stand on the same track cell, which is what makes a
     * block: two or more of one colour stop everyone else passing or landing.
     */
    /**
     * The biggest number of pawns any single other colour has on [cell]. A block is two pawns
     * of the same colour, so one pawn of one colour plus one pawn of another is not a block:
     * counting them together used to wall off a cell that nobody was actually blocking.
     */
    private fun opponentsOn(cell: Int, seat: Int, all: Map<Int, List<Int>>): Int {
        var most = 0
        for ((other, tokens) in all) {
            if (other == seat) continue
            val n = tokens.count { p -> absolute(other, p) == cell }
            if (n > most) most = n
        }
        return most
    }

    /** True when a block of two or more opponents sits anywhere from the step after [from] to [to]. */
    fun blocked(seat: Int, from: Int, to: Int, all: Map<Int, List<Int>>): Boolean {
        if (from == BASE) return false
        val a = from + 1
        val b = minOf(to, 50)
        if (a > b) return false
        for (p in a..b) {
            val cell = absolute(seat, p) ?: continue
            if (opponentsOn(cell, seat, all) >= 2) return true
        }
        return false
    }

    /** Legal tokens for [seat] with [roll] on the real board, blocks included. */
    fun legalFor(seat: Int, roll: Int, all: Map<Int, List<Int>>): List<Int> {
        val tokens = all[seat] ?: return emptyList()
        return legal(tokens, roll).filter { i ->
            val from = tokens[i]
            val to = if (from == BASE) 0 else from + roll
            !blocked(seat, from, to, all)
        }
    }

    fun move(tokens: List<Int>, index: Int, roll: Int): List<Int> {
        val out = tokens.toMutableList()
        out[index] = if (tokens[index] == BASE) 0 else tokens[index] + roll
        return out
    }

    /**
     * Opponent tokens sent back to their yard by a token of [colour] landing on [pos].
     * Safe squares never capture, and a cell holding two or more of one colour is a block
     * that cannot be landed on at all, so it never captures either.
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
            val here = tokens.indices.filter { i -> absolute(other, tokens[i]) == abs }
            // Two of one colour on a cell is a block and cannot be landed on. One pawn of each
            // of two colours is not a block: both of them go home.
            if (here.size >= 2) return emptyList()
            here.forEach { i -> hits.add(other to i) }
        }
        return hits
    }

    fun hasWon(tokens: List<Int>): Boolean = tokens.all { it == HOME }

    // ---- turning the board so the player holding the phone sits at the bottom left ----

    /** Quarter turns clockwise for a seat: seat 0 starts top left, so it turns three. */
    fun rotFor(seat: Int): Int = if (seat < 0) 0 else Math.floorMod(3 - seat, 4)

    /** One cell or point, turned about the middle of the 15x15 grid. */
    fun turned(cell: Pair<Int, Int>, rot: Int): Pair<Int, Int> = when (rot) {
        1 -> (14 - cell.second) to cell.first
        2 -> (14 - cell.first) to (14 - cell.second)
        3 -> cell.second to (14 - cell.first)
        else -> cell
    }

    /**
     * Which colour owns a centre triangle once the board is turned. The triangle at the bottom
     * of the screen must belong to the player looking at it, or a red yard ends up holding
     * green pawns.
     */
    fun centreOwner(screenTriangle: Int, rot: Int): Int =
        Math.floorMod(screenTriangle + 1 - rot, 4)

    /** How many of a colour's tokens are home, which is how the losers are ranked. */
    fun homeCount(tokens: List<Int>): Int = tokens.count { it == HOME }

    /** Seats in finishing order: pawns home first, then how far the rest got. */
    fun ranking(tokens: List<List<Int>>): List<Int> =
        tokens.indices.sortedWith(
            compareByDescending<Int> { homeCount(tokens[it]) }
                .thenByDescending { seat -> tokens[seat].sumOf { p -> if (p == BASE) 0 else p } }
        )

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

    private fun advance(turn: Int, all: Map<Int, List<Int>>, skip: MutableSet<Int>): Int {
        var c = nextColour(turn, all)
        var guard = 0
        while (c in skip && guard < COLOURS * 2) {
            skip.remove(c)
            c = nextColour(c, all)
            guard++
        }
        return c
    }

    // ---- a match as a log of moves, so every phone rebuilds the same board ----

    /**
     * One turn: which seat rolled, what it rolled, which token moved, and when.
     * A [token] of [PASS] means the seat rolled and had nothing legal to move.
     */
    data class Move(val seat: Int, val roll: Int, val token: Int, val at: Long)

    data class State(
        val tokens: List<List<Int>>,
        val turn: Int,
        val winner: Int,
        val lastRoll: Int,
        val moves: Int,
        /** Consecutive sixes for the seat that is playing, for the three-six forfeit. */
        val sixes: Int = 0,
        /** Seats that lose their next turn because a token of theirs was captured. */
        val skip: Set<Int> = emptySet(),
        /**
         * Seats in the order they finished. The match does not end when the first player
         * brings all four home: that player takes a place and the rest play on, and the last
         * seat left takes the last place without having to finish. A finished match lists
         * every seat, so the recorded result has real places with no ties.
         */
        val places: List<Int> = emptyList()
    )

    /**
     * True when [roll] is the third six in a row for the seat to play. That roll is cancelled
     * whole: no pawn moves with it, the streak resets and the turn goes straight to the next
     * seat. It is a rule of the engine, not a hidden button, so a move sent with it is refused
     * the same way any other illegal entry is.
     */
    fun thirdSix(state: State, roll: Int): Boolean = roll == 6 && state.sixes >= 2

    /** True when every seat has a place, which is when the match is over. */
    fun over(state: State): Boolean = state.places.size >= state.tokens.size

    /**
     * The forced move plays itself. When exactly one pawn can legally move there is nothing to
     * choose, so the board moves it with no tap; when there is a real choice it stays silent and
     * waits for the player. It hands a move out once per roll, so a recomposition or a slow write
     * cannot play the same roll twice.
     */
    class AutoPlay {
        private var played = ""

        /** The single pawn to move for [roll], or null when there is a choice or nothing moves. */
        fun due(state: State, roll: Int, all: Map<Int, List<Int>>): Int? {
            if (roll !in 1..6) return null
            val legal = legalFor(state.turn, roll, all)
            if (legal.size != 1) return null
            val key = state.turn.toString() + ":" + roll + ":" + state.moves
            if (key == played) return null
            played = key
            return legal[0]
        }
    }

    fun fresh(players: Int): State =
        State(List(players.coerceAtLeast(1)) { List(TOKENS) { BASE } }, 0, -1, 0, 0)

    /** Each seat keeps its own log; the play order is carried on every move. */
    fun merge(perSeat: List<List<Move>>): List<Move> =
        // Two seats can write the same millisecond. Dropping one of them lost a real move, so
        // only an exact duplicate of the same seat at the same stamp is removed.
        perSeat.flatten()
            .sortedWith(compareBy({ it.at }, { it.seat }))
            .distinctBy { it.seat to it.at }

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
        var sixes = 0
        val skip = LinkedHashSet<Int>()
        val places = ArrayList<Int>()

        fun board(): Map<Int, List<Int>> = tokens.withIndex().associate { it.index to it.value }

        log.forEach { mv ->
            if (places.size >= players) return@forEach
            if (mv.seat != turn) return@forEach
            if (mv.roll !in 1..6) return@forEach
            val mine = tokens[turn]

            // A third consecutive six is cancelled before it touches the board: nothing moves,
            // the streak ends and the turn passes. This sits before the pass check and before
            // legality, so it holds for a pass and for a client that sends a real pawn with it.
            if (mv.roll == 6 && sixes >= 2) {
                sixes = 0
                lastRoll = mv.roll
                count++
                turn = advance(turn, board(), skip)
                return@forEach
            }

            if (mv.token == PASS) {
                // A pass is only honest when nothing could move. A seat that passes with a
                // legal move in hand is trying to skip its own turn, so the entry is dropped.
                if (legalFor(turn, mv.roll, board()).isNotEmpty()) return@forEach
                // Nothing could move. A six still counts toward the three-six rule, which is
                // handled above, so the streak here can only reach two.
                sixes = if (mv.roll == 6) sixes + 1 else 0
                lastRoll = mv.roll
                count++
                turn = advance(turn, board(), skip)
                return@forEach
            }

            if (mv.token !in legalFor(turn, mv.roll, board())) return@forEach
            val moved = move(mine, mv.token, mv.roll)
            val all = tokens.toMutableList()
            all[turn] = moved
            val map = all.withIndex().associate { it.index to it.value }
            val hits = captured(turn, moved[mv.token], map)
            hits.forEach { (other, idx) ->
                val row = all[other].toMutableList()
                row[idx] = BASE
                all[other] = row
                skip.add(other)
            }
            tokens = all
            lastRoll = mv.roll
            count++
            sixes = if (mv.roll == 6) sixes + 1 else 0
            when {
                hasWon(moved) -> {
                    places.add(turn)
                    winner = places.first()
                    // One seat left unfinished is decided: it takes the last place without
                    // playing on. That is what ends a two player match at the first finish.
                    if (players - places.size == 1) {
                        (0 until players).firstOrNull { it !in places }?.let { places.add(it) }
                    }
                    turn = if (places.size < players) {
                        advance(turn, tokens.withIndex().associate { it.index to it.value }, skip)
                    } else {
                        places.last()
                    }
                }
                mv.roll == 6 || hits.isNotEmpty() -> Unit // another roll for the same seat
                else -> turn = advance(turn, tokens.withIndex().associate { it.index to it.value }, skip)
            }
        }
        return State(tokens, turn, winner, lastRoll, count, sixes, skip.toSet(), places.toList())
    }

    fun encode(log: List<Move>): String = log.joinToString(",") { "${it.at}:${it.roll}:${it.token}" }

    fun decode(raw: String?, seat: Int): List<Move> =
        (raw ?: "").split(",").mapNotNull { part ->
            val bits = part.trim().split(":")
            val at = bits.getOrNull(0)?.toLongOrNull()
            val roll = bits.getOrNull(1)?.toIntOrNull()
            val token = bits.getOrNull(2)?.toIntOrNull()
            if (at == null || roll == null || token == null) null else Move(seat, roll, token, at)
        }

    /** Finishing place of [seat] on this board: 1 for the best seat, by pawns home then progress. */
    fun place(state: State, seat: Int): Int {
        if (seat !in state.tokens.indices) return 0
        val at = state.places.indexOf(seat)
        if (at >= 0) return at + 1
        // Still playing: behind everyone already placed, best board first among the rest.
        val left = state.tokens.indices.filter { it !in state.places }
            .sortedWith(
                compareByDescending<Int> { homeCount(state.tokens[it]) }
                    .thenByDescending { s -> state.tokens[s].sumOf { p -> if (p == BASE) 0 else p } }
            )
        val i = left.indexOf(seat)
        return if (i < 0) state.places.size + 1 else state.places.size + 1 + i
    }

    /**
     * What a finished Ludo match is worth to [seat]: one point per pawn home, and one more for
     * finishing first. The other games score from the room's marks, which Ludo never writes, so
     * without this a Ludo result would record zero for everyone and a win for everyone.
     */
    fun points(state: State, seat: Int): Int {
        val home = state.tokens.getOrNull(seat)?.let { homeCount(it) } ?: 0
        return home + if (place(state, seat) == 1) 1 else 0
    }

    /**
     * The die the room is holding, live only for the seat that is to play and only for the move
     * index it was rolled on. The value comes from the room's own node rather than from the
     * rolling player's seat, so a roll cannot be rewritten under the board, and a stale value
     * left behind by a dropped phone can never move a pawn on somebody else's turn.
     */
    fun dieValue(state: State, seat: Int, value: Int, at: Int): Int =
        if (seat == state.turn && at == state.moves && value in 1..6) value else 0

    /**
     * True when a roll may be written for the move at [at].
     *
     * One die per move, and only forward: the room keeps the die of the move being played, so a
     * write is allowed only when there is no die yet or the stored one belongs to an earlier
     * move. That is what stops a re-roll, which is the one thing a client could otherwise steer:
     * without it a phone could roll, read the face, throw the die away and roll again until it
     * liked the number. The rules enforce the same thing on the server side, so the check here
     * is a fast local refusal, not the only guard.
     */
    fun dieWritable(curMove: Int, curValue: Int, at: Int): Boolean =
        curValue !in 1..6 || curMove < at
}

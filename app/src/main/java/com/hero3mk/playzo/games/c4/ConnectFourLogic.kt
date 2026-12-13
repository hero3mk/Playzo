package com.hero3mk.playzo.games.c4

/** Connect Four: drop into a column, four in a row wins. Pure logic, unit tested. */
object ConnectFourLogic {

    const val COLS = 7
    const val ROWS = 6
    const val EMPTY = 0

    /** Row 0 is the bottom. */
    fun empty(): Array<IntArray> = Array(ROWS) { IntArray(COLS) { EMPTY } }

    fun sequence(first: List<Int>, second: List<Int>): List<Int> {
        val out = ArrayList<Int>(first.size + second.size)
        val n = maxOf(first.size, second.size)
        for (i in 0 until n) {
            if (i < first.size) out.add(first[i])
            if (i < second.size) out.add(second[i])
        }
        return out
    }

    fun board(seq: List<Int>): Array<IntArray> {
        val b = empty()
        seq.forEachIndexed { i, col ->
            if (col in 0 until COLS) drop(b, col, if (i % 2 == 0) 1 else 2)
        }
        return b
    }

    fun drop(b: Array<IntArray>, col: Int, player: Int): Boolean {
        if (col !in 0 until COLS) return false
        for (r in 0 until ROWS) {
            if (b[r][col] == EMPTY) {
                b[r][col] = player
                return true
            }
        }
        return false
    }

    fun canPlay(b: Array<IntArray>, col: Int): Boolean =
        col in 0 until COLS && b[ROWS - 1][col] == EMPTY

    fun winner(b: Array<IntArray>): Int {
        for (r in 0 until ROWS) for (c in 0 until COLS) {
            val v = b[r][c]
            if (v == EMPTY) continue
            if (c + 3 < COLS && v == b[r][c + 1] && v == b[r][c + 2] && v == b[r][c + 3]) return v
            if (r + 3 < ROWS && v == b[r + 1][c] && v == b[r + 2][c] && v == b[r + 3][c]) return v
            if (r + 3 < ROWS && c + 3 < COLS && v == b[r + 1][c + 1] && v == b[r + 2][c + 2] && v == b[r + 3][c + 3]) return v
            if (r + 3 < ROWS && c - 3 >= 0 && v == b[r + 1][c - 1] && v == b[r + 2][c - 2] && v == b[r + 3][c - 3]) return v
        }
        return 0
    }

    fun full(b: Array<IntArray>): Boolean = (0 until COLS).all { b[ROWS - 1][it] != EMPTY }

    fun turn(firstMoves: Int, secondMoves: Int): Int = if (firstMoves <= secondMoves) 1 else 2

    fun aiMove(b: Array<IntArray>, me: Int, opponent: Int): Int {
        fun winsWith(col: Int, player: Int): Boolean {
            val copy = Array(ROWS) { b[it].copyOf() }
            if (!drop(copy, col, player)) return false
            return winner(copy) == player
        }
        for (c in 0 until COLS) if (canPlay(b, c) && winsWith(c, me)) return c
        for (c in 0 until COLS) if (canPlay(b, c) && winsWith(c, opponent)) return c
        for (c in intArrayOf(3, 2, 4, 1, 5, 0, 6)) if (canPlay(b, c)) return c
        return -1
    }
}

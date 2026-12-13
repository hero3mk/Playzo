package com.hero3mk.playzo.games.ttt

/** Tic Tac Toe, three in a row on a 3x3 grid. Pure logic, no UI, unit tested. */
object TicTacToeLogic {

    const val EMPTY = 0
    const val P1 = 1
    const val P2 = 2

    val LINES: List<IntArray> = listOf(
        intArrayOf(0, 1, 2), intArrayOf(3, 4, 5), intArrayOf(6, 7, 8),
        intArrayOf(0, 3, 6), intArrayOf(1, 4, 7), intArrayOf(2, 5, 8),
        intArrayOf(0, 4, 8), intArrayOf(2, 4, 6)
    )

    /** Each player's cells in the order they played them, interleaved by move number. */
    fun sequence(first: List<Int>, second: List<Int>): List<Int> {
        val out = ArrayList<Int>(first.size + second.size)
        val n = maxOf(first.size, second.size)
        for (i in 0 until n) {
            if (i < first.size) out.add(first[i])
            if (i < second.size) out.add(second[i])
        }
        return out
    }

    fun board(seq: List<Int>): IntArray {
        val b = IntArray(9) { EMPTY }
        seq.forEachIndexed { i, cell ->
            if (cell in 0..8 && b[cell] == EMPTY) b[cell] = if (i % 2 == 0) P1 else P2
        }
        return b
    }

    /** 1 or 2 for a win, -1 for a full board with no winner, 0 while the game is live. */
    fun winner(b: IntArray): Int {
        for (l in LINES) {
            val v = b[l[0]]
            if (v != EMPTY && v == b[l[1]] && v == b[l[2]]) return v
        }
        return if (b.none { it == EMPTY }) -1 else 0
    }

    fun winningCells(b: IntArray): IntArray? {
        for (l in LINES) {
            val v = b[l[0]]
            if (v != EMPTY && v == b[l[1]] && v == b[l[2]]) return l
        }
        return null
    }

    fun legal(b: IntArray, cell: Int): Boolean = cell in 0..8 && b[cell] == EMPTY

    fun turn(firstMoves: Int, secondMoves: Int): Int = if (firstMoves <= secondMoves) P1 else P2

    /** An opponent that takes wins, blocks losses, then prefers the middle and the corners. */
    fun aiMove(b: IntArray, me: Int, opponent: Int): Int {
        fun takes(cell: Int, player: Int): Boolean {
            if (cell !in 0..8 || b[cell] != EMPTY) return false
            val copy = b.copyOf()
            copy[cell] = player
            return winner(copy) == player
        }
        for (cell in 0..8) if (takes(cell, me)) return cell
        for (cell in 0..8) if (takes(cell, opponent)) return cell
        for (c in intArrayOf(4, 0, 2, 6, 8, 1, 3, 5, 7)) if (b[c] == EMPTY) return c
        return -1
    }
}

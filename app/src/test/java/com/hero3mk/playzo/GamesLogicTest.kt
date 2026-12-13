package com.hero3mk.playzo

import com.hero3mk.playzo.games.c4.ConnectFourLogic
import com.hero3mk.playzo.games.hangman.HangmanLogic
import com.hero3mk.playzo.games.rps.RpsLogic
import com.hero3mk.playzo.games.ttt.TicTacToeLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GamesLogicTest {

    // ---- Tic Tac Toe ----

    @Test
    fun ticTacToeInterleavesMoves() {
        val seq = TicTacToeLogic.sequence(listOf(0, 2), listOf(1))
        assertEquals(listOf(0, 1, 2), seq)
    }

    @Test
    fun ticTacToeBuildsBoardInTurnOrder() {
        val b = TicTacToeLogic.board(TicTacToeLogic.sequence(listOf(0, 1), listOf(4)))
        assertEquals(TicTacToeLogic.P1, b[0])
        assertEquals(TicTacToeLogic.P1, b[1])
        assertEquals(TicTacToeLogic.P2, b[4])
    }

    @Test
    fun ticTacToeDetectsRowColumnDiagonalAndDraw() {
        val row = TicTacToeLogic.board(TicTacToeLogic.sequence(listOf(0, 1, 2), listOf(3, 4)))
        assertEquals(TicTacToeLogic.P1, TicTacToeLogic.winner(row))
        val col = TicTacToeLogic.board(TicTacToeLogic.sequence(listOf(3, 0, 6), listOf(4, 5)))
        assertEquals(TicTacToeLogic.P1, TicTacToeLogic.winner(col))
        val diag = TicTacToeLogic.board(TicTacToeLogic.sequence(listOf(0, 4, 8), listOf(1, 2)))
        assertEquals(TicTacToeLogic.P1, TicTacToeLogic.winner(diag))
        val draw = TicTacToeLogic.board(TicTacToeLogic.sequence(listOf(0, 1, 5, 6, 8), listOf(2, 3, 4, 7)))
        assertEquals(-1, TicTacToeLogic.winner(draw))
    }

    @Test
    fun ticTacToeRejectsTakenCell() {
        val b = TicTacToeLogic.board(listOf(4))
        assertFalse(TicTacToeLogic.legal(b, 4))
        assertTrue(TicTacToeLogic.legal(b, 5))
    }

    @Test
    fun ticTacToeAiTakesTheWin() {
        val b = intArrayOf(1, 1, 0, 2, 2, 0, 0, 0, 0)
        assertEquals(2, TicTacToeLogic.aiMove(b, 1, 2))
    }

    @Test
    fun ticTacToeAiBlocksTheLoss() {
        val b = intArrayOf(2, 2, 0, 1, 0, 0, 0, 0, 0)
        assertEquals(2, TicTacToeLogic.aiMove(b, 1, 2))
    }

    // ---- Connect Four ----

    @Test
    fun connectFourDropsToTheLowestFreeRow() {
        val b = ConnectFourLogic.empty()
        assertTrue(ConnectFourLogic.drop(b, 3, 1))
        assertTrue(ConnectFourLogic.drop(b, 3, 2))
        assertEquals(1, b[0][3])
        assertEquals(2, b[1][3])
    }

    @Test
    fun connectFourFindsHorizontalVerticalAndDiagonal() {
        val h = ConnectFourLogic.empty()
        for (c in 0..3) ConnectFourLogic.drop(h, c, 1)
        assertEquals(1, ConnectFourLogic.winner(h))

        val v = ConnectFourLogic.empty()
        for (i in 0..3) ConnectFourLogic.drop(v, 2, 2)
        assertEquals(2, ConnectFourLogic.winner(v))

        // a rising diagonal: (0,0) (1,1) (2,2) (3,3) all player 1
        val d = ConnectFourLogic.empty()
        ConnectFourLogic.drop(d, 0, 1)
        ConnectFourLogic.drop(d, 1, 2); ConnectFourLogic.drop(d, 1, 1)
        ConnectFourLogic.drop(d, 2, 2); ConnectFourLogic.drop(d, 2, 2); ConnectFourLogic.drop(d, 2, 1)
        ConnectFourLogic.drop(d, 3, 2); ConnectFourLogic.drop(d, 3, 2); ConnectFourLogic.drop(d, 3, 2)
        ConnectFourLogic.drop(d, 3, 1)
        assertEquals(1, ConnectFourLogic.winner(d))
    }

    @Test
    fun connectFourRejectsFullColumn() {
        val b = ConnectFourLogic.empty()
        for (i in 0..5) ConnectFourLogic.drop(b, 0, 1)
        assertFalse(ConnectFourLogic.canPlay(b, 0))
        assertTrue(ConnectFourLogic.canPlay(b, 1))
    }

    // ---- Rock paper scissors ----

    @Test
    fun rpsRules() {
        assertEquals(1, RpsLogic.compare("r", "s"))
        assertEquals(1, RpsLogic.compare("p", "r"))
        assertEquals(1, RpsLogic.compare("s", "p"))
        assertEquals(-1, RpsLogic.compare("s", "r"))
        assertEquals(0, RpsLogic.compare("p", "p"))
    }

    // ---- Hangman ----

    @Test
    fun hangmanRevealsOnlyTriedLetters() {
        assertEquals("P _ _ N _ T", HangmanLogic.revealed("planet", "pn t"))
        assertEquals(0, HangmanLogic.wrongCount("planet", "pn"))
        assertEquals(2, HangmanLogic.wrongCount("planet", "pnxy"))
    }

    @Test
    fun hangmanWinAndLoss() {
        assertTrue(HangmanLogic.solved("planet", "planet"))
        assertFalse(HangmanLogic.solved("planet", "plane"))
        assertTrue(HangmanLogic.lost("planet", "xyzbcd"))
        assertFalse(HangmanLogic.lost("planet", "xyza"))
        assertTrue(HangmanLogic.finished("planet", "planet"))
    }

    @Test
    fun hangmanNormalisesRepeatedLetters() {
        assertEquals("AB", HangmanLogic.normalise("aabb"))
        assertEquals(0, HangmanLogic.wrongCount("planet", "aaa"))
    }
}

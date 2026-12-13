package com.hero3mk.playzo

import com.hero3mk.playzo.games.ludo.LudoLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LudoLogicTest {

    @Test
    fun aTokenLeavesTheYardOnlyOnASix() {
        val yard = List(LudoLogic.TOKENS) { LudoLogic.BASE }
        assertTrue(LudoLogic.legal(yard, 6).isNotEmpty())
        assertTrue(LudoLogic.legal(yard, 3).isEmpty())
    }

    @Test
    fun aTokenCannotOvershootHome() {
        val tokens = listOf(55, 56, LudoLogic.HOME, LudoLogic.BASE)
        assertEquals(listOf(0), LudoLogic.legal(tokens, 2))
        assertEquals(listOf(0, 1), LudoLogic.legal(tokens, 1))
    }

    @Test
    fun movingFromTheYardLandsOnTheStartCell() {
        val out = LudoLogic.move(List(LudoLogic.TOKENS) { LudoLogic.BASE }, 0, 6)
        assertEquals(0, out[0])
    }

    @Test
    fun landingOnAnOpponentSendsItHomeButNotOnASafeCell() {
        val safe = LudoLogic.SAFE.first()
        val all = mapOf(0 to listOf(safe, 4), 1 to listOf(safe))
        // colour 0 landing on the safe start square captures nobody
        assertTrue(LudoLogic.captured(0, safe, all).isEmpty())
        val open = (0..50).first { (LudoLogic.STARTS[0] + it) % LudoLogic.TRACK !in LudoLogic.SAFE }
        // a token's position is counted from its own colour's start, so the opponent's
        // position for the same cell is offset by the difference between the two starts
        val absoluteCell = (LudoLogic.STARTS[0] + open) % LudoLogic.TRACK
        val theirs = Math.floorMod(absoluteCell - LudoLogic.STARTS[1], LudoLogic.TRACK)
        val all2 = mapOf(0 to listOf(open), 1 to listOf(theirs))
        assertEquals(listOf(1 to 0), LudoLogic.captured(0, open, all2))
    }

    @Test
    fun fourTokensHomeIsAWinner() {
        assertTrue(LudoLogic.hasWon(List(LudoLogic.TOKENS) { LudoLogic.HOME }))
        assertFalse(LudoLogic.hasWon(listOf(57, 57, 57, 56)))
    }

    @Test
    fun replayFollowsTheLogAndKeepsTurnsInOrder() {
        val log = listOf(
            LudoLogic.Move(0, 6, 0, 0),
            LudoLogic.Move(0, 3, 0, 1),
            LudoLogic.Move(1, 6, 2, 2)
        )
        val st = LudoLogic.replay(2, log)
        assertEquals(3, st.moves)
        // token zero moved twice, so it sits three cells along; token one never moved
        assertEquals(3, st.tokens[0][0])
        assertEquals(LudoLogic.BASE, st.tokens[0][1])
        assertEquals(0, st.tokens[1][2])
    }

    @Test
    fun aMoveOutOfTurnOrOffTheRulesIsSkipped() {
        val log = listOf(
            LudoLogic.Move(1, 6, 0, 0),   // seat 1 moving first is out of turn
            LudoLogic.Move(0, 2, 0, 1),   // cannot leave the yard on a two
            LudoLogic.Move(0, 6, 0, 2)
        )
        val st = LudoLogic.replay(2, log)
        assertEquals(1, st.moves)
        assertEquals(0, st.tokens[0][0])
    }

    @Test
    fun aSixGivesAnotherRoll() {
        val st = LudoLogic.replay(2, listOf(LudoLogic.Move(0, 6, 0, 0)))
        assertEquals(0, st.turn)
    }

    @Test
    fun theLogSurvivesTheRoundTrip() {
        val log = listOf(LudoLogic.Move(0, 6, 0, 0), LudoLogic.Move(1, 4, 1, 1))
        val back = LudoLogic.decode(LudoLogic.encode(log), 0)
        assertEquals(2, back.size)
        assertEquals(6, back[0].roll)
        assertEquals(1, back[1].token)
    }
}

package com.hero3mk.playzo

import com.hero3mk.playzo.games.tod.TodLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TodLogicTest {

    @Test
    fun turnsGoRoundTheRoomInOrder() {
        assertEquals(0, TodLogic.turn(1, 3))
        assertEquals(1, TodLogic.turn(2, 3))
        assertEquals(2, TodLogic.turn(3, 3))
        assertEquals(0, TodLogic.turn(4, 3))
    }

    @Test
    fun aPromptIsStableForTheSameSeedAndKind() {
        assertEquals(TodLogic.prompt("truth", 7, true), TodLogic.prompt("truth", 7, true))
        assertTrue(TodLogic.prompt("truth", 7, true).isNotBlank())
        assertTrue(TodLogic.prompt("dare", 7, false).isNotBlank())
        assertTrue(TodLogic.prompt("truth", 7, true) != TodLogic.prompt("dare", 7, true))
    }

    @Test
    fun onlyTheTwoRealKindsAreAccepted() {
        assertEquals("truth", TodLogic.kindOf("truth"))
        assertEquals("dare", TodLogic.kindOf("dare"))
        assertEquals("", TodLogic.kindOf(null))
        assertEquals("", TodLogic.kindOf("maybe"))
    }

    @Test
    fun everyListHasPrompts() {
        assertTrue(TodLogic.TRUTHS_AR.size >= 10)
        assertTrue(TodLogic.DARES_AR.size >= 10)
        assertTrue(TodLogic.TRUTHS_EN.size == TodLogic.TRUTHS_AR.size)
        assertTrue(TodLogic.DARES_EN.size == TodLogic.DARES_AR.size)
    }
}

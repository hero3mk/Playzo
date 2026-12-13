package com.hero3mk.playzo

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Seat allocation in a room. Counting the players instead of looking for a free seat is what
 * puts two players in the same seat after one of them leaves, and two players in one seat are
 * one colour on a Ludo board.
 */
class RoomSeatTest {

    @Test
    fun aFreshRoomGivesTheFirstSeat() {
        assertEquals(0, RoomStore.firstFreeSeat(emptySet(), 4))
    }

    @Test
    fun theNextArrivalGetsTheLowestFreeSeat() {
        assertEquals(1, RoomStore.firstFreeSeat(setOf(0), 4))
        assertEquals(2, RoomStore.firstFreeSeat(setOf(0, 1), 4))
    }

    @Test
    fun afterSomeoneLeavesTheirSeatIsTheOneHandedOut() {
        // Seats 0 and 2 are taken because seat 1 left. Counting players would say "two", and
        // the new player would land on top of seat 2.
        assertEquals(1, RoomStore.firstFreeSeat(setOf(0, 2), 4))
    }

    @Test
    fun aFullRoomHasNoSeat() {
        assertEquals(-1, RoomStore.firstFreeSeat(setOf(0, 1, 2, 3), 4))
        assertEquals(-1, RoomStore.firstFreeSeat(setOf(0, 1), 2))
    }
}

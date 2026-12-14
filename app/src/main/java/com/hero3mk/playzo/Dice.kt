package com.hero3mk.playzo

import java.security.SecureRandom

/**
 * The one source of a die face in the app.
 *
 * A plain SecureRandom draw over 1..6: no weighting, no memory of what came before, and no
 * input from the seat, the turn, the score or the state of the match, so there is nothing a
 * game can do to make one player luckier than another. The room and practice both roll here,
 * so there is one place to audit.
 *
 * The limit worth stating: this phone still chooses the number and writes it to the room. The
 * source being sound stops the app from weighting a roll, it does not stop a modified client
 * from sending 6 every time, and nothing on a phone can. That needs a server to roll.
 */
object Dice {
    private val rng = SecureRandom()

    /** A fair face, 1 to 6. */
    fun roll(): Int = 1 + rng.nextInt(6)

    /**
     * A source of this caller's own, for anything that wants its own stream (tests included).
     * Two sources made in the same millisecond still draw independently.
     */
    fun source(): () -> Int {
        val own = SecureRandom()
        return { 1 + own.nextInt(6) }
    }
}

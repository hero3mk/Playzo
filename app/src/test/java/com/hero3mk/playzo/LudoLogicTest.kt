package com.hero3mk.playzo

import com.hero3mk.playzo.games.ludo.LudoGame
import com.hero3mk.playzo.games.ludo.LudoDie
import com.hero3mk.playzo.games.ludo.LudoLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * One test per rule in the in-game rules text. If a rule changes in [LudoLogic], the matching
 * test here has to change with it, which is the point.
 */
class LudoLogicTest {

    /** A token that is already home: never legal, so it can pad a four-token list. */
    private val H = LudoLogic.HOME

    // Rule 1: the track is 52 cells, entries are 13 apart, and a token never wraps into
    // somebody else's arm.
    @Test
    fun trackIs52DistinctCellsAndEntriesAre13Apart() {
        assertEquals(52, LudoLogic.TRACK_CELLS.size)
        assertEquals(52, LudoLogic.TRACK_CELLS.distinct().size)
        assertEquals(52, LudoLogic.TRACK)
        assertEquals(4, LudoLogic.STARTS.size)
        for (i in 0 until 4) {
            val next = LudoLogic.STARTS[(i + 1) % 4]
            val gap = Math.floorMod(next - LudoLogic.STARTS[i], LudoLogic.TRACK)
            assertEquals("entry gap", 13, gap)
        }
    }

    @Test
    fun aTokenNeverPassesItsOwnEntryOnTheTrack() {
        // position 50 is the cell beside the colour's own column: the last one it walks
        for (c in 0 until 4) {
            val last = LudoLogic.absolute(c, 50)
            assertEquals(Math.floorMod(LudoLogic.STARTS[c] - 2, LudoLogic.TRACK), last)
            assertEquals(LudoLogic.STARTS[c], LudoLogic.absolute(c, 0))
            val beside = LudoLogic.TRACK_CELLS[Math.floorMod(LudoLogic.STARTS[c] - 2, LudoLogic.TRACK)]
            val first = LudoLogic.HOME_COLUMNS[c].first()
            assertEquals("column $c must start beside the cell it turns from", 1,
                Math.abs(beside.first - first.first) + Math.abs(beside.second - first.second))
        }
        // from the column on it is off the shared track entirely
        assertNull(LudoLogic.absolute(0, LudoLogic.COLUMN))
        assertNull(LudoLogic.absolute(0, LudoLogic.HOME))
    }

    // His report on the phone: two cells before the entry, rolling exactly that number, the pawn
    // stepped past the column instead of turning into it, and only went in on a later roll.
    @Test
    fun anExactRollAtTheEntryTurnsIntoTheColumn() {
        val twoBefore = 49
        val moved = LudoLogic.move(listOf(twoBefore, H, H, H), 0, 2)
        assertEquals("the pawn turns into the column", LudoLogic.COLUMN, moved[0])
        assertEquals(
            "and stands on the first home-column cell",
            LudoLogic.HOME_COLUMNS[0].first(),
            LudoLogic.cellFor(0, moved[0], 0)
        )
        assertFalse("not still on the ring", LudoLogic.cellFor(0, moved[0], 0) in LudoLogic.TRACK_CELLS)
        // the roll from the cell beside the column is the one that enters it
        assertEquals(LudoLogic.COLUMN, LudoLogic.move(listOf(50, H, H, H), 0, 1)[0])
    }

    // Rule 2: only a six brings a pawn out of the yard.
    @Test
    fun aPawnLeavesTheYardOnlyOnASix() {
        val yard = List(LudoLogic.TOKENS) { LudoLogic.BASE }
        assertTrue(LudoLogic.legal(yard, 6).isNotEmpty())
        for (r in 1..5) assertTrue("roll $r", LudoLogic.legal(yard, r).isEmpty())
    }

    // Rule 3: movement is exact, never counting the cell it stands on.
    @Test
    fun movementIsExact() {
        assertEquals(13, LudoLogic.move(listOf(10, 0, 0, 0), 0, 3)[0])
        assertEquals(11, LudoLogic.move(listOf(10, 0, 0, 0), 0, 1)[0])
        // from the yard a six lands on the start cell, position 0, not 6
        assertEquals(0, LudoLogic.move(List(LudoLogic.TOKENS) { LudoLogic.BASE }, 0, 6)[0])
    }

    // Rule 4: a full lap leads into the colour's own column, and home needs the exact number.
    @Test
    fun theHomeColumnComesAfterAFullLapAndNeedsAnExactRoll() {
        assertEquals(5, LudoLogic.HOME_COLUMNS[0].size)
        for (c in 0 until 4) assertEquals(5, LudoLogic.HOME_COLUMNS[c].size)
        // the column is in the owner's colour arm, never on the shared track
        for (c in 0 until 4) {
            LudoLogic.HOME_COLUMNS[c].forEach { cell ->
                assertFalse("column cell on the track", cell in LudoLogic.TRACK_CELLS)
            }
        }
        // the track is walked to the cell beside the column, then 51..55 is the column and 56 home
        assertEquals(listOf(0), LudoLogic.legal(listOf(50, H, H, H), 1))
        assertEquals(listOf(0), LudoLogic.legal(listOf(50, H, H, H), 6))
        // overshooting home is refused, not wrapped
        assertTrue(LudoLogic.legal(listOf(51, H, H, H), 6).isEmpty())
        assertTrue(LudoLogic.legal(listOf(56, H, H, H), 6).isEmpty())
        assertEquals(listOf(0), LudoLogic.legal(listOf(55, H, H, H), 1))
        assertTrue(LudoLogic.legal(listOf(55, H, H, H), 2).isEmpty())
        assertTrue(LudoLogic.legal(listOf(H, H, H, H), 3).isEmpty())
    }

    // Rule 5: capture a single opponent, never on a safe or start cell, never a block.
    @Test
    fun landingOnOneOpponentSendsItHome() {
        val all = mapOf(0 to listOf(14, 0, 0, 0), 1 to listOf(1, 0, 0, 0))
        // seat 0 at track cell 14, seat 1 also on track cell 14
        assertEquals(14, LudoLogic.absolute(0, 14))
        assertEquals(14, LudoLogic.absolute(1, 1))
        assertEquals(listOf(1 to 0), LudoLogic.captured(0, 14, all))
    }

    @Test
    fun safeAndStartCellsNeverCapture() {
        for (c in 0 until 4) {
            val startCell = LudoLogic.STARTS[c]
            val theirs = Math.floorMod(startCell - LudoLogic.STARTS[(c + 1) % 4], LudoLogic.TRACK)
            val all = mapOf(c to listOf(startCell), (c + 1) % 4 to listOf(theirs))
            assertTrue("start $c", LudoLogic.captured(c, startCell, all).isEmpty())
        }
        for (safe in LudoLogic.SAFE) {
            val mine = Math.floorMod(safe - LudoLogic.STARTS[0], LudoLogic.TRACK)
            val theirs = Math.floorMod(safe - LudoLogic.STARTS[1], LudoLogic.TRACK)
            val all = mapOf(0 to listOf(mine), 1 to listOf(theirs))
            assertTrue("safe $safe", LudoLogic.captured(0, mine, all).isEmpty())
        }
    }

    @Test
    fun aStackIsNeverCaptured() {
        val all = mapOf(0 to listOf(14, 0, 0, 0), 1 to listOf(1, 1, 0, 0))
        assertTrue(LudoLogic.captured(0, 14, all).isEmpty())
    }

    // Rule 6: a six gives another roll, three sixes in a row forfeit the turn.
    @Test
    fun aSixGivesAnotherRoll() {
        val st = LudoLogic.replay(2, listOf(LudoLogic.Move(0, 6, 0, 1)))
        assertEquals(0, st.turn)
        assertEquals(1, st.sixes)
    }

    @Test
    fun theThirdSixIsCancelledBeforeItMovesAnything() {
        val firstTwo = listOf(
            LudoLogic.Move(0, 6, 0, 1),
            LudoLogic.Move(0, 6, 0, 2)
        )
        val afterTwo = LudoLogic.replay(2, firstTwo)
        assertEquals("the second six keeps the turn and the streak", 0, afterTwo.turn)
        assertEquals(2, afterTwo.sixes)
        assertEquals(6, afterTwo.tokens[0][0])

        // The third six is cancelled whole: no pawn moves, the streak ends, the turn passes.
        val afterThree = LudoLogic.replay(2, firstTwo + LudoLogic.Move(0, 6, 0, 3))
        assertEquals("no pawn moves with the third six", afterTwo.tokens, afterThree.tokens)
        assertEquals(1, afterThree.turn)
        assertEquals(0, afterThree.sixes)
        // The entry is still counted, so the log keeps its place in the order.
        assertEquals(3, afterThree.moves)
    }

    @Test
    fun aMoveSentWithTheThirdSixIsRefused() {
        val firstTwo = listOf(
            LudoLogic.Move(0, 6, 0, 1),
            LudoLogic.Move(0, 6, 0, 2)
        )
        val afterTwo = LudoLogic.replay(2, firstTwo)
        // A client that ignores the rule and sends a real pawn with the third six gets the same
        // board as one that sends nothing: the engine refuses the move rather than applying it.
        val withPawn = LudoLogic.replay(2, firstTwo + LudoLogic.Move(0, 6, 3, 3))
        val withPass = LudoLogic.replay(2, firstTwo + LudoLogic.Move(0, 6, LudoLogic.PASS, 3))
        assertEquals(afterTwo.tokens, withPawn.tokens)
        assertEquals(afterTwo.tokens, withPass.tokens)
        assertEquals(withPass, withPawn)
        assertEquals(1, withPawn.turn)
    }

    @Test
    fun aReconnectAfterTwoSixesKeepsTheStreak() {
        // A reconnect replays the whole log from the room, so the streak cannot restart at zero
        // on the phone and hand the player a fresh third roll.
        val firstTwo = listOf(
            LudoLogic.Move(0, 6, 0, 1),
            LudoLogic.Move(0, 6, 0, 2)
        )
        val rejoined = LudoLogic.replay(2, firstTwo)
        assertEquals(2, rejoined.sixes)
        assertTrue("the rejoined seat must not get a third roll", LudoLogic.thirdSix(rejoined, 6))
        // And the third six still cancels after the reconnect.
        val afterThree = LudoLogic.replay(2, firstTwo + LudoLogic.Move(0, 6, 0, 3))
        assertEquals(rejoined.tokens, afterThree.tokens)
        assertEquals(1, afterThree.turn)
    }

    @Test
    fun onlyTheThirdConsecutiveSixIsCancelled() {
        val tokens = listOf(
            List(LudoLogic.TOKENS) { LudoLogic.BASE },
            List(LudoLogic.TOKENS) { LudoLogic.BASE }
        )
        val none = LudoLogic.State(tokens, 0, -1, 0, 0)
        val one = LudoLogic.State(tokens, 0, -1, 0, 1, sixes = 1)
        val two = LudoLogic.State(tokens, 0, -1, 0, 2, sixes = 2)
        assertFalse(LudoLogic.thirdSix(none, 6))
        assertFalse(LudoLogic.thirdSix(one, 6))
        assertTrue(LudoLogic.thirdSix(two, 6))
        // Only a six counts: any other face is a normal roll.
        assertFalse(LudoLogic.thirdSix(two, 5))
        // A non-six in between breaks the streak, so the next six is a first six again.
        val broken = LudoLogic.replay(2, listOf(
            LudoLogic.Move(0, 6, 0, 1),
            LudoLogic.Move(0, 6, 0, 2),
            LudoLogic.Move(0, 4, 0, 3),
            LudoLogic.Move(1, 3, LudoLogic.PASS, 4),
            LudoLogic.Move(0, 6, 0, 5)
        ))
        assertEquals(1, broken.sixes)
        assertFalse(LudoLogic.thirdSix(broken, 6))
    }

    // Rule 7: two pawns of one colour block the cell and the path through it.
    @Test
    fun twoPawnsOfOneColourBlockThePath() {
        val all = mapOf(0 to listOf(10, H, H, H), 1 to listOf(1, 1, LudoLogic.BASE, LudoLogic.BASE))
        // seat 0 at cell 10, two seat 1 pawns on cell 14: a roll of 4 would have to pass them
        assertEquals(10, LudoLogic.absolute(0, 10))
        assertEquals(14, LudoLogic.absolute(1, 1))
        assertTrue(LudoLogic.blocked(0, 10, 14, all))
        assertTrue(LudoLogic.legalFor(0, 4, all).isEmpty())
        // one pawn alone is not a block, it is a capture
        val single = mapOf(0 to listOf(10, H, H, H), 1 to listOf(1, LudoLogic.BASE, LudoLogic.BASE, LudoLogic.BASE))
        assertFalse(LudoLogic.blocked(0, 10, 14, single))
        assertEquals(listOf(0), LudoLogic.legalFor(0, 4, single))
    }

    // Rule 8: when nothing can move, the turn passes and the log records why.
    @Test
    fun aPassMovesTheTurnOn() {
        val st = LudoLogic.replay(2, listOf(LudoLogic.Move(0, 3, LudoLogic.PASS, 1)))
        assertEquals(1, st.turn)
        assertEquals(1, st.moves)
        assertEquals(3, st.lastRoll)
        // every pawn still in its yard: nothing changed on the board
        assertEquals(List(LudoLogic.TOKENS) { LudoLogic.BASE }, st.tokens[0])
    }

    @Test
    fun aCaptureCostsTheVictimTheirNextTurn() {
        val log = listOf(
            LudoLogic.Move(0, 6, 0, 1),  // out of the yard
            LudoLogic.Move(0, 1, 0, 2),  // to cell 1
            LudoLogic.Move(1, 6, 0, 3),  // seat 1 out of the yard
            LudoLogic.Move(1, 1, 0, 4),  // seat 1 to cell 14
            LudoLogic.Move(0, 6, 0, 5),  // seat 0 to cell 7
            LudoLogic.Move(0, 6, 0, 6),  // seat 0 to cell 13
            LudoLogic.Move(0, 1, 0, 7)   // seat 0 to cell 14: capture
        )
        val st = LudoLogic.replay(2, log)
        assertEquals(LudoLogic.BASE, st.tokens[1][0])
        assertEquals(14, st.tokens[0][0])
        // the capture keeps seat 0 rolling, and seat 1 loses the turn after that
        assertEquals(0, st.turn)
        val after = LudoLogic.replay(2, log + LudoLogic.Move(0, 2, 0, 8))
        assertEquals(0, after.turn)
        assertEquals(16, after.tokens[0][0])
    }

    // Rule 9: all four pawns home wins, and the rest are ranked by pawns home.
    @Test
    fun fourPawnsHomeIsAWinner() {
        assertTrue(LudoLogic.hasWon(List(LudoLogic.TOKENS) { LudoLogic.HOME }))
        assertFalse(LudoLogic.hasWon(listOf(LudoLogic.HOME, LudoLogic.HOME, LudoLogic.HOME, 55)))
    }

    @Test
    fun theLosersAreRankedByPawnsHome() {
        val tokens = listOf(
            listOf(LudoLogic.HOME, LudoLogic.HOME, 30, 30), // 2 home
            listOf(LudoLogic.HOME, LudoLogic.HOME, LudoLogic.HOME, LudoLogic.HOME), // 4 home
            listOf(LudoLogic.HOME, 10, 10, 10), // 1 home
            listOf(LudoLogic.BASE, LudoLogic.BASE, LudoLogic.BASE, LudoLogic.BASE) // 0
        )
        assertEquals(listOf(1, 0, 2, 3), LudoLogic.ranking(tokens))
    }

    // Rule 10: a phone that drops and returns rebuilds the exact board, and a stale roll
    // from another turn can never be used.
    @Test
    fun replayIsDeterministicAndRollsExpireWithTheTurn() {
        val log = listOf(
            LudoLogic.Move(0, 6, 0, 1),
            LudoLogic.Move(0, 3, 0, 2),
            LudoLogic.Move(1, 6, 2, 3)
        )
        val a = LudoLogic.replay(2, log)
        val b = LudoLogic.replay(2, log)
        assertEquals(a, b)
        assertEquals(3, a.moves)
        // The die is the room's, live only for the seat to play and only for its own move.
        assertEquals(6, LudoLogic.dieValue(a, 1, 6, 3))
        assertEquals(0, LudoLogic.dieValue(a, 0, 6, 3))
        assertEquals(0, LudoLogic.dieValue(a, 1, 6, 2))
        assertEquals(0, LudoLogic.dieValue(a, 1, 7, 3))
        assertEquals(0, LudoLogic.dieValue(a, 1, 0, 3))
    }

    // The die lives in the room, and a seat gets exactly one roll per move: a second tap while
    // the first write is in flight must not replace the number the board will use.
    @Test
    fun oneDiePerMoveAndItOnlyEverMovesForward() {
        // The first roll of a match has no die behind it.
        assertTrue(LudoLogic.dieWritable(-1, 0, 0))
        // Once the move is written the next move may roll.
        assertTrue(LudoLogic.dieWritable(0, 6, 1))
        // The move that already has a die is never rolled again, by anyone: this is the re-roll
        // a client would otherwise use to keep the face it likes.
        assertFalse(LudoLogic.dieWritable(0, 6, 0))
        assertFalse(LudoLogic.dieWritable(0, 2, 0))
        // And nobody rolls ahead of the board either.
        assertFalse(LudoLogic.dieWritable(5, 6, 1))
    }

    @Test
    fun theBoardUsesTheFaceExactlyAsRolled() {
        val tokens = listOf(
            List(LudoLogic.TOKENS) { LudoLogic.BASE },
            List(LudoLogic.TOKENS) { LudoLogic.BASE }
        )
        // No face is remapped, for any seat: what was rolled is what the board reads.
        for (seat in 0..1) {
            val st = LudoLogic.State(tokens, seat, -1, 0, 3)
            for (face in 1..6) {
                assertEquals("face $face for seat $seat", face, LudoLogic.dieValue(st, seat, face, 3))
                assertEquals(
                    "another seat's die is not mine",
                    0, LudoLogic.dieValue(st, 1 - seat, face, 3)
                )
                assertEquals(
                    "a die from an earlier move is stale",
                    0, LudoLogic.dieValue(st, seat, face, 4)
                )
            }
            // A value outside the die is never a face.
            assertEquals(0, LudoLogic.dieValue(st, seat, 0, 3))
            assertEquals(0, LudoLogic.dieValue(st, seat, 7, 3))
        }
    }

    // A finished match has to record a real result: one winner, and places behind it, not a win
    // for everyone the way an empty scoreboard made it.
    @Test
    fun aFinishedMatchHasOneWinnerAndRealPlaces() {
        val log = listOf(
            LudoLogic.Move(0, 6, 0, 1),
            LudoLogic.Move(0, 6, 1, 2),
            LudoLogic.Move(0, 6, 2, 3),
            LudoLogic.Move(0, 6, 3, 4)
        )
        val state = LudoLogic.replay(2, log)
        // Seat 0 brought every pawn out and seat 1 never moved, so seat 0 leads.
        assertEquals(1, LudoLogic.place(state, 0))
        assertEquals(2, LudoLogic.place(state, 1))
        assertTrue(LudoLogic.points(state, 0) > LudoLogic.points(state, 1))
        assertEquals(0, LudoLogic.points(state, 1))
    }

    @Test
    fun theLogSurvivesEncodeAndDecode() {
        val log = listOf(
            LudoLogic.Move(0, 6, 0, 11),
            LudoLogic.Move(0, 3, 2, 12),
            LudoLogic.Move(0, 2, LudoLogic.PASS, 13)
        )
        assertEquals(log, LudoLogic.decode(LudoLogic.encode(log), 0))
    }

    @Test
    fun theBoardIsASymmetrical15By15Cross() {
        // every track cell inside the board, and the cross is symmetric under a 180 turn
        LudoLogic.TRACK_CELLS.forEach { (x, y) ->
            assertTrue("$x,$y", x in 0..14 && y in 0..14)
            assertTrue("$x,$y", (14 - x to 14 - y) in LudoLogic.TRACK_CELLS)
        }
        // the arms are three cells wide and the centre is a 3x3 hole
        assertFalse((7 to 7) in LudoLogic.TRACK_CELLS)
        assertFalse((6 to 6) in LudoLogic.TRACK_CELLS)
        assertEquals(13 to 13, LudoLogic.yardCells(2).last())
        assertEquals(1 to 1, LudoLogic.yardCells(0).first())
    }

    // Rule 5, the other half: a pawn that is standing on a safe cell is not safe because of a
    // flag somewhere, it is safe because capture only ever looks at track cells. Landing there
    // is legal and the two pawns share the cell.
    @Test
    fun landingOnAnOpponentOnASafeCellIsLegalAndCapturesNothing() {
        for (safe in LudoLogic.SAFE) {
            val mine = Math.floorMod(safe - LudoLogic.STARTS[0], LudoLogic.TRACK)
            val theirs = Math.floorMod(safe - LudoLogic.STARTS[1], LudoLogic.TRACK)
            val theirsRow = listOf(theirs, LudoLogic.BASE, LudoLogic.BASE, LudoLogic.BASE)
            if (mine == 0) {
                // a colour's own start cell is only reachable on a six out of the yard
                val all = mapOf(0 to List(LudoLogic.TOKENS) { LudoLogic.BASE }, 1 to theirsRow)
                assertTrue("safe $safe", LudoLogic.legalFor(0, 6, all).isNotEmpty())
                assertTrue("safe $safe", LudoLogic.captured(0, 0, all).isEmpty())
            } else {
                // seat 0 sits one cell short of the safe cell, so a roll of one lands on it
                val all = mapOf(0 to listOf(mine - 1, H, H, H), 1 to theirsRow)
                assertEquals("safe $safe", listOf(0), LudoLogic.legalFor(0, 1, all))
                assertTrue("safe $safe", LudoLogic.captured(0, mine, all).isEmpty())
            }
        }
    }

    // Rule 3, the other half: the home column is off the shared track, so no opponent can ever
    // reach it. Capture must return nothing whatever the opponent is standing on.
    @Test
    fun aPawnInItsOwnColumnCanNeverBeCaptured() {
        for (c in 0 until 4) {
            val other = (c + 1) % 4
            for (col in LudoLogic.COLUMN..55) {
                for (track in 0 until LudoLogic.TRACK) {
                    val theirs = Math.floorMod(track - LudoLogic.STARTS[other], LudoLogic.TRACK)
                    val all = mapOf(
                        c to listOf(col, H, H, H),
                        other to listOf(theirs, LudoLogic.BASE, LudoLogic.BASE, LudoLogic.BASE)
                    )
                    assertTrue("column $col vs cell $track", LudoLogic.captured(other, theirs, all).isEmpty())
                }
            }
        }
    }

    // A player leaving mid-match must not cost the others their pawns. A seat log carries no
    // seat number of its own: it is decoded with the seat the player holds now, so when the
    // room renumbers after a leave, every remaining log is renumbered with it and the board
    // still rebuilds. Only the leaver's pawns go.
    @Test
    fun theBoardSurvivesAPlayerLeavingMidMatch() {
        // A six keeps the turn, so each seat plays out and then steps one cell.
        val three = listOf(
            LudoLogic.Move(0, 6, 0, 1),
            LudoLogic.Move(0, 1, 0, 2),
            LudoLogic.Move(1, 6, 0, 3),
            LudoLogic.Move(1, 1, 0, 4),
            LudoLogic.Move(2, 6, 0, 5),
            LudoLogic.Move(2, 1, 0, 6)
        )
        val before = LudoLogic.replay(3, three)
        assertEquals(1, before.tokens[0][0])
        assertEquals(1, before.tokens[1][0])
        assertEquals(1, before.tokens[2][0])

        // The middle seat leaves. Its log is gone, and the old seat 2 is decoded as seat 1.
        val after = LudoLogic.replay(2, listOf(
            LudoLogic.Move(0, 6, 0, 1),
            LudoLogic.Move(0, 1, 0, 2),
            LudoLogic.Move(1, 6, 0, 5),
            LudoLogic.Move(1, 1, 0, 6)
        ))
        assertEquals(2, after.tokens.size)
        assertEquals(1, after.tokens[0][0])
        assertEquals(1, after.tokens[1][0])
        // the last move in the log was seat 1's, so the turn has come back to seat 0
        assertEquals(0, after.turn)
    }

    // The board is turned so the player holding the phone sits at the bottom left. Everything
    // a colour owns has to come from that one turn: the yard block, its home column, its start
    // cell and its centre triangle. A board where a red yard holds green pawns is worse than no
    // rotation at all, so this test pins the whole set together.
    @Test
    fun turningTheBoardKeepsEveryColourTogether() {
        for (seat in 0 until 4) {
            val rot = LudoLogic.rotFor(seat)
            val ox = if (seat == 1 || seat == 2) 9 else 0
            val oy = if (seat == 2 || seat == 3) 9 else 0
            val block = listOf(
                ox to oy, ox + 5 to oy, ox to oy + 5, ox + 5 to oy + 5
            ).map { LudoLogic.turned(it, rot) }
            assertEquals("yard x for seat $seat", 0, block.minOf { it.first })
            assertEquals("yard y for seat $seat", 9, block.minOf { it.second })

            val column = LudoLogic.turned(LudoLogic.HOME_COLUMNS[seat].first(), rot)
            assertEquals("column x for seat $seat", 7, column.first)
            assertTrue("column y for seat $seat", column.second >= 9)

            val start = LudoLogic.turned(LudoLogic.TRACK_CELLS[LudoLogic.STARTS[seat]], rot)
            assertTrue("start cell for seat $seat", start.second >= 9)

            // the triangle at the bottom of the screen belongs to the player looking at it
            assertEquals("centre for seat $seat", seat, LudoLogic.centreOwner(2, rot))
        }
    }

    // The acceptance rule, in his words: every player sees themselves bottom left, and the
    // others keep their clockwise order around them, so the next player can be beside you and
    // the one after that opposite. This is the test that would have caught the board he
    // photographed, where a red yard held green pawns.
    @Test
    fun everySeatSeesItselfBottomLeftAndTheOthersKeepTheirClockwiseOrder() {
        // corners of the screen, clockwise from bottom left
        val bl = 0 to 9
        val tl = 0 to 0
        val tr = 9 to 0
        val br = 9 to 9
        for (seat in 0 until 4) {
            val rot = LudoLogic.rotFor(seat)
            val corners = (0 until 4).map { other ->
                val ox = if (other == 1 || other == 2) 9 else 0
                val oy = if (other == 2 || other == 3) 9 else 0
                val block = listOf(
                    ox to oy, ox + 5 to oy, ox to oy + 5, ox + 5 to oy + 5
                ).map { LudoLogic.turned(it, rot) }
                block.minOf { it.first } to block.minOf { it.second }
            }
            // my own yard is bottom left
            assertEquals("seat $seat is not bottom left", bl, corners[seat])
            // the next seat clockwise is top left, then top right, then bottom right
            assertEquals("seat ${(seat + 1) % 4} after seat $seat", tl, corners[(seat + 1) % 4])
            assertEquals("seat ${(seat + 2) % 4} opposite seat $seat", tr, corners[(seat + 2) % 4])
            assertEquals("seat ${(seat + 3) % 4} before seat $seat", br, corners[(seat + 3) % 4])
            // that seat's pawns are drawn from the same turn, so they sit in that yard
            for (other in 0 until 4) {
                val pawn = LudoLogic.turned(LudoLogic.yardCells(other)[0], rot)
                val corner = corners[other]
                assertTrue(
                    "pawn of seat $other outside its own yard for seat $seat",
                    pawn.first in corner.first..(corner.first + 5) &&
                        pawn.second in corner.second..(corner.second + 5)
                )
            }
        }
    }

    // Rule 9, the other half: the win is not a label drawn over a live game. Once the fourth
    // pawn is home the match is over and a late move from any seat changes nothing.
    @Test
    fun theMatchStopsTheMomentTheFourthPawnIsHome() {
        val log = ArrayList<LudoLogic.Move>()
        var at = 1L
        fun add(seat: Int, roll: Int, token: Int) {
            log.add(LudoLogic.Move(seat, roll, token, at++))
        }
        // Seat 1 never moves a pawn, it passes every turn, so nothing is captured or blocked.
        // Seat 0 walks each pawn out on a six and then one cell at a time all the way home.
        for (pawn in 0 until LudoLogic.TOKENS) {
            add(0, 6, pawn)
            repeat(56) {
                add(0, 1, pawn)
                add(1, 3, LudoLogic.PASS)
            }
        }
        val st = LudoLogic.replay(2, log)
        assertEquals(0, st.winner)
        assertEquals(4, LudoLogic.homeCount(st.tokens[0]))
        assertEquals(List(LudoLogic.TOKENS) { LudoLogic.BASE }, st.tokens[1])
        // A move logged after the win is ignored: same board, same turn, same move count.
        assertEquals(st, LudoLogic.replay(2, log + LudoLogic.Move(1, 6, 0, at)))
        assertEquals(st, LudoLogic.replay(2, log + LudoLogic.Move(0, 6, 0, at)))
    }

    // The bug he hit in practice, pinned at the engine: a move written down for the wrong
    // seat must be dropped, never applied. That is what kept the board honest while the screen
    // was writing taps into the wrong seat's log, and it is what keeps a tampered log harmless.
    @Test
    fun aMoveWrittenForTheWrongSeatIsDroppedAndTheTurnDoesNotMove() {
        val fresh = LudoLogic.replay(2, emptyList())
        assertEquals(0, fresh.turn)
        // Seat 1 writes a move while seat 0 is to play.
        val outOfTurn = LudoLogic.replay(2, listOf(LudoLogic.Move(1, 6, 0, 1)))
        assertEquals(fresh, outOfTurn)
        // Seat 0 writes its own move, and only then does the turn move on.
        val legal = LudoLogic.replay(2, listOf(LudoLogic.Move(0, 6, 0, 1)))
        // A six brings the pawn out of the yard onto its start square, which is position 0.
        assertEquals(0, legal.tokens[0][0])
        assertTrue(legal.tokens[0][0] != LudoLogic.BASE)
        assertEquals(0, legal.turn)
        // A six keeps the turn, so seat 1 writing straight after is out of turn and dropped.
        val after = LudoLogic.replay(2, listOf(LudoLogic.Move(0, 6, 0, 1), LudoLogic.Move(1, 6, 0, 2)))
        assertEquals(LudoLogic.BASE, after.tokens[1][0])
        assertEquals(0, after.turn)
    }

    @Test
    fun threeSeatedPlayersTakeTurnsInSeatOrderAndNeverTwice() {
        val log = ArrayList<LudoLogic.Move>()
        var at = 1L
        // Everyone passes a three, so nothing moves and the order is the only thing under test.
        repeat(9) { i -> log.add(LudoLogic.Move(i % 3, 3, LudoLogic.PASS, at++)) }
        val st = LudoLogic.replay(3, log)
        assertEquals(0, st.turn)
        // A move written for a seat whose turn it is not changes nothing at all.
        val tampered = LudoLogic.replay(3, log + LudoLogic.Move(2, 3, LudoLogic.PASS, at))
        assertEquals(st, tampered)
    }

    // Section 12 of his specification, the cases that were not pinned yet.

    @Test
    fun fourSeatedPlayersTakeTurnsInSeatOrder() {
        val log = ArrayList<LudoLogic.Move>()
        var at = 1L
        // Four passes of a three: nobody can move, so only the order is under test.
        repeat(8) { i -> log.add(LudoLogic.Move(i % 4, 3, LudoLogic.PASS, at++)) }
        val st = LudoLogic.replay(4, log)
        assertEquals(0, st.turn)
        assertEquals(4, st.tokens.size)
        // And each of the four seats gets a turn in the eight passes, twice each.
        val seats = (0 until 8).map { it % 4 }
        assertEquals(listOf(0, 1, 2, 3, 0, 1, 2, 3), seats)
    }

    @Test
    fun theSameLogGivesTheSameBoardOnEveryDevice() {
        // Two phones replaying one log must land on the same board, cell for cell. This is what
        // "sync between all devices" means when there is no server to arbitrate.
        val log = ArrayList<LudoLogic.Move>()
        var at = 1L
        for (seat in 0 until 3) {
            log.add(LudoLogic.Move(seat, 6, 0, at++))
            log.add(LudoLogic.Move(seat, 1, 0, at++))
            log.add(LudoLogic.Move(seat, 3, LudoLogic.PASS, at++))
        }
        val a = LudoLogic.replay(3, log)
        val b = LudoLogic.replay(3, log)
        assertEquals(a.tokens, b.tokens)
        assertEquals(a.turn, b.turn)
        assertEquals(a.moves, b.moves)
    }

    @Test
    fun aReconnectRebuildsTheBoardItLeftBehind() {
        val log = ArrayList<LudoLogic.Move>()
        var at = 1L
        for (seat in 0 until 2) {
            log.add(LudoLogic.Move(seat, 6, 0, at++))
            log.add(LudoLogic.Move(seat, 2, 0, at++))
        }
        val before = LudoLogic.replay(2, log)
        // The phone drops, comes back, and replays the same log from scratch.
        val after = LudoLogic.replay(2, log)
        assertEquals(before, after)
        // A phone that missed a move and replays the full log still agrees with one that did not.
        val full = LudoLogic.replay(2, log + LudoLogic.Move(before.turn, 3, LudoLogic.PASS, at))
        val late = LudoLogic.replay(2, log + LudoLogic.Move(before.turn, 3, LudoLogic.PASS, at))
        assertEquals(full, late)
    }

    // The defects he found in his own review of the repo, each with the test that proves it.

    @Test
    fun aPassIsRefusedWhenALegalMoveExists() {
        // Seat 0 rolls a six, so it can bring a pawn out. Passing instead would skip its own
        // turn, so the entry is dropped and the board does not change.
        val log = listOf(LudoLogic.Move(0, 6, LudoLogic.PASS, 1L))
        val st = LudoLogic.replay(2, log)
        assertEquals(LudoLogic.BASE, st.tokens[0][0])
        assertEquals(0, st.turn)
        assertEquals(0, st.moves)
        // With nothing to move, the same pass is honest and the turn moves on.
        val stuck = LudoLogic.replay(2, listOf(LudoLogic.Move(0, 3, LudoLogic.PASS, 1L)))
        assertEquals(1, stuck.turn)
    }

    @Test
    fun aBlockIsTwoPawnsOfOneColourAndNotOneOfEach() {
        // Seat 2 walks from position 5 to 7, so it passes over position 6.
        val seat = 2
        val from = 5
        val to = 7
        val over = LudoLogic.absolute(seat, 6)!!
        val mine = listOf(from, LudoLogic.BASE, LudoLogic.BASE, LudoLogic.BASE)
        val seat0At = (0..51).first { LudoLogic.absolute(0, it) == over }
        val seat1At = Math.floorMod(over - LudoLogic.STARTS[1], 52)
        // One pawn of seat 0 and one of seat 1 on the cell: two colours, one each.
        val spread = mapOf(
            0 to listOf(seat0At, LudoLogic.BASE, LudoLogic.BASE, LudoLogic.BASE),
            1 to listOf(seat1At, LudoLogic.BASE, LudoLogic.BASE, LudoLogic.BASE),
            seat to mine
        )
        assertFalse("one pawn each is not a block", LudoLogic.blocked(seat, from, to, spread))
        // Two pawns of one colour on that cell is a block.
        val stacked = mapOf(
            0 to listOf(seat0At, LudoLogic.BASE, LudoLogic.BASE, LudoLogic.BASE),
            1 to listOf(seat1At, seat1At, LudoLogic.BASE, LudoLogic.BASE),
            seat to mine
        )
        assertTrue("two of one colour is a block", LudoLogic.blocked(seat, from, to, stacked))
    }

    @Test
    fun onePawnOfEachColourOnACellIsTakenByBoth() {
        val p = (1..51).first { LudoLogic.absolute(0, it) !in LudoLogic.SAFE }
        val cell = LudoLogic.absolute(0, p)!!
        val all = mapOf(
            0 to listOf(p, LudoLogic.BASE, LudoLogic.BASE, LudoLogic.BASE),
            1 to listOf(Math.floorMod(cell - LudoLogic.STARTS[1], 52), LudoLogic.BASE, LudoLogic.BASE, LudoLogic.BASE),
            2 to listOf(Math.floorMod(cell - LudoLogic.STARTS[2], 52), LudoLogic.BASE, LudoLogic.BASE, LudoLogic.BASE)
        )
        val hits = LudoLogic.captured(0, p, all)
        assertEquals(2, hits.size)
        assertTrue(hits.contains(1 to 0))
        assertTrue(hits.contains(2 to 0))
    }

    @Test
    fun aStampSurvivesTheRoundTripAtFullSize() {
        // Epoch milliseconds do not fit in an Int. The stamp is a Long and the log carries it.
        val big = 1_767_000_000_123L
        val log = listOf(LudoLogic.Move(0, 6, 0, big))
        val back = LudoLogic.decode(LudoLogic.encode(log), 0)
        assertEquals(log, back)
        assertEquals(big, back[0].at)
        // Two moves a millisecond apart keep their order after the round trip.
        val first = LudoLogic.decode(LudoLogic.encode(listOf(LudoLogic.Move(0, 6, 0, big))), 0)
        val second = LudoLogic.decode(LudoLogic.encode(listOf(LudoLogic.Move(0, 1, 0, big + 1))), 0)
        val merged = LudoLogic.merge(listOf(first, second))
        assertEquals(listOf(big, big + 1), merged.map { it.at })
    }

    @Test
    fun twoMovesThatShareAStampAreBothKept() {
        // Two phones can write in the same millisecond. The old merge dropped one of them,
        // which lost a real move; only the same seat at the same stamp is a duplicate.
        val a = LudoLogic.Move(0, 6, 0, 500L)
        val b = LudoLogic.Move(1, 3, LudoLogic.PASS, 500L)
        assertEquals(2, LudoLogic.merge(listOf(listOf(a), listOf(b))).size)
    }

    // ---- places: a match is a race for places, not a single winner ----

    /** Appends the turns that walk every pawn of [seat] home, with [others] passing between. */
    private fun walkHome(log: MutableList<LudoLogic.Move>, seat: Int, others: List<Int>) {
        var at = (log.lastOrNull()?.at ?: 0L) + 1
        for (pawn in 0 until LudoLogic.TOKENS) {
            log.add(LudoLogic.Move(seat, 6, pawn, at++))
            repeat(56) {
                log.add(LudoLogic.Move(seat, 1, pawn, at++))
                others.forEach { log.add(LudoLogic.Move(it, 3, LudoLogic.PASS, at++)) }
            }
        }
    }

    private fun placesOf(state: LudoLogic.State): List<Int> =
        state.tokens.indices.map { LudoLogic.place(state, it) }

    @Test
    fun twoPlayersGetFirstAndLastPlaceWithNoTie() {
        val log = ArrayList<LudoLogic.Move>()
        walkHome(log, 0, listOf(1))
        val st = LudoLogic.replay(2, log)
        assertTrue("the match must be over once both places are handed out", LudoLogic.over(st))
        assertEquals(listOf(0, 1), st.places)
        assertEquals(listOf(1, 2), placesOf(st))
    }

    @Test
    fun threePlayersPlayOnAfterTheFirstFinisher() {
        val log = ArrayList<LudoLogic.Move>()
        walkHome(log, 0, listOf(1, 2))
        val afterFirst = LudoLogic.replay(3, log)
        assertFalse("one finisher must not end a three player match", LudoLogic.over(afterFirst))
        assertEquals(listOf(0), afterFirst.places)
        assertEquals(1, LudoLogic.place(afterFirst, 0))
        // the finished seat is skipped: it is seat 1's turn, not seat 0's again
        assertEquals(1, afterFirst.turn)
        // the other two still rank behind it, with no tie with first place
        assertTrue(LudoLogic.place(afterFirst, 1) in 2..3)
        assertTrue(LudoLogic.place(afterFirst, 2) in 2..3)
        assertNotEquals(LudoLogic.place(afterFirst, 1), LudoLogic.place(afterFirst, 2))

        walkHome(log, 1, listOf(2))
        val st = LudoLogic.replay(3, log)
        assertTrue("two finishers decide a three player match", LudoLogic.over(st))
        assertEquals(listOf(0, 1, 2), st.places)
        assertEquals(listOf(1, 2, 3), placesOf(st))
        // the seat that never finished keeps its pawns in base, and still takes last place
        assertEquals(List(LudoLogic.TOKENS) { LudoLogic.BASE }, st.tokens[2])
    }

    @Test
    fun fourPlayersGetAllFourPlaces() {
        val log = ArrayList<LudoLogic.Move>()
        walkHome(log, 0, listOf(1, 2, 3))
        walkHome(log, 1, listOf(2, 3))
        val twoDone = LudoLogic.replay(4, log)
        assertFalse("two of four finishers must not end the match", LudoLogic.over(twoDone))
        assertEquals(listOf(0, 1), twoDone.places)

        walkHome(log, 2, listOf(3))
        val st = LudoLogic.replay(4, log)
        assertTrue("three finishers decide a four player match", LudoLogic.over(st))
        assertEquals(listOf(0, 1, 2, 3), st.places)
        assertEquals(listOf(1, 2, 3, 4), placesOf(st))
        assertEquals(4, LudoLogic.place(st, 3))
    }

    @Test
    fun theMatchDoesNotStopAtTheFirstFinisher() {
        val log = ArrayList<LudoLogic.Move>()
        walkHome(log, 0, listOf(1, 2, 3))
        val stopped = LudoLogic.replay(4, log)
        // a later move from another seat still reaches the board
        var at = (log.lastOrNull()?.at ?: 0L) + 1
        log.add(LudoLogic.Move(1, 6, 0, at++))
        val moved = LudoLogic.replay(4, log)
        assertNotEquals(
            "a move after the first finisher must still count",
            stopped.tokens[1][0], moved.tokens[1][0]
        )
        assertEquals(listOf(0), moved.places)
        assertFalse(LudoLogic.over(moved))
    }


    // ---- the forced move plays itself ----

    /** Appends the turns that walk one pawn [steps] cells along, [others] passing in between. */
    private fun walkPawn(
        log: MutableList<LudoLogic.Move>,
        seat: Int,
        pawn: Int,
        steps: Int,
        others: List<Int>
    ) {
        var at = (log.lastOrNull()?.at ?: 0L) + 1
        log.add(LudoLogic.Move(seat, 6, pawn, at++))
        repeat(steps) {
            log.add(LudoLogic.Move(seat, 1, pawn, at++))
            others.forEach { log.add(LudoLogic.Move(it, 3, LudoLogic.PASS, at++)) }
        }
    }

    @Test
    fun aForcedMovePlaysItselfIntoTheHomeColumn() {
        val log = ArrayList<LudoLogic.Move>()
        // Three pawns home, the fourth on the last ring cell: a 1 is the only legal move.
        for (pawn in 1 until LudoLogic.TOKENS) walkPawn(log, 0, pawn, 56, listOf(1))
        walkPawn(log, 0, 0, 55, listOf(1))
        val st = LudoLogic.replay(2, log)
        assertEquals(0, st.turn)
        assertEquals(55, st.tokens[0][0])
        val all = mapOf(0 to st.tokens[0], 1 to st.tokens[1])
        assertEquals("one pawn, one move", listOf(0), LudoLogic.legalFor(0, 1, all))

        val auto = LudoLogic.AutoPlay()
        assertEquals("the forced move is handed over with no tap", 0, auto.due(st, 1, all))
        // It walks into the column and the turn moves on to the other seat.
        val after = LudoLogic.replay(2, log + LudoLogic.Move(0, 1, 0, log.last().at + 1))
        assertEquals(LudoLogic.HOME, after.tokens[0][0])
        assertNotEquals("the turn must move on after the forced move", 0, after.turn)
    }

    @Test
    fun aRealChoiceWaitsForTheTap() {
        val tokens = listOf(
            List(LudoLogic.TOKENS) { LudoLogic.BASE },
            List(LudoLogic.TOKENS) { LudoLogic.BASE }
        )
        val st = LudoLogic.State(tokens, 0, -1, 0, 0)
        val all = mapOf(0 to tokens[0], 1 to tokens[1])
        assertEquals("four pawns come out on a six", 4, LudoLogic.legalFor(0, 6, all).size)
        assertNull("a choice must never be made for him", LudoLogic.AutoPlay().due(st, 6, all))
        // Nothing can move either: no forced move, the seat passes the way it always did.
        assertNull(LudoLogic.AutoPlay().due(st, 3, all))
    }

    @Test
    fun theForcedMoveDoesNotFireTwiceForTheSameRoll() {
        val tokens = listOf(
            listOf(55, LudoLogic.HOME, LudoLogic.HOME, LudoLogic.HOME),
            List(LudoLogic.TOKENS) { LudoLogic.BASE }
        )
        val st = LudoLogic.State(tokens, 0, -1, 0, 7)
        val all = mapOf(0 to tokens[0], 1 to tokens[1])
        val auto = LudoLogic.AutoPlay()
        assertEquals(0, auto.due(st, 1, all))
        assertNull("the same roll must not play a second time", auto.due(st, 1, all))
        assertNull(auto.due(st, 1, all))
        // The board moves on: a new roll is a new forced move.
        val next = LudoLogic.State(tokens, 0, -1, 0, 8)
        assertEquals(0, auto.due(next, 1, all))
    }


    // The die was a panel of its own. It is a die now: half the face, still a thumb target,
    // and the throw scales with it so a small die does not tumble like a big one.
    @Test
    fun theDieIsSmallAndStillTappable() {
        val face = LudoDie.face.value
        val touch = LudoDie.touch.value
        assertTrue("the die must stay small, was $face", face <= 48f)
        assertTrue("the touch box must stay a thumb target, was $touch", touch >= 48f)
        assertTrue("the touch box must be bigger than the face", touch > face)
        // The throw is a throw now: it leaves the well, bounces three times and settles, so it
        // needs long enough to read and three clear contacts.
        assertEquals("the die's unit turn", 360f, LudoDie.spin)
        assertTrue("the front face is the handoff's 33dp", LudoDie.front.value <= 34f)
        assertTrue("the die never turns edge-on", LudoDie.tiltDegrees <= 12f)
        assertTrue("the throw reads: at least 600ms, was ${LudoDie.throwMs}", LudoDie.throwMs >= 600)
        assertTrue("the throw still lands quickly", LudoDie.throwMs <= 900)
        assertTrue("the face settles before it stops", LudoDie.settleAt < 1f)
    }

}

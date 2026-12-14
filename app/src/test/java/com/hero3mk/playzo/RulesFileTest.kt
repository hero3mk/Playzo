package com.hero3mk.playzo

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The database rules are the only authority this project has: there is no server, so the rules
 * are what stops a player writing their own XP. These tests read the published file and pin the
 * guarantees the app now depends on.
 *
 * The file is read as text, not parsed: org.json is a stub in local unit tests and throws.
 */
class RulesFileTest {

    /** The rules file lives at the repository root, and a unit test may run from the module. */
    private fun rulesFile(): File {
        System.getProperty("playzo.rules")?.let { if (File(it).isFile) return File(it) }
        var dir: File? = File("").absoluteFile
        repeat(5) {
            val d = dir ?: return@repeat
            val f = File(d, "firebase-rules.json")
            if (f.isFile) return f
            dir = d.parentFile
        }
        throw AssertionError("firebase-rules.json not found above " + File("").absolutePath)
    }

    /** The whole file on one line, so the assertions do not depend on indentation. */
    private fun compact(): String = rulesFile().readText().replace(Regex("\\s+"), "")

    @Test
    fun theProfileRefusesEveryEarnedNumber() {
        val t = compact()
        listOf("xp", "wins", "matches", "points", "perGame").forEach { key ->
            val denied = "\"$key\":{\".validate\":\"!newData.exists()\"}"
            assertTrue("the profile must refuse $key, found: $denied", t.contains(denied))
            assertTrue("a whole-profile write must also refuse $key", t.contains("hasChild('$key')"))
        }
    }

    @Test
    fun aMatchIsWrittenOnceAndNeverEdited() {
        val t = compact()
        assertTrue("a match must be write-once", t.contains("!data.exists()"))
        assertTrue(
            "a history row must be a real match shape",
            t.contains("hasChildren(['game','points','place','at'])")
        )
    }

    @Test
    fun historyIsReadableByItsOwnerAndTheirFriendsOnly() {
        val t = compact()
        assertTrue(
            "history must be gated on the friend relation, not on being signed in",
            t.contains("root.child('friends').child(\$uid).child(auth.uid).exists()")
        )
        assertTrue("the owner always reads their own history", t.contains("auth.uid===\$uid||root.child('friends')"))
        assertTrue("a stranger must not read it", !t.contains("\"history\":{\"\$uid\":{\".read\":\"auth!=null\","))
    }

    @Test
    fun aMatchMustProveTheRoomFinishedAndThatTheWriterPlayed() {
        val t = compact()
        assertTrue("the room must exist", t.contains("root.child('rooms').child(root.child('historyCodes')"))
        assertTrue("the room must be finished", t.contains(".child('meta').child('phase').val()==='result'"))
        assertTrue("the writer must have been seated", t.contains(".child('players').child(auth.uid).child('seat').isNumber()"))
        assertTrue("the row must not carry a room code", t.contains("!newData.hasChild('code')"))
        assertTrue("the code lives where only its owner can read it", t.contains("\"historyCodes\":{\"\$uid\":{\".read\":\"auth!=null&&auth.uid===\$uid\""))
    }

    @Test
    fun thePublicSummaryIsShapedButNotProven() {
        val t = compact()
        assertTrue("the summary is readable by any signed-in player", t.contains("\"summary\":{\"\$uid\":{\".read\":\"auth!=null\""))
        assertTrue("the summary must carry the four numbers", t.contains("hasChildren(['xp','matches','wins','points'])"))
    }
}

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

    @Test
    fun theRoomCannotBeTakenOverByAStranger() {
        val t = compact()
        // Creating a room: the writer names themselves host, and there is no meta yet.
        assertTrue(
            "a new room must be creatable by the player who names themselves host",
            t.contains("(!data.exists()&&newData.child('host').val()===auth.uid)")
        )
        // Every later write: the stored host, and only them.
        assertTrue(
            "the stored host must still be able to write meta",
            t.contains("(data.exists()&&data.child('host').val()===auth.uid)")
        )
        // The clause that let any signed-in user take a room whose host had no players node.
        assertTrue(
            "meta must not be writable by whoever notices the host has no players node",
            !t.contains("child('players').child(data.child('host').val()).exists()")
        )
        assertTrue(
            "the takeover clause must be gone from the room's meta rule",
            !t.contains("!root.child('rooms').child(\$code).child('players').child(data.child('host')")
        )
        // Pinned exactly, so a later edit that widens it fails here first.
        val pinned = "\"meta\":{\".write\":\"auth!=null&&((data.exists()&&data.child('host').val()===auth.uid)" +
            "||(!data.exists()&&newData.child('host').val()===auth.uid))\","
        assertTrue("the room's meta rule changed shape; it must stay the two host cases: $pinned", t.contains(pinned))
    }

    @Test
    fun aMatchInPlayKeepsItsPlayers() {
        val t = compact()
        // A seat may only be taken while the room is in the lobby. An existing seat holder may
        // still write their own seat node, which is what leaving does.
        assertTrue(
            "a new seat must need the lobby phase",
            t.contains("\"\$seat\":{\".write\":\"auth!=null&&(!data.exists()||data.val()===auth.uid)\"," +
                "\".validate\":\"!newData.exists()||(newData.val()===auth.uid&&(data.exists()||" +
                "(root.child('rooms').child(\$code).child('meta').child('phase').val()==='lobby'&&")
        )
        // A player record may be created only in the lobby; an existing one can still be edited
        // and deleted during play, which is what leaving and the in-game writes do.
        assertTrue(
            "a new player record must need the lobby phase",
            t.contains("\".write\":\"auth!=null&&auth.uid===\$uid&&(data.exists()||" +
                "root.child('rooms').child(\$code).child('meta').child('phase').val()==='lobby')\"")
        )
        // And the record has to be a real one: a name and the seat this uid actually holds.
        assertTrue(
            "a player record must carry a name",
            t.contains("newData.child('name').isString()&&newData.child('name').val().length>=1")
        )
        assertTrue(
            "a player record must carry its seat",
            t.contains("newData.child('seat').isNumber()")
        )
        assertTrue(
            "the seat named must be held by the same uid",
            t.contains("root.child('rooms').child(\$code).child('seats').child(''+newData.child('seat').val()).val()===auth.uid")
        )
    }

    @Test
    fun anAnswerBelongsToOneRoundAndOnlyTheInputPhase() {
        val t = compact()
        assertTrue(
            "an answer must name the round the room is on",
            t.contains("\$round===''+root.child('rooms').child(\$code).child('meta').child('round').val()")
        )
        assertTrue(
            "an answer may only be written while the room is taking input",
            t.contains("root.child('rooms').child(\$code).child('meta').child('phase').val()==='input'")
        )
        assertTrue(
            "an answer must come from a player of that room",
            t.contains("\".write\":\"auth!=null&&auth.uid===\$uid&&root.child('rooms').child(\$code).child('players').child(auth.uid).exists()&&root.child('rooms').child(\$code).child('meta').child('phase').val()==='input'")
        )
    }

    @Test
    fun onlyAPlayerOfTheRoomReadsItsLogs() {
        val t = compact()
        assertTrue(
            "logs must be readable by the players of that room and nobody else",
            t.contains("\"logs\":{\"\$uid\":{\".read\":\"auth!=null&&root.child('rooms').child(\$code).child('players').child(auth.uid).exists()\"")
        )
        assertTrue(
            "the old blanket read must be gone",
            !t.contains("\"logs\":{\"\$uid\":{\".read\":\"auth!=null\",")
        )
    }

    @Test
    fun aBlockedPlayerCannotWriteTheBlockersFriendList() {
        val t = compact()
        assertTrue(
            "the blocked clause must be gone from the friend-list write",
            !t.contains("root.child('blocked').child(\$uid).child(auth.uid).exists())\"")
        )
        assertTrue(
            "the owner still edits their own list",
            t.contains("\"\$other\":{\".write\":\"auth!=null&&(auth.uid===\$uid||")
        )
        assertTrue(
            "the other side may only delete, and only when they were friends",
            t.contains("(!newData.exists()&&root.child('friends').child(\$uid).child(auth.uid).exists())")
        )
        assertTrue(
            "accepting a request may still add the other side",
            t.contains("root.child('requests').child(auth.uid).child(\$uid).exists()")
        )
    }

    @Test
    fun aPhotoCannotBeAnyLength() {
        val t = compact()
        assertTrue(
            "the avatar must be capped",
            t.contains("\"photo\":{\".validate\":\"!newData.exists()||(newData.isString()&&newData.val().length<=16000)\"}")
        )
        assertTrue(
            "the banner must be capped",
            t.contains("\"bannerPhoto\":{\".validate\":\"!newData.exists()||(newData.isString()&&newData.val().length<=140000)\"}")
        )
    }

    @Test
    fun presenceIsForTheOwnerAndTheirFriendsAndStopsAtABlock() {
        val t = compact()
        assertTrue(
            "presence is the owner's, or a friend's",
            t.contains("\"presence\":{\"\$uid\":{\".read\":\"auth!=null&&(auth.uid===\$uid||(root.child('friends').child(\$uid).child(auth.uid).exists()")
        )
        assertTrue(
            "a block in either direction stops it",
            t.contains("!root.child('blocked').child(\$uid).child(auth.uid).exists()&&!root.child('blocked').child(auth.uid).child(\$uid).exists()")
        )
        assertTrue(
            "the old blanket read must be gone",
            !t.contains("\"presence\":{\"\$uid\":{\".read\":\"auth!=null\",")
        )
    }

    @Test
    fun theRoomPasswordCannotBeReadOrReplayed() {
        val t = compact()
        // The secret lives outside the room, because the room itself is readable in the lobby and
        // a child rule cannot take back a read its parent grants.
        assertTrue(
            "unlocking must be able to delete the secret",
            t.contains("\"secrets\":{\"\$code\":{\".write\":\"auth!=null&&root.child('rooms').child(\$code).child('meta').child('host').val()===auth.uid\",\".validate\":\"!newData.exists()||(newData.isString()")
        )
        assertTrue(
            "the secret must be its own node, not a field inside the room",
            t.contains("\"secrets\":{\"\$code\":{\".write\":\"auth!=null&&root.child('rooms').child(\$code).child('meta').child('host').val()===auth.uid\"")
        )
        assertTrue(
            "nobody may read the secret",
            !t.contains("\"secrets\":{\"\$code\":{\".read\"")
        )
        assertTrue(
            "nobody may read a proof either",
            !t.contains("\"proofs\":{\"\$code\":{\"\$uid\":{\".read\"")
        )
        // A joining player writes their own proof and nothing else.
        assertTrue(
            "a proof may only be written by the player it belongs to",
            t.contains("\"proofs\":{\"\$code\":{\"\$uid\":{\".write\":\"auth!=null&&auth.uid===\$uid&&root.child('secrets').child(\$code).exists()")
        )
        // The seat is the thing that is actually gated: no proof, no seat.
        assertTrue(
            "a locked room's seat needs a proof that matches the secret",
            t.contains("(!root.child('secrets').child(\$code).exists()||root.child('proofs').child(\$code).child(auth.uid).val()===root.child('secrets').child(\$code).val())")
        )
        // And the flag and salt a client needs to know a room is locked are shaped.
        assertTrue(
            "the lock flag must be a boolean",
            t.contains("\"locked\":{\".validate\":\"!newData.exists()||newData.isBoolean()\"}")
        )
        assertTrue(
            "the salt must be a bounded string",
            t.contains("\"salt\":{\".validate\":\"!newData.exists()||(newData.isString()&&newData.val().length>=8&&newData.val().length<=64)\"}")
        )
    }
}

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
    fun historyIsReadableSoDerivedNumbersWorkBetweenPlayers() {
        val uid = "\"\$uid\":"
        val read = "\"history\":{$uid{\".read\":\"auth!=null\""
        assertTrue("history must be readable by signed-in players", compact().contains(read))
    }
}

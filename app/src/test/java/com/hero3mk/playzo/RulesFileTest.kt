package com.hero3mk.playzo

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The database rules are the only authority this project has: there is no server, so the rules
 * are what stops a player writing their own XP. These tests read the published file and pin the
 * two guarantees the app now depends on.
 */
class RulesFileTest {

    private fun rules(): JSONObject {
        val candidates = listOf("../firebase-rules.json", "firebase-rules.json")
        val f = candidates.map { File(it) }.firstOrNull { it.isFile }
            ?: throw AssertionError("firebase-rules.json not found from " + File(".").absolutePath)
        return JSONObject(f.readText())
    }

    private fun at(vararg path: String): JSONObject {
        var o = rules()
        path.forEach { o = o.getJSONObject(it) }
        return o
    }

    @Test
    fun theProfileRefusesEveryEarnedNumber() {
        val profile = at("rules", "profiles", "\$uid")
        listOf("xp", "wins", "matches", "points", "perGame").forEach { key ->
            assertTrue("profile must refuse $key", profile.has(key))
            assertEquals("!newData.exists()", profile.getJSONObject(key).getString(".validate"))
        }
        val guard = profile.getString(".validate")
        listOf("xp", "wins", "matches", "points", "perGame").forEach { key ->
            assertTrue("the whole profile write must refuse $key", guard.contains(key))
        }
    }

    @Test
    fun aMatchIsWrittenOnceAndNeverEdited() {
        val code = at("rules", "history", "\$uid", "\$code")
        assertTrue(code.getString(".write").contains("!data.exists()"))
        val shape = code.getString(".validate")
        listOf("game", "points", "place", "at").forEach { key ->
            assertTrue("a history row must require $key", shape.contains(key))
        }
    }

    @Test
    fun historyIsReadableSoDerivedNumbersWorkBetweenPlayers() {
        assertEquals("auth != null", at("rules", "history", "\$uid").getString(".read"))
    }
}

package com.hero3mk.playzo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The profile node carries identity only. The rules refuse xp, wins, matches, points and
 * perGame on it, so the app must never send them: this test is what fails if one comes back.
 */
class ProfileWireTest {

    private val earned = listOf("xp", "wins", "matches", "points", "perGame")

    @Test
    fun theProfileMapCarriesNoEarnedNumbers() {
        val p = Profile(username = "youssef", avatar = 3, color = 1, frame = 2, banner = 4)
        val map = profileFields(p, "PZ-ABCD")
        earned.forEach { key ->
            assertFalse("$key must not be written to the profile", map.containsKey(key))
        }
    }

    @Test
    fun theProfileMapStillCarriesIdentity() {
        val p = Profile(username = " youssef ", avatar = 3, color = 1, frame = 2, banner = 4)
        val map = profileFields(p, "PZ-ABCD")
        assertEquals("youssef", map["username"])
        assertEquals("youssef", map["usernameLower"])
        assertEquals("PZ-ABCD", map["pid"])
        assertEquals(3, map["avatar"])
        assertEquals(4, map["banner"])
        assertTrue(map.containsKey("photo"))
    }
}

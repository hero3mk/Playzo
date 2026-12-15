package com.hero3mk.playzo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The room password. The derived key is what the database stores and compares, so it has to be
 * the real PBKDF2 and not something that merely looks like it.
 */
class RoomPassTest {

    private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }

    @Test
    fun theDerivationMatchesThePublishedVectors() {
        // PBKDF2-HMAC-SHA256, P = "password", S = "salt", dkLen = 32. These are the standard
        // vectors; a home-made function that only looks like PBKDF2 fails them.
        val p = "password".toByteArray()
        val s = "salt".toByteArray()
        assertEquals(
            "120fb6cffcf8b32c43e7225256c4f837a86548c92ccc35480805987cb70be17b",
            hex(RoomPass.pbkdf2(p, s, 1, 32))
        )
        assertEquals(
            "ae4d0c95af6b46d32d0adff928f06dd02a303f8ef3c251dfd6e2d85a95474c43",
            hex(RoomPass.pbkdf2(p, s, 2, 32))
        )
        assertEquals(
            "c5e478d59288c841aa530db6845c4c8d962893a001ce4e11a4963873aa98134a",
            hex(RoomPass.pbkdf2(p, s, 4096, 32))
        )
    }

    @Test
    fun theKeyIsDeterministicAndBelongsToItsRoom() {
        val saltA = RoomPass.newSalt()
        val saltB = RoomPass.newSalt()
        assertNotEquals("two rooms must not share a salt", saltA, saltB)
        assertEquals(
            "the same password in the same room must prove the same key",
            RoomPass.derive("1234", saltA),
            RoomPass.derive("1234", saltA)
        )
        assertNotEquals(
            "the same password in another room must not prove the same key",
            RoomPass.derive("1234", saltA),
            RoomPass.derive("1234", saltB)
        )
        assertNotEquals(
            "a different password must not prove the same key",
            RoomPass.derive("1234", saltA),
            RoomPass.derive("1235", saltA)
        )
    }

    @Test
    fun theKeyIsA32ByteBase64String() {
        val key = RoomPass.derive("1234", RoomPass.newSalt())
        assertEquals("44 base64 characters for 32 bytes", 44, key.length)
    }

    @Test
    fun theOldHashIsUnchangedSoOldRoomsStillOpen() {
        // Rooms made before the derived key carry this value in meta/pass. If it ever changes,
        // every locked room made before today stops being joinable.
        assertEquals("b8cc7f562d387ce4b35d55b5", RoomPass.legacyHash("1234"))
        assertEquals("e9d7e29ae8b6089915015e55", RoomPass.legacyHash("secret pass"))
        assertEquals("blank is no password", "", RoomPass.legacyHash("  "))
    }

    @Test
    fun aRoomIsReadByTheShapeItCarries() {
        assertEquals(
            "a locked room with a salt uses the derived key",
            RoomPass.Shape.DERIVED,
            RoomPass.shape(locked = true, salt = "c2FsdA==", oldPass = "")
        )
        assertEquals(
            "a room with only the old hash still opens the old way",
            RoomPass.Shape.LEGACY,
            RoomPass.shape(locked = false, salt = "", oldPass = "b8cc7f562d387ce4b35d55b5")
        )
        assertEquals(
            "an open room has neither",
            RoomPass.Shape.NONE,
            RoomPass.shape(locked = false, salt = "", oldPass = "")
        )
        assertEquals(
            "a room that says it is locked but has no salt cannot be checked, so it is not locked",
            RoomPass.Shape.NONE,
            RoomPass.shape(locked = true, salt = "", oldPass = "")
        )
    }

    @Test
    fun theIterationCountIsHighEnoughToBeWorthSomething() {
        assertTrue("at least 100k iterations", RoomPass.ITERATIONS >= 100_000)
    }
}

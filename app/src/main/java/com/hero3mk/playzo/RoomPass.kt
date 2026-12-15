package com.hero3mk.playzo

import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * The room password, derived on the phone.
 *
 * The value that proves a password is a PBKDF2-HMAC-SHA256 key. It is stored where nobody can
 * read it, and a joining phone proves the password by writing the same key; the database rules
 * compare the two. The rules cannot hash, so this is the strongest shape available without a
 * server: the stored key cannot be read and taken away, and it cannot be replayed by anyone who
 * has not computed it from the password. What it does not stop is guessing online, because with
 * no server there is no rate limit.
 */
object RoomPass {

    /** Iterations on the phone: slow enough to matter, fast enough not to be felt when joining. */
    const val ITERATIONS = 120_000

    /** The derived key is 32 bytes, which is 44 base64 characters. */
    const val KEY_BYTES = 32

    /** A fresh per-room salt, so the same password in two rooms gives two different keys. */
    fun newSalt(): String {
        val b = ByteArray(16)
        java.security.SecureRandom().nextBytes(b)
        return encode(b)
    }

    /** The key a phone stores and proves for [raw] in a room salted with [saltB64]. */
    fun derive(raw: String, saltB64: String, iterations: Int = ITERATIONS): String {
        val salt = decode(saltB64)
        val key = pbkdf2(raw.trim().toByteArray(Charsets.UTF_8), salt, iterations, KEY_BYTES)
        return encode(key)
    }

    /**
     * PBKDF2 with HMAC-SHA256, written out because the platform's PBKDF2WithHmacSHA256 only
     * exists from API 26 and this app runs from 24. Checked against the published vectors.
     */
    fun pbkdf2(password: ByteArray, salt: ByteArray, iterations: Int, keyLen: Int): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(password, "HmacSHA256"))
        val out = ByteArray(keyLen)
        val block = ByteArray(salt.size + 4)
        System.arraycopy(salt, 0, block, 0, salt.size)
        var blockIndex = 1
        var offset = 0
        while (offset < keyLen) {
            block[salt.size] = (blockIndex ushr 24).toByte()
            block[salt.size + 1] = (blockIndex ushr 16).toByte()
            block[salt.size + 2] = (blockIndex ushr 8).toByte()
            block[salt.size + 3] = blockIndex.toByte()
            var u = mac.doFinal(block)
            val acc = u.copyOf()
            var i = 1
            while (i < iterations) {
                u = mac.doFinal(u)
                for (k in acc.indices) acc[k] = (acc[k].toInt() xor u[k].toInt()).toByte()
                i++
            }
            val take = minOf(acc.size, keyLen - offset)
            System.arraycopy(acc, 0, out, offset, take)
            offset += take
            blockIndex++
        }
        return out
    }

    /**
     * The hash older rooms carry in `meta/pass`: SHA-256 of "playzo:" + password, first 24 hex
     * characters. Kept only so a room made before the derived key existed can still be joined.
     */
    fun legacyHash(raw: String): String {
        if (raw.isBlank()) return ""
        val md = MessageDigest.getInstance("SHA-256")
        val bytes = md.digest(("playzo:" + raw.trim()).toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }.take(24)
    }

    /**
     * Standard base64, written here rather than taken from the platform: android.util.Base64 is
     * a stub in local unit tests, and the derivation has to be testable off the device.
     */
    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

    fun encode(b: ByteArray): String {
        val sb = StringBuilder((b.size + 2) / 3 * 4)
        var i = 0
        while (i < b.size) {
            val b0 = b[i].toInt() and 0xFF
            val b1 = if (i + 1 < b.size) b[i + 1].toInt() and 0xFF else 0
            val b2 = if (i + 2 < b.size) b[i + 2].toInt() and 0xFF else 0
            sb.append(ALPHABET[b0 ushr 2])
            sb.append(ALPHABET[((b0 and 0x03) shl 4) or (b1 ushr 4)])
            sb.append(if (i + 1 < b.size) ALPHABET[((b1 and 0x0F) shl 2) or (b2 ushr 6)] else '=')
            sb.append(if (i + 2 < b.size) ALPHABET[b2 and 0x3F] else '=')
            i += 3
        }
        return sb.toString()
    }

    fun decode(s: String): ByteArray {
        val clean = s.trim().filter { it != '=' && it != '\n' && it != '\r' }
        val out = ByteArray(clean.length * 3 / 4)
        var acc = 0
        var bits = 0
        var o = 0
        for (ch in clean) {
            val v = ALPHABET.indexOf(ch)
            if (v < 0) continue
            acc = (acc shl 6) or v
            bits += 6
            if (bits >= 8) {
                bits -= 8
                out[o++] = ((acc ushr bits) and 0xFF).toByte()
            }
        }
        return if (o == out.size) out else out.copyOf(o)
    }

    /** Which password a room is using, decided from what its meta carries. */
    enum class Shape { NONE, DERIVED, LEGACY }

    fun shape(locked: Boolean, salt: String, oldPass: String): Shape = when {
        locked && salt.isNotBlank() -> Shape.DERIVED
        oldPass.isNotBlank() -> Shape.LEGACY
        else -> Shape.NONE
    }
}

package com.hero3mk.playzo

import kotlin.random.Random

/**
 * Room codes and player IDs are different things and look similar enough to be confused, which
 * is how a correct code ends up rejected. One function builds a code and the same one reads it,
 * so the two can never drift apart again.
 *
 * A room code is four characters from [ALPHABET], which has no digits and no look-alike letters
 * (no I, no O, no 1, no 0). A player ID is "PZ-" followed by four characters that may include
 * digits, so a player ID typed into the code box is recognised and said out loud instead of
 * being silently cut into something that cannot exist.
 */
object RoomCode {

    /** No digits, no I, no O: nothing that can be misread as another character. */
    const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ"

    fun generate(random: Random = Random.Default): String {
        val sb = StringBuilder(4)
        repeat(4) { sb.append(ALPHABET[random.nextInt(ALPHABET.length)]) }
        return sb.toString()
    }

    /**
     * Whatever was typed, as the code it means: the PZ- prefix dropped if it is there, the dash
     * ignored, uppercase, letters and digits kept, four of them. A real code that happens to
     * start with PZ keeps its letters, because only a prefix with a dash or a longer string is
     * treated as a player ID.
     */
    fun normalise(raw: String): String {
        var t = raw.trim().uppercase()
        if (t.startsWith("PZ-")) t = t.substring(3)
        else if (t.startsWith("PZ") && t.count { it.isLetterOrDigit() } > 4) t = t.substring(2)
        return t.filter { it.isLetterOrDigit() }.take(4)
    }

    /**
     * Whatever was typed, as a player ID: uppercase, the PZ- prefix put back on, letters and
     * digits only. So "pz3saj", "PZ-3SAJ" and " 3saj " all mean the same player, and the field
     * that adds a friend can find them however they were written down. Empty when the input
     * cannot be an ID at all.
     */
    fun normalisePid(raw: String): String {
        var t = raw.trim().uppercase()
        if (t.startsWith("PZ-")) t = t.substring(3) else if (t.startsWith("PZ")) t = t.substring(2)
        val body = t.filter { it.isLetterOrDigit() }
        return if (body.length == 4) "PZ-" + body else ""
    }

    /** True when what was typed is a player ID rather than a room code. */
    fun looksLikePlayerId(raw: String): Boolean {
        val t = raw.trim().uppercase()
        if (t.startsWith("PZ-")) return true
        return t.count { it.isLetterOrDigit() } > 4
    }
}

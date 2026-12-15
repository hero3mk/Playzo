package com.hero3mk.playzo

/**
 * The player's own record. Stored on the phone first so the profile works with no network,
 * and mirrored to the server when accounts land.
 */
data class Profile(
    val username: String = "",
    val avatar: Int = 0,
    val color: Int = 0,
    val frame: Int = 0,
    val banner: Int = 0,
    /** The player's own photo and banner as compressed base64 JPEG, empty when not set. */
    val photo: String = "",
    val bannerPhoto: String = ""
)
// The profile is identity only, on purpose. XP, wins, matches, points and the per-game record
// used to live here, which made them numbers the player's own phone could write. They are now
// derived from history by statsFrom(), and the database rules refuse them on the profile.

data class GameStat(val matches: Int = 0, val wins: Int = 0, val points: Int = 0)

data class MatchEntry(
    /** The key this match is stored under, from historyKey(). Not the room code. */
    val key: String,
    val game: String,
    val points: Int,
    val place: Int,
    val players: Int,
    val at: Long
)

data class RecentPlayer(val uid: String, val name: String, val at: Long)

/** Avatar presets. No uploads: the free plan has no file storage, so identity is drawn. */
val AVATAR_GLYPHS = listOf("★", "◆", "✦", "☾", "♠", "♣", "♥", "♦", "▲", "●", "✚", "⚡")

val AVATAR_COLORS = listOf(
    0xFF873BFF, // purple
    0xFF36D9FF, // cyan
    0xFFFF6B8A, // rose
    0xFF3BD9A0, // mint
    0xFFFFB13B, // amber
    0xFF6B8AFF, // blue
    0xFFBD75FF, // neon purple
    0xFFB8B2D0  // moon grey
)

/** Frame styles around the avatar: plain, rings, arcs, hex, dashed, glow, particles, portal. */
val AVATAR_FRAMES = 10

/**
 * A few frames are earned rather than free: they need a badge behind them, so they mean
 * something when another player sees one.
 */
fun frameLocked(frame: Int, stats: PlayerStats): Boolean = when (frame) {
    7 -> !Achievements.done(stats, Achievements.all.first { it.id == "level_five" })
    8 -> !Achievements.done(stats, Achievements.all.first { it.id == "ten_wins" })
    9 -> !Achievements.done(stats, Achievements.all.first { it.id == "fifty_matches" })
    else -> false
}

/** What a locked frame asks for, in the player's language. */
fun frameRequirement(frame: Int, ar: Boolean): String = when (frame) {
    7 -> if (ar) "المستوى ٥" else "Level 5"
    8 -> if (ar) "١٠ انتصارات" else "10 wins"
    9 -> if (ar) "٥٠ مباراة" else "50 matches"
    else -> ""
}

/**
 * A short, stable player id shown to other people. Derived from the Firebase uid so it is
 * the same on every phone and never changes, and short enough to read out loud.
 */
fun playerId(uid: String?): String {
    if (uid.isNullOrBlank()) return "PZ-????"
    var h = 0x811C9DC5.toInt() // FNV-1a 32 bit
    for (c in uid) {
        h = h xor c.code
        h *= 16777619
    }
    val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    var v = h.toLong() and 0xFFFFFFFFL
    val sb = StringBuilder("PZ-")
    repeat(4) {
        sb.append(alphabet[(v % alphabet.length).toInt()])
        v /= alphabet.length
    }
    return sb.toString()
}

/** A fresh player ID, for the rare case where the derived one is already taken. */
fun freshPlayerId(random: kotlin.random.Random = kotlin.random.Random.Default): String {
    val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    val sb = StringBuilder("PZ-")
    repeat(4) { sb.append(alphabet[random.nextInt(alphabet.length)]) }
    return sb.toString()
}

/** XP needed to have reached [level], cumulative from level 1. */
fun xpForLevel(level: Int): Int {
    if (level <= 1) return 0
    val n = level - 1
    return 100 * n + 20 * n * (n - 1)
}

/** Level for a total XP amount. Level 1 starts at zero XP. */
fun levelFor(xp: Int): Int {
    var lvl = 1
    while (lvl < 99 && xp >= xpForLevel(lvl + 1)) lvl++
    return lvl
}

/** 0f..1f progress inside the current level. */
fun levelProgress(xp: Int): Float {
    val lvl = levelFor(xp)
    val from = xpForLevel(lvl)
    val to = xpForLevel(lvl + 1)
    if (to <= from) return 0f
    return ((xp - from).toFloat() / (to - from).toFloat()).coerceIn(0f, 1f)
}

/** XP earned by one finished match: showing up, scoring, and winning. */
fun xpForMatch(points: Int, place: Int): Int {
    val base = 20
    val scored = (points / 10).coerceIn(0, 30)
    val win = if (place == 1) 50 else 0
    return base + scored + win
}

/**
 * Usernames: 3 to 16 characters, letters, digits, underscore, and single spaces between words.
 * A name like "Youssef Emad" or "يوسف عماد" is a name, not an error: the space was refused
 * before, so a correct name was told it had characters that are not allowed.
 */
fun usernameProblem(raw: String): String? {
    val v = usernameKey(raw)
    if (v.length < 3) return "short"
    if (v.length > 16) return "long"
    if (!v.all { it.isLetterOrDigit() || it == '_' || it == ' ' }) return "chars"
    return null
}

/**
 * The one spelling of a name, used for the claim and for every lookup, so "Youssef  Emad" and
 * "youssef emad" are the same player and nobody can hold two names that look alike.
 */
fun usernameKey(raw: String): String =
    raw.trim().replace(Regex("\\s+"), " ").lowercase()

/**
 * True when a profile write has been overtaken by a newer one. The database keeps the last write
 * to land, not the newest profile, so an overtaken write must send the newest one again instead
 * of leaving the account with two names: one on the phone and one in the database.
 */
fun profileIsStale(writeSeq: Int, latestSeq: Int): Boolean = writeSeq != latestSeq

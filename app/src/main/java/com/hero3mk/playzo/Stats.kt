package com.hero3mk.playzo

/**
 * What a player has earned, worked out from their match history every time it is shown.
 *
 * Nothing here is stored. A stored total is a number the player's own phone can write, and this
 * project has no server to check it. History is the only record, the rules let it be written
 * once per match and never edited, and every figure below is a pure function of it.
 */
data class PlayerStats(
    val xp: Int = 0,
    val matches: Int = 0,
    val wins: Int = 0,
    val points: Int = 0,
    val perGame: Map<String, GameStat> = emptyMap()
) {
    val level: Int get() = levelFor(xp)
}

/** The one place a player's numbers come from: same history in, same numbers out, on every phone. */
fun statsFrom(history: List<MatchEntry>): PlayerStats {
    if (history.isEmpty()) return PlayerStats()
    var xp = 0
    var wins = 0
    var points = 0
    val per = LinkedHashMap<String, GameStat>()
    for (m in history) {
        val won = if (m.place == 1) 1 else 0
        xp += xpForMatch(m.points, m.place)
        wins += won
        points += m.points
        val cur = per[m.game] ?: GameStat()
        per[m.game] = GameStat(cur.matches + 1, cur.wins + won, cur.points + m.points)
    }
    return PlayerStats(xp, history.size, wins, points, per)
}

/**
 * The key one match is stored under. It is derived from the room code and the player, so the same
 * room always lands on the same key and a replay cannot add a second row, while the code itself
 * never appears in the row a friend can read. A four letter code is a small space: this hides the
 * code from a casual reader, not from someone determined to guess a million times.
 */
fun historyKey(uid: String, code: String): String {
    val md = java.security.MessageDigest.getInstance("SHA-256")
    val digest = md.digest(("$uid:$code").toByteArray())
    val sb = StringBuilder()
    for (i in 0 until 8) sb.append("%02x".format(digest[i]))
    return sb.toString()
}

/**
 * The list with one more match, unless this phone already recorded that room. Replaying the same
 * finished room therefore adds no second row and no second XP credit.
 */
fun recordOnce(existing: List<MatchEntry>, entry: MatchEntry): List<MatchEntry> =
    if (existing.any { it.key == entry.key }) existing else listOf(entry) + existing

/**
 * One row of a history node, or null when the row is not a usable match. The rules only accept
 * rows of this shape; this is the second line of defence for a row written by an older build.
 */
fun matchEntry(
    key: String,
    game: String?,
    points: Long?,
    place: Long?,
    players: Long?,
    at: Long?
): MatchEntry? {
    if (key.isBlank() || game.isNullOrBlank()) return null
    val p = place ?: return null
    if (p < 1L) return null
    return MatchEntry(
        key = key,
        game = game,
        points = (points ?: 0L).coerceAtLeast(0L).toInt(),
        place = p.toInt(),
        players = (players ?: 0L).toInt(),
        at = at ?: 0L
    )
}

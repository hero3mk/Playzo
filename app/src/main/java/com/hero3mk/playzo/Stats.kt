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

/**
 * One player as anybody may see them: the name and picture from their profile, the numbers from
 * their public summary. Their match history is not here on purpose: it stays friends-only, so a
 * stranger sees the summary and nothing else.
 */
data class PlayerCard(
    val uid: String,
    val name: String,
    val pid: String,
    val avatar: Int,
    val color: Int,
    val frame: Int,
    val photo: String = "",
    val banner: Int = 0,
    val bannerPhoto: String = "",
    val stats: PlayerStats = PlayerStats(),
    val friend: Boolean = false,
    /** True when the card is the player holding the phone: you cannot add yourself. */
    val self: Boolean = false
) {
    val level: Int get() = stats.level
    /** What the avatar needs to draw the same picture the player chose for themselves. */
    fun look(): Profile = Profile(
        username = name,
        avatar = avatar,
        color = color,
        frame = frame,
        banner = banner,
        photo = photo,
        bannerPhoto = bannerPhoto
    )
}

/**
 * Builds the card from what the database returned, with no assumptions: a missing profile still
 * gives a name to show, a missing summary gives zeros rather than a failure, and a name that is
 * blank falls back to the player id so a card is never nameless.
 */
fun playerCardOf(
    uid: String,
    profile: Map<*, *>?,
    summary: Map<*, *>?,
    friend: Boolean,
    self: Boolean = false
): PlayerCard {
    fun str(k: String): String = (profile?.get(k) as? String) ?: ""
    fun num(k: String): Int = when (val v = summary?.get(k)) {
        is Number -> v.toInt()
        is String -> v.toIntOrNull() ?: 0
        else -> 0
    }
    val name = str("username").trim()
    val pid = str("pid").trim()
    return PlayerCard(
        uid = uid,
        name = name.ifBlank { pid.ifBlank { uid.take(6) } },
        pid = pid,
        avatar = (profile?.get("avatar") as? Number)?.toInt() ?: 0,
        color = (profile?.get("color") as? Number)?.toInt() ?: 0,
        frame = (profile?.get("frame") as? Number)?.toInt() ?: 0,
        photo = str("photo"),
        banner = (profile?.get("banner") as? Number)?.toInt() ?: 0,
        bannerPhoto = str("bannerPhoto"),
        stats = PlayerStats(
            xp = num("xp"),
            matches = num("matches"),
            wins = num("wins"),
            points = num("points")
        ),
        friend = friend,
        self = self
    )
}

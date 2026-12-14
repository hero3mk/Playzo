package com.hero3mk.playzo

/** Number of Stop categories (اسم، حيوان، نبات، جماد، بلاد). */
const val CATS = 5

/** Rounds in one Stop match. */
const val ROUNDS = 3

/** Seconds a Stop round lasts. */
const val ROUND_SECONDS = 60

data class Player(
    val uid: String,
    val name: String,
    val seat: Int,
    /** Everything else that player wrote about themselves in this room (moves, picks, letters). */
    val extra: Map<String, String> = emptyMap()
) {
    fun get(key: String): String = extra[key] ?: ""
}

/**
 * A snapshot of one room as every phone sees it.
 *
 * phases: "lobby", "input", "review", "result"
 */
/** One chat line. Written by its author, read by the room. */
data class ChatMsg(val uid: String, val name: String, val text: String, val at: Long)

data class Room(
    val code: String,
    val host: String,
    val game: String,
    val phase: String,
    val round: Int,
    val rounds: Int,
    val letter: String,
    val endsAt: Long,
    val players: List<Player>,
    val answers: Map<String, List<String>>,
    val marks: Map<Int, Map<String, List<Int>>>,
    /** Free-form shared board data some games need, such as the drawing strokes. */
    val draw: String = "",
    /** Room chat, oldest first. Each player's messages live under their own seat. */
    val chat: List<ChatMsg> = emptyList(),
    /** When a countdown to the match ends, 0 when none is running. */
    val countdown: Long = 0L,
    /** Players the host has removed; their own client takes them out of the room. */
    val kicked: Set<String> = emptySet(),
    /** Who each removed player was, so the host can put them back by name. */
    val kickedNames: Map<String, String> = emptyMap(),
    /** Hash of the room password, empty when the room is open. */
    val pass: String = "",
    /** Every other field the host wrote into meta, for the games that need their own state. */
    val meta: Map<String, String> = emptyMap(),
    /**
     * Move logs, per player and per game, kept outside the player node on purpose: a log has to
     * be append-only and undeletable mid-match, and a rule on a child path cannot take back a
     * write its parent allows.
     */
    val logs: Map<String, Map<String, String>> = emptyMap(),
    /**
     * The die the room is holding: the face, the seat that rolled it, and the move index it
     * belongs to. Kept in the room rather than in a player's own node so the board reads one
     * value that nobody can rewrite afterwards.
     */
    val dieV: Int = 0,
    val dieSeat: Int = -1,
    val dieN: Int = -1
) {
    fun player(uid: String?): Player? = players.firstOrNull { it.uid == uid }

    fun totalFor(uid: String): Int = marks.values.sumOf { m -> (m[uid] ?: emptyList()).sum() }

    fun myAnswers(uid: String?): List<String> = answers[uid] ?: List(CATS) { "" }

    fun marksFor(round: Int, uid: String): List<Int> = marks[round]?.get(uid) ?: List(CATS) { 0 }

    /** The move log a player wrote for one game, empty when they have not written one. */
    fun log(uid: String, key: String): String = logs[uid]?.get(key) ?: ""

    fun playerBySeat(seat: Int): Player? = players.firstOrNull { it.seat == seat }

    fun ordered(): List<Player> = players.sortedBy { it.seat }
}

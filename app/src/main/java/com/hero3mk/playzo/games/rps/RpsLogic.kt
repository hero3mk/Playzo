package com.hero3mk.playzo.games.rps

/** Rock, paper, scissors. Pure logic, unit tested. */
object RpsLogic {

    val PICKS = listOf("r", "p", "s")

    /** 1 when [a] wins, -1 when [b] wins, 0 for a draw. */
    fun compare(a: String, b: String): Int {
        if (a == b) return 0
        val wins = (a == "r" && b == "s") || (a == "p" && b == "r") || (a == "s" && b == "p")
        return if (wins) 1 else -1
    }

    fun randomPick(): String = PICKS.random()

    /** The practice opponent beats the player's last pick half the time. */
    fun aiPick(playerLast: String?): String {
        if (playerLast == null) return randomPick()
        val beats = mapOf("r" to "p", "p" to "s", "s" to "r")
        return if (Math.random() < 0.5) beats[playerLast] ?: randomPick() else randomPick()
    }
}

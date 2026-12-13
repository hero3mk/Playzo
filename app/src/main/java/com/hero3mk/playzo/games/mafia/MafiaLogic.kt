package com.hero3mk.playzo.games.mafia

import kotlin.random.Random

/**
 * Mafia, the party game: secret roles, a night kill, a day of arguing, then a vote.
 * Pure logic, no UI, so every rule can be unit tested. Seats are 0..n-1.
 */
object MafiaLogic {

    enum class Role { Mafia, Doctor, Detective, Citizen }

    const val MIN = 5
    const val MAX = 8

    /** How many mafia a table of [players] gets: two from seven players up. */
    fun mafiaCount(players: Int): Int = if (players >= 7) 2 else 1

    /**
     * The role for every seat, decided by [seed] so every phone at the table works out the
     * same table without anybody writing the roles down.
     */
    fun roles(seed: Int, players: Int): List<Role> {
        val n = players.coerceIn(MIN, MAX)
        val list = ArrayList<Role>(n)
        repeat(mafiaCount(n)) { list.add(Role.Mafia) }
        list.add(Role.Doctor)
        if (n >= 6) list.add(Role.Detective)
        while (list.size < n) list.add(Role.Citizen)
        // Fisher-Yates from the seed: same seed, same table, on every phone.
        val rnd = Random(seed)
        for (i in list.indices.reversed()) {
            val j = rnd.nextInt(i + 1)
            val t = list[i]
            list[i] = list[j]
            list[j] = t
        }
        return list
    }

    fun roleOf(seed: Int, players: Int, seat: Int): Role =
        roles(seed, players).getOrNull(seat) ?: Role.Citizen

    fun mafiaSeats(seed: Int, players: Int): List<Int> =
        roles(seed, players).indices.filter { roles(seed, players)[it] == Role.Mafia }

    fun alive(players: Int, dead: Set<Int>): List<Int> =
        (0 until players).filter { it !in dead }

    /**
     * Who the mafia kill tonight. Each mafia picks; the pick with the most votes wins, and a
     * tie goes to the lowest seat so the result is never a coin toss on one phone.
     */
    fun nightTarget(picks: Map<Int, Int>, mafia: List<Int>): Int? {
        val mine = mafia.mapNotNull { picks[it] }
        if (mine.isEmpty()) return null
        val counts = mine.groupingBy { it }.eachCount()
        val best = counts.values.max()
        val tied = counts.filter { it.value == best }.keys
        return tied.minOrNull()
    }

    /** True when the doctor covered the mafia's target, so nobody dies tonight. */
    fun saved(target: Int?, doctorPick: Int?): Boolean =
        target != null && doctorPick != null && target == doctorPick

    /** The seat the vote removes: most votes, and a tie removes nobody. */
    fun voteOut(votes: Map<Int, Int>, aliveSeats: List<Int>): Int? {
        val counted = votes.filterKeys { it in aliveSeats }.filterValues { it in aliveSeats }
        if (counted.isEmpty()) return null
        val counts = counted.values.groupingBy { it }.eachCount()
        val best = counts.values.max()
        val tied = counts.filter { it.value == best }.keys
        return if (tied.size == 1) tied.first() else null
    }

    /**
     * 0 while the game runs, 1 when the mafia win, 2 when the town wins.
     * The mafia win as soon as they are at least as many as everybody else.
     */
    fun winner(seed: Int, players: Int, dead: Set<Int>): Int {
        val roles = roles(seed, players)
        val aliveSeats = alive(players, dead)
        val mafia = aliveSeats.count { roles[it] == Role.Mafia }
        val others = aliveSeats.size - mafia
        return when {
            mafia == 0 -> 2
            mafia >= others -> 1
            else -> 0
        }
    }

    /** What the detective learns about [seat]: true when that seat is mafia. */
    fun isMafia(seed: Int, players: Int, seat: Int): Boolean =
        roleOf(seed, players, seat) == Role.Mafia

    fun roleNameAr(r: Role): String = when (r) {
        Role.Mafia -> "مافيا"
        Role.Doctor -> "دكتور"
        Role.Detective -> "محقق"
        Role.Citizen -> "مواطن"
    }

    fun roleNameEn(r: Role): String = when (r) {
        Role.Mafia -> "Mafia"
        Role.Doctor -> "Doctor"
        Role.Detective -> "Detective"
        Role.Citizen -> "Citizen"
    }

    fun roleGoalAr(r: Role): String = when (r) {
        Role.Mafia -> "اقتل كل واحد مش معاك من غير ما يكتشفوك."
        Role.Doctor -> "اختار واحد كل ليلة تنقذه من القتل."
        Role.Detective -> "حقّق في واحد كل ليلة واعرف إذا كان مافيا."
        Role.Citizen -> "ناقش وصوّت، وشيل المافيا كلها."
    }

    fun roleGoalEn(r: Role): String = when (r) {
        Role.Mafia -> "Kill the town one by one without being found out."
        Role.Doctor -> "Pick one player each night to save from the kill."
        Role.Detective -> "Check one player each night and learn if they are mafia."
        Role.Citizen -> "Argue and vote, and remove every mafia."
    }
}

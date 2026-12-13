package com.hero3mk.playzo

import java.util.Calendar

/** What a challenge counts. Everything comes from the match history the phone already keeps. */
enum class CMetric { Matches, Wins, Points, Games }

data class Challenge(
    val id: String,
    val ar: String,
    val en: String,
    val goal: Int,
    val metric: CMetric,
    val daily: Boolean
)

/**
 * Daily and weekly challenges, and the win streak. Nothing is stored twice: a challenge is a
 * rule over the match history inside its own day or week, so it can never drift out of date.
 */
object Challenges {

    val all: List<Challenge> = listOf(
        Challenge("d_play2", "العب مباراتين النهاردة", "Play 2 matches today", 2, CMetric.Matches, true),
        Challenge("d_win1", "اكسب مباراة النهاردة", "Win a match today", 1, CMetric.Wins, true),
        Challenge("d_points30", "اجمع ٣٠ نقطة النهاردة", "Score 30 points today", 30, CMetric.Points, true),
        Challenge("d_games2", "العب لعبتين مختلفتين النهاردة", "Play 2 different games today", 2, CMetric.Games, true),
        Challenge("w_play10", "العب ١٠ مباريات الأسبوع ده", "Play 10 matches this week", 10, CMetric.Matches, false),
        Challenge("w_win4", "اكسب ٤ مباريات الأسبوع ده", "Win 4 matches this week", 4, CMetric.Wins, false),
        Challenge("w_points200", "اجمع ٢٠٠ نقطة الأسبوع ده", "Score 200 points this week", 200, CMetric.Points, false),
        Challenge("w_games5", "العب ٥ ألعاب مختلفة الأسبوع ده", "Play 5 different games this week", 5, CMetric.Games, false)
    )

    fun reward(c: Challenge): Int = if (c.daily) 40 else 100

    /** Midnight today, or midnight on the first day of this week (Monday). */
    fun windowStart(daily: Boolean, now: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = now
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        if (!daily) {
            val dow = cal.get(Calendar.DAY_OF_WEEK)
            val back = if (dow == Calendar.SUNDAY) 6 else dow - Calendar.MONDAY
            cal.add(Calendar.DAY_OF_MONTH, -back)
        }
        return cal.timeInMillis
    }

    /** A stable key for this day or week, so a claim can never count twice. */
    fun periodKey(daily: Boolean, now: Long): String {
        val cal = Calendar.getInstance()
        cal.timeInMillis = windowStart(daily, now)
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return if (daily) "d$y-$m-$d" else "w$y-$m-$d"
    }

    fun value(history: List<MatchEntry>, c: Challenge, now: Long): Int {
        val from = windowStart(c.daily, now)
        val inside = history.filter { it.at >= from }
        return when (c.metric) {
            CMetric.Matches -> inside.size
            CMetric.Wins -> inside.count { it.place == 1 }
            CMetric.Points -> inside.sumOf { it.points }
            CMetric.Games -> inside.map { it.game }.distinct().size
        }
    }

    fun done(history: List<MatchEntry>, c: Challenge, now: Long): Boolean =
        value(history, c, now) >= c.goal

    fun progress(history: List<MatchEntry>, c: Challenge, now: Long): Float =
        (value(history, c, now).toFloat() / c.goal.toFloat()).coerceIn(0f, 1f)

    /** Wins in a row right now, and the best run ever, from the same history. */
    fun streak(history: List<MatchEntry>): Pair<Int, Int> {
        val ordered = history.sortedBy { it.at }
        var best = 0
        var run = 0
        ordered.forEach { m ->
            if (m.place == 1) {
                run++
                if (run > best) best = run
            } else {
                run = 0
            }
        }
        var current = 0
        for (m in ordered.reversed()) {
            if (m.place == 1) current++ else break
        }
        return current to best
    }
}

package com.hero3mk.playzo

/**
 * Achievements are derived, never stored: each one is a rule over the profile the player
 * already has, so there is nothing to keep in sync and nothing can drift out of date.
 */
data class Achievement(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val descAr: String,
    val descEn: String,
    val goal: Int,
    val metric: Metric,
    val glyph: String
)

enum class Metric { Matches, Wins, Xp, GamesPlayed, Points, Level }

object Achievements {

    val all: List<Achievement> = listOf(
        Achievement("first_match", "أول مباراة", "First match", "العب مباراة واحدة", "Play one match", 1, Metric.Matches, "◆"),
        Achievement("ten_matches", "١٠ مباريات", "Ten matches", "العب ١٠ مباريات", "Play 10 matches", 10, Metric.Matches, "◆"),
        Achievement("fifty_matches", "٥٠ مباراة", "Fifty matches", "العب ٥٠ مباراة", "Play 50 matches", 50, Metric.Matches, "◆"),
        Achievement("first_win", "أول فوز", "First win", "اكسب مباراة واحدة", "Win one match", 1, Metric.Wins, "★"),
        Achievement("ten_wins", "١٠ انتصارات", "Ten wins", "اكسب ١٠ مباريات", "Win 10 matches", 10, Metric.Wins, "★"),
        Achievement("twentyfive_wins", "٢٥ انتصار", "Twenty five wins", "اكسب ٢٥ مباراة", "Win 25 matches", 25, Metric.Wins, "★"),
        Achievement("explorer", "مستكشف", "Explorer", "العب ٥ ألعاب مختلفة", "Play 5 different games", 5, Metric.GamesPlayed, "✦"),
        Achievement("collector", "جامع الألعاب", "Game collector", "العب ٨ ألعاب مختلفة", "Play 8 different games", 8, Metric.GamesPlayed, "✦"),
        Achievement("level_five", "المستوى ٥", "Level 5", "اوصل للمستوى ٥", "Reach level 5", 5, Metric.Level, "▲"),
        Achievement("level_ten", "المستوى ١٠", "Level 10", "اوصل للمستوى ١٠", "Reach level 10", 10, Metric.Level, "▲"),
        Achievement("hundred_points", "١٠٠ نقطة", "Hundred points", "اجمع ١٠٠ نقطة", "Collect 100 points", 100, Metric.Points, "●"),
        Achievement("five_hundred_points", "٥٠٠ نقطة", "Five hundred points", "اجمع ٥٠٠ نقطة", "Collect 500 points", 500, Metric.Points, "●"),
        Achievement("two_thousand_xp", "٢٠٠٠ خبرة", "Two thousand XP", "اجمع ٢٠٠٠ نقطة خبرة", "Earn 2000 XP", 2000, Metric.Xp, "✚")
    )

    fun value(s: PlayerStats, a: Achievement): Int = when (a.metric) {
        Metric.Matches -> s.matches
        Metric.Wins -> s.wins
        Metric.GamesPlayed -> s.perGame.count { it.value.matches > 0 }
        Metric.Points -> s.points
        Metric.Xp -> s.xp
        Metric.Level -> levelFor(s.xp)
    }

    fun done(s: PlayerStats, a: Achievement): Boolean = value(s, a) >= a.goal

    /** 0..1, for the bar under a locked badge. */
    fun progress(s: PlayerStats, a: Achievement): Float =
        (value(s, a).toFloat() / a.goal.toFloat()).coerceIn(0f, 1f)

    fun unlocked(s: PlayerStats): List<Achievement> = all.filter { done(s, it) }

    fun locked(s: PlayerStats): List<Achievement> = all.filter { !done(s, it) }

    /** The closest one to finishing, for the profile's next-goal line. */
    fun next(s: PlayerStats): Achievement? =
        locked(s).maxByOrNull { progress(s, it) }

    fun count(s: PlayerStats): Int = unlocked(s).size
}

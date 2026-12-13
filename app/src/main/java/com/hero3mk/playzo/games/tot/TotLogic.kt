package com.hero3mk.playzo.games.tot

/** This or That: quick pairs, and the point goes to whoever agrees with the crowd. */
object TotLogic {

    data class Duo(val aAr: String, val aEn: String, val bAr: String, val bEn: String)

    val PAIRS = listOf(
        Duo("بحر", "Sea", "جبل", "Mountain"),
        Duo("قهوة", "Coffee", "شاي", "Tea"),
        Duo("ليل", "Night", "نهار", "Day"),
        Duo("حلو", "Sweet", "مالح", "Savoury"),
        Duo("فيلم", "Film", "مسلسل", "Series"),
        Duo("صيف", "Summer", "شتا", "Winter"),
        Duo("مدينة", "City", "ريف", "Countryside"),
        Duo("كتاب", "Book", "بودكاست", "Podcast"),
        Duo("قط", "Cat", "كلب", "Dog"),
        Duo("فطار", "Breakfast", "عشا", "Dinner"),
        Duo("مشي", "Walking", "سواقة", "Driving"),
        Duo("ماضي", "Past", "مستقبل", "Future")
    )

    fun pair(round: Int): Duo = PAIRS[Math.floorMod(round - 1, PAIRS.size)]

    fun counts(votes: Map<String, String>): Pair<Int, Int> =
        votes.values.count { it == "a" } to votes.values.count { it == "b" }

    /** A point for everyone on the side the room mostly picked. A tie gives nobody one. */
    fun majorityPoints(votes: Map<String, String>): Map<String, Int> {
        val a = votes.filterValues { it == "a" }.keys
        val b = votes.filterValues { it == "b" }.keys
        if (a.isEmpty() || b.isEmpty() || a.size == b.size) return emptyMap()
        val big = if (a.size > b.size) a else b
        return big.associateWith { 1 }
    }
}

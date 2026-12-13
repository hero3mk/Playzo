package com.hero3mk.playzo.games.tot

/** This or That: quick pairs, and the point goes to whoever agrees with the crowd. */
object TotLogic {

    data class Pair(val aAr: String, val aEn: String, val bAr: String, val bEn: String)

    val PAIRS = listOf(
        Pair("بحر", "Sea", "جبل", "Mountain"),
        Pair("قهوة", "Coffee", "شاي", "Tea"),
        Pair("ليل", "Night", "نهار", "Day"),
        Pair("حلو", "Sweet", "مالح", "Savoury"),
        Pair("فيلم", "Film", "مسلسل", "Series"),
        Pair("صيف", "Summer", "شتا", "Winter"),
        Pair("مدينة", "City", "ريف", "Countryside"),
        Pair("كتاب", "Book", "بودكاست", "Podcast"),
        Pair("قط", "Cat", "كلب", "Dog"),
        Pair("فطار", "Breakfast", "عشا", "Dinner"),
        Pair("مشي", "Walking", "سواقة", "Driving"),
        Pair("ماضي", "Past", "مستقبل", "Future")
    )

    fun pair(round: Int): Pair = PAIRS[Math.floorMod(round - 1, PAIRS.size)]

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

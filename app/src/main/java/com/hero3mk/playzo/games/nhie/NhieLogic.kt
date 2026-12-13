package com.hero3mk.playzo.games.nhie

/** Never Have I Ever: the room admits things, the count is the score. */
object NhieLogic {

    val STATEMENTS_AR = listOf(
        "سافرت لوحدي", "سهيت ووقعت في الشارع", "كذبت في مقابلة شغل",
        "بعت حاجة مستعملة", "قفلت على نفسي بره البيت", "عملت أكل وحرقته",
        "فتحت حساب سوشيال لحد تاني", "قريت رسايل حد من غير ما يعرف",
        "غيّرت رأيي في آخر لحظة وندمت", "صرفت كل فلوس الشهر في يوم",
        "اتأخرت على معاد مهم", "ضحكت في موقف مينفعش فيه الضحك",
        "نسيت عيد ميلاد حد قريب", "عملت ستوري ومسحتها بعد دقيقة"
    )
    val STATEMENTS_EN = listOf(
        "Travelled alone", "Tripped in public", "Lied in a job interview",
        "Sold something second hand", "Locked myself out", "Burnt a meal I cooked",
        "Opened someone else's social account", "Read someone's messages without asking",
        "Changed my mind at the last second and regretted it", "Spent a month's money in a day",
        "Was late to something that mattered", "Laughed where laughing was wrong",
        "Forgot a close friend's birthday", "Posted a story and deleted it a minute later"
    )

    fun statement(seed: Int, ar: Boolean): String {
        val list = if (ar) STATEMENTS_AR else STATEMENTS_EN
        return list[Math.floorMod(seed, list.size)]
    }

    fun count(seed: Int): Int = minOf(STATEMENTS_AR.size, STATEMENTS_EN.size)

    fun yes(raw: String?): Boolean = raw == "y"

    fun tally(votes: Map<String, String>): Int = votes.values.count { yes(it) }
}

package com.hero3mk.playzo.games.wyr

/** Would you rather: the room splits, and the minority takes the point. */
object WyrLogic {

    data class Prompt(val aAr: String, val bAr: String, val aEn: String, val bEn: String)

    val PROMPTS = listOf(
        Prompt("مفيش نت لمدة شهر", "مفيش سفر لمدة سنة", "No internet for a month", "No travel for a year"),
        Prompt("تعرف كل حاجة عن أي حد", "محدش يعرف عنك حاجة", "Know everything about everyone", "Nobody knows anything about you"),
        Prompt("تشتغل من البيت للأبد", "تشترك مواصلات مجانية للأبد", "Work from home forever", "Free transport forever"),
        Prompt("تسمع نفس الأغنية سنة", "متسمعش موسيقى تاني", "One song for a year", "No music ever again"),
        Prompt("تفضل صاحي ٢٤ ساعة", "تنام ١٢ ساعة كل يوم", "Stay awake 24 hours", "Sleep 12 hours a day"),
        Prompt("أكل حلو بس مفيش مالح", "أكل مالح بس مفيش حلو", "Only sweet food", "Only savoury food"),
        Prompt("تعيش في البحر", "تعيش في الفضاء", "Live in the sea", "Live in space"),
        Prompt("ترجع بالزمن ١٠ سنين", "تروح المستقبل ١٠ سنين", "Ten years back", "Ten years forward"),
        Prompt("موبايل بطيء للأبد", "موبايل سريع من غير كاميرا", "A slow phone forever", "A fast phone with no camera"),
        Prompt("تكسب مليون دلوقتي", "تكسب ١٠ مليون بعد ١٠ سنين", "Win a million now", "Win ten million in ten years")
    )

    fun prompt(round: Int): Prompt = PROMPTS[Math.floorMod(round - 1, PROMPTS.size)]

    fun label(ar: Boolean, prompt: Prompt, pick: String): String = when {
        pick == "a" -> if (ar) prompt.aAr else prompt.aEn
        pick == "b" -> if (ar) prompt.bAr else prompt.bEn
        else -> ""
    }

    /**
     * Points for this round: whoever voted with the minority scores one.
     * A unanimous or split-even round scores nobody.
     */
    fun minorityPoints(votes: Map<Int, String>): Map<Int, Int> {
        val a = votes.filterValues { it == "a" }.keys
        val b = votes.filterValues { it == "b" }.keys
        if (a.isEmpty() || b.isEmpty() || a.size == b.size) return emptyMap()
        val small = if (a.size < b.size) a else b
        return small.associateWith { 1 }
    }

    fun counts(votes: Map<Int, String>): Pair<Int, Int> =
        votes.values.count { it == "a" } to votes.values.count { it == "b" }
}

package com.hero3mk.playzo.games.tod

/** Truth or Dare: the room takes turns, and the phone keeps the prompts. */
object TodLogic {

    val TRUTHS_AR = listOf(
        "إيه أكتر حاجة محرجة عملتها في مكان عام؟",
        "مين آخر شخص زعلته وإيه السبب؟",
        "إيه أكتر كذبة قلتها وصدقها الناس؟",
        "لو تقدر تغير حاجة واحدة في شكلك، هتغير إيه؟",
        "إيه أغرب حاجة نمت عليها؟",
        "مين في الروم ده بتثق فيه أكتر؟",
        "إيه أكتر حاجة بتخاف منها؟",
        "إيه أسوأ هدية اتهادتلك؟",
        "لو تعرف تعرف رأي حد فيك، مين هيكون؟",
        "إيه أكتر حاجة ندمت عليها الأسبوع ده؟",
        "كام مرة فتحت موبايل حد من غير ما يقولك؟",
        "إيه أحلامك اللي مش بتقولها لحد؟"
    )
    val TRUTHS_EN = listOf(
        "What is the most embarrassing thing you have done in public?",
        "Who was the last person you upset, and why?",
        "What is the biggest lie you got away with?",
        "If you could change one thing about how you look, what would it be?",
        "What is the strangest place you have fallen asleep?",
        "Who in this room do you trust most?",
        "What are you most afraid of?",
        "What is the worst gift you have ever been given?",
        "Whose opinion of you would you most want to hear?",
        "What did you regret most this week?",
        "How many times have you looked through someone's phone without asking?",
        "What is a dream you have never said out loud?"
    )
    val DARES_AR = listOf(
        "قلد صوت حد في الروم لحد ما يعرف إنه هو.",
        "ابعت لأول حد في قايمة الرسايل إيموجي عشوائي من غير شرح.",
        "اتكلم بلهجة تانية لمدة دقيقتين.",
        "اعمل أحسن رقصة عندك ١٥ ثانية.",
        "قول أسماء ١٠ حاجات في المطبخ في ١٠ ثواني.",
        "خلي اللي على يمينك يكتب ستوري على حسابك.",
        "غني أول جملة في آخر أغنية سمعتها.",
        "اعمل وشوش غريبة ١٠ ثواني من غير ما تضحك.",
        "قول الحقيقة على سؤال الروم اختاروه.",
        "اتكلم من غير ما تستخدم حرف الألف لحد دورك اللي بعده.",
        "ابعت رسالة لصاحبك تقوله وحشتني.",
        "اعمل بلانك ٢٠ ثانية."
    )
    val DARES_EN = listOf(
        "Imitate someone in the room until they work out it is them.",
        "Send the first person in your messages a random emoji with no explanation.",
        "Talk in another accent for two minutes.",
        "Do your best dance for fifteen seconds.",
        "Name ten things in a kitchen in ten seconds.",
        "Let the person on your right post a story from your account.",
        "Sing the first line of the last song you played.",
        "Pull faces for ten seconds without laughing.",
        "Answer a question the room picks.",
        "Speak without using the letter A until your next turn.",
        "Message a friend to say you miss them.",
        "Hold a plank for twenty seconds."
    )

    fun prompt(kind: String, seed: Int, ar: Boolean): String {
        val list = when {
            kind == "dare" && ar -> DARES_AR
            kind == "dare" -> DARES_EN
            ar -> TRUTHS_AR
            else -> TRUTHS_EN
        }
        return list[Math.floorMod(seed, list.size)]
    }

    fun turn(round: Int, players: Int): Int =
        if (players <= 0) -1 else Math.floorMod(round - 1, players)

    fun kindOf(raw: String?): String = if (raw == "dare") "dare" else if (raw == "truth") "truth" else ""
}

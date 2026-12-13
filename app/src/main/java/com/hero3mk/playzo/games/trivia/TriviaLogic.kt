package com.hero3mk.playzo.games.trivia

/** Trivia: five questions a round, four choices each, most correct answers wins. */
object TriviaLogic {

    data class Q(
        val ar: String,
        val en: String,
        val optionsAr: List<String>,
        val optionsEn: List<String>,
        val correct: Int
    )

    val QUESTIONS: List<Q> = listOf(
        Q("إيه أطول نهر في العالم؟", "Which river is the longest?",
            listOf("النيل", "الأمازون", "المسيسيبي", "اليانجتسي"),
            listOf("Nile", "Amazon", "Mississippi", "Yangtze"), 0),
        Q("كام كوكب في المجموعة الشمسية؟", "How many planets are in the solar system?",
            listOf("٧", "٨", "٩", "١٠"), listOf("7", "8", "9", "10"), 1),
        Q("مين كتب رواية «الأيام»؟", "Who wrote the novel The Days?",
            listOf("نجيب محفوظ", "طه حسين", "توفيق الحكيم", "يوسف إدريس"),
            listOf("Naguib Mahfouz", "Taha Hussein", "Tawfiq al-Hakim", "Yusuf Idris"), 1),
        Q("إيه أكبر محيط في العالم؟", "Which is the largest ocean?",
            listOf("الأطلسي", "الهندي", "الهادي", "المتجمد الشمالي"),
            listOf("Atlantic", "Indian", "Pacific", "Arctic"), 2),
        Q("في أي سنة نزل الإنسان على القمر؟", "What year did humans land on the Moon?",
            listOf("١٩٦٥", "١٩٦٩", "١٩٧٢", "١٩٧٥"), listOf("1965", "1969", "1972", "1975"), 1),
        Q("إيه أسرع حيوان بري؟", "What is the fastest land animal?",
            listOf("الأسد", "الفهد", "الحصان", "الغزال"),
            listOf("Lion", "Cheetah", "Horse", "Gazelle"), 1),
        Q("كام لاعب في فريق كرة القدم على الملعب؟", "How many footballers does a team field?",
            listOf("٩", "١٠", "١١", "١٢"), listOf("9", "10", "11", "12"), 2),
        Q("مين رسم الموناليزا؟", "Who painted the Mona Lisa?",
            listOf("مايكل أنجلو", "ليوناردو دافنشي", "بيكاسو", "فان جوخ"),
            listOf("Michelangelo", "Leonardo da Vinci", "Picasso", "Van Gogh"), 1),
        Q("إيه أكبر دولة في العالم مساحة؟", "Which is the largest country by area?",
            listOf("الصين", "أمريكا", "روسيا", "كندا"),
            listOf("China", "USA", "Russia", "Canada"), 2),
        Q("إيه العنصر الكيميائي اللي رمزه O؟", "Which element has the symbol O?",
            listOf("ذهب", "أكسجين", "فضة", "حديد"),
            listOf("Gold", "Oxygen", "Silver", "Iron"), 1),
        Q("في أي قارة مصر؟", "Which continent is Egypt in?",
            listOf("آسيا", "أفريقيا", "أوروبا", "أمريكا الجنوبية"),
            listOf("Asia", "Africa", "Europe", "South America"), 1),
        Q("إيه أطول مبنى في العالم؟", "What is the tallest building in the world?",
            listOf("برج خليفة", "شنغهاي تاور", "تايبيه ١٠١", "إمباير ستيت"),
            listOf("Burj Khalifa", "Shanghai Tower", "Taipei 101", "Empire State"), 0)
    )

    const val ROUNDS = 5

    /** The five questions for this match, in a stable order for the same seed. */
    fun set(seed: Int, count: Int = ROUNDS): List<Q> {
        val start = Math.floorMod(seed, QUESTIONS.size)
        return (0 until count).map { QUESTIONS[(start + it) % QUESTIONS.size] }
    }

    fun question(seed: Int, round: Int): Q = set(seed, ROUNDS + 1).let { it[(round - 1).coerceIn(0, it.size - 1)] }

    fun options(q: Q, ar: Boolean): List<String> = if (ar) q.optionsAr else q.optionsEn

    fun isRight(q: Q, pick: String?): Boolean = pick?.toIntOrNull() == q.correct

    fun score(seed: Int, picks: Map<Int, String>): Int =
        picks.count { (round, pick) -> isRight(question(seed, round), pick) }

    fun winner(scores: Map<String, Int>): String? {
        if (scores.isEmpty()) return null
        val best = scores.values.max()
        val top = scores.filterValues { it == best }.keys
        return if (top.size == 1) top.first() else null
    }
}

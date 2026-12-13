package com.hero3mk.playzo

/**
 * Pure rules for اسم حيوان نبات. No Android types here so it can be unit tested on the JVM.
 * The word dictionary arrives as a predicate, so the rules stay testable without assets.
 */
object StopLogic {

    val CATEGORIES = listOf("اسم", "حيوان", "نبات", "جماد", "بلاد")

    /** Letters that make a good Stop round. The awkward ones (ض ظ ذ ء) are left out. */
    val LETTERS = listOf(
        "ا", "ب", "ت", "ج", "ح", "خ", "د", "ر", "ز", "س",
        "ش", "ص", "ط", "ع", "ف", "ق", "ك", "ل", "م", "ن",
        "ه", "و", "ي"
    )

    fun pickLetter(except: String = ""): String {
        val pool = LETTERS.filter { it != except }
        return pool.random()
    }

    /** Lower case, no diacritics, alef/teh-marbuta/yeh variants folded, single spaces. */
    fun normalize(raw: String): String {
        val sb = StringBuilder()
        for (ch in raw.trim().lowercase()) {
            val c = ch.code
            if (c in 0x064B..0x0652) continue          // harakat
            if (c == 0x0640 || c == 0x0670) continue   // tatweel, superscript alef
            sb.append(ch)
        }
        var t = sb.toString()
        t = t.replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ٱ', 'ا')
        t = t.replace('ة', 'ه').replace('ى', 'ي').replace('ئ', 'ي').replace('ؤ', 'و')
        t = t.replace(Regex("\\s+"), " ")
        return t.trim()
    }

    /** True when the answer starts with the round's letter, with or without a leading ال. */
    fun matchesLetter(raw: String, letter: String): Boolean {
        val n = normalize(raw)
        if (n.isEmpty()) return false
        val l = normalize(letter)
        if (l.isEmpty()) return true
        if (n.startsWith(l)) return true
        if (n.startsWith("ال") && n.length > 2) return n.substring(2).startsWith(l)
        return false
    }

    /**
     * Why an answer cannot be used, or null when it is fine.
     * Empty is fine: leaving a category blank is allowed.
     * Codes: "short", "junk", "letter", "unknown".
     */
    fun problem(
        raw: String,
        letter: String,
        category: Int,
        known: (Int, String) -> Boolean
    ): String? {
        val n = normalize(raw)
        if (n.isEmpty()) return null
        val stripped = n.replace(" ", "")
        if (stripped.length < 2) return "short"
        if (stripped.toSet().size == 1) return "junk"
        for (ch in n) {
            if (!(ch.isLetter() || ch == ' ')) return "junk"
        }
        if (!matchesLetter(n, letter)) return "letter"
        if (!known(category, n)) return "unknown"
        return null
    }

    /** 10 for a unique valid answer, 5 when someone else wrote the same thing, 0 otherwise. */
    fun scoreCategory(
        category: Int,
        uids: List<String>,
        answers: Map<String, List<String>>,
        letter: String,
        known: (Int, String) -> Boolean
    ): Map<String, Int> {
        val counts = HashMap<String, Int>()
        val valid = HashMap<String, String>()
        for (u in uids) {
            val raw = answers[u]?.getOrNull(category) ?: ""
            val n = normalize(raw)
            if (n.isEmpty() || problem(raw, letter, category, known) != null) continue
            valid[u] = n
            counts[n] = (counts[n] ?: 0) + 1
        }
        val out = HashMap<String, Int>()
        for (u in uids) {
            val n = valid[u]
            out[u] = when {
                n == null -> 0
                (counts[n] ?: 0) > 1 -> 5
                else -> 10
            }
        }
        return out
    }

    fun scoreRound(
        uids: List<String>,
        answers: Map<String, List<String>>,
        letter: String,
        known: (Int, String) -> Boolean
    ): Map<String, List<Int>> {
        val result = LinkedHashMap<String, MutableList<Int>>()
        for (u in uids) result[u] = MutableList(CATS) { 0 }
        for (i in 0 until CATS) {
            val perPlayer = scoreCategory(i, uids, answers, letter, known)
            for (u in uids) result[u]?.set(i, perPlayer[u] ?: 0)
        }
        return result
    }
}

package com.hero3mk.playzo.games.hangman

/** Hangman: six wrong letters and it is over. Pure logic, unit tested. */
object HangmanLogic {

    const val MAX_WRONG = 6

    val WORDS_AR = listOf("كتاب", "مدرسة", "شمس", "قمر", "بحر", "جبل", "مدينة", "سيارة", "طائرة", "حديقة")
    val WORDS_EN = listOf("planet", "garden", "rocket", "silver", "market", "puzzle", "window", "camera", "forest", "island")

    fun pick(ar: Boolean): String = (if (ar) WORDS_AR else WORDS_EN).random().uppercase()

    /** Letters tried, normalised and de-duplicated. */
    fun normalise(raw: String): String =
        raw.uppercase().filter { it.isLetter() }.toSet().joinToString("")

    fun wrongCount(word: String, letters: String): Int =
        normalise(letters).count { it !in word.uppercase() }

    fun revealed(word: String, letters: String): String {
        val tried = normalise(letters)
        return word.uppercase().map { if (it in tried) it else '_' }.joinToString(" ")
    }

    fun solved(word: String, letters: String): Boolean =
        word.uppercase().all { it in normalise(letters) }

    fun lost(word: String, letters: String): Boolean = wrongCount(word, letters) >= MAX_WRONG

    fun finished(word: String, letters: String): Boolean = solved(word, letters) || lost(word, letters)
}

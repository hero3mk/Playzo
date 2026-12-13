package com.hero3mk.playzo.games.scramble

import kotlin.random.Random

/** Word scramble: one word, letters shuffled, first correct answer takes it. */
object ScrambleLogic {

    val WORDS_AR = listOf("مدرسة", "شاطئ", "مفتاح", "سحابة", "حديقة", "مطبخ", "طائرة", "نجوم", "قمرية", "صحراء")
    val WORDS_EN = listOf("planet", "garden", "rocket", "silver", "market", "puzzle", "window", "camera", "forest", "island", "yellow", "bridge")

    fun pick(ar: Boolean, seed: Int): String {
        val list = if (ar) WORDS_AR else WORDS_EN
        return list[Math.floorMod(seed, list.size)]
    }

    /** Shuffled copy that is never the word itself. */
    fun scramble(word: String, seed: Int): String {
        val letters = word.uppercase().toMutableList()
        if (letters.size < 2) return word
        val r = Random(seed)
        var out = letters.joinToString("")
        var guard = 0
        while (out == word.uppercase() && guard < 24) {
            for (i in letters.indices.reversed()) {
                val j = r.nextInt(i + 1)
                val t = letters[i]; letters[i] = letters[j]; letters[j] = t
            }
            out = letters.joinToString("")
            guard++
        }
        return out
    }

    fun clean(raw: String?): String =
        (raw ?: "").uppercase().filter { it.isLetter() || it == ' ' }.trim()

    fun solved(word: String, guess: String?): Boolean =
        clean(guess).replace(" ", "") == clean(word).replace(" ", "")
}

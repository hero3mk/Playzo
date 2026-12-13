package com.hero3mk.playzo

import android.content.Context

/**
 * Bundled word lists, one per Stop category, loaded from assets.
 * Everything is normalised the same way answers are, so matching is a plain set lookup.
 * No network, no dictionary service: the lists ship inside the APK.
 */
object Words {

    private val FILES = listOf(
        "names.txt",
        "animals.txt",
        "plants.txt",
        "objects.txt",
        "places.txt"
    )

    private var sets: List<Set<String>> = emptyList()

    fun load(ctx: Context) {
        if (sets.isNotEmpty()) return
        val loaded = ArrayList<Set<String>>(FILES.size)
        for (file in FILES) {
            val words = HashSet<String>()
            try {
                ctx.assets.open(file).bufferedReader().useLines { lines ->
                    lines.forEach { line ->
                        val w = StopLogic.normalize(line)
                        if (w.isNotEmpty()) words.add(w)
                    }
                }
            } catch (e: Exception) {
                // A missing list only means stricter answers, never a crash.
            }
            loaded.add(words)
        }
        sets = loaded
    }

    fun size(category: Int): Int = sets.getOrNull(category)?.size ?: 0

    fun has(category: Int, raw: String): Boolean {
        val w = StopLogic.normalize(raw)
        return sets.getOrNull(category)?.contains(w) == true
    }
}

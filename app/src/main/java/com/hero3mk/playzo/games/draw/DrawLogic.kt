package com.hero3mk.playzo.games.draw

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Guess the Drawing.
 *
 * Online, the host draws and everyone else guesses. A stroke list travels as a compact string
 * in the room's meta so every phone draws the same picture, and the answer never leaves the
 * host's screen.
 *
 * Solo, the phone draws one of a few simple shapes and you pick what it is.
 */
object DrawLogic {

    data class Pt(val x: Float, val y: Float)

    const val SCALE = 1000f

    fun encode(strokes: List<List<Pt>>): String =
        strokes.filter { it.size > 1 }
            .joinToString("|") { stroke ->
                stroke.joinToString(";") { p ->
                    "${(p.x * SCALE).toInt()},${(p.y * SCALE).toInt()}"
                }
            }

    fun decode(raw: String?): List<List<Pt>> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split("|").mapNotNull { stroke ->
            val pts = stroke.split(";").mapNotNull { pair ->
                val parts = pair.split(",")
                val x = parts.getOrNull(0)?.toFloatOrNull()
                val y = parts.getOrNull(1)?.toFloatOrNull()
                if (x == null || y == null) null else Pt(x / SCALE, y / SCALE)
            }
            if (pts.size > 1) pts else null
        }
    }

    val WORDS_AR = listOf("شمس", "بيت", "قمر", "شجرة", "مركب", "نجمة", "سمكة", "قلب", "ساعة", "جبل")
    val WORDS_EN = listOf("sun", "house", "moon", "tree", "boat", "star", "fish", "heart", "clock", "mountain")

    fun pick(ar: Boolean, seed: Int): String {
        val list = if (ar) WORDS_AR else WORDS_EN
        return list[Math.floorMod(seed, list.size)]
    }

    fun solved(word: String, guess: String?): Boolean =
        (guess ?: "").trim().lowercase() == word.trim().lowercase()

    // ---- solo: the phone draws, you name the shape ----

    data class Glyph(val nameAr: String, val nameEn: String, val strokes: List<List<Pt>>)

    private fun circle(cx: Float, cy: Float, r: Float, n: Int = 22): List<Pt> =
        (0..n).map { i ->
            val a = (i.toFloat() / n) * 2f * PI.toFloat()
            Pt(cx + cos(a) * r, cy + sin(a) * r)
        }

    private fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
        listOf(Pt(x1, y1), Pt(x2, y2))

    private fun star(cx: Float, cy: Float, r: Float): List<Pt> =
        (0..10).map { i ->
            val a = (-PI.toFloat() / 2f) + i * (2f * PI.toFloat() / 10f)
            val rr = if (i % 2 == 0) r else r * 0.42f
            Pt(cx + cos(a) * rr, cy + sin(a) * rr)
        }

    val GLYPHS: List<Glyph> = listOf(
        Glyph(
            "بيت", "house",
            listOf(
                line(0.20f, 0.55f, 0.20f, 0.85f) + line(0.20f, 0.85f, 0.80f, 0.85f) +
                    line(0.80f, 0.85f, 0.80f, 0.55f) + line(0.80f, 0.55f, 0.20f, 0.55f),
                line(0.14f, 0.56f, 0.50f, 0.22f) + line(0.50f, 0.22f, 0.86f, 0.56f),
                line(0.42f, 0.85f, 0.42f, 0.66f) + line(0.42f, 0.66f, 0.58f, 0.66f) +
                    line(0.58f, 0.66f, 0.58f, 0.85f)
            )
        ),
        Glyph("نجمة", "star", listOf(star(0.5f, 0.52f, 0.34f))),
        Glyph(
            "شجرة", "tree",
            listOf(
                line(0.50f, 0.82f, 0.50f, 0.56f),
                line(0.50f, 0.16f, 0.30f, 0.46f) + line(0.30f, 0.46f, 0.70f, 0.46f) +
                    line(0.70f, 0.46f, 0.50f, 0.16f),
                line(0.24f, 0.46f, 0.38f, 0.66f) + line(0.38f, 0.66f, 0.62f, 0.66f) +
                    line(0.62f, 0.66f, 0.76f, 0.46f)
            )
        ),
        Glyph(
            "مركب", "boat",
            listOf(
                line(0.18f, 0.66f, 0.82f, 0.66f) + line(0.82f, 0.66f, 0.70f, 0.82f) +
                    line(0.70f, 0.82f, 0.30f, 0.82f) + line(0.30f, 0.82f, 0.18f, 0.66f),
                line(0.50f, 0.64f, 0.50f, 0.18f) + line(0.50f, 0.18f, 0.76f, 0.62f) +
                    line(0.76f, 0.62f, 0.50f, 0.62f)
            )
        ),
        Glyph("شمس", "sun", listOf(
            circle(0.5f, 0.5f, 0.20f),
            line(0.5f, 0.14f, 0.5f, 0.24f), line(0.5f, 0.76f, 0.5f, 0.86f),
            line(0.14f, 0.5f, 0.24f, 0.5f), line(0.76f, 0.5f, 0.86f, 0.5f),
            line(0.26f, 0.26f, 0.33f, 0.33f), line(0.67f, 0.67f, 0.74f, 0.74f),
            line(0.74f, 0.26f, 0.67f, 0.33f), line(0.33f, 0.67f, 0.26f, 0.74f)
        ))
    )

    fun glyph(seed: Int): Glyph = GLYPHS[Math.floorMod(seed, GLYPHS.size)]

    /** The right name plus three others, shuffled, so the answer is never in the same slot. */
    fun options(glyph: Glyph, seed: Int, ar: Boolean): List<String> {
        val others = GLYPHS.filter { it != glyph }
            .shuffled(Random(seed))
            .take(3)
            .map { if (ar) it.nameAr else it.nameEn }
        val all = (others + (if (ar) glyph.nameAr else glyph.nameEn)).toMutableList()
        all.shuffle(Random(seed * 31 + 7))
        return all
    }

    fun name(glyph: Glyph, ar: Boolean): String = if (ar) glyph.nameAr else glyph.nameEn
}

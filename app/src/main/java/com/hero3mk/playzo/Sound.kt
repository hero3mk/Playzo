package com.hero3mk.playzo

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool

/**
 * Short sounds: taps, card flips, dice, a win, a loss, a join. Generated tones, kept quiet,
 * and silenced by one remembered switch.
 */
object Sound {

    private var pool: SoundPool? = null
    private val ids = HashMap<String, Int>()
    var muted: Boolean = false
        private set

    fun init(ctx: Context) {
        if (pool != null) return
        muted = Prefs.sound(ctx)
        val p = SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .build()
        pool = p
        mapOf(
            "tap" to R.raw.tap,
            "flip" to R.raw.flip,
            "dice" to R.raw.dice,
            "win" to R.raw.win,
            "lose" to R.raw.lose,
            "join" to R.raw.join,
            "whoosh" to R.raw.whoosh,
            "impact" to R.raw.impact,
            "shimmer" to R.raw.shimmer
        ).forEach { (name, res) ->
            ids[name] = p.load(ctx, res, 1)
        }
    }

    fun setMuted(ctx: Context, value: Boolean) {
        muted = value
        Prefs.setSound(ctx, value)
    }

    fun play(name: String, volume: Float = 0.95f) {
        if (muted) return
        val p = pool ?: return
        val id = ids[name] ?: return
        runCatching { p.play(id, volume, volume, 1, 0, 1f) }
    }

    fun tap() = play("tap", 0.9f)
    fun flip() = play("flip", 0.9f)
    fun dice() = play("dice", 0.95f)
    fun join() = play("join", 0.9f)
    fun win() = play("win", 1f)
    fun lose() = play("lose", 0.95f)
}

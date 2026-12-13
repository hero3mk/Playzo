package com.hero3mk.playzo

import android.content.Context

object Prefs {
    private const val FILE = "playzo"

    private fun sp(ctx: Context) = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun name(ctx: Context): String = sp(ctx).getString("name", "") ?: ""

    fun setName(ctx: Context, value: String) {
        sp(ctx).edit().putString("name", value).apply()
    }

    /** False means the previous run never finished the splash, so skip it this time. */
    fun splashOk(ctx: Context): Boolean = sp(ctx).getBoolean("splash_ok", true)

    fun setSplashOk(ctx: Context, value: Boolean) {
        sp(ctx).edit().putBoolean("splash_ok", value).apply()
    }

    /** After a crash, start with the plainest possible Home so the app is usable. */
    fun safeMode(ctx: Context): Boolean = sp(ctx).getBoolean("safe_mode", false)

    fun setSafeMode(ctx: Context, value: Boolean) {
        sp(ctx).edit().putBoolean("safe_mode", value).apply()
    }

    fun sound(ctx: Context): Boolean = sp(ctx).getBoolean("sound", true)

    fun setSound(ctx: Context, value: Boolean) {
        sp(ctx).edit().putBoolean("sound", value).apply()
    }

    /** Set only when the derived player ID was already taken by someone else. */
    fun pidOverride(ctx: Context): String = sp(ctx).getString("pid_override", "") ?: ""

    fun setPidOverride(ctx: Context, value: String) {
        sp(ctx).edit().putString("pid_override", value).apply()
    }

    fun lang(ctx: Context): String {
        val saved = sp(ctx).getString("lang", null)
        if (saved == "ar" || saved == "en") return saved
        return if (java.util.Locale.getDefault().language == "ar") "ar" else "en"
    }

    fun setLang(ctx: Context, value: String) {
        sp(ctx).edit().putString("lang", value).apply()
    }
}

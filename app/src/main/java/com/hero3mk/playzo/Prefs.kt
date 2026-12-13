package com.hero3mk.playzo

import android.content.Context

object Prefs {
    private const val FILE = "playzo"

    private fun sp(ctx: Context) = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun name(ctx: Context): String = sp(ctx).getString("name", "") ?: ""

    fun setName(ctx: Context, value: String) {
        sp(ctx).edit().putString("name", value).apply()
    }

    fun sound(ctx: Context): Boolean = sp(ctx).getBoolean("sound", true)

    fun setSound(ctx: Context, value: Boolean) {
        sp(ctx).edit().putBoolean("sound", value).apply()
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

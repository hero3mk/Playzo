package com.hero3mk.playzo

import android.util.Log

/**
 * A tiny in-memory log of what Firebase actually said.
 * It exists because the only tester is on the other side of a screenshot:
 * the newest line is shown under a failed action, and the whole log is
 * behind a long press on the Playzo title.
 */
object Diag {

    private const val TAG = "Playzo"
    private val lines = ArrayDeque<String>()
    private const val MAX = 40

    fun log(message: String) {
        val stamp = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(java.util.Date())
        lines.addLast("$stamp  $message")
        while (lines.size > MAX) lines.removeFirst()
        Log.e(TAG, message)
    }

    fun last(): String? = lines.lastOrNull()

    fun snapshot(): String =
        if (lines.isEmpty()) "لا يوجد سجل بعد" else lines.joinToString("\n")

    fun clear() = lines.clear()
}

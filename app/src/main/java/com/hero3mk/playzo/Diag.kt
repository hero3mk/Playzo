package com.hero3mk.playzo

import android.content.Context
import android.util.Log

/**
 * A tiny log of what actually happened, kept on the phone.
 *
 * It exists because the only tester is on the other side of a screenshot: the newest line is
 * shown under a failed action, the whole log is behind a long press on the Playzo title, and a
 * crash is written to a file so it survives the app being killed and can be read on the next run.
 */
object Diag {

    private const val TAG = "Playzo"
    private const val CRASH_FILE = "playzo-crash.txt"
    private val lines = ArrayDeque<String>()
    private const val MAX = 40
    private var ctx: Context? = null

    fun attach(context: Context) {
        ctx = context.applicationContext
    }

    @Synchronized
    fun log(message: String) {
        val stamp = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(java.util.Date())
        lines.addLast("$stamp  $message")
        while (lines.size > MAX) lines.removeFirst()
        Log.e(TAG, message)
    }

    /** Record a crash where the next run can read it, then keep going if we can. */
    /** Depth and width of the window's view tree, measured once after the first frame. */
    @Volatile
    var viewTree: String? = null

    @Synchronized
    fun crash(t: Throwable) {
        val text = Log.getStackTraceString(t)
        log("CRASH " + (t.message ?: t.javaClass.simpleName))
        try {
            ctx?.let { c -> runCatching { Prefs.setSafeMode(c, true) } }
            val f = ctx?.let { java.io.File(it.filesDir, CRASH_FILE) }
            if (f != null) {
                val old = if (f.exists()) f.readText().takeLast(2000) else ""
                // The head of the trace carries the exception class, its message and our own
                // innermost frames. That is the part worth keeping, so it goes first.
                val head = buildString {
                    append(t.javaClass.name)
                    append(": ")
                    append(t.message ?: "(no message)")
                    append('\n')
                    append(t.stackTrace.take(40).joinToString("\n") { "  at " + it })
                    viewTree?.let { append("\nview tree: ").append(it) }
                }
                f.writeText(head + "\n--- " + System.currentTimeMillis() + "\n" + old)
            }
        } catch (e: Throwable) {
            Log.e(TAG, "crash-write: " + e.message)
        }
    }

    fun crashes(): String? = try {
        val f = ctx?.let { java.io.File(it.filesDir, CRASH_FILE) }
        if (f != null && f.exists()) f.readText().trim().ifBlank { null } else null
    } catch (e: Throwable) {
        null
    }

    fun clearCrashes() {
        try {
            ctx?.let { java.io.File(it.filesDir, CRASH_FILE).delete() }
        } catch (e: Throwable) {
            Log.e(TAG, "crash-clear: " + e.message)
        }
    }

    @Synchronized
    fun last(): String? = lines.lastOrNull()

    @Synchronized
    fun snapshot(): String {
        val crash = crashes()
        val body = if (lines.isEmpty()) "لا يوجد سجل بعد" else lines.joinToString("\n")
        return if (crash == null) body else "آخر كراش / last crash:\n" + crash.takeLast(1200) + "\n\n" + body
    }

    fun clear() = lines.clear()
}

package com.hero3mk.playzo

import android.app.Application

/**
 * The first thing that runs. The crash handler is installed before anything else, so whatever
 * happens later - Firebase, the first composition, the splash - leaves a stack trace in the
 * app's own files directory that the next launch can show on screen.
 */
class PlayzoApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Diag.attach(this)
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, t ->
            try {
                Diag.crash(t)
            } catch (e: Throwable) {
                // nothing left to do
            }
            // Keep the process alive when we can: a frozen screen the player can report beats
            // a closed app nobody can see.
            if (thread != Thread.currentThread() || t !is OutOfMemoryError) {
                previous?.let { runCatching { it.uncaughtException(thread, t) } }
            }
        }
    }
}

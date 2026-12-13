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
            // Then let Android do what it always does, so the next launch is a clean start
            // and the crash screen can show what happened.
            runCatching { previous?.uncaughtException(thread, t) }
        }
    }
}

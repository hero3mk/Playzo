package com.hero3mk.playzo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hero3mk.playzo.ui.PlayzoApp
import com.hero3mk.playzo.ui.PlayzoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Diag.attach(applicationContext)
        // A crash we cannot see is worth nothing: record it, and keep the app up so the
        // screen in front of the player can tell them what happened.
        Thread.setDefaultUncaughtExceptionHandler { _, t ->
            Diag.crash(t)
        }
        try {
            setContent {
                PlayzoTheme {
                    val vm: AppViewModel = viewModel()
                    com.hero3mk.playzo.ui.PlayzoApp(vm)
                }
            }
        } catch (t: Throwable) {
            // If the very first composition cannot even start, say so on a plain screen
            // instead of closing the app with nothing to show for it.
            Diag.crash(t)
            val label = android.widget.TextView(this)
            label.text = "Playzo start-up failed:\n\n" + (t.message ?: t.javaClass.name)
            label.setTextColor(android.graphics.Color.WHITE)
            label.setPadding(40, 120, 40, 40)
            setContentView(label)
        }
        // One cheap probe: how deep and how wide is the window Android actually gave us?
        // If this ever reports a huge number, the view tree is the problem and we will see it.
        window?.decorView?.post {
            Diag.viewTree = runCatching {
                val root = window?.decorView
                var depth = 0
                var widest = 0
                var nodes = 0
                fun walk(v: android.view.View, d: Int) {
                    nodes++
                    if (d > depth) depth = d
                    if (nodes > 20000) return
                    if (v is android.view.ViewGroup) {
                        if (v.childCount > widest) widest = v.childCount
                        for (i in 0 until v.childCount) walk(v.getChildAt(i), d + 1)
                    }
                }
                root?.let { walk(it, 0) }
                "depth=" + depth + " widest=" + widest + " nodes=" + nodes
            }.getOrElse { "unreadable: " + it.javaClass.simpleName }
        }
    }
}

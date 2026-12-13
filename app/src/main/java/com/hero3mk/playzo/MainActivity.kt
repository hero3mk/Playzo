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
        setContent {
            PlayzoTheme {
                val vm: AppViewModel = viewModel()
                PlayzoApp(vm)
            }
        }
    }
}

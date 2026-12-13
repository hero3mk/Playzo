package com.hero3mk.playzo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.unit.LayoutDirection
import com.hero3mk.playzo.AppViewModel
import com.hero3mk.playzo.Screen
import com.hero3mk.playzo.Txt
import com.hero3mk.playzo.games.GameRegistry
import com.hero3mk.playzo.txt

internal fun errorText(t: Txt, code: String?): String? = when (code) {
    null -> null
    "name" -> t.errName
    "code" -> t.errCode
    "notfound" -> t.errNotFound
    "full" -> t.errFull
    "exists" -> t.errExists
    "offline" -> t.errOffline
    "nonet" -> t.errNoNet
    else -> t.errNetwork
}

internal fun problemText(t: Txt, code: String, category: Int): String = when (code) {
    "short" -> t.badShort
    "junk" -> t.badJunk
    "letter" -> t.badLetter
    else -> String.format(t.unknownTmpl, t.catsPlural[category])
}

@Composable
fun PlayzoApp(vm: AppViewModel) {
    val screen by vm.screen.collectAsState()
    val room by vm.room.collectAsState()
    val lang by vm.lang.collectAsState()
    val name by vm.name.collectAsState()
    val error by vm.error.collectAsState()
    val busy by vm.busy.collectAsState()
    val detail by vm.detail.collectAsState()
    val t = txt(lang)
    val dir = if (lang == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr
    var solo by remember { mutableStateOf(false) }
    var splash by remember { mutableStateOf(true) }

    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) vm.clearError()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    if (splash) {
        SplashScreen { splash = false }
        return
    }

    CompositionLocalProvider(LocalLayoutDirection provides dir) {
        Box(Modifier.fillMaxSize().background(Bg)) {
            if (solo) {
                SoloScreen(t) { solo = false }
                return@Box
            }
            when (screen) {
                Screen.Home -> HomeScreen(
                    t = t,
                    lang = lang,
                    name = name,
                    busy = busy,
                    error = error,
                    configured = vm.configured,
                    detail = detail,
                    onName = vm::setName,
                    onCreate = { vm.createRoom() },
                    onJoin = vm::joinRoom,
                    onSolo = { solo = true },
                    onLibrary = vm::openLibrary,
                    onLang = vm::setLang,
                    onClearError = vm::clearError
                )
                Screen.Library -> LibraryScreen(
                    t = t,
                    lang = lang,
                    onBack = vm::goHome,
                    onCreateRoom = { id -> vm.createRoom(id) },
                    onPlaySolo = { solo = true }
                )
                Screen.Lobby -> {
                    val r = room
                    if (r == null) Busy() else LobbyScreen(t, r, vm.myUid, lang, vm::startGame, vm::leave, vm::setRoomGame)
                }
                Screen.Game -> {
                    val r = room
                    val game = r?.let { GameRegistry.byId(it.game) }
                    if (r == null || game == null) Busy() else game.Screen(t, vm, r, vm.myUid)
                }
            }
        }
    }
}

@Composable
private fun Busy() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = Mint)
    }
}

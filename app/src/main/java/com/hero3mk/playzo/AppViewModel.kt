package com.hero3mk.playzo

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class Screen { Home, Library, Lobby, Game }

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val store = RoomStore(app.applicationContext)

    init {
        Words.load(app.applicationContext)
    }

    val configured: Boolean = store.configured
    val myUid: String? get() = store.uid

    private val _screen = MutableStateFlow(Screen.Home)
    val screen: StateFlow<Screen> = _screen

    private val _room = MutableStateFlow<Room?>(null)
    val room: StateFlow<Room?> = _room

    private val _name = MutableStateFlow(Prefs.name(app))
    val name: StateFlow<String> = _name

    private val _lang = MutableStateFlow(Prefs.lang(app))
    val lang: StateFlow<String> = _lang

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy

    private val _detail = MutableStateFlow<String?>(null)
    val detail: StateFlow<String?> = _detail

    private var code: String? = null

    fun setName(v: String) {
        _name.value = v
        Prefs.setName(getApplication(), v)
    }

    fun setLang(v: String) {
        _lang.value = v
        Prefs.setLang(getApplication(), v)
    }

    fun clearError() {
        _error.value = null
        _detail.value = null
    }

    private fun hasNetwork(): Boolean {
        val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun fail(why: String) {
        _error.value = why
        _detail.value = store.lastError ?: Diag.last()
        _busy.value = false
    }

    fun createRoom(gameId: String = "stop") {
        clearError()
        val n = _name.value.trim()
        if (n.isEmpty()) {
            fail("name")
            return
        }
        if (!configured) {
            fail("offline")
            return
        }
        if (!hasNetwork()) {
            fail("nonet")
            return
        }
        store.clearLastError()
        _busy.value = true
        val c = newCode()
        createWithRetry(c, n, gameId, 1)
    }

    private fun createWithRetry(code: String, name: String, gameId: String, left: Int) {
        store.create(code, name, gameId) { e ->
            if (e == null) {
                enter(code)
                return@create
            }
            if (left > 0) {
                Handler(Looper.getMainLooper()).postDelayed({
                    store.clearLastError()
                    createWithRetry(code, name, gameId, left - 1)
                }, 1500L)
            } else {
                fail(e)
            }
        }
    }

    fun joinRoom(raw: String) {
        clearError()
        val n = _name.value.trim()
        if (n.isEmpty()) {
            fail("name")
            return
        }
        val c = raw.trim().uppercase()
        if (c.length != 4) {
            fail("code")
            return
        }
        if (!configured) {
            fail("offline")
            return
        }
        if (!hasNetwork()) {
            fail("nonet")
            return
        }
        store.clearLastError()
        _busy.value = true
        joinWithRetry(c, n, 1)
    }

    private fun joinWithRetry(code: String, name: String, left: Int) {
        store.join(code, name) { e ->
            if (e == null) {
                enter(code)
                return@join
            }
            if (left > 0) {
                Handler(Looper.getMainLooper()).postDelayed({
                    store.clearLastError()
                    joinWithRetry(code, name, left - 1)
                }, 1500L)
            } else {
                fail(e)
            }
        }
    }

    private fun enter(c: String) {
        code = c
        _busy.value = true
        store.watch(c) { r ->
            _room.value = r
            if (r != null) {
                _busy.value = false
                clearError()
                _screen.value = if (r.phase == "lobby") Screen.Lobby else Screen.Game
            }
        }
    }

    fun leave() {
        val c = code
        if (c != null) store.leave(c)
        store.unwatch()
        code = null
        _room.value = null
        _screen.value = Screen.Home
        _busy.value = false
        clearError()
    }

    fun startGame() {
        val c = code ?: return
        val r = _room.value ?: return
        store.startGame(c, r.game.ifBlank { "stop" })
    }

    fun setRoomGame(gameId: String) {
        val c = code ?: return
        store.setGame(c, gameId) { e -> if (e != null) fail(e) }
    }

    fun openLibrary() {
        _screen.value = Screen.Library
    }

    fun goHome() {
        _screen.value = Screen.Home
    }

    fun submit(answers: List<String>) {
        val c = code ?: return
        val r = _room.value ?: return
        store.submitAnswers(c, r.round, answers)
    }

    fun finishRound() {
        val c = code ?: return
        val r = _room.value ?: return
        if (r.phase == "input") store.finishRound(c, r.round, r.letter)
    }

    fun nextRound() {
        val c = code ?: return
        val r = _room.value ?: return
        store.nextRound(c, r.round, r.rounds)
    }

    fun backToLobby() {
        val c = code ?: return
        store.backToLobby(c)
    }

    private fun newCode(): String {
        val letters = "ABCDEFGHJKLMNPQRSTUVWXYZ"
        val sb = StringBuilder()
        repeat(4) { sb.append(letters.random()) }
        return sb.toString()
    }

    override fun onCleared() {
        store.unwatch()
        super.onCleared()
    }
}

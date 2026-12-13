package com.hero3mk.playzo

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class Screen { Home, Lobby, Stop }

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val store = RoomStore(app.applicationContext)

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
    }

    private fun fail(why: String) {
        _error.value = why
        _busy.value = false
    }

    fun createRoom() {
        val n = _name.value.trim()
        if (n.isEmpty()) {
            fail("name")
            return
        }
        if (!configured) {
            fail("offline")
            return
        }
        _busy.value = true
        val c = newCode()
        store.create(c, n) { e ->
            if (e != null) {
                fail(e)
            } else {
                enter(c)
            }
        }
    }

    fun joinRoom(raw: String) {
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
        _busy.value = true
        store.join(c, n) { e ->
            if (e != null) {
                fail(e)
            } else {
                enter(c)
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
                if (r.phase == "lobby") {
                    _screen.value = Screen.Lobby
                } else {
                    _screen.value = Screen.Stop
                }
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
    }

    fun startGame() {
        val c = code ?: return
        store.startGame(c)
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

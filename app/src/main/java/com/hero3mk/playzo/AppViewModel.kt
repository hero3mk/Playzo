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
import com.hero3mk.playzo.games.ludo.LudoLogic

/** Legacy screen values kept for the room overlay. Tabs are the real navigation now. */
enum class Screen { Home, Library, Lobby, Game }

enum class Tab { Home, Library, Friends, Profile }

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val store = RoomStore(app.applicationContext)
    private var local = LocalStore(app.applicationContext)
    private val account = AccountStore(store)

    val configured: Boolean = store.configured
    val myUid: String? get() = store.uid
    val myPlayerId: String
        get() = Prefs.pidOverride(getApplication()).ifBlank { playerId(store.uid) }

    // ---- navigation ----

    private val _tab = MutableStateFlow(Tab.Home)
    val tab: StateFlow<Tab> = _tab

    private val _gameId = MutableStateFlow<String?>(null)
    val gameId: StateFlow<String?> = _gameId

    private val _screen = MutableStateFlow(Screen.Home)
    val screen: StateFlow<Screen> = _screen

    fun setTab(t: Tab) {
        _tab.value = t
        local.setTab(t.name.lowercase())
        if (t != Tab.Library) closeGame()
        clearError()
    }

    fun openGame(id: String) {
        _tab.value = Tab.Library
        _gameId.value = id
        local.setGame(id)
        clearError()
    }

    fun closeGame() {
        _gameId.value = null
        local.setGame(null)
    }

    // ---- identity ----

    /** Guest until a Google account is linked; the profile row reads this. */
    private val _account = MutableStateFlow(AccountState.Guest)
    val accountState: StateFlow<AccountState> = _account

    /** The Google address on this account, empty for a guest. */
    val accountEmail: String
        get() = runCatching { com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.email ?: "" }
            .getOrDefault("")

    /** Show why a Google attempt ended the way it did, in the app's own language. */
    fun noteAuthOutcome(outcome: AuthOutcome) {
        _server.value = authMessage(outcome, _lang.value == "ar")
    }

    private val _profile = MutableStateFlow(Profile())
    val profile: StateFlow<Profile> = _profile

    private val _history = MutableStateFlow<List<MatchEntry>>(emptyList())
    val history: StateFlow<List<MatchEntry>> = _history

    private val _recent = MutableStateFlow<List<RecentPlayer>>(emptyList())
    val recent: StateFlow<List<RecentPlayer>> = _recent

    private val _invites = MutableStateFlow<List<Invite>>(emptyList())
    val invites: StateFlow<List<Invite>> = _invites


    private val _friends = MutableStateFlow<List<Friend>>(emptyList())
    val friends: StateFlow<List<Friend>> = _friends

    private val _requests = MutableStateFlow<List<FriendRequest>>(emptyList())
    val requests: StateFlow<List<FriendRequest>> = _requests

    /** null while fine, otherwise the literal reason the server refused. */
    private val _server = MutableStateFlow<String?>(null)
    val server: StateFlow<String?> = _server

    private val _notice = MutableStateFlow<String?>(null)
    val notice: StateFlow<String?> = _notice

    private fun pushProfile(p: Profile) {
        _profile.value = p
        local.saveProfile(p)
        _name.value = p.username
        Prefs.setName(getApplication(), p.username)
    }

    /** Returns a problem code ("short", "long", "chars") or null when the name is fine. */
    fun setUsername(raw: String): String? {
        val problem = usernameProblem(raw)
        if (problem != null) return problem
        val p = _profile.value.copy(username = raw.trim())
        pushProfile(p)
        syncProfile()
        return null
    }

    /** True when the name is free, false when someone else holds it, null when unknown. */
    fun checkName(raw: String, onResult: (Boolean?) -> Unit) {
        if (!configured) return onResult(null)
        if (usernameProblem(raw) != null) return onResult(null)
        account.nameOwner(raw) { owner ->
            val me = store.uid
            onResult(owner == null || (me != null && owner == me))
        }
    }

    /** Mirror the profile to the server so other people can find it. */
    /** Bumped for every profile write, so a slow write can tell it has been overtaken. */
    private var profileSeq = 0
    /** How many times a write has been re-sent to catch up with a newer profile. */
    private var profileRetries = 0

    /**
     * Mirrors the profile to the server, and keeps the server on the newest version.
     *
     * Two writes can overlap (startup, a pid change, a name change), and the database keeps
     * whichever lands last, which is not necessarily the newest: that is how the account ended up
     * named one thing in the app and another in the database. A write that finds it has been
     * overtaken sends the newest profile again, so the database ends on the same name the app
     * shows, whatever order the writes finish in.
     */
    private fun syncProfile() {
        if (!configured) return
        val seq = ++profileSeq
        val p = _profile.value
        account.saveProfile(p, myPlayerId) { err ->
            if (profileIsStale(seq, profileSeq)) {
                if (profileRetries < 3) {
                    profileRetries++
                    syncProfile()
                }
                return@saveProfile
            }
            profileRetries = 0
            _server.value = err
            if (err == null) _notice.value = null
        }
    }

    /**
     * A player ID that is not in the index is a trap: it shows on the profile, nobody can add
     * that player, and the app says "no such player" as if the other side typed it wrong. So on
     * launch the ID is checked, claimed when it is free, and replaced with a fresh one when
     * somebody else already holds it.
     */
    private fun ensurePid() {
        if (!configured) return
        val u = store.uid ?: return
        val pid = myPlayerId
        if (pid.isBlank() || pid.endsWith("????")) return
        account.pidOwner(pid) { owner ->
            when {
                owner == null -> syncProfile()
                owner == u -> Unit
                else -> {
                    val fresh = freshPlayerId()
                    Prefs.setPidOverride(getApplication(), fresh)
                    Diag.log("pid: " + pid + " was taken, using " + fresh)
                    syncProfile()
                }
            }
        }
    }

    fun addFriend(raw: String, onResult: (String?) -> Unit) {
        if (!configured) {
            onResult("offline")
            return
        }
        account.lookup(raw) { target ->
            if (target == null) {
                // A friend search that finds nobody is not a room problem, and saying "no room
                // with that code" sent him looking at the room box instead of the name.
                onResult("noplayer")
                return@lookup
            }
            account.sendRequest(target) { err -> onResult(err) }
        }
    }

    /** Send a friend request to a player the search already resolved. */
    fun requestFriend(uid: String, onResult: (String?) -> Unit) {
        if (!configured) {
            onResult("offline")
            return
        }
        account.sendRequest(uid) { err -> onResult(err) }
    }

    /** One player by exact name or player id, for the search on the friends screen. */
    fun lookUpPlayer(raw: String, onResult: (PlayerCard?) -> Unit) {
        if (!configured) {
            onResult(null)
            return
        }
        account.lookUp(raw) { card -> onResult(card) }
    }

    /** Ask a friend into the room I am in right now. */
    fun sendInvite(uid: String) {
        val r = _room.value ?: return
        account.sendInvite(uid, r.code, r.game) { err -> if (err != null) _server.value = err }
    }

    fun dismissInvite(from: String) = account.dismissInvite(from)

    fun joinInvite(code: String) {
        if (code.isBlank()) return
        joinRoom(code)
    }

    fun acceptFriend(uid: String) {
        account.accept(uid) { err -> if (err != null) _server.value = err }
    }

    fun declineFriend(uid: String) = account.decline(uid)

    fun removeFriend(uid: String) {
        account.removeFriend(uid) { err -> if (err != null) _server.value = err }
    }

    fun blockFriend(uid: String) {
        account.block(uid) { err -> if (err != null) _server.value = err }
    }

    fun setAvatar(i: Int) = pushProfile(_profile.value.copy(avatar = i.coerceIn(0, AVATAR_GLYPHS.size - 1)))
    fun setColor(i: Int) = pushProfile(_profile.value.copy(color = i.coerceIn(0, AVATAR_COLORS.size - 1)))
    fun setFrame(i: Int) = pushProfile(_profile.value.copy(frame = i.coerceIn(0, AVATAR_FRAMES - 1)))

    /** Store a compressed picture on the profile: local first, then the server copy. */
    fun setPhoto(base64: String) {
        pushProfile(_profile.value.copy(photo = base64))
        syncProfile()
    }

    fun setBannerPhoto(base64: String) {
        pushProfile(_profile.value.copy(bannerPhoto = base64))
        syncProfile()
    }

    fun clearPhoto() {
        pushProfile(_profile.value.copy(photo = ""))
        syncProfile()
    }

    fun clearBannerPhoto() {
        pushProfile(_profile.value.copy(bannerPhoto = ""))
        syncProfile()
    }

    fun setBanner(i: Int) = pushProfile(_profile.value.copy(banner = i.coerceIn(0, com.hero3mk.playzo.ui.BANNER_COUNT - 1)))

    // ---- room ----

    private val _savedRoom = MutableStateFlow<String?>(null)
    val savedRoom: StateFlow<String?> = _savedRoom

    /** How each seated player looks, for the identity headers on a game board. */
    private val _looks = MutableStateFlow<Map<String, com.hero3mk.playzo.Profile>>(emptyMap())
    val looks: StateFlow<Map<String, com.hero3mk.playzo.Profile>> = _looks

    private val _room = MutableStateFlow<Room?>(null)
    val room: StateFlow<Room?> = _room

    private val _name = MutableStateFlow("")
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
    private var minimized = false
    private var activityGame: String? = null
    private var activityRoom: String? = null
    private var activityLocked: Boolean? = null
    private val recorded = HashSet<String>()

    fun setName(v: String) {
        _name.value = v
        Prefs.setName(getApplication(), v)
        if (v.isNotBlank() && usernameProblem(v) == null) {
            pushProfile(_profile.value.copy(username = v.trim()))
        }
    }

    fun toggleSound(on: Boolean) = Sound.setMuted(getApplication(), on)

    fun soundOn(): Boolean = !Sound.muted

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

    /** Salted hash so a room password is never readable out of the database. */
    fun hashPass(raw: String): String {
        if (raw.isBlank()) return ""
        val md = java.security.MessageDigest.getInstance("SHA-256")
        val bytes = md.digest(("playzo:" + raw.trim()).toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }.take(24)
    }

    fun setPass(raw: String) {
        val c = code ?: return
        store.setPass(c, hashPass(raw))
    }

    /** A name that always works, so a missing username never blocks opening a room. */
    private fun defaultName(): String {
        val tail = myPlayerId.takeLast(4)
        return if (Prefs.lang(getApplication()) == "ar") "لاعب " + tail else "Player " + tail
    }

    fun createRoom(gameId: String = "ludo") {
        clearError()
        var n = _profile.value.username.trim()
        if (n.isEmpty()) {
            n = defaultName()
            pushProfile(_profile.value.copy(username = n))
            syncProfile()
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
                // A taken code gets a fresh one; anything else is retried as it is.
                val next = if (e == "exists") newCode() else code
                Handler(Looper.getMainLooper()).postDelayed({
                    store.clearLastError()
                    createWithRetry(next, name, gameId, left - 1)
                }, 1500L)
            } else {
                fail(e)
            }
        }
    }

    fun joinRoom(raw: String, pass: String = "") {
        clearError()
        var n = _profile.value.username.trim()
        if (n.isEmpty()) {
            n = defaultName()
            pushProfile(_profile.value.copy(username = n))
            syncProfile()
        }
        // A player ID looks like a room code and is not one: say so instead of cutting it down
        // to four characters and then reporting that no room exists.
        if (RoomCode.looksLikePlayerId(raw)) {
            fail("playerid")
            return
        }
        val c = RoomCode.normalise(raw)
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
        joinWithRetry(c, n, hashPass(pass), 1)
    }

    private fun joinWithRetry(code: String, name: String, passHash: String, left: Int) {
        store.join(code, name, passHash) { e ->
            if (e == null) {
                enter(code)
                return@join
            }
            if (left > 0) {
                Handler(Looper.getMainLooper()).postDelayed({
                    store.clearLastError()
                    joinWithRetry(code, name, passHash, left - 1)
                }, 1500L)
            } else {
                fail(e)
            }
        }
    }

    private fun enter(c: String) {
        code = c
        local.setLastRoom(c)
        _busy.value = true
        store.watch(c) { r ->
            try {
            _room.value = r
            if (r != null) {
                _busy.value = false
                clearError()
                if (!minimized) _screen.value = if (r.phase == "lobby") Screen.Lobby else Screen.Game
                if (r.phase == "result") recordResult(r)
                // Back in the lobby means the last match is over: each phone clears its own
                // play log and its own die, so the next match starts on a fresh board.
                if (r.player(store.uid) != null) {
                    val locked = r.pass.isNotBlank()
                    if (activityGame != r.game || activityRoom != r.code || activityLocked != locked) {
                        activityGame = r.game
                        activityRoom = r.code
                        activityLocked = locked
                        account.setActivity(r.code, r.game, locked)
                    }
                }
                // One listener per seat, so a board can show who is who. watchLook ignores a
                // uid it is already watching, so this costs nothing on later snapshots.
                r.players.forEach { p ->
                    store.watchLook(p.uid) { look ->
                        val now = _looks.value
                        if (now[p.uid] != look) _looks.value = now + (p.uid to look)
                    }
                }
                val mine = r.player(store.uid)
                if (r.phase == "lobby" && mine != null) {
                    // A fresh match starts on a fresh board, for every game, not just Ludo.
                    // Each phone clears its own seat because the rules only let a player write
                    // their own: ready and the online flag are the only fields that survive.
                    // Only non-empty values are written, so this cannot loop on its own writes.
                    // The room's die belongs to one seat, so that seat clears it, and the host
                    // clears it too in case the seat that rolled it has left.
                    if (r.dieV != 0 && (r.dieSeat == mine.seat || r.host == store.uid)) store.clearDie(c)
                    val keep = setOf("ready", "online")
                    mine.extra.forEach { (k, v) ->
                        if (k !in keep && v.isNotEmpty()) store.setMyField(c, k, "")
                    }
                }
            } else {
                if (code == c && _room.value != null) {
                    // The room disappeared (host left or it was cleared).
                    leave()
                }
            }
            } catch (t: Throwable) {
                // A bad room snapshot must never take the app down: log it and keep the app.
                Diag.crash(t)
            }
        }
    }

    /** Rejoin the room we were in before the app was killed, if it still exists. */
    private fun restoreRoom() {
        try {
            val c = local.lastRoom() ?: return
            if (!configured) return
            store.prepare { err ->
                if (err != null) return@prepare
                try {
                    enter(c)
                } catch (t: Throwable) {
                    Diag.crash(t)
                    local.setLastRoom(null)
                }
            }
        } catch (t: Throwable) {
            // A saved room that no longer exists must not stop the app from starting.
            Diag.crash(t)
            local.setLastRoom(null)
        }
    }

    /** One write per finished match, and only for the player themselves. */
    /**
     * The Ludo board the room's logs build, or null when this room is another game. Ludo has no
     * marks to score from: its result is the board itself, replayed the same way every phone
     * replays it.
     */
    private fun ludoState(r: Room): LudoLogic.State? {
        if (r.game != "ludo") return null
        val seats = r.ordered().take(4)
        if (seats.isEmpty()) return null
        val logs = seats.mapIndexed { i, p -> LudoLogic.decode(r.log(p.uid, "ludo"), i) }
        return LudoLogic.replay(seats.size, LudoLogic.merge(logs))
    }

    private fun recordResult(r: Room) {
        try {
        val me = store.uid ?: return
        if (!r.players.any { it.uid == me }) return
        if (!recorded.add(r.code)) return
        val ludo = ludoState(r)
        val mySeat = r.ordered().indexOfFirst { it.uid == me }
        val mine = if (ludo != null) LudoLogic.points(ludo, mySeat) else r.totalFor(me)
        val better = r.players.count { it.uid != me && r.totalFor(it.uid) > mine }
        val place = if (ludo != null) LudoLogic.place(ludo, mySeat) else better + 1
        // One record, and it is the history: the profile is identity only, and every number the
        // app shows is worked out from this entry. Nothing about the result is written as a total.
        val key = historyKey(me, r.code)
        val entry = MatchEntry(key, r.game, mine, place, r.players.size, System.currentTimeMillis())
        local.addMatch(entry)
        account.saveHistory(me, r.code, entry) { err -> if (err != null) Diag.log("history: $err") }
        // The public summary is the only number other people see, and it is the same computed
        // record this phone shows. It is written by the phone, so it can be inflated.
        account.saveSummary(me, statsFrom(local.history())) { err ->
            if (err != null) Diag.log("summary: $err")
        }
        local.rememberPlayers(r.players, me)
        _history.value = local.history()
        _recent.value = local.recentPlayers()
        } catch (t: Throwable) {
            Diag.crash(t)
        }
    }

    /** Step out of the room view without leaving the room; the Home card brings it back. */
    fun minimize() {
        minimized = true
        _screen.value = Screen.Home
    }

    fun restoreRoomView() {
        val r = _room.value ?: return
        minimized = false
        _screen.value = if (r.phase == "lobby") Screen.Lobby else Screen.Game
    }

    /** Rejoin the room saved from last time, only when the player asks for it. */
    fun resumeSavedRoom() {
        val c = _savedRoom.value ?: return
        if (!configured) {
            fail("offline")
            return
        }
        _busy.value = true
        store.prepare { err ->
            if (err != null) {
                fail(err)
                return@prepare
            }
            try {
                enter(c)
            } catch (t: Throwable) {
                Diag.crash(t)
                local.setLastRoom(null)
                _savedRoom.value = null
                fail("network")
            }
        }
    }

    fun leave() {
        val c = code
        if (c != null) store.leave(c)
        activityGame = null
        activityRoom = null
        activityLocked = null
        account.clearActivity()
        store.unwatch()
        _looks.value = emptyMap()
        code = null
        minimized = false
        local.setLastRoom(null)
        _savedRoom.value = null
        _room.value = null
        _screen.value = Screen.Home
        _busy.value = false
        clearError()
    }

    /** The host removed me from the room: leave, then say so instead of bouncing silently. */
    fun removedByHost() {
        leave()
        _error.value = "kicked"
    }

    fun startGame() {
        val c = code ?: return
        val r = _room.value ?: return
        store.startGame(c, r.game.ifBlank { "ludo" })
    }

    fun setReady(ready: Boolean) {
        val c = code ?: return
        store.setReady(c, ready)
    }

    fun kick(target: String) {
        val c = code ?: return
        val name = _room.value?.player(target)?.name ?: ""
        store.kick(c, target, name)
    }

    /** Host presses start: three seconds of countdown, then the match begins. */
    fun unKick(target: String) {
        val c = code ?: return
        store.unKick(c, target)
    }

    fun beginCountdown(seconds: Int = 3) {
        val c = code ?: return
        store.countdown(c, System.currentTimeMillis() + seconds * 1000L)
    }

    fun clearCountdown() {
        val c = code ?: return
        store.countdown(c, 0L)
    }

    fun sendChat(text: String) {
        val c = code ?: return
        store.sendChat(c, text)
    }

    fun setMyField(key: String, value: String?) {
        val c = code ?: return
        store.setMyField(c, key, value)
    }

    /** Roll the die into the room's own node, so the board reads the room and not my seat. */
    fun rollDie(seat: Int, value: Int, at: Int, done: (String?) -> Unit = {}) {
        val c = code ?: return
        store.rollDie(c, seat, value, at, done)
    }

    /** Clear the room's die once the move it belongs to has been written. */
    fun clearDie() {
        val c = code ?: return
        store.clearDie(c)
    }

    /** Write my own move log, which lives on its own node so it can be append-only. */
    fun setMyLog(key: String, value: String?) {
        val c = code ?: return
        store.setMyLog(c, key, value)
    }

    fun setMark(round: Int, uid: String?, values: List<Int>) {
        val c = code ?: return
        store.setMark(c, round, uid, values)
    }

    fun setMeta(key: String, value: Any?) {
        val c = code ?: return
        store.setMeta(c, key, value)
    }

    fun setMetaMap(values: Map<String, Any?>) {
        val c = code ?: return
        store.setMetaMany(c, values)
    }

    fun setRoomGame(gameId: String) {
        val c = code ?: return
        store.setGame(c, gameId) { e -> if (e != null) fail(e) }
    }

    fun openLibrary() {
        setTab(Tab.Library)
    }

    fun goHome() {
        setTab(Tab.Home)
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

    private fun newCode(): String = RoomCode.generate()

    init {
        Words.load(app.applicationContext)
        Sound.init(app.applicationContext)
        // The profile is the identity now; the old free-text name seeds it once.
        val saved = local.profile()
        if (saved.username.isBlank() && Prefs.name(app).isNotBlank()) {
            val seeded = saved.copy(username = Prefs.name(app).trim())
            local.saveProfile(seeded)
        }
        _profile.value = local.profile()
        _name.value = _profile.value.username
        _history.value = local.history()
        _recent.value = local.recentPlayers()
        _tab.value = runCatching { Tab.valueOf(local.tab().replaceFirstChar { it.uppercase() }) }
            .getOrDefault(Tab.Home)
        _gameId.value = local.game()
        // Cold start does not rejoin a room on its own any more: the Home card offers it.
        _savedRoom.value = local.lastRoom()
        if (configured) try {
            // Check the ID only once the account exists: before that there is no uid to claim it.
            account.setFriendsSink { list -> _friends.value = list }
            account.onInvites = { list -> _invites.value = list }
            account.goOnline { err ->
                if (err != null) _server.value = err else ensurePid()
                // The cache follows the account: once the uid is known, this phone reads and writes
                // only that account's profile and history.
                adoptAccountCache()
                // And only now can the friends and requests listeners be attached. They need the
                // uid to know which node to watch, so attaching them before the account exists
                // left them attached to nothing: a request sent to this phone landed in the
                // database and was never read, and the friend list stayed empty for good.
                attachSocial()
            }
            syncProfile()
        } catch (t: Throwable) {
            // Firebase is a network extra: if it misbehaves the app still opens.
            Diag.crash(t)
        }
    }

    /** Watch the friend list and the incoming requests for whoever is signed in right now. */
    private fun attachSocial() {
        if (!configured || store.uid == null) return
        account.watchFriends { list -> _friends.value = list }
        account.watchRequests { list -> _requests.value = list }
    }

    /**
     * Link this guest to Google. The uid does not change, so nothing has to move: the profile,
     * the player id, friends and history stay where they are, and only the account row changes.
     */
    fun linkGoogle(idToken: String) {
        val before = store.uid
        _account.value = AccountState.Busy
        account.linkGoogle(idToken) { outcome ->
            val after = store.uid
            val transition = accountTransition(before, after, linked = true)
            _account.value = accountStateAfter(transition, outcome)
            _server.value = if (outcome == AuthOutcome.Linked) null else authMessage(outcome, _lang.value == "ar")
            if (outcome == AuthOutcome.Linked) syncProfile()
        }
    }

    /** Sign in to an account that already exists on another phone. */
    fun signInGoogle(idToken: String) {
        val before = store.uid
        _account.value = AccountState.Busy
        account.signInGoogle(idToken) { outcome ->
            val after = store.uid
            val transition = accountTransition(before, after, linked = false)
            _account.value = accountStateAfter(transition, outcome)
            if (transition != AccountTransition.SignedOut && outcome == AuthOutcome.SignedIn) {
                adoptAccountCache()
                syncProfile()
                // A different account means different friends and a different mailbox.
                _friends.value = emptyList()
                _requests.value = emptyList()
                attachSocial()
            } else {
                _server.value = authMessage(outcome, _lang.value == "ar")
            }
        }
    }

    /**
     * Leave the account and carry on as a guest. The cache is wiped by switching to the new guest
     * uid, so the next person on this phone never sees the account that just left.
     */
    fun signOutAccount() {
        account.signOut()
        _account.value = AccountState.Guest
        _profile.value = Profile()
        _history.value = emptyList()
        _recent.value = emptyList()
        _savedRoom.value = null
        _friends.value = emptyList()
        _server.value = signOutDone(_lang.value == "ar")
        _requests.value = emptyList()
        store.prepare { err ->
            if (err == null) {
                adoptAccountCache()
                // The guest is a new uid, so the friends and requests listeners follow it.
                attachSocial()
            } else {
                _server.value = authMessage(AuthOutcome.Offline, _lang.value == "ar")
            }
        }
    }

    /**
     * Point the local cache at the account that is signed in now. A different uid gets its own
     * cache, which is what keeps a signed-out phone from showing the previous player's numbers.
     */
    private fun adoptAccountCache() {
        val uid = store.uid ?: return
        if (local.uid == uid) return
        val ctx = getApplication<Application>().applicationContext
        val legacy = LocalStore(ctx)
        local = LocalStore(ctx, uid)
        local.adoptLegacy(legacy)
        _profile.value = local.profile()
        _name.value = _profile.value.username
        _history.value = local.history()
        _recent.value = local.recentPlayers()
    }

    override fun onCleared() {
        account.stop()
        store.unwatch()
        super.onCleared()
    }
}

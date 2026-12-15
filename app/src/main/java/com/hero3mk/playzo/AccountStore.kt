package com.hero3mk.playzo

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.MutableData
import com.google.firebase.database.ServerValue
import com.google.firebase.database.Transaction
import com.google.firebase.database.ValueEventListener

data class Friend(
    val uid: String,
    val name: String,
    val pid: String,
    val online: Boolean,
    val since: Long,
    /** What they are playing right now, straight from their presence. */
    val game: String = "",
    val room: String = "",
    val locked: Boolean = false,
    val xp: Int = 0,
    val wins: Int = 0,
    val matches: Int = 0,
    val points: Int = 0,
    val avatar: Int = 0,
    val color: Int = 0,
    val frame: Int = 0,
    val banner: Int = 0,
    /** Wins per game id, for the per-game boards. */
    val perGame: Map<String, Int> = emptyMap(),
    val photo: String = "",
    val bannerPhoto: String = ""
)

/** An invite into a friend's room. It arrives in the same mailbox as friend requests. */
data class Invite(
    val from: String,
    val name: String,
    val code: String,
    val game: String,
    val at: Long
)

data class FriendRequest(
    val uid: String,
    val name: String,
    val pid: String,
    val at: Long
)

/**
 * The server side of a player: their profile, the unique claim on their name and player id,
 * their presence, and the friend graph. Everything here is written by the player for
 * themselves; the database rules decide what is allowed, not the client.
 */
/**
 * Exactly what a profile node holds: identity, and nothing a player can earn. The rules refuse
 * xp, wins, matches, points and perGame on this node, so this map must never carry them; the
 * unit test ProfileWireTest pins that.
 */
fun profileFields(profile: Profile, pid: String): Map<String, Any> {
    val map = HashMap<String, Any>()
    map["username"] = profile.username.trim()
    map["usernameLower"] = usernameKey(profile.username)
    map["pid"] = pid
    map["avatar"] = profile.avatar
    map["color"] = profile.color
    map["frame"] = profile.frame
    map["banner"] = profile.banner
    map["photo"] = profile.photo
    map["bannerPhoto"] = profile.bannerPhoto
    return map
}

class AccountStore(private val rooms: RoomStore) {

    /**
     * Whatever a node holds, as text. Null for a nested object, which is never a field.
     * Asking Firebase to convert a value to a type it is not throws, and an exception thrown
     * inside a listener takes the app down with it, so nothing here ever converts.
     */
    private fun str(v: Any?): String? = when (v) {
        null -> null
        is String -> v
        is Long -> v.toString()
        is Int -> v.toString()
        is Double -> v.toString()
        is Boolean -> v.toString()
        else -> null
    }

    private fun num(v: Any?, def: Long = 0L): Long = str(v)?.toLongOrNull() ?: def


    private val db: FirebaseDatabase? get() = rooms.database
    private val uid: String? get() = rooms.uid

    private val friendListeners = HashMap<String, ValueEventListener>()
    private val historyListeners = HashMap<String, ValueEventListener>()
    private val profileListeners = HashMap<String, ValueEventListener>()
    private val presenceListeners = HashMap<String, ValueEventListener>()
    private var friendsListener: ValueEventListener? = null
    private var requestsListener: ValueEventListener? = null
    private val friendMap = LinkedHashMap<String, Friend>()

    private fun ref(path: String) = db?.getReference(path)

    /** Announce that this phone is online, and clear it when the app is killed. */
    fun goOnline(onDone: (String?) -> Unit) {
        rooms.prepare { err ->
            if (err != null) {
                onDone(err)
                return@prepare
            }
            val u = uid ?: return@prepare onDone("auth")
            val p = ref("presence/$u") ?: return@prepare onDone("offline")
            val data = mapOf("online" to true, "ts" to ServerValue.TIMESTAMP)
            p.onDisconnect().setValue(mapOf("online" to false, "ts" to ServerValue.TIMESTAMP))
            p.setValue(data).addOnCompleteListener { t ->
                if (t.isSuccessful) onDone(null) else onDone(describe("presence", t.exception))
            }
        }
    }

    /** Tell friends what room I am in, so they can see it and join. */
    fun setActivity(room: String, game: String, locked: Boolean) {
        val u = uid ?: return
        val p = ref("presence/$u") ?: return
        val data = mapOf(
            "online" to true,
            "room" to room,
            "game" to game,
            "locked" to locked,
            "ts" to ServerValue.TIMESTAMP
        )
        p.updateChildren(data)
    }

    fun clearActivity() {
        val u = uid ?: return
        val p = ref("presence/$u") ?: return
        p.updateChildren(mapOf("room" to "", "game" to "", "locked" to false))
    }

    /** An invite rides in the friend-request mailbox, marked so it is never read as a request. */
    fun sendInvite(targetUid: String, code: String, game: String, onDone: (String?) -> Unit) {
        val me = uid ?: return onDone("auth")
        if (targetUid == me) return onDone("self")
        val data = mapOf(
            "at" to ServerValue.TIMESTAMP,
            "from" to me,
            "kind" to "invite",
            "code" to code,
            "game" to game
        )
        ref("requests/$targetUid/$me")?.setValue(data)?.addOnCompleteListener { t ->
            if (t.isSuccessful) onDone(null) else onDone(describe("invite", t.exception))
        }
    }

    fun dismissInvite(from: String) {
        val me = uid ?: return
        ref("requests/$me/$from")?.removeValue()
    }

    private fun describe(step: String, t: Throwable?): String {
        val msg = if (t == null) "$step: failed" else "$step: " + t.javaClass.simpleName + ": " + (t.message ?: "")
        Diag.log(msg)
        return msg
    }

    /**
     * Save the profile to the server. The name and the player id are claimed first, each with
     * a transaction, so two phones cannot take the same one: whoever writes first keeps it.
     */
    fun saveProfile(profile: Profile, pid: String, onDone: (String?) -> Unit) {
        rooms.prepare { err ->
            if (err != null) {
                onDone(err)
                return@prepare
            }
            val u = uid ?: return@prepare onDone("auth")
            val name = profile.username.trim()
            if (name.isEmpty()) {
                onDone("empty")
                return@prepare
            }
            claim("usernames", usernameKey(name), u) { nameErr ->
                if (nameErr != null) {
                    onDone(nameErr)
                    return@claim
                }
                claim("pids", pid, u) { pidErr ->
                    if (pidErr != null) {
                        onDone(pidErr)
                        return@claim
                    }
                    val map = HashMap<String, Any>(profileFields(profile, pid))
                    map["updatedAt"] = ServerValue.TIMESTAMP
                    ref("profiles/$u")?.setValue(map)?.addOnCompleteListener { t ->
                        if (t.isSuccessful) {
                            Diag.log("profile: saved")
                            onDone(null)
                        } else {
                            onDone(describe("profile-write", t.exception))
                        }
                    }
                }
            }
        }
    }

    /** The Firebase code behind a failed auth call, in the form authOutcome() understands. */
    private fun codeOf(t: Throwable?): String? = (t as? FirebaseAuthException)?.errorCode

    /**
     * Attach Google to the anonymous account. This upgrades the user in place: the uid does not
     * change, so the profile, the player id, friends, history and the public summary all stay
     * exactly where they are. Nothing is copied and nothing is migrated.
     */
    fun linkGoogle(idToken: String, onDone: (AuthOutcome) -> Unit) {
        val auth = FirebaseAuth.getInstance()
        val user = auth.currentUser
        if (user == null) {
            onDone(AuthOutcome.Failed)
            return
        }
        val cred = GoogleAuthProvider.getCredential(idToken, null)
        user.linkWithCredential(cred).addOnCompleteListener { t ->
            onDone(if (t.isSuccessful) AuthOutcome.Linked else authOutcome(codeOf(t.exception)))
        }
    }

    /**
     * Sign in to an account that already exists. This is the honest next step when a Google
     * account belongs to another Playzo account: it opens that one, and this phone's guest
     * progress does not come along.
     */
    fun signInGoogle(idToken: String, onDone: (AuthOutcome) -> Unit) {
        val cred = GoogleAuthProvider.getCredential(idToken, null)
        FirebaseAuth.getInstance().signInWithCredential(cred).addOnCompleteListener { t ->
            onDone(if (t.isSuccessful) AuthOutcome.SignedIn else authOutcome(codeOf(t.exception)))
        }
    }

    /**
     * Leave the account. Listeners are detached first so nothing keeps writing under the old uid;
     * the app then signs in as a fresh guest, which is why the local cache is re-keyed afterwards.
     */
    fun signOut() {
        // Say goodbye first: the rules let a player write only their own presence, and once the
        // token is gone that write can no longer be made. Otherwise friends see them online for
        // as long as the onDisconnect handler takes to fire.
        val u = uid
        if (u != null) {
            ref("presence/$u")?.updateChildren(
                mapOf("online" to false, "room" to "", "game" to "", "locked" to false)
            )
        }
        stop()
        FirebaseAuth.getInstance().signOut()
    }

    /**
     * Record one finished match for this player, once. History is the only place a result lives
     * now, so this write is what every number in the app is worked out from. The rules refuse a
     * second write to the same match; that refusal means it is already recorded, not an error.
     */
    fun saveHistory(uid: String, code: String, entry: MatchEntry, onDone: (String?) -> Unit) {
        val u = uid
        // The room code is written first, to a node only its owner can read: the rules use it to
        // check that the room really finished and that this player was seated in it, and it is
        // not part of the row a friend can read.
        ref("historyCodes/$u/${entry.key}")?.setValue(code)?.addOnCompleteListener {
            ref("history/$u/${entry.key}")?.setValue(
                mapOf(
                    "game" to entry.game,
                    "points" to entry.points,
                    "place" to entry.place,
                    "players" to entry.players,
                    "at" to entry.at
                )
            )?.addOnCompleteListener { t ->
                if (t.isSuccessful) {
                    onDone(null)
                    return@addOnCompleteListener
                }
                val msg = describe("history", t.exception)
                if (msg.contains("permission", true)) onDone(null) else onDone(msg)
            }
        }
    }

    /**
     * The public summary every player may read: the numbers a stranger is allowed to see. It is
     * written by the player's own phone, so it can be inflated; the rules check its shape only.
     * Closing that needs a server, which this project does not have.
     */
    fun saveSummary(uid: String, stats: PlayerStats, onDone: (String?) -> Unit) {
        val data = mapOf(
            "xp" to stats.xp,
            "matches" to stats.matches,
            "wins" to stats.wins,
            "points" to stats.points,
            "at" to ServerValue.TIMESTAMP
        )
        ref("summary/$uid")?.setValue(data)?.addOnCompleteListener { t ->
            if (t.isSuccessful) onDone(null) else onDone(describe("summary", t.exception))
        }
    }

    private fun claim(path: String, key: String, me: String, onDone: (String?) -> Unit) {
        val r = ref("$path/$key") ?: return onDone("offline")
        r.runTransaction(object : Transaction.Handler {
            override fun doTransaction(data: MutableData): Transaction.Result {
                val owner = str(data.value)
                if (owner == null || owner == me) {
                    data.value = me
                    return Transaction.success(data)
                }
                return Transaction.abort()
            }

            override fun onComplete(error: DatabaseError?, committed: Boolean, snap: DataSnapshot?) {
                when {
                    error != null -> onDone(describe("claim-$path", error.toException()))
                    committed -> onDone(null)
                    else -> onDone("taken")
                }
            }
        })
    }

    /**
     * Who holds this name right now, or null when nobody does. Read while the player types,
     * so the field can say "free" or "taken" before the button is pressed. A name that cannot
     * be read comes back free and the claim itself is the authority: the transaction on save
     * is what decides, not this check.
     */
    /**
     * One player by exact name or player id, as a card. Exact only: the rules let a signed-in
     * player read one name they already know, not the list of names, so a search cannot become a
     * dump of every player. A prefix search would need a readable index node, which would expose
     * every name to anyone with the app, so it is not done here.
     */
    fun lookUp(raw: String, onDone: (PlayerCard?) -> Unit) {
        val me = uid
        lookup(raw) { other ->
            if (other == null || other.isBlank() || other == "empty") {
                onDone(null)
                return@lookup
            }
            val out = java.util.concurrent.atomic.AtomicInteger(2)
            var prof: Map<*, *>? = null
            var sum: Map<*, *>? = null
            var isFriend = false
            fun done() {
                if (out.decrementAndGet() > 0) return
                onDone(playerCardOf(other, prof, sum, isFriend, self = other == me))
            }
            ref("friends/$me/$other")?.addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(s: DataSnapshot) {
                    isFriend = s.exists()
                    done()
                }

                override fun onCancelled(error: DatabaseError) {
                    done()
                }
            })
            ref("profiles/$other")?.addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(s: DataSnapshot) {
                    prof = s.value as? Map<*, *>
                    ref("summary/$other")?.addListenerForSingleValueEvent(object : ValueEventListener {
                        override fun onDataChange(s2: DataSnapshot) {
                            sum = s2.value as? Map<*, *>
                            done()
                        }

                        override fun onCancelled(error: DatabaseError) {
                            done()
                        }
                    })
                }

                override fun onCancelled(error: DatabaseError) {
                    done()
                }
            })
        }
    }

    fun nameOwner(raw: String, onDone: (String?) -> Unit) {
        val key = usernameKey(raw)
        if (key.isBlank()) return onDone(null)
        rooms.prepare { err ->
            if (err != null) return@prepare onDone(null)
            val r = ref("usernames/$key") ?: return@prepare onDone(null)
            r.get().addOnCompleteListener { t ->
                onDone(if (t.isSuccessful) str(t.result.value) else null)
            }
        }
    }

    /** Find a player by player id (PZ-XXXX) or by username. */
    fun lookup(raw: String, onDone: (String?) -> Unit) {
        val v = raw.trim()
        if (v.isEmpty()) {
            onDone("empty")
            return
        }
        // A player ID can be written with or without the dash and in any case: one function
        // turns all of them into the key the index actually uses.
        val asPid = RoomCode.normalisePid(v)
        val path = if (asPid.isNotEmpty() && (v.startsWith("PZ", ignoreCase = true) || asPid.substring(3) == v.uppercase()))
            "pids/$asPid" else "usernames/${usernameKey(v)}"
        ref(path)?.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(s: DataSnapshot) {
                onDone(str(s.value))
            }

            override fun onCancelled(error: DatabaseError) {
                onDone(null)
            }
        })
    }

    /** The uid that holds a player ID in the index, or null when nobody does. */
    fun pidOwner(pid: String, onDone: (String?) -> Unit) {
        ref("pids/$pid")?.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(s: DataSnapshot) {
                onDone(str(s.value))
            }

            override fun onCancelled(error: DatabaseError) {
                onDone(null)
            }
        }) ?: onDone(null)
    }

    fun sendRequest(targetUid: String, onDone: (String?) -> Unit) {
        val me = uid ?: return onDone("auth")
        if (targetUid == me) {
            onDone("self")
            return
        }
        val data = mapOf("at" to ServerValue.TIMESTAMP, "from" to me)
        val updates = HashMap<String, Any?>()
        updates["requests/$targetUid/$me"] = data
        updates["outgoing/$me/$targetUid"] = data
        db?.reference?.updateChildren(updates)?.addOnCompleteListener { t ->
            if (t.isSuccessful) onDone(null) else onDone(describe("request", t.exception))
        }
    }

    fun accept(fromUid: String, onDone: (String?) -> Unit) {
        val me = uid ?: return onDone("auth")
        val now = ServerValue.TIMESTAMP
        val updates = HashMap<String, Any?>()
        updates["friends/$me/$fromUid"] = mapOf("since" to now)
        updates["friends/$fromUid/$me"] = mapOf("since" to now)
        updates["requests/$me/$fromUid"] = null
        updates["outgoing/$fromUid/$me"] = null
        db?.reference?.updateChildren(updates)?.addOnCompleteListener { t ->
            if (t.isSuccessful) onDone(null) else onDone(describe("accept", t.exception))
        }
    }

    fun decline(fromUid: String) {
        val me = uid ?: return
        val updates = HashMap<String, Any?>()
        updates["requests/$me/$fromUid"] = null
        updates["outgoing/$fromUid/$me"] = null
        db?.reference?.updateChildren(updates)
    }

    fun removeFriend(otherUid: String, onDone: (String?) -> Unit) {
        val me = uid ?: return onDone("auth")
        val updates = HashMap<String, Any?>()
        updates["friends/$me/$otherUid"] = null
        updates["friends/$otherUid/$me"] = null
        db?.reference?.updateChildren(updates)?.addOnCompleteListener { t ->
            if (t.isSuccessful) onDone(null) else onDone(describe("remove", t.exception))
        }
    }

    fun block(otherUid: String, onDone: (String?) -> Unit) {
        val me = uid ?: return onDone("auth")
        val updates = HashMap<String, Any?>()
        updates["blocked/$me/$otherUid"] = true
        updates["friends/$me/$otherUid"] = null
        updates["requests/$me/$otherUid"] = null
        // A block also drops the request either side had in flight, so no half friendship is
        // left behind. The other side's own outgoing entry is not touched: only they may write
        // it, and a stale "request sent" line on their screen is better than a block that fails.
        updates["outgoing/$me/$otherUid"] = null
        updates["requests/$otherUid/$me"] = null
        db?.reference?.updateChildren(updates)?.addOnCompleteListener { t ->
            if (t.isSuccessful) onDone(null) else onDone(describe("block", t.exception))
        }
    }

    /** Live friend list with presence, rebuilt whenever anything about it changes. */
    fun watchFriends(onList: (List<Friend>) -> Unit) {
        val me = uid ?: return
        val r = ref("friends/$me") ?: return
        friendsListener?.let { r.removeEventListener(it) }
        val l = object : ValueEventListener {
            override fun onDataChange(s: DataSnapshot) {
                val uids = s.children.mapNotNull { it.key }
                // drop listeners for people who are no longer friends
                friendMap.keys.filter { it !in uids }.forEach { gone ->
                    detachFriend(gone)
                    friendMap.remove(gone)
                }
                uids.forEach { attachFriend(it) }
                onList(friendMap.values.sortedBy { it.name.lowercase() })
            }

            override fun onCancelled(error: DatabaseError) {
                Diag.log(describe("friends-read", error.toException()))
            }
        }
        friendsListener = l
        r.addValueEventListener(l)
    }

    private fun attachFriend(other: String) {
        if (friendMap.containsKey(other)) return
        friendMap[other] = Friend(other, "", "", false, 0L)
        val pr = ref("profiles/$other")
        val pl = object : ValueEventListener {
            override fun onDataChange(s: DataSnapshot) {
                val f = friendMap[other] ?: return
                friendMap[other] = f.copy(
                    name = str(s.child("username").value) ?: f.name,
                    pid = str(s.child("pid").value) ?: f.pid,
                    avatar = num(s.child("avatar").value, f.avatar.toLong()).toInt(),
                    color = num(s.child("color").value, f.color.toLong()).toInt(),
                    frame = num(s.child("frame").value, f.frame.toLong()).toInt(),
                    banner = num(s.child("banner").value, f.banner.toLong()).toInt(),
                    photo = str(s.child("photo").value) ?: f.photo,
                    bannerPhoto = str(s.child("bannerPhoto").value) ?: f.bannerPhoto
                )
                pushFriend()
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        profileListeners[other] = pl
        pr?.addValueEventListener(pl)
        // A friend's numbers come from their public summary. Their history is theirs: it is only
        // readable by them and by the people on their friend list, and nothing here needs it.
        val hr = ref("summary/$other")
        val hl = object : ValueEventListener {
            override fun onDataChange(s: DataSnapshot) {
                val f = friendMap[other] ?: return
                friendMap[other] = f.copy(
                    xp = num(s.child("xp").value, 0L).toInt(),
                    wins = num(s.child("wins").value, 0L).toInt(),
                    matches = num(s.child("matches").value, 0L).toInt(),
                    points = num(s.child("points").value, 0L).toInt()
                )
                pushFriend()
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        historyListeners[other] = hl
        hr?.addValueEventListener(hl)
        val xr = ref("presence/$other")
        val xl = object : ValueEventListener {
            override fun onDataChange(s: DataSnapshot) {
                val f = friendMap[other] ?: return
                friendMap[other] = f.copy(
                    online = (str(s.child("online").value) == "true"),
                    game = str(s.child("game").value) ?: "",
                    room = str(s.child("room").value) ?: "",
                    locked = (str(s.child("locked").value) == "true")
                )
                pushFriend()
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        presenceListeners[other] = xl
        xr?.addValueEventListener(xl)
    }

    private var onFriends: ((List<Friend>) -> Unit)? = null
    var onInvites: ((List<Invite>) -> Unit)? = null

    private fun pushFriend() {
        onFriends?.invoke(friendMap.values.sortedBy { it.name.lowercase() })
    }

    fun setFriendsSink(sink: (List<Friend>) -> Unit) {
        onFriends = sink
    }

    private fun detachFriend(other: String) {
        historyListeners.remove(other)?.let { ref("summary/$other")?.removeEventListener(it) }
        profileListeners.remove(other)?.let { ref("profiles/$other")?.removeEventListener(it) }
        presenceListeners.remove(other)?.let { ref("presence/$other")?.removeEventListener(it) }
    }

    /** Incoming friend requests, with the sender's name filled in. */
    fun watchRequests(onList: (List<FriendRequest>) -> Unit) {
        val me = uid ?: return
        val r = ref("requests/$me") ?: return
        requestsListener?.let { r.removeEventListener(it) }
        val l = object : ValueEventListener {
            override fun onDataChange(s: DataSnapshot) {
                val invites = ArrayList<Invite>()
                val items = s.children.mapNotNull { c ->
                    val from = c.key ?: return@mapNotNull null
                    val at = num(c.child("at").value)
                    if (str(c.child("kind").value) == "invite") {
                        invites.add(
                            Invite(
                                from,
                                "",
                                str(c.child("code").value) ?: "",
                                str(c.child("game").value) ?: "",
                                at
                            )
                        )
                        null
                    } else {
                        FriendRequest(from, "", "", at)
                    }
                }
                onInvites?.invoke(invites.sortedByDescending { it.at })
                if (items.isEmpty()) {
                    onList(emptyList())
                    return
                }
                val out = ArrayList<FriendRequest>()
                var left = items.size
                items.forEach { item ->
                    ref("profiles/${item.uid}")?.addListenerForSingleValueEvent(object : ValueEventListener {
                        override fun onDataChange(p: DataSnapshot) {
                            out.add(
                                item.copy(
                                    name = str(p.child("username").value) ?: "?",
                                    pid = str(p.child("pid").value) ?: ""
                                )
                            )
                            left--
                            if (left == 0) onList(out.sortedByDescending { it.at })
                        }

                        override fun onCancelled(error: DatabaseError) {
                            out.add(item)
                            left--
                            if (left == 0) onList(out)
                        }
                    })
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Diag.log(describe("requests-read", error.toException()))
            }
        }
        requestsListener = l
        r.addValueEventListener(l)
    }

    fun stop() {
        friendsListener?.let { ref("friends/${uid ?: ""}")?.removeEventListener(it) }
        requestsListener?.let { ref("requests/${uid ?: ""}")?.removeEventListener(it) }
        friendsListener = null
        requestsListener = null
        profileListeners.keys.toList().forEach { detachFriend(it) }
        friendMap.clear()
    }
}

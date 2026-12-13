package com.hero3mk.playzo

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
class AccountStore(private val rooms: RoomStore) {

    private val db: FirebaseDatabase? get() = rooms.database
    private val uid: String? get() = rooms.uid

    private val friendListeners = HashMap<String, ValueEventListener>()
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
            claim("usernames", name.lowercase(), u) { nameErr ->
                if (nameErr != null) {
                    onDone(nameErr)
                    return@claim
                }
                claim("pids", pid, u) { pidErr ->
                    if (pidErr != null) {
                        onDone(pidErr)
                        return@claim
                    }
                    val map = HashMap<String, Any>()
                    map["username"] = name
                    map["usernameLower"] = name.lowercase()
                    map["pid"] = pid
                    map["avatar"] = profile.avatar
                    map["color"] = profile.color
                    map["frame"] = profile.frame
                    map["xp"] = profile.xp
                    map["banner"] = profile.banner
                    map["matches"] = profile.matches
                    map["wins"] = profile.wins
                    map["points"] = profile.points
                    val games = HashMap<String, Any>()
                    for ((id, st) in profile.perGame) {
                        games[id] = mapOf("matches" to st.matches, "wins" to st.wins, "points" to st.points)
                    }
                    map["perGame"] = games
                    map["photo"] = profile.photo
                    map["bannerPhoto"] = profile.bannerPhoto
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

    private fun claim(path: String, key: String, me: String, onDone: (String?) -> Unit) {
        val r = ref("$path/$key") ?: return onDone("offline")
        r.runTransaction(object : Transaction.Handler {
            override fun doTransaction(data: MutableData): Transaction.Result {
                val owner = data.getValue(String::class.java)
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

    /** Find a player by player id (PZ-XXXX) or by username. */
    fun lookup(raw: String, onDone: (String?) -> Unit) {
        val v = raw.trim()
        if (v.isEmpty()) {
            onDone("empty")
            return
        }
        val path = if (v.startsWith("PZ-", ignoreCase = true)) "pids/${v.uppercase()}" else "usernames/${v.lowercase()}"
        ref(path)?.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(s: DataSnapshot) {
                onDone(s.getValue(String::class.java))
            }

            override fun onCancelled(error: DatabaseError) {
                onDone(null)
            }
        })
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
                val games = HashMap<String, Int>()
                s.child("perGame").children.forEach { g ->
                    val id = g.key
                    if (id != null) games[id] = g.child("wins").getValue(Long::class.java)?.toInt() ?: 0
                }
                friendMap[other] = f.copy(
                    name = s.child("username").getValue(String::class.java) ?: f.name,
                    pid = s.child("pid").getValue(String::class.java) ?: f.pid,
                    xp = s.child("xp").getValue(Long::class.java)?.toInt() ?: f.xp,
                    wins = s.child("wins").getValue(Long::class.java)?.toInt() ?: f.wins,
                    matches = s.child("matches").getValue(Long::class.java)?.toInt() ?: f.matches,
                    points = s.child("points").getValue(Long::class.java)?.toInt() ?: f.points,
                    avatar = s.child("avatar").getValue(Long::class.java)?.toInt() ?: f.avatar,
                    color = s.child("color").getValue(Long::class.java)?.toInt() ?: f.color,
                    frame = s.child("frame").getValue(Long::class.java)?.toInt() ?: f.frame,
                    banner = s.child("banner").getValue(Long::class.java)?.toInt() ?: f.banner,
                    perGame = games,
                    photo = s.child("photo").getValue(String::class.java) ?: f.photo,
                    bannerPhoto = s.child("bannerPhoto").getValue(String::class.java) ?: f.bannerPhoto
                )
                pushFriend()
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        profileListeners[other] = pl
        pr?.addValueEventListener(pl)
        val xr = ref("presence/$other")
        val xl = object : ValueEventListener {
            override fun onDataChange(s: DataSnapshot) {
                val f = friendMap[other] ?: return
                friendMap[other] = f.copy(
                    online = s.child("online").getValue(Boolean::class.java) ?: false,
                    game = s.child("game").getValue(String::class.java) ?: "",
                    room = s.child("room").getValue(String::class.java) ?: "",
                    locked = s.child("locked").getValue(Boolean::class.java) ?: false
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
                    val at = c.child("at").getValue(Long::class.java) ?: 0L
                    if (c.child("kind").getValue(String::class.java) == "invite") {
                        invites.add(
                            Invite(
                                from,
                                "",
                                c.child("code").getValue(String::class.java) ?: "",
                                c.child("game").getValue(String::class.java) ?: "",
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
                                    name = p.child("username").getValue(String::class.java) ?: "?",
                                    pid = p.child("pid").getValue(String::class.java) ?: ""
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

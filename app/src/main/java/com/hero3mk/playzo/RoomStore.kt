package com.hero3mk.playzo

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.MutableData
import com.google.firebase.database.Transaction
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.hero3mk.playzo.games.ludo.LudoLogic

/**
 * Rooms live in Firebase Realtime Database on the free Spark plan.
 * Every phone reads the whole room and writes only its own seat and answers.
 */
class RoomStore(private val ctx: Context) {

    var uid: String? = null
        private set

    /** The last raw failure from Firebase, shown small under the friendly message. */
    var lastError: String? = null
        private set

    fun clearLastError() {
        lastError = null
    }

    private var db: FirebaseDatabase? = null
    private var auth: FirebaseAuth? = null
    private var root: DatabaseReference? = null
    private var listener: ValueEventListener? = null
    private var watched: String? = null

    val configured: Boolean = BuildConfig.FB_API_KEY.isNotBlank() &&
            BuildConfig.FB_APP_ID.isNotBlank() &&
            BuildConfig.FB_PROJECT_ID.isNotBlank() &&
            BuildConfig.FB_DB_URL.isNotBlank()

    init {
        if (configured) {
            try {
                val opts = FirebaseOptions.Builder()
                    .setApplicationId(BuildConfig.FB_APP_ID)
                    .setApiKey(BuildConfig.FB_API_KEY)
                    .setProjectId(BuildConfig.FB_PROJECT_ID)
                    .setDatabaseUrl(BuildConfig.FB_DB_URL)
                    .build()
                val app = try {
                    FirebaseApp.getInstance()
                } catch (e: IllegalStateException) {
                    FirebaseApp.initializeApp(ctx, opts)
                }
                if (app != null) {
                    db = FirebaseDatabase.getInstance(app)
                    auth = FirebaseAuth.getInstance(app)
                    uid = auth?.currentUser?.uid
                    root = db?.reference
                }
            } catch (e: Exception) {
                lastError = describe("init", e)
                db = null
                auth = null
                root = null
            }
        }
    }

    /** The live database handle, shared with the account layer. */
    val database: FirebaseDatabase? get() = db

    /** Sign in if needed, then hand back the uid. Used by reconnect on cold start. */
    fun prepare(onReady: (String?) -> Unit) = ensureAuth(onReady)

    private fun ensureAuth(onReady: (String?) -> Unit) {
        val a = auth
        if (a == null) {
            onReady("offline")
            return
        }
        val current = a.currentUser
        if (current != null) {
            uid = current.uid
            onReady(null)
            return
        }
        a.signInAnonymously().addOnCompleteListener { task ->
            if (task.isSuccessful) {
                val user = task.result?.user
                uid = user?.uid
                if (user == null) {
                    onReady("auth")
                    return@addOnCompleteListener
                }
                // Wait for a cached token before touching the database: the realtime client
                // picks the credential up asynchronously, and a write in the same tick can
                // reach the server unauthenticated and be refused.
                user.getIdToken(false).addOnCompleteListener {
                    Diag.log("auth: signed in anonymously")
                    onReady(null)
                }
            } else {
                lastError = describe("auth", task.exception)
                onReady("auth")
            }
        }
    }

    private fun describe(step: String, t: Throwable?): String {
        val text = if (t == null) "$step: failed, no exception" else
            "$step: " + t.javaClass.simpleName + ": " + (t.message ?: "no message")
        Diag.log(text)
        return text
    }

    private fun playerMap(name: String, seat: Int): HashMap<String, Any> {
        val m = HashMap<String, Any>()
        m["name"] = name
        m["seat"] = seat
        return m
    }

    fun create(code: String, name: String, gameId: String, onDone: (String?) -> Unit) {
        val ref = root
        if (ref == null) {
            onDone("offline")
            return
        }
        ensureAuth { err ->
            if (err != null) {
                onDone(err)
                return@ensureAuth
            }
            val u = uid
            if (u == null) {
                onDone("auth")
                return@ensureAuth
            }
            val room = ref.child("rooms").child(code)
            room.addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snap: DataSnapshot) {
                    if (snap.exists()) {
                        onDone("exists")
                        return
                    }
                    val meta = HashMap<String, Any>()
                    meta["host"] = u
                    meta["game"] = gameId
                    meta["phase"] = "lobby"
                    meta["round"] = 1
                    meta["rounds"] = ROUNDS
                    meta["letter"] = ""
                    meta["endsAt"] = 0L
                    meta["createdAt"] = System.currentTimeMillis()
                    // The order is the rules': meta first, because a seat may only be taken
                    // while the room is in the lobby and the room is not in a phase until its
                    // meta exists; then the seat, because the player record's validate checks
                    // that the seat it names is already held by this uid; then the player.
                    val metaRef = room.child("meta")
                    metaRef.setValue(meta).addOnCompleteListener { mt ->
                        if (!mt.isSuccessful) {
                            lastError = describe("create-meta", mt.exception)
                            onDone("network")
                            return@addOnCompleteListener
                        }
                        val seatRef = room.child("seats").child("0")
                        seatRef.runTransaction(object : Transaction.Handler {
                            override fun doTransaction(d: MutableData): Transaction.Result {
                                val owner = d.value as? String
                                if (owner != null && owner != u) return Transaction.abort()
                                d.value = u
                                return Transaction.success(d)
                            }

                            override fun onComplete(error: DatabaseError?, committed: Boolean, snap: DataSnapshot?) {
                                if (error != null) {
                                    // Leave nothing behind: a room with meta and no players is a
                                    // room nobody can join, and the host can still delete it.
                                    metaRef.removeValue()
                                    lastError = describe("create-seat", error.toException())
                                    onDone("network")
                                    return
                                }
                                if (!committed) {
                                    metaRef.removeValue()
                                    onDone("exists")
                                    return
                                }
                                room.child("players").child(u).setValue(playerMap(name, 0))
                                    .addOnCompleteListener { t ->
                                        if (t.isSuccessful) {
                                            Diag.log("create: room written")
                                            markOnline(code, u)
                                            onDone(null)
                                        } else {
                                            lastError = describe("create-write", t.exception)
                                            onDone("network")
                                        }
                                    }
                            }
                        })
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    lastError = describe("read", error.toException())
                    onDone("network")
                }
            })
        }
    }

    fun setGame(code: String, gameId: String, onDone: (String?) -> Unit) {
        val ref = root
        if (ref == null) {
            onDone("offline")
            return
        }
        ref.child("rooms").child(code).child("meta").child("game").setValue(gameId)
            .addOnCompleteListener { t ->
                if (t.isSuccessful) onDone(null) else {
                    lastError = describe("set-game", t.exception)
                    onDone("network")
                }
            }
    }

    fun join(code: String, name: String, rawPass: String = "", onDone: (String?) -> Unit) {
        val ref = root
        if (ref == null) {
            onDone("offline")
            return
        }
        ensureAuth { err ->
            if (err != null) {
                onDone(err)
                return@ensureAuth
            }
            val u = uid
            if (u == null) {
                onDone("auth")
                return@ensureAuth
            }
            val room = ref.child("rooms").child(code)
            room.child("meta").addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(metaSnap: DataSnapshot) {
                    if (!metaSnap.exists()) {
                        onDone("notfound")
                        return
                    }
                    // A room is locked in one of two ways. The derived key is the new one: the
                    // phone proves the password by writing the key the room holds, and the seat
                    // rule refuses the seat when the two differ. The old hash is kept only for
                    // rooms made before the key existed, and is compared here.
                    val locked = metaSnap.child("locked").value == true
                    val salt = txt(metaSnap, "salt")
                    val oldPass = txt(metaSnap, "pass")
                    val shape = RoomPass.shape(locked, salt, oldPass)
                    if (shape == RoomPass.Shape.LEGACY && oldPass != RoomPass.legacyHash(rawPass)) {
                        onDone("pass")
                        return
                    }
                    if (shape == RoomPass.Shape.DERIVED && rawPass.isBlank()) {
                        onDone("pass")
                        return
                    }
                    room.child("players").addListenerForSingleValueEvent(object : ValueEventListener {
                        override fun onDataChange(p: DataSnapshot) {
                            if (p.hasChild(u)) {
                                room.child("players").child(u).child("name").setValue(name)
                                    .addOnCompleteListener { t ->
                                        if (t.isSuccessful) {
                                            markOnline(code, u)
                                            onDone(null)
                                        } else {
                                            lastError = describe("join-name", t.exception)
                                            onDone("network")
                                        }
                                    }
                                return
                            }
                            // A match that is already being played keeps the players it
                            // started with. A seat taken mid-match would put a new colour on
                            // a Ludo board and a new hand in a card game, so a stranger is
                            // turned away with a reason instead.
                            // Only the lobby is joinable. A game may invent its own phases
                            // after play starts (result, vote, input), so the test is that the
                            // room is in the lobby, not that it is not in play.
                            val phase = txt(metaSnap, "phase")
                            if (phase.isNotBlank() && phase != "lobby") {
                                onDone("started")
                                return
                            }
                            val game = txt(metaSnap, "game").ifBlank { "ludo" }
                            val cap = com.hero3mk.playzo.games.GameRegistry.byId(game)?.info?.maxPlayers ?: 4
                            // The lowest free seat, not the number of players: after someone
                            // leaves, counting would hand the next arrival a seat that is
                            // already taken, and two players would share a colour.
                            val taken = p.children.mapNotNull { num(it, "seat", -1L).takeIf { n -> n >= 0L }?.toInt() }.toSet()
                            val seat = firstFreeSeat(taken, cap)
                            if (seat < 0) {
                                onDone("full")
                                return
                            }
                            // The seat is claimed by a transaction on its own index, so two
                            // players who join in the same moment cannot both take it: the
                            // database decides, and the loser moves to the next free seat.
                            val proofRef = ref.child("proofs").child(code).child(u)
                            fun claimSeat(want: Int) {
                                val seatRef = room.child("seats").child(want.toString())
                                seatRef.runTransaction(object : Transaction.Handler {
                                    override fun doTransaction(d: MutableData): Transaction.Result {
                                        val owner = d.value as? String
                                        if (owner != null && owner != u) return Transaction.abort()
                                        d.value = u
                                        return Transaction.success(d)
                                    }

                                    override fun onComplete(error: DatabaseError?, committed: Boolean, snap: DataSnapshot?) {
                                        if (error != null) {
                                            lastError = describe("join-seat", error.toException())
                                            onDone("network")
                                            return
                                        }
                                        if (!committed) {
                                            // With a locked room the seat is refused when the
                                            // proof does not match, and a wrong proof refuses
                                            // every seat: the free seat was already known from
                                            // the lobby read, so a refusal here means the
                                            // password, not a race.
                                            if (shape == RoomPass.Shape.DERIVED) {
                                                onDone("pass")
                                                return
                                            }
                                            val next = want + 1
                                            if (next >= cap) onDone("full") else claimSeat(next)
                                            return
                                        }
                                        room.child("players").child(u).setValue(playerMap(name, want))
                                            .addOnCompleteListener { t ->
                                                if (t.isSuccessful) {
                                                    // The proof has done its work; it is not left
                                                    // in the database to be read or reused.
                                                    if (shape == RoomPass.Shape.DERIVED) proofRef.removeValue()
                                                    Diag.log("join: seat " + want + " claimed")
                                                    markOnline(code, u)
                                                    onDone(null)
                                                } else {
                                                    lastError = describe("join-write", t.exception)
                                                    onDone("network")
                                                }
                                            }
                                    }
                                })
                            }
                            if (shape == RoomPass.Shape.DERIVED) {
                                proofRef.setValue(RoomPass.derive(rawPass, salt))
                                    .addOnCompleteListener { t ->
                                        if (t.isSuccessful) claimSeat(seat) else onDone("pass")
                                    }
                            } else {
                                claimSeat(seat)
                            }
                        }

                        override fun onCancelled(error: DatabaseError) {
                            onDone("network")
                        }
                    })
                }

                override fun onCancelled(error: DatabaseError) {
                    lastError = describe("read", error.toException())
                    onDone("network")
                }
            })
        }
    }

    fun watch(code: String, onRoom: (Room?) -> Unit) {
        val ref = root
        if (ref == null) {
            onRoom(null)
            return
        }
        unwatch()
        val l = object : ValueEventListener {
            override fun onDataChange(s: DataSnapshot) {
                if (!s.exists()) {
                    onRoom(null)
                    return
                }
                // A listener that throws takes the app down with it, so a room that cannot be
                // parsed leaves the last good board on screen and is written to the log instead.
                val r = runCatching { parse(code, s) }.getOrElse { e ->
                    lastError = describe("room-parse", e)
                    return
                }
                onRoom(r)
            }

            override fun onCancelled(error: DatabaseError) {
                onRoom(null)
            }
        }
        listener = l
        watched = code
        ref.child("rooms").child(code).addValueEventListener(l)
    }

    fun unwatch() {
        val l = listener
        val c = watched
        val ref = root
        if (l != null && c != null && ref != null) {
            ref.child("rooms").child(c).removeEventListener(l)
        }
        listener = null
        watched = null
        lookListeners.forEach { (uid, vl) -> ref?.child("profiles")?.child(uid)?.removeEventListener(vl) }
        lookListeners.clear()
    }

    /** Whatever a node holds, as text. Null for a nested object, which is never a field. */
    private fun asText(v: Any?): String? = when (v) {
        null -> null
        is String -> v
        is Long -> v.toString()
        is Int -> v.toString()
        is Double -> v.toString()
        is Boolean -> v.toString()
        else -> null
    }

    /** Whatever a node holds, as a number, with a fallback. Never throws on a wrong type. */
    private fun asNum(v: Any?, def: Long = 0L): Long = asText(v)?.toLongOrNull() ?: def

    /** A child node as text, blank when it is missing or is itself an object. */
    private fun txt(n: DataSnapshot, key: String): String = asText(n.child(key).value) ?: ""

    /** A child node as a number, with a fallback. */
    private fun num(n: DataSnapshot, key: String, def: Long = 0L): Long = asNum(n.child(key).value, def)

    private fun parse(code: String, s: DataSnapshot): Room {
        val meta = s.child("meta")
        val phase = txt(meta, "phase").ifBlank { "lobby" }
        val host = txt(meta, "host")
        val round = num(meta, "round", 1L).toInt()
        val rounds = num(meta, "rounds", ROUNDS.toLong()).toInt()
        val game = txt(meta, "game").ifBlank { "ludo" }
        val letter = txt(meta, "letter")
        val draw = txt(meta, "draw")
        val countdown = num(meta, "countdown")
        val pass = txt(meta, "pass")
        val endsAt = num(meta, "endsAt")
        val dieNode = s.child("die")
        val dieV = num(dieNode, "v").toInt()
        val dieSeat = num(dieNode, "seat", -1L).toInt()
        val dieN = num(dieNode, "n", -1L).toInt()

        val logs = HashMap<String, Map<String, String>>()
        s.child("logs").children.forEach { l ->
            val u = l.key
            if (u != null) {
                val fields = HashMap<String, String>()
                l.children.forEach { f -> f.key?.let { k -> fields[k] = asText(f.value) ?: "" } }
                logs[u] = fields
            }
        }

        val players = ArrayList<Player>()
        s.child("players").children.forEach { p ->
            val u = p.key
            if (u != null) {
                val name = txt(p, "name").ifBlank { "?" }
                val seat = num(p, "seat").toInt()
                val extra = HashMap<String, String>()
                p.children.forEach { c ->
                    val k = c.key
                    if (k != null && k != "name" && k != "seat") {
                        // Read the raw value: asking Firebase to convert a node to a type it
                        // is not throws, and that exception used to kill the room listener.
                        asText(c.value)?.let { extra[k] = it }
                    }
                }
                players.add(Player(u, name, seat, extra))
            }
        }
        players.sortBy { it.seat }

        val chat = ArrayList<ChatMsg>()
        s.child("players").children.forEach { p ->
            val u = p.key
            val nm = txt(p, "name").ifBlank { "?" }
            if (u != null) {
                p.child("chat").children.forEach { m ->
                    val text = asText(m.child("t").value)
                    if (!text.isNullOrBlank()) {
                        val at = num(m, "at")
                        chat.add(ChatMsg(u, nm, text, at))
                    }
                }
            }
        }
        chat.sortBy { it.at }

        val extraMeta = HashMap<String, String>()
        meta.children.forEach { m ->
            val k = m.key
            if (k != null) asText(m.value)?.let { extraMeta[k] = it }
        }

        val kicked = HashSet<String>()
        val kickedNames = HashMap<String, String>()
        meta.child("kicked").children.forEach { k ->
            val u = k.key
            if (u != null) {
                kicked.add(u)
                val v = asText(k.value) ?: ""
                if (v.isNotBlank() && v != "1") kickedNames[u] = v
            }
        }

        val answers = HashMap<String, List<String>>()
        s.child("answers").child(round.toString()).children.forEach { p ->
            val u = p.key
            if (u != null) {
                answers[u] = (0 until CATS).map { i ->
                    txt(p, i.toString())
                }
            }
        }

        val marks = HashMap<Int, Map<String, List<Int>>>()
        s.child("marks").children.forEach { r ->
            val rn = r.key?.toIntOrNull()
            if (rn != null) {
                val per = HashMap<String, List<Int>>()
                r.children.forEach { p ->
                    val u = p.key
                    if (u != null) {
                        per[u] = (0 until CATS).map { i ->
                            (asNum(p.child(i.toString()).value)).toInt()
                        }
                    }
                }
                marks[rn] = per
            }
        }

        return Room(
            code, host, game, phase, round, rounds, letter, endsAt, players, answers, marks,
            draw, chat, countdown, kicked, kickedNames, pass, extraMeta, logs,
            dieV, dieSeat, dieN
        )
    }

    fun submitAnswers(code: String, round: Int, answers: List<String>) {
        val ref = root ?: return
        val u = uid ?: return
        val map = HashMap<String, Any>()
        for (i in 0 until CATS) map[i.toString()] = answers.getOrNull(i) ?: ""
        ref.child("rooms").child(code).child("answers").child(round.toString()).child(u).setValue(map)
    }

    fun startGame(code: String, gameId: String) {
        val ref = root ?: return
        val room = ref.child("rooms").child(code)
        room.child("answers").removeValue()
        room.child("marks").removeValue()
        val updates = HashMap<String, Any?>()
        updates["meta/game"] = gameId
        // A kick belongs to the room as it was, not to the next match.
        updates["meta/kicked"] = null
        updates["meta/round"] = 1
        updates["meta/winner"] = ""
        if (gameId == "mafia") {
            // A fresh deal every match: the seed decides the roles on every phone.
            updates["meta/seed"] = (100000..999999).random()
            updates["meta/dead"] = ""
            updates["meta/winner"] = ""
            updates["meta/lastNight"] = ""
            updates["meta/lastVote"] = ""
        }
        if (gameId == "stop") {
            updates["meta/phase"] = "input"
            updates["meta/letter"] = StopLogic.pickLetter()
            updates["meta/endsAt"] = System.currentTimeMillis() + ROUND_SECONDS * 1000L
        } else {
            updates["meta/phase"] = "play"
            updates["meta/letter"] = ""
            updates["meta/endsAt"] = 0L
        }
        room.updateChildren(updates)
    }

    /** Write one field of my own seat. The rules allow nothing else from a player. */
    fun setMyField(code: String, key: String, value: String?) {
        val ref = root ?: return
        val u = uid ?: return
        ref.child("rooms").child(code).child("players").child(u).child(key).setValue(value)
    }

    /**
     * Write my own move log. It lives under logs/<code>/<uid>/<key> rather than inside my player
     * node, so the rules can make it append-only and refuse a delete while a match is running:
     * a rule on a child path cannot take back a write its parent allows.
     */
    fun setMyLog(code: String, key: String, value: String?) {
        val ref = root ?: return
        val u = uid ?: return
        ref.child("rooms").child(code).child("logs").child(u).child(key).setValue(value)
    }

    /**
     * Roll the die into the room's own node. It is a transaction, so the roll already made this
     * turn cannot be replaced by a second tap: the node names the seat and the move index, and a
     * second write for the same move is aborted. The rules only accept a write whose seat is
     * held by the writer.
     */
    fun rollDie(code: String, seat: Int, value: Int, at: Int, done: (String?) -> Unit = {}) {
        val ref = root ?: return done("no database")
        ref.child("rooms").child(code).child("die").runTransaction(object : Transaction.Handler {
            override fun doTransaction(m: MutableData): Transaction.Result {
                val cur = m.value as? Map<*, *>
                val curN = asNum(cur?.get("n"), -1L).toInt()
                val curV = asNum(cur?.get("v")).toInt()
                if (!LudoLogic.dieWritable(curN, curV, at)) {
                    // This move already has a die. Keep the first roll: a roll is never replaced
                    // and never taken back, whoever writes it.
                    return Transaction.abort()
                }
                m.value = mapOf(
                    "v" to value, "seat" to seat, "n" to at,
                    "at" to System.currentTimeMillis()
                )
                return Transaction.success(m)
            }

            override fun onComplete(e: DatabaseError?, committed: Boolean, snap: DataSnapshot?) {
                done(e?.message)
            }
        })
    }

    /**
     * Clear the die. Only outside play: the rules refuse a delete while the phase is play, so a
     * die cannot be taken back mid-move. This is the reset between matches.
     */
    fun clearDie(code: String) {
        val ref = root ?: return
        ref.child("rooms").child(code).child("die").removeValue()
    }

    /**
     * Lock or unlock the room.
     *
     * A locked room keeps a PBKDF2 key at `secrets/<code>`, which no client may read, and a salt
     * and a flag in its meta, which are readable. A joining phone proves the password by writing
     * the same key to `proofs/<code>/<uid>` and the seat rule compares the two. Writing the
     * secret before the flag means a joiner never sees a room that claims to be locked with
     * nothing to check against. Setting a password on an older room also clears its old hash,
     * which moves that room onto the new path for good.
     */
    fun setPass(code: String, raw: String, onDone: (String?) -> Unit = {}) {
        val ref = root ?: return
        val room = ref.child("rooms").child(code)
        val pass = raw.trim()
        if (pass.isBlank()) {
            room.updateChildren(
                mapOf("meta/locked" to false, "meta/pass" to null, "meta/salt" to null)
            )
            ref.child("secrets").child(code).removeValue()
            onDone(null)
            return
        }
        val salt = RoomPass.newSalt()
        val key = RoomPass.derive(pass, salt)
        ref.child("secrets").child(code).setValue(key).addOnCompleteListener { t ->
            if (!t.isSuccessful) {
                lastError = describe("set-pass", t.exception)
                onDone("network")
                return@addOnCompleteListener
            }
            room.updateChildren(
                mapOf("meta/locked" to true, "meta/salt" to salt, "meta/pass" to null)
            ).addOnCompleteListener { u ->
                if (u.isSuccessful) onDone(null) else {
                    lastError = describe("set-pass-flag", u.exception)
                    onDone("network")
                }
            }
        }
    }

    /** Ready is the player's own flag, so it lives in their own seat. */
    fun setReady(code: String, ready: Boolean) {
        val ref = root ?: return
        val u = uid ?: return
        ref.child("rooms").child(code).child("players").child(u).child("ready")
            .setValue(if (ready) "1" else "")
    }

    /** The host marks a player for removal; that player's own client then leaves. */
    /**
     * This seat is live. Firebase sets the same field to "0" the moment the connection drops,
     * so a player who loses signal shows as offline instead of a seat that looks occupied.
     */
    private fun markOnline(code: String, u: String) {
        val ref = root ?: return
        val online = ref.child("rooms").child(code).child("players").child(u).child("online")
        online.setValue("1")
        online.onDisconnect().setValue("0")
    }

    private val lookListeners = HashMap<String, ValueEventListener>()

    /**
     * How one seated player looks: their own photo and banner when they set them, the drawn
     * avatar and banner when they did not. One listener per seat, kept until the room closes.
     */
    fun watchLook(uid: String, onLook: (com.hero3mk.playzo.Profile) -> Unit) {
        val ref = root ?: return
        if (lookListeners.containsKey(uid)) return
        val l = object : ValueEventListener {
            override fun onDataChange(s: DataSnapshot) {
                onLook(
                    com.hero3mk.playzo.Profile(
                        username = txt(s, "username"),
                        avatar = num(s, "avatar").toInt(),
                        color = num(s, "color").toInt(),
                        frame = num(s, "frame").toInt(),
                        banner = num(s, "banner").toInt(),
                        photo = txt(s, "photo"),
                        bannerPhoto = txt(s, "bannerPhoto")
                    )
                )
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        lookListeners[uid] = l
        ref.child("profiles").child(uid).addValueEventListener(l)
    }

    /** Remove a player. Their name is kept with the mark so the host can undo it by name. */
    fun kick(code: String, target: String, name: String = "") {
        val ref = root ?: return
        ref.child("rooms").child(code).child("meta").child("kicked").child(target)
            .setValue(if (name.isBlank()) "1" else name.take(24))
    }

    /** Put a removed player back: the same screen that removes can undo it. */
    fun unKick(code: String, target: String) {
        val ref = root ?: return
        ref.child("rooms").child(code).child("meta").child("kicked").child(target).removeValue()
    }

    /** The host starts a countdown; every phone shows the same number. */
    fun countdown(code: String, endsAt: Long) {
        val ref = root ?: return
        ref.child("rooms").child(code).child("meta").child("countdown").setValue(endsAt)
    }

    /** A chat line goes under the writer's own seat, so no new rule is needed for it. */
    fun sendChat(code: String, text: String) {
        val ref = root ?: return
        val u = uid ?: return
        val clean = text.trim().take(180)
        if (clean.isEmpty()) return
        val now = System.currentTimeMillis()
        ref.child("rooms").child(code).child("players").child(u).child("chat").child(now.toString())
            .setValue(mapOf("t" to clean, "at" to now))
    }

    /** The host writes a round's marks at the room root, where the rules allow it. */
    fun setMark(code: String, round: Int, uid: String?, values: List<Int>) {
        val ref = root ?: return
        if (uid == null) return
        ref.child("rooms").child(code).child("marks").child(round.toString()).child(uid).setValue(values)
    }

    /** Shared room state. Only the host may write here, which the rules enforce. */
    fun setMeta(code: String, key: String, value: Any?) {
        val ref = root ?: return
        ref.child("rooms").child(code).child("meta").child(key).setValue(value)
    }

    /** Several meta fields in one write, so a phase change is never half applied. */
    fun setMetaMany(code: String, values: Map<String, Any?>) {
        val ref = root ?: return
        ref.child("rooms").child(code).child("meta").updateChildren(values)
    }

    fun finishRound(code: String, round: Int, letter: String) {
        val ref = root ?: return
        val room = ref.child("rooms").child(code)
        room.child("answers").child(round.toString()).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snap: DataSnapshot) {
                val uids = ArrayList<String>()
                snap.children.forEach { c -> c.key?.let { uids.add(it) } }
                val answers = HashMap<String, List<String>>()
                for (u in uids) {
                    answers[u] = (0 until CATS).map { i ->
                        asText(snap.child(u).child(i.toString()).value) ?: ""
                    }
                }
                val scores = StopLogic.scoreRound(uids, answers, letter) { cat, w -> Words.has(cat, w) }
                val marksOut = HashMap<String, Any>()
                for ((u, list) in scores) {
                    val m = HashMap<String, Any>()
                    list.forEachIndexed { i, v -> m[i.toString()] = v }
                    marksOut[u] = m
                }
                val updates = HashMap<String, Any>()
                updates["marks/$round"] = marksOut
                updates["meta/phase"] = "review"
                room.updateChildren(updates)
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }

    fun nextRound(code: String, currentRound: Int, rounds: Int) {
        val ref = root ?: return
        val room = ref.child("rooms").child(code)
        val updates = HashMap<String, Any>()
        if (currentRound >= rounds) {
            updates["meta/phase"] = "result"
        } else {
            updates["meta/phase"] = "input"
            updates["meta/round"] = currentRound + 1
            updates["meta/letter"] = StopLogic.pickLetter()
            updates["meta/endsAt"] = System.currentTimeMillis() + ROUND_SECONDS * 1000L
        }
        room.updateChildren(updates)
    }

    fun backToLobby(code: String) {
        val ref = root ?: return
        val room = ref.child("rooms").child(code)
        room.child("answers").removeValue()
        room.child("marks").removeValue()
        val updates = HashMap<String, Any>()
        updates["meta/phase"] = "lobby"
        updates["meta/round"] = 1
        updates["meta/letter"] = ""
        updates["meta/endsAt"] = 0L
        // The logs are cleared only after the room is back in the lobby, because a log may not
        // be cleared while a match is running. The order matters, so it is two writes.
        room.updateChildren(updates).addOnCompleteListener { room.child("logs").removeValue() }
    }

    /**
     * Leave the room. If this player was the host the room is handed to the lowest seated
     * player still in it, because a room whose host has gone can never start another match.
     * The seat index is freed so the seat can be taken again, and the last player out removes
     * the room rather than leaving an empty one behind for ever.
     */
    fun leave(code: String) {
        val ref = root ?: return
        val u = uid ?: return
        val room = ref.child("rooms").child(code)
        unwatch()
        room.child("players").addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(players: DataSnapshot) {
                val mine = num(players.child(u), "seat", -1L)
                val others = players.children.filter { it.key != null && it.key != u }
                val next = others.minByOrNull { num(it, "seat", 99L) }?.key
                room.child("meta").child("host").addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(hostSnap: DataSnapshot) {
                        val host = asText(hostSnap.value)
                        val updates = HashMap<String, Any?>()
                        if (host == u) {
                            if (next != null) updates["meta/host"] = next
                        }
                        if (mine >= 0L) updates["seats/$mine"] = null
                        updates["players/$u"] = null
                        room.updateChildren(updates).addOnCompleteListener {
                            // Nobody left: the room goes too, so no empty room is left behind.
                            if (next == null && others.isEmpty()) room.removeValue()
                        }
                    }

                    override fun onCancelled(error: DatabaseError) {
                        room.child("players").child(u).removeValue()
                    }
                })
            }

            override fun onCancelled(error: DatabaseError) {
                room.child("players").child(u).removeValue()
            }
        })
    }
}

/** The lowest seat nobody is sitting in, or -1 when the room is full. */
internal fun firstFreeSeat(taken: Set<Int>, cap: Int): Int =
    (0 until cap).firstOrNull { it !in taken } ?: -1

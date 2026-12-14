package com.hero3mk.playzo

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Everything the player owns that must survive a restart: their profile, their match history
 * and the people they played with. SharedPreferences on purpose: it is free, instant and
 * works with no network. The server copy arrives with accounts.
 */
class LocalStore(ctx: Context, val uid: String = "") {

    /**
     * The cache is keyed by the account it belongs to. Before this, one phone held one cache, so
     * after signing out the next person saw the last player's name, level and history.
     */
    private val sp = ctx.getSharedPreferences(localCacheKey(uid), Context.MODE_PRIVATE)

    /**
     * Copy a cache written before accounts had their own, once. Without this, an install from
     * before this change would open on an empty profile because its data sits under the old key.
     */
    fun adoptLegacy(from: LocalStore) {
        if (uid.isBlank() || profile().username.isNotBlank() || history().isNotEmpty()) return
        saveProfile(from.profile())
        from.history().reversed().forEach { addMatch(it) }
    }

    fun profile(): Profile {
        val raw = sp.getString("profile", null) ?: return Profile()
        return try {
            val o = JSONObject(raw)
            Profile(
                username = o.optString("username", ""),
                avatar = o.optInt("avatar", 0),
                color = o.optInt("color", 0),
                frame = o.optInt("frame", 0),
                banner = o.optInt("banner", 0),
                photo = o.optString("photo", ""),
                bannerPhoto = o.optString("bannerPhoto", "")
            )
        } catch (e: Exception) {
            Profile()
        }
    }

    fun saveProfile(p: Profile) {
        val o = JSONObject()
        o.put("username", p.username)
        o.put("avatar", p.avatar)
        o.put("color", p.color)
        o.put("frame", p.frame)
        o.put("banner", p.banner)
        o.put("photo", p.photo)
        o.put("bannerPhoto", p.bannerPhoto)
        sp.edit().putString("profile", o.toString()).apply()
    }

    fun history(): List<MatchEntry> {
        val raw = sp.getString("history", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                MatchEntry(
                    o.optString("key", o.optString("code", "")),
                    o.optString("game", "ludo"),
                    o.optInt("points", 0),
                    o.optInt("place", 0),
                    o.optInt("players", 0),
                    o.optLong("at", 0L)
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun addMatch(m: MatchEntry) {
        val list = recordOnce(history(), m).toMutableList()
        // Nothing is trimmed: XP, wins and every other number are worked out from this list, so
        // dropping an old match would quietly lower the player's totals.
        val trimmed = list
        val arr = JSONArray()
        for (e in trimmed) {
            arr.put(
                JSONObject()
                    .put("key", e.key)
                    .put("game", e.game)
                    .put("points", e.points)
                    .put("place", e.place)
                    .put("players", e.players)
                    .put("at", e.at)
            )
        }
        sp.edit().putString("history", arr.toString()).apply()
    }

    fun recentPlayers(): List<RecentPlayer> {
        val raw = sp.getString("recent", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                RecentPlayer(o.optString("uid", ""), o.optString("name", "?"), o.optLong("at", 0L))
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun rememberPlayers(players: List<Player>, me: String?) {
        if (players.isEmpty()) return
        val now = System.currentTimeMillis()
        val kept = recentPlayers().filter { r -> players.none { it.uid == r.uid } }.toMutableList()
        for (p in players) {
            if (p.uid == me || p.uid.isBlank()) continue
            kept.add(0, RecentPlayer(p.uid, p.name, now))
        }
        val arr = JSONArray()
        for (r in kept.take(30)) {
            arr.put(JSONObject().put("uid", r.uid).put("name", r.name).put("at", r.at))
        }
        sp.edit().putString("recent", arr.toString()).apply()
    }

    /** Challenge claims, keyed by challenge id and period, so a reward is paid once. */
    fun claimed(): Set<String> {
        val raw = sp.getString("claimed", null) ?: return emptySet()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.getString(it) }.toSet()
        } catch (e: Exception) {
            emptySet()
        }
    }

    fun addClaimed(key: String) {
        val kept = (claimed() + key).toList().takeLast(200)
        val arr = JSONArray()
        kept.forEach { arr.put(it) }
        sp.edit().putString("claimed", arr.toString()).apply()
    }

    fun lastRoom(): String? = sp.getString("lastRoom", null)

    fun setLastRoom(code: String?) {
        sp.edit().putString("lastRoom", code).apply()
    }

    fun game(): String? = sp.getString("game", null)

    fun setGame(id: String?) {
        sp.edit().putString("game", id).apply()
    }

    fun tab(): String = sp.getString("tab", "home") ?: "home"

    fun setTab(tab: String) {
        sp.edit().putString("tab", tab).apply()
    }
}

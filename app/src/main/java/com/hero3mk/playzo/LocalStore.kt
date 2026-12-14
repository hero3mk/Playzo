package com.hero3mk.playzo

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Everything the player owns that must survive a restart: their profile, their match history
 * and the people they played with. SharedPreferences on purpose: it is free, instant and
 * works with no network. The server copy arrives with accounts.
 */
class LocalStore(ctx: Context) {

    private val sp = ctx.getSharedPreferences("playzo_profile", Context.MODE_PRIVATE)

    fun profile(): Profile {
        val raw = sp.getString("profile", null) ?: return Profile()
        return try {
            val o = JSONObject(raw)
            val per = HashMap<String, GameStat>()
            val games = o.optJSONObject("perGame")
            if (games != null) {
                for (k in games.keys()) {
                    val g = games.getJSONObject(k)
                    per[k] = GameStat(g.optInt("m"), g.optInt("w"), g.optInt("p"))
                }
            }
            Profile(
                username = o.optString("username", ""),
                avatar = o.optInt("avatar", 0),
                color = o.optInt("color", 0),
                frame = o.optInt("frame", 0),
                banner = o.optInt("banner", 0),
                xp = o.optInt("xp", 0),
                matches = o.optInt("matches", 0),
                wins = o.optInt("wins", 0),
                points = o.optInt("points", 0),
                perGame = per,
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
        o.put("xp", p.xp)
        o.put("matches", p.matches)
        o.put("wins", p.wins)
        o.put("points", p.points)
        val games = JSONObject()
        for ((k, v) in p.perGame) {
            games.put(k, JSONObject().put("m", v.matches).put("w", v.wins).put("p", v.points))
        }
        o.put("perGame", games)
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
                    o.optString("code", ""),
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
        val list = history().toMutableList()
        if (list.any { it.code == m.code && it.at == m.at }) return
        list.add(0, m)
        val trimmed = list.take(50)
        val arr = JSONArray()
        for (e in trimmed) {
            arr.put(
                JSONObject()
                    .put("code", e.code)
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

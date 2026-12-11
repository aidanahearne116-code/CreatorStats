package com.creatorstats.app.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/** Everything saved on the device: favourites, API key, recent searches and subscriber snapshots. */
class LocalStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("creatorstats", Context.MODE_PRIVATE)

    // ---- favourites ---------------------------------------------------------------------------

    fun loadFavourites(): List<Channel> {
        val raw = prefs.getString(KEY_FAVS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { Channel.fromJson(arr.getJSONObject(it)) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveFavourites(list: List<Channel>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        prefs.edit().putString(KEY_FAVS, arr.toString()).apply()
    }

    // ---- API key ------------------------------------------------------------------------------

    fun apiKey(): String = prefs.getString(KEY_API, "").orEmpty()

    fun setApiKey(key: String) {
        prefs.edit().putString(KEY_API, key.trim()).apply()
    }

    // ---- recent searches ----------------------------------------------------------------------

    fun recentSearches(): List<String> {
        val raw = prefs.getString(KEY_RECENT, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.getString(it) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveRecentSearches(list: List<String>) {
        prefs.edit().putString(KEY_RECENT, JSONArray(list).toString()).apply()
    }

    // ---- subscriber snapshots (the Data API has no history, so we record our own) ------------

    fun snapshots(channelId: String): List<SubPoint> {
        val raw = prefs.getString("snap_$channelId", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                SubPoint(o.getLong("t"), o.getLong("s"))
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** Stores at most one snapshot per calendar day (the latest value wins). */
    fun recordSnapshot(channelId: String, subscribers: Long, nowMs: Long = System.currentTimeMillis()) {
        val list = snapshots(channelId).toMutableList()
        val today = nowMs / DAY_MS
        if (list.isNotEmpty() && list.last().timestampMs / DAY_MS == today) {
            list[list.lastIndex] = SubPoint(nowMs, subscribers)
        } else {
            list.add(SubPoint(nowMs, subscribers))
        }
        val trimmed = list.takeLast(400)
        val arr = JSONArray()
        trimmed.forEach { arr.put(JSONObject().put("t", it.timestampMs).put("s", it.subscribers)) }
        prefs.edit().putString("snap_$channelId", arr.toString()).apply()
    }

    private companion object {
        const val KEY_FAVS = "favourites"
        const val KEY_API = "api_key"
        const val KEY_RECENT = "recent_searches"
        const val DAY_MS = 24L * 60 * 60 * 1000
    }
}

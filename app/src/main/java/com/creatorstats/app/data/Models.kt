package com.creatorstats.app.data

import org.json.JSONObject

data class Channel(
    val id: String,
    val title: String,
    val handle: String?,
    val description: String,
    val thumbnailUrl: String?,
    val subscribers: Long,
    val subscribersHidden: Boolean,
    val totalViews: Long,
    val videoCount: Long,
    val country: String?,
    val publishedAtMs: Long?,
    val uploadsPlaylistId: String?
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("handle", handle ?: JSONObject.NULL)
        put("description", description)
        put("thumb", thumbnailUrl ?: JSONObject.NULL)
        put("subs", subscribers)
        put("hidden", subscribersHidden)
        put("views", totalViews)
        put("videos", videoCount)
        put("country", country ?: JSONObject.NULL)
        put("published", publishedAtMs ?: JSONObject.NULL)
        put("uploads", uploadsPlaylistId ?: JSONObject.NULL)
    }

    companion object {
        fun fromJson(o: JSONObject): Channel = Channel(
            id = o.getString("id"),
            title = o.optString("title"),
            handle = o.optStringOrNull("handle"),
            description = o.optString("description"),
            thumbnailUrl = o.optStringOrNull("thumb"),
            subscribers = o.optLong("subs"),
            subscribersHidden = o.optBoolean("hidden"),
            totalViews = o.optLong("views"),
            videoCount = o.optLong("videos"),
            country = o.optStringOrNull("country"),
            publishedAtMs = if (o.isNull("published")) null else o.optLong("published"),
            uploadsPlaylistId = o.optStringOrNull("uploads")
        )
    }
}

data class Video(
    val id: String,
    val title: String,
    val thumbnailUrl: String?,
    val publishedAtMs: Long,
    val views: Long,
    val likes: Long,
    val comments: Long
)

/** One recorded subscriber count at a point in time. */
data class SubPoint(val timestampMs: Long, val subscribers: Long)

fun JSONObject.optStringOrNull(name: String): String? =
    if (isNull(name)) null else optString(name).takeIf { it.isNotEmpty() }

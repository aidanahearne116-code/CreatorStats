package com.creatorstats.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.Instant

class YouTubeApiException(message: String) : Exception(message)

/**
 * Minimal client for the official YouTube Data API v3 (https://developers.google.com/youtube/v3).
 * Uses only the Android/Java standard library, so there are no extra dependencies.
 */
class YouTubeApi(private val keyProvider: () -> String) {

    private suspend fun get(path: String, params: Map<String, String>): JSONObject =
        withContext(Dispatchers.IO) {
            val query = params.entries.joinToString("&") {
                "${it.key}=${URLEncoder.encode(it.value, "UTF-8")}"
            }
            val key = URLEncoder.encode(keyProvider(), "UTF-8")
            val url = URL("https://www.googleapis.com/youtube/v3/$path?$query&key=$key")
            val conn = url.openConnection() as HttpURLConnection
            conn.connectTimeout = 15_000
            conn.readTimeout = 20_000
            try {
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code !in 200..299) throw YouTubeApiException(friendlyError(code, body))
                JSONObject(body)
            } catch (e: YouTubeApiException) {
                throw e
            } catch (e: java.io.IOException) {
                throw YouTubeApiException("Network problem. Check your connection and try again.")
            } catch (e: org.json.JSONException) {
                throw YouTubeApiException("Unexpected response from YouTube.")
            } finally {
                conn.disconnect()
            }
        }

    private fun friendlyError(code: Int, body: String): String {
        val message = try {
            JSONObject(body).getJSONObject("error").optString("message")
        } catch (e: Exception) {
            ""
        }
        val reason = try {
            JSONObject(body).getJSONObject("error").getJSONArray("errors")
                .getJSONObject(0).optString("reason")
        } catch (e: Exception) {
            ""
        }
        return when {
            reason == "quotaExceeded" || reason == "rateLimitExceeded" ->
                "YouTube API daily quota exceeded. Try again tomorrow or use another key."
            reason == "keyInvalid" || message.contains("API key not valid", true) ->
                "The API key is not valid. Check it in Settings."
            code == 403 -> "Access denied by YouTube (check that the YouTube Data API v3 is enabled for your key)."
            message.isNotBlank() -> message
            else -> "YouTube API error ($code)."
        }
    }

    suspend fun searchChannels(query: String): List<Channel> {
        val json = get(
            "search",
            mapOf("part" to "snippet", "type" to "channel", "q" to query, "maxResults" to "15")
        )
        val ids = json.optJSONArray("items").mapObjects {
            it.optJSONObject("id")?.optString("channelId").orEmpty()
        }.filter { it.isNotEmpty() }
        return getChannels(ids)
    }

    suspend fun getChannels(ids: List<String>): List<Channel> {
        if (ids.isEmpty()) return emptyList()
        val result = mutableListOf<Channel>()
        // channels.list accepts up to 50 ids per call
        ids.chunked(50).forEach { chunk ->
            val json = get(
                "channels",
                mapOf(
                    "part" to "snippet,statistics,contentDetails",
                    "id" to chunk.joinToString(","),
                    "maxResults" to "50"
                )
            )
            result += json.optJSONArray("items").mapObjects { parseChannel(it) }
        }
        // keep the order the ids were given in
        val order = ids.withIndex().associate { it.value to it.index }
        return result.sortedBy { order[it.id] ?: Int.MAX_VALUE }
    }

    suspend fun getRecentVideos(uploadsPlaylistId: String, max: Int = 15): List<Video> {
        val json = get(
            "playlistItems",
            mapOf(
                "part" to "contentDetails",
                "playlistId" to uploadsPlaylistId,
                "maxResults" to max.toString()
            )
        )
        val ids = json.optJSONArray("items").mapObjects {
            it.optJSONObject("contentDetails")?.optString("videoId").orEmpty()
        }.filter { it.isNotEmpty() }
        return getVideos(ids)
    }

    suspend fun getPopularVideos(channelId: String, max: Int = 10): List<Video> {
        val json = get(
            "search",
            mapOf(
                "part" to "snippet",
                "type" to "video",
                "channelId" to channelId,
                "order" to "viewCount",
                "maxResults" to max.toString()
            )
        )
        val ids = json.optJSONArray("items").mapObjects {
            it.optJSONObject("id")?.optString("videoId").orEmpty()
        }.filter { it.isNotEmpty() }
        return getVideos(ids).sortedByDescending { it.views }
    }

    private suspend fun getVideos(ids: List<String>): List<Video> {
        if (ids.isEmpty()) return emptyList()
        val json = get(
            "videos",
            mapOf("part" to "snippet,statistics", "id" to ids.joinToString(","), "maxResults" to "50")
        )
        val byId = json.optJSONArray("items").mapObjects { parseVideo(it) }.associateBy { it.id }
        return ids.mapNotNull { byId[it] }
    }

    // ---- parsing -----------------------------------------------------------------------------

    private fun parseChannel(o: JSONObject): Channel {
        val snippet = o.optJSONObject("snippet") ?: JSONObject()
        val stats = o.optJSONObject("statistics") ?: JSONObject()
        val uploads = o.optJSONObject("contentDetails")
            ?.optJSONObject("relatedPlaylists")?.optStringOrNull("uploads")
        return Channel(
            id = o.getString("id"),
            title = snippet.optString("title"),
            handle = snippet.optStringOrNull("customUrl"),
            description = snippet.optString("description"),
            thumbnailUrl = bestThumb(snippet.optJSONObject("thumbnails")),
            subscribers = stats.optString("subscriberCount", "0").toLongOrNull() ?: 0L,
            subscribersHidden = stats.optBoolean("hiddenSubscriberCount", false),
            totalViews = stats.optString("viewCount", "0").toLongOrNull() ?: 0L,
            videoCount = stats.optString("videoCount", "0").toLongOrNull() ?: 0L,
            country = snippet.optStringOrNull("country"),
            publishedAtMs = parseDate(snippet.optString("publishedAt")),
            uploadsPlaylistId = uploads
        )
    }

    private fun parseVideo(o: JSONObject): Video {
        val snippet = o.optJSONObject("snippet") ?: JSONObject()
        val stats = o.optJSONObject("statistics") ?: JSONObject()
        return Video(
            id = o.getString("id"),
            title = snippet.optString("title"),
            thumbnailUrl = bestThumb(snippet.optJSONObject("thumbnails")),
            publishedAtMs = parseDate(snippet.optString("publishedAt")) ?: 0L,
            views = stats.optString("viewCount", "0").toLongOrNull() ?: 0L,
            likes = stats.optString("likeCount", "0").toLongOrNull() ?: 0L,
            comments = stats.optString("commentCount", "0").toLongOrNull() ?: 0L
        )
    }

    private fun bestThumb(thumbs: JSONObject?): String? {
        if (thumbs == null) return null
        for (k in listOf("medium", "high", "default")) {
            thumbs.optJSONObject(k)?.optString("url")?.takeIf { it.isNotEmpty() }?.let { return it }
        }
        return null
    }

    private fun parseDate(s: String): Long? = try {
        if (s.isBlank()) null else Instant.parse(s).toEpochMilli()
    } catch (e: Exception) {
        null
    }
}

private inline fun <T> JSONArray?.mapObjects(transform: (JSONObject) -> T): List<T> {
    if (this == null) return emptyList()
    val out = ArrayList<T>(length())
    for (i in 0 until length()) {
        val o = optJSONObject(i) ?: continue
        out.add(transform(o))
    }
    return out
}

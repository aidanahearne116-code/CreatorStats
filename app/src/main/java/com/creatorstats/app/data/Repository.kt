package com.creatorstats.app.data

import android.content.Context
import com.creatorstats.app.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Single source of truth: decides between the live YouTube API and demo data. */
class Repository(context: Context) {
    private val store = LocalStore(context)
    private val api = YouTubeApi { activeKey() }

    private val _favourites = MutableStateFlow(store.loadFavourites())
    val favourites: StateFlow<List<Channel>> = _favourites.asStateFlow()

    private val _demoMode = MutableStateFlow(activeKey().isBlank())
    /** True when no API key is available and sample data is shown. */
    val demoMode: StateFlow<Boolean> = _demoMode.asStateFlow()

    private val _userKey = MutableStateFlow(store.apiKey())
    val userKey: StateFlow<String> = _userKey.asStateFlow()

    private val _recent = MutableStateFlow(store.recentSearches())
    val recentSearches: StateFlow<List<String>> = _recent.asStateFlow()

    /** Channels seen this session, so detail screens open instantly. */
    private val cache = HashMap<String, Channel>()

    private fun activeKey(): String = store.apiKey().ifBlank { BuildConfig.YOUTUBE_API_KEY }

    val hasBuiltInKey: Boolean get() = BuildConfig.YOUTUBE_API_KEY.isNotBlank()

    fun setApiKey(key: String) {
        store.setApiKey(key)
        _userKey.value = store.apiKey()
        _demoMode.value = activeKey().isBlank()
        cache.clear()
    }

    // ---- channels -----------------------------------------------------------------------------

    suspend fun searchChannels(query: String): List<Channel> {
        val result = if (_demoMode.value) DemoData.search(query) else api.searchChannels(query)
        result.forEach { cache[it.id] = it }
        return result
    }

    /** A handful of well-known channels to explore from the Home tab. */
    suspend fun featuredChannels(): List<Channel> {
        val result = if (_demoMode.value) DemoData.channels
        else api.getChannels(FEATURED_IDS)
        result.forEach { cache[it.id] = it }
        return result
    }

    suspend fun getChannel(id: String): Channel {
        cache[id]?.let { return it }
        _favourites.value.firstOrNull { it.id == id }?.let { return it }
        val found = if (_demoMode.value) DemoData.find(id) else api.getChannels(listOf(id)).firstOrNull()
        return found?.also { cache[id] = it } ?: throw YouTubeApiException("Channel not found.")
    }

    /** Fetches fresh numbers for a channel (bypassing the cache) and updates favourites. */
    suspend fun refreshChannel(id: String): Channel {
        val fresh = if (_demoMode.value) {
            DemoData.find(id) ?: cache[id] ?: _favourites.value.firstOrNull { it.id == id }
        } else {
            api.getChannels(listOf(id)).firstOrNull()
        } ?: throw YouTubeApiException("Channel not found.")
        cache[id] = fresh
        updateFavouriteIfPresent(fresh)
        return fresh
    }

    suspend fun refreshFavourites() {
        val current = _favourites.value
        if (current.isEmpty() || _demoMode.value) return
        val fresh = api.getChannels(current.map { it.id })
        val byId = fresh.associateBy { it.id }
        val merged = current.map { byId[it.id] ?: it }
        merged.forEach { cache[it.id] = it }
        _favourites.value = merged
        store.saveFavourites(merged)
        merged.forEach { if (!it.subscribersHidden) store.recordSnapshot(it.id, it.subscribers) }
    }

    // ---- videos -------------------------------------------------------------------------------

    suspend fun recentVideos(channel: Channel): List<Video> =
        if (_demoMode.value || channel.uploadsPlaylistId == "demo") DemoData.recentVideos(channel)
        else channel.uploadsPlaylistId?.let { api.getRecentVideos(it) } ?: emptyList()

    suspend fun popularVideos(channel: Channel): List<Video> =
        if (_demoMode.value || channel.uploadsPlaylistId == "demo") DemoData.popularVideos(channel)
        else api.getPopularVideos(channel.id)

    // ---- subscriber history ---------------------------------------------------------------------

    /** Demo data is simulated. Live data is whatever this device has recorded so far. */
    fun subscriberHistory(channel: Channel): List<SubPoint> =
        if (_demoMode.value || channel.uploadsPlaylistId == "demo") DemoData.subscriberHistory(channel)
        else {
            if (!channel.subscribersHidden) store.recordSnapshot(channel.id, channel.subscribers)
            store.snapshots(channel.id)
        }

    // ---- favourites ---------------------------------------------------------------------------

    fun isFavourite(id: String): Boolean = _favourites.value.any { it.id == id }

    fun toggleFavourite(channel: Channel) {
        _favourites.update { list ->
            if (list.any { it.id == channel.id }) list.filterNot { it.id == channel.id }
            else list + channel
        }
        store.saveFavourites(_favourites.value)
    }

    private fun updateFavouriteIfPresent(channel: Channel) {
        if (_favourites.value.any { it.id == channel.id }) {
            _favourites.update { list -> list.map { if (it.id == channel.id) channel else it } }
            store.saveFavourites(_favourites.value)
        }
    }

    // ---- recent searches ----------------------------------------------------------------------

    fun addRecentSearch(query: String) {
        val q = query.trim()
        if (q.isEmpty()) return
        val list = (listOf(q) + _recent.value.filterNot { it.equals(q, ignoreCase = true) }).take(8)
        _recent.value = list
        store.saveRecentSearches(list)
    }

    fun clearRecentSearches() {
        _recent.value = emptyList()
        store.saveRecentSearches(emptyList())
    }

    private companion object {
        // Well-known public channels (Google Developers, Android Developers, MKBHD, Veritasium,
        // Kurzgesagt, Mark Rober, MrBeast, PewDiePie). Missing/invalid ids are simply skipped.
        val FEATURED_IDS = listOf(
            "UCX6OQ3DkcsbYNE6H8uQQuVA",
            "UCBJycsmduvYEL83R_U4JriQ",
            "UCHnyfMqiRRG1u-2MsSQLbXA",
            "UCsXVk37bltHxD1rDPwtNM8Q",
            "UCY1kMZp36IQSyNx_9h4mpCg",
            "UC-lHJZR3Gqxm24_Vd_AJ5Yw",
            "UCVHFbqXqoYvEWM1Ddxl0QDg",
            "UC_x5XG1OV2P6uZZ5FSM9Ttw"
        )
    }
}

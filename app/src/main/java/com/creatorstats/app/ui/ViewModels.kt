package com.creatorstats.app.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.creatorstats.app.CreatorStatsApp
import com.creatorstats.app.data.Channel
import com.creatorstats.app.data.Repository
import com.creatorstats.app.data.SubPoint
import com.creatorstats.app.data.Video
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private fun Application.repository(): Repository = (this as CreatorStatsApp).repository

private fun Throwable.userMessage(): String = message?.takeIf { it.isNotBlank() } ?: "Something went wrong."

// ---------------------------------------------------------------------------------------------
// Home
// ---------------------------------------------------------------------------------------------

data class FeaturedState(
    val loading: Boolean = true,
    val channels: List<Channel> = emptyList(),
    val error: String? = null
)

class HomeViewModel(app: Application) : AndroidViewModel(app) {
    val repo = app.repository()
    val favourites = repo.favourites
    val demoMode = repo.demoMode

    private val _featured = MutableStateFlow(FeaturedState())
    val featured: StateFlow<FeaturedState> = _featured.asStateFlow()

    private var job: Job? = null

    init {
        // (Re)load whenever the API key changes, including the first emission.
        viewModelScope.launch { repo.userKey.collect { load() } }
    }

    fun load() {
        job?.cancel()
        job = viewModelScope.launch {
            _featured.value = FeaturedState(loading = true)
            _featured.value = try {
                FeaturedState(loading = false, channels = repo.featuredChannels())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                FeaturedState(loading = false, error = e.userMessage())
            }
        }
    }

    fun toggleFavourite(c: Channel) = repo.toggleFavourite(c)
}

// ---------------------------------------------------------------------------------------------
// Search
// ---------------------------------------------------------------------------------------------

data class SearchState(
    val loading: Boolean = false,
    val results: List<Channel> = emptyList(),
    val error: String? = null,
    val searched: Boolean = false
)

class SearchViewModel(app: Application) : AndroidViewModel(app) {
    val repo = app.repository()
    val favourites = repo.favourites
    val recent = repo.recentSearches
    val demoMode = repo.demoMode

    var query by mutableStateOf("")
        private set

    private val _state = MutableStateFlow(SearchState())
    val state: StateFlow<SearchState> = _state.asStateFlow()

    private var job: Job? = null

    fun onQueryChange(q: String) {
        query = q
        if (q.isBlank()) {
            job?.cancel()
            _state.value = SearchState()
        }
    }

    fun search(text: String = query) {
        val q = text.trim()
        if (q.isEmpty()) return
        query = q
        repo.addRecentSearch(q)
        job?.cancel()
        job = viewModelScope.launch {
            _state.value = SearchState(loading = true, searched = true)
            _state.value = try {
                SearchState(results = repo.searchChannels(q), searched = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                SearchState(error = e.userMessage(), searched = true)
            }
        }
    }

    fun clearRecent() = repo.clearRecentSearches()
    fun toggleFavourite(c: Channel) = repo.toggleFavourite(c)
}

// ---------------------------------------------------------------------------------------------
// Favourites
// ---------------------------------------------------------------------------------------------

enum class FavSort(val label: String) { Subscribers("Subscribers"), Views("Views"), Name("Name") }

class FavouritesViewModel(app: Application) : AndroidViewModel(app) {
    val repo = app.repository()
    val favourites = repo.favourites

    var sort by mutableStateOf(FavSort.Subscribers)
    var refreshing by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)

    fun sorted(list: List<Channel>): List<Channel> = when (sort) {
        FavSort.Subscribers -> list.sortedByDescending { it.subscribers }
        FavSort.Views -> list.sortedByDescending { it.totalViews }
        FavSort.Name -> list.sortedBy { it.title.lowercase() }
    }

    fun refresh() {
        if (refreshing) return
        viewModelScope.launch {
            refreshing = true
            message = null
            try {
                repo.refreshFavourites()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message = e.userMessage()
            } finally {
                refreshing = false
            }
        }
    }

    fun toggleFavourite(c: Channel) = repo.toggleFavourite(c)
}

// ---------------------------------------------------------------------------------------------
// Channel detail
// ---------------------------------------------------------------------------------------------

data class ChannelUiState(
    val channel: Channel? = null,
    val loading: Boolean = true,
    val error: String? = null,
    val history: List<SubPoint> = emptyList(),
    val recent: List<Video> = emptyList(),
    val recentLoading: Boolean = true,
    val recentError: String? = null,
    val popular: List<Video>? = null,
    val popularLoading: Boolean = false,
    val popularError: String? = null
)

class ChannelViewModel(app: Application, handle: SavedStateHandle) : AndroidViewModel(app) {
    private val repo = app.repository()
    private val channelId: String = handle.get<String>("channelId").orEmpty()

    val favourites = repo.favourites
    val demoMode = repo.demoMode

    private val _state = MutableStateFlow(ChannelUiState())
    val state: StateFlow<ChannelUiState> = _state.asStateFlow()

    init {
        load(force = false)
    }

    fun load(force: Boolean) {
        viewModelScope.launch {
            _state.value = ChannelUiState(loading = true)
            val channel = try {
                if (force) repo.refreshChannel(channelId) else repo.getChannel(channelId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = ChannelUiState(loading = false, error = e.userMessage())
                return@launch
            }
            _state.value = ChannelUiState(
                channel = channel,
                loading = false,
                history = repo.subscriberHistory(channel)
            )
            try {
                val recent = repo.recentVideos(channel)
                _state.update { it.copy(recent = recent, recentLoading = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(recentLoading = false, recentError = e.userMessage()) }
            }
        }
    }

    fun loadPopular() {
        val s = _state.value
        val channel = s.channel ?: return
        if (s.popular != null || s.popularLoading) return
        viewModelScope.launch {
            _state.update { it.copy(popularLoading = true, popularError = null) }
            try {
                val list = repo.popularVideos(channel)
                _state.update { it.copy(popular = list, popularLoading = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(popularLoading = false, popularError = e.userMessage()) }
            }
        }
    }

    fun retryPopular() {
        _state.update { it.copy(popular = null, popularError = null) }
        loadPopular()
    }

    fun toggleFavourite() {
        _state.value.channel?.let { repo.toggleFavourite(it) }
    }
}

// ---------------------------------------------------------------------------------------------
// Settings
// ---------------------------------------------------------------------------------------------

class SettingsViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = app.repository()
    val userKey = repo.userKey
    val demoMode = repo.demoMode
    val hasBuiltInKey get() = repo.hasBuiltInKey

    fun saveKey(key: String) = repo.setApiKey(key)
}

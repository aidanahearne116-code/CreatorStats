package com.creatorstats.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.creatorstats.app.data.Channel
import com.creatorstats.app.data.Video
import com.creatorstats.app.ui.ChannelViewModel
import com.creatorstats.app.ui.components.*
import com.creatorstats.app.ui.theme.CsColors

private val TABS = listOf("Overview", "Recent", "Popular")

@Composable
fun ChannelScreen(
    onBack: () -> Unit,
    vm: ChannelViewModel = viewModel()
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val favourites by vm.favourites.collectAsStateWithLifecycle()
    val demo by vm.demoMode.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val pad = rememberPagePadding()
    var tab by rememberSaveable { mutableIntStateOf(0) }

    val channel = state.channel
    val isFav = channel != null && favourites.any { it.id == channel.id }

    LaunchedEffect(tab, channel?.id) {
        if (tab == 2) vm.loadPopular()
    }

    fun openVideo(v: Video) {
        if (demo) {
            Toast.makeText(context, "Sample video. Add an API key to open real videos.", Toast.LENGTH_SHORT).show()
        } else {
            openUrl(context, "https://www.youtube.com/watch?v=${v.id}")
        }
    }

    ResponsiveBox {
        Column(Modifier.fillMaxSize()) {
            // top bar
            Row(
                Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(
                    channel?.title ?: "Channel",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (channel != null) {
                    IconButton(onClick = { vm.load(force = true) }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh", tint = CsColors.TextMuted)
                    }
                    IconButton(onClick = vm::toggleFavourite) {
                        Icon(
                            if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = if (isFav) "Remove from favourites" else "Add to favourites",
                            tint = if (isFav) CsColors.Red else CsColors.TextPrimary
                        )
                    }
                }
            }

            when {
                state.loading -> LoadingBox(Modifier.padding(top = 60.dp))
                channel == null -> EmptyState(
                    icon = Icons.Filled.FavoriteBorder,
                    title = "Couldn't load channel",
                    message = state.error ?: "Something went wrong.",
                    actionLabel = "Try again",
                    onAction = { vm.load(force = false) }
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = pad, end = pad, top = 8.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item { ChannelHeader(channel, demo) }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatTile(
                                "Subscribers",
                                if (channel.subscribersHidden) "Hidden" else formatCount(channel.subscribers),
                                CsColors.Red, Modifier.weight(1f)
                            )
                            StatTile("Total views", formatCount(channel.totalViews), CsColors.Teal, Modifier.weight(1f))
                            StatTile("Videos", formatCount(channel.videoCount), CsColors.Violet, Modifier.weight(1f))
                        }
                    }
                    item { TabSwitcher(selected = tab, onSelect = { tab = it }) }

                    when (tab) {
                        0 -> overviewItems(channel, state.history, state.recent, demo, onVideo = { v -> openVideo(v) })
                        1 -> recentItems(state.recent, state.recentLoading, state.recentError, onVideo = { v -> openVideo(v) })
                        else -> popularItems(
                            videos = state.popular,
                            loading = state.popularLoading,
                            error = state.popularError,
                            onRetry = vm::retryPopular,
                            onVideo = { v -> openVideo(v) }
                        )
                    }
                }
            }
        }
    }
}

// ---- header -------------------------------------------------------------------------------------

@Composable
private fun ChannelHeader(channel: Channel, demo: Boolean) {
    var expanded by rememberSaveable(channel.id) { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ChannelAvatar(channel, 72.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(channel.title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val meta = listOfNotNull(
                    channel.handle,
                    channel.country,
                    channel.publishedAtMs?.let { "Since ${formatDate(it)}" }
                ).joinToString("  ·  ")
                if (meta.isNotEmpty()) {
                    Text(meta, style = MaterialTheme.typography.bodySmall, color = CsColors.TextMuted)
                }
            }
        }
        if (channel.description.isNotBlank()) {
            Text(
                channel.description.trim(),
                style = MaterialTheme.typography.bodyMedium,
                color = CsColors.TextMuted,
                maxLines = if (expanded) 30 else 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable { expanded = !expanded }
            )
        }
        if (demo) {
            Text(
                "Sample data (demo mode)",
                style = MaterialTheme.typography.labelSmall,
                color = CsColors.Amber
            )
        }
    }
}

@Composable
private fun TabSwitcher(selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CsColors.Card)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TABS.forEachIndexed { i, title ->
            val isSel = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (isSel) CsColors.CardHigh else androidx.compose.ui.graphics.Color.Transparent)
                    .clickable { onSelect(i) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSel) CsColors.TextPrimary else CsColors.TextMuted,
                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

// ---- tab contents (emitted straight into the LazyColumn) -----------------------------------------

private fun androidx.compose.foundation.lazy.LazyListScope.overviewItems(
    channel: Channel,
    history: List<com.creatorstats.app.data.SubPoint>,
    recent: List<Video>,
    demo: Boolean,
    onVideo: (Video) -> Unit
) {
    item {
        AppCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("Subscriber growth")
                if (channel.subscribersHidden) {
                    Text(
                        "This channel hides its subscriber count.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CsColors.TextMuted
                    )
                } else if (history.isNotEmpty()) {
                    SubscriberChart(history, Modifier.fillMaxWidth())
                    val note = when {
                        demo -> "Simulated 12 month trend for demo mode."
                        history.size < 2 ->
                            "Tracking started today. YouTube's API only reports the current count, so " +
                                "CreatorStats records it each day you open the channel and builds the chart over time."
                        else -> "Recorded on this device each day you open the channel."
                    }
                    Text(note, style = MaterialTheme.typography.bodySmall, color = CsColors.TextMuted)
                }
            }
        }
    }

    item {
        val lifetimeAvg = channel.totalViews / channel.videoCount.coerceAtLeast(1)
        val recentAvg = if (recent.isEmpty()) 0L else recent.sumOf { it.views } / recent.size
        val totalViews = recent.sumOf { it.views }
        val engagement = if (totalViews > 0) recent.sumOf { it.likes + it.comments } * 100.0 / totalViews else 0.0
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Avg views / video", formatCount(lifetimeAvg), CsColors.Amber, Modifier.weight(1f))
            StatTile("Recent avg", if (recent.isEmpty()) "–" else formatCount(recentAvg), CsColors.Green, Modifier.weight(1f))
            StatTile(
                "Engagement",
                if (recent.isEmpty()) "–" else String.format(java.util.Locale.US, "%.1f%%", engagement),
                CsColors.Violet, Modifier.weight(1f)
            )
        }
    }

    if (recent.size >= 2) {
        item {
            val spanDays = (recent.maxOf { it.publishedAtMs } - recent.minOf { it.publishedAtMs }) / 86_400_000.0
            val perWeek = if (spanDays > 0) (recent.size - 1) * 7.0 / spanDays else 0.0
            Text(
                "Posts about ${String.format(java.util.Locale.US, "%.1f", perWeek)} videos per week lately.",
                style = MaterialTheme.typography.bodySmall,
                color = CsColors.TextMuted
            )
        }
        val best = recent.maxByOrNull { it.views }
        if (best != null) {
            item { SectionHeader("Best recent video") }
            item { VideoRow(best, null, best.views, onClick = { onVideo(best) }) }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.recentItems(
    videos: List<Video>,
    loading: Boolean,
    error: String?,
    onVideo: (Video) -> Unit
) {
    when {
        loading -> item { LoadingBox() }
        error != null -> item { InlineError(error) }
        videos.isEmpty() -> item {
            Text("No public videos found.", color = CsColors.TextMuted, modifier = Modifier.padding(8.dp))
        }
        else -> {
            item {
                AppCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader("Views per recent video")
                        VideoViewsChart(videos, Modifier.fillMaxWidth())
                    }
                }
            }
            val max = videos.maxOf { it.views }
            items(videos, key = { it.id }) { v ->
                VideoRow(v, null, max, onClick = { onVideo(v) })
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.popularItems(
    videos: List<Video>?,
    loading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onVideo: (Video) -> Unit
) {
    when {
        error != null -> item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                InlineError(error)
                Button(onClick = onRetry) { Text("Retry") }
            }
        }
        loading || videos == null -> item { LoadingBox() }
        videos.isEmpty() -> item {
            Text("No videos found.", color = CsColors.TextMuted, modifier = Modifier.padding(8.dp))
        }
        else -> {
            val max = videos.maxOf { it.views }
            itemsIndexedVideos(videos, max, onVideo)
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.itemsIndexedVideos(
    videos: List<Video>,
    max: Long,
    onVideo: (Video) -> Unit
) {
    itemsIndexed(videos, key = { _, v -> v.id }) { i, v ->
        VideoRow(v, rank = i + 1, maxViews = max, onClick = { onVideo(v) })
    }
}

@Composable
private fun InlineError(message: String) {
    Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Start)
}

fun openUrl(context: android.content.Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        Toast.makeText(context, "No app available to open this link.", Toast.LENGTH_SHORT).show()
    }
}

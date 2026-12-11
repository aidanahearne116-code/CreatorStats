package com.creatorstats.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.creatorstats.app.ui.HomeViewModel
import com.creatorstats.app.ui.components.*
import com.creatorstats.app.ui.theme.CsColors

@Composable
fun HomeScreen(
    onOpenChannel: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    vm: HomeViewModel = viewModel()
) {
    val favourites by vm.favourites.collectAsStateWithLifecycle()
    val demo by vm.demoMode.collectAsStateWithLifecycle()
    val featured by vm.featured.collectAsStateWithLifecycle()
    val pad = rememberPagePadding()
    val favIds = favourites.map { it.id }.toSet()

    ResponsiveBox {
        LazyColumn(
            contentPadding = PaddingValues(start = pad, end = pad, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { HomeHeader(demo = demo, onOpenSettings = onOpenSettings) }

            if (demo) {
                item { DemoBanner(onOpenSettings) }
            }

            item {
                PortfolioCard(
                    channelCount = favourites.size,
                    subscribers = favourites.sumOf { if (it.subscribersHidden) 0L else it.subscribers },
                    views = favourites.sumOf { it.totalViews },
                    videos = favourites.sumOf { it.videoCount },
                    onFindChannels = onOpenSearch
                )
            }

            if (favourites.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader("Your channels")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(favourites, key = { it.id }) { c ->
                                AppCard(onClick = { onOpenChannel(c.id) }, modifier = Modifier.width(140.dp)) {
                                    Column(
                                        Modifier.padding(12.dp).fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        ChannelAvatar(c, 56.dp)
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            c.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            if (c.subscribersHidden) "Hidden subs" else "${formatCount(c.subscribers)} subs",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CsColors.TextMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (favourites.size >= 2) {
                    item {
                        AppCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                SectionHeader("Subscriber comparison")
                                ComparisonBars(
                                    items = favourites
                                        .filter { !it.subscribersHidden }
                                        .sortedByDescending { it.subscribers }
                                        .take(5)
                                        .map { it.title to it.subscribers }
                                )
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(if (demo) "Sample creators" else "Featured creators")
            }

            when {
                featured.loading -> item { LoadingBox() }
                featured.error != null -> item {
                    AppCard(Modifier.fillMaxWidth()) {
                        Column(
                            Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(featured.error ?: "", color = MaterialTheme.colorScheme.error)
                            Button(onClick = vm::load) { Text("Retry") }
                        }
                    }
                }
                else -> items(featured.channels, key = { it.id }) { c ->
                    ChannelRow(
                        channel = c,
                        isFavourite = c.id in favIds,
                        onClick = { onOpenChannel(c.id) },
                        onToggleFavourite = { vm.toggleFavourite(c) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(demo: Boolean, onOpenSettings: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LogoMark()
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("CreatorStats", style = MaterialTheme.typography.titleLarge)
            Text(
                "YouTube analytics at a glance",
                style = MaterialTheme.typography.bodySmall,
                color = CsColors.TextMuted
            )
        }
        ModeChip(demo)
        IconButton(onClick = onOpenSettings) {
            Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = CsColors.TextMuted)
        }
    }
}

@Composable
private fun LogoMark() {
    Row(
        Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(CsColors.Card)
            .padding(horizontal = 9.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Box(Modifier.width(5.dp).height(9.dp).clip(RoundedCornerShape(2.dp)).background(CsColors.Teal))
        Box(Modifier.width(5.dp).height(15.dp).clip(RoundedCornerShape(2.dp)).background(CsColors.Violet))
        Box(Modifier.width(5.dp).height(22.dp).clip(RoundedCornerShape(2.dp)).background(CsColors.Red))
    }
}

@Composable
fun ModeChip(demo: Boolean) {
    val color = if (demo) CsColors.Amber else CsColors.Green
    Row(
        Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(
            if (demo) "DEMO" else "LIVE",
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun DemoBanner(onOpenSettings: () -> Unit) {
    AppCard(Modifier.fillMaxWidth(), onClick = onOpenSettings) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Demo mode", style = MaterialTheme.typography.titleSmall, color = CsColors.Amber)
                Text(
                    "You're viewing sample data. Add a YouTube Data API key to see real channel statistics.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CsColors.TextMuted
                )
            }
            Spacer(Modifier.width(10.dp))
            Text("Add key", style = MaterialTheme.typography.labelLarge, color = CsColors.Red)
        }
    }
}

@Composable
private fun PortfolioCard(
    channelCount: Int,
    subscribers: Long,
    views: Long,
    videos: Long,
    onFindChannels: () -> Unit
) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(
                Brush.linearGradient(
                    listOf(CsColors.Red.copy(alpha = 0.28f), CsColors.Violet.copy(alpha = 0.22f), CsColors.Card)
                )
            )
            .padding(18.dp)
    ) {
        if (channelCount == 0) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Start tracking creators", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Search for a channel and tap the heart to save it. Your combined audience will show up here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CsColors.TextMuted
                )
                Spacer(Modifier.height(2.dp))
                Button(onClick = onFindChannels) {
                    Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Find channels")
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Column {
                    Text(
                        "Your tracked audience",
                        style = MaterialTheme.typography.labelMedium,
                        color = CsColors.TextMuted
                    )
                    Text(
                        formatCount(subscribers),
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        "subscribers across $channelCount ${if (channelCount == 1) "channel" else "channels"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = CsColors.TextMuted
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("Total views", formatCount(views), CsColors.Teal, Modifier.weight(1f))
                    StatTile("Videos", formatCount(videos), CsColors.Amber, Modifier.weight(1f))
                }
            }
        }
    }
}

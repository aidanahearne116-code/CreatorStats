package com.creatorstats.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.creatorstats.app.ui.FavSort
import com.creatorstats.app.ui.FavouritesViewModel
import com.creatorstats.app.ui.components.*
import com.creatorstats.app.ui.theme.CsColors

@Composable
fun FavouritesScreen(
    onOpenChannel: (String) -> Unit,
    onFindChannels: () -> Unit,
    vm: FavouritesViewModel = viewModel()
) {
    val favourites by vm.favourites.collectAsStateWithLifecycle()
    val pad = rememberPagePadding()
    val sorted = vm.sorted(favourites)

    ResponsiveBox {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(start = pad, end = pad - 4.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Favourites", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "${favourites.size} saved ${if (favourites.size == 1) "channel" else "channels"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = CsColors.TextMuted
                    )
                }
                IconButton(onClick = vm::refresh, enabled = favourites.isNotEmpty() && !vm.refreshing) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh stats", tint = CsColors.TextMuted)
                }
            }

            if (vm.refreshing) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = pad, vertical = 6.dp),
                    color = CsColors.Red,
                    trackColor = CsColors.Card
                )
            }

            if (favourites.isEmpty()) {
                EmptyState(
                    icon = Icons.Filled.Favorite,
                    title = "No favourites yet",
                    message = "Tap the heart on any channel to keep it here. Favourites are saved on your device.",
                    actionLabel = "Find channels",
                    onAction = onFindChannels,
                    modifier = Modifier.padding(top = 40.dp)
                )
            } else {
                Row(
                    Modifier.padding(start = pad, end = pad, top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FavSort.values().forEach { option ->
                        FilterChip(
                            selected = vm.sort == option,
                            onClick = { vm.sort = option },
                            label = { Text(option.label) }
                        )
                    }
                }
                vm.message?.let {
                    Text(
                        it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = pad, vertical = 6.dp)
                    )
                }
                LazyColumn(
                    contentPadding = PaddingValues(start = pad, end = pad, top = 12.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(sorted, key = { it.id }) { c ->
                        ChannelRow(
                            channel = c,
                            isFavourite = true,
                            onClick = { onOpenChannel(c.id) },
                            onToggleFavourite = { vm.toggleFavourite(c) }
                        )
                    }
                }
            }
        }
    }
}

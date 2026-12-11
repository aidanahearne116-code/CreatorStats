package com.creatorstats.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.creatorstats.app.ui.SearchViewModel
import com.creatorstats.app.ui.components.*
import com.creatorstats.app.ui.theme.CsColors

@Composable
fun SearchScreen(
    onOpenChannel: (String) -> Unit,
    vm: SearchViewModel = viewModel()
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val favourites by vm.favourites.collectAsStateWithLifecycle()
    val recent by vm.recent.collectAsStateWithLifecycle()
    val demo by vm.demoMode.collectAsStateWithLifecycle()
    val focus = LocalFocusManager.current
    val pad = rememberPagePadding()
    val favIds = favourites.map { it.id }.toSet()

    val suggestions = if (demo) listOf("tech", "cooking", "space", "fitness", "code")
    else listOf("MKBHD", "Kurzgesagt", "Android Developers", "Veritasium")

    ResponsiveBox {
        Column(Modifier.fillMaxSize()) {
            Column(Modifier.padding(start = pad, end = pad, top = 8.dp)) {
                Text("Search", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = vm.query,
                    onValueChange = vm::onQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("Search YouTube channels") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (vm.query.isNotEmpty()) {
                            IconButton(onClick = { vm.onQueryChange("") }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Clear")
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        vm.search()
                        focus.clearFocus()
                    }),
                    shape = MaterialTheme.shapes.medium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CsColors.Card,
                        unfocusedContainerColor = CsColors.Card,
                        focusedBorderColor = CsColors.Red,
                        unfocusedBorderColor = CsColors.Outline,
                        cursorColor = CsColors.Red,
                        focusedLeadingIconColor = CsColors.Red,
                        unfocusedLeadingIconColor = CsColors.TextMuted
                    )
                )
            }

            LazyColumn(
                contentPadding = PaddingValues(start = pad, end = pad, top = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                when {
                    state.loading -> item { LoadingBox() }

                    state.error != null -> item {
                        EmptyState(
                            icon = Icons.Filled.Search,
                            title = "Search failed",
                            message = state.error ?: "",
                            actionLabel = "Try again",
                            onAction = { vm.search() }
                        )
                    }

                    state.searched && state.results.isEmpty() -> item {
                        EmptyState(
                            icon = Icons.Filled.Search,
                            title = "No channels found",
                            message = "Try a different name or keyword."
                        )
                    }

                    state.searched -> {
                        item {
                            Text(
                                "${state.results.size} ${if (state.results.size == 1) "result" else "results"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = CsColors.TextMuted
                            )
                        }
                        items(state.results, key = { it.id }) { c ->
                            ChannelRow(
                                channel = c,
                                isFavourite = c.id in favIds,
                                onClick = { onOpenChannel(c.id) },
                                onToggleFavourite = { vm.toggleFavourite(c) }
                            )
                        }
                    }

                    else -> {
                        if (recent.isNotEmpty()) {
                            item {
                                SectionHeader("Recent searches") {
                                    TextButton(onClick = vm::clearRecent) { Text("Clear") }
                                }
                            }
                            item {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(recent) { term ->
                                        AssistChip(onClick = { vm.search(term) }, label = { Text(term) })
                                    }
                                }
                            }
                        }
                        item { SectionHeader("Try searching for") }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(suggestions) { term ->
                                    SuggestionChip(onClick = { vm.search(term) }, label = { Text(term) })
                                }
                            }
                        }
                        if (demo) {
                            item {
                                Text(
                                    "Demo mode: any search term works and shows sample channels.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CsColors.TextMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

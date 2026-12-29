package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.Beat
import com.example.data.model.D60Options
import com.example.ui.D60UiState
import com.example.ui.PriceFilter
import com.example.ui.SortOption
import com.example.ui.components.BeatCardRow
import com.example.ui.theme.BorderActive
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.FreeMint
import com.example.ui.theme.FreeMintDim
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StudioGold
import com.example.ui.theme.StudioGoldDim
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun CatalogScreen(
    uiState: D60UiState,
    onQueryChange: (String) -> Unit,
    onGenreSelect: (String) -> Unit,
    onPriceFilterSelect: (PriceFilter) -> Unit,
    onSortSelect: (SortOption) -> Unit,
    onTogglePlay: (Beat) -> Unit,
    onOpenDetail: (Beat) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onDownloadFree: (Beat) -> Unit,
    contentPadding: PaddingValues,
) {
    val filtered = uiState.filteredCatalog

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 92.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Beat Catalog",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                )

                // Studio Search Bar
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onQueryChange,
                    placeholder = {
                        Text(
                            text = "Search beats, mood, BPM, or key…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextTertiary,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search",
                            tint = StudioGold,
                        )
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onQueryChange("") },
                                modifier = Modifier.testTag("clear_search_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear search",
                                    tint = TextSecondary,
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = StudioGold,
                        unfocusedBorderColor = BorderSubtle,
                        focusedContainerColor = SurfaceDark,
                        unfocusedContainerColor = SurfaceDark,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = StudioGold,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("catalog_search_input"),
                )

                // Price Filter Segmented Row (All / Free / Paid)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PriceFilter.entries.forEach { filter ->
                        val selected = uiState.priceFilter == filter
                        val accent = if (filter == PriceFilter.FREE) FreeMint else StudioGold
                        val dimBg = if (filter == PriceFilter.FREE) FreeMintDim else StudioGoldDim
                        Surface(
                            onClick = { onPriceFilterSelect(filter) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) dimBg else SurfaceDark,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) accent else BorderSubtle,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("price_filter_${filter.name.lowercase()}"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = filter.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) accent else TextSecondary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                        }
                    }
                }

                // Genre Filter Chips
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(D60Options.genres) { genre ->
                        val selected = uiState.selectedGenre == genre
                        FilterChip(
                            selected = selected,
                            onClick = { onGenreSelect(genre) },
                            label = {
                                Text(
                                    text = genre,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = SurfaceDark,
                                labelColor = TextSecondary,
                                selectedContainerColor = SurfaceElevated,
                                selectedLabelColor = StudioGold,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = BorderSubtle,
                                selectedBorderColor = StudioGold,
                            ),
                            modifier = Modifier.testTag("catalog_genre_${genre.lowercase()}"),
                        )
                    }
                }

                // Count + Sort Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${filtered.size} INSTRUMENTALS",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextTertiary,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SortOption.entries) { option ->
                            val selected = uiState.sortOption == option
                            Surface(
                                onClick = { onSortSelect(option) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) StudioGoldDim else SurfaceDark,
                                border = BorderStroke(
                                    0.75.dp,
                                    if (selected) StudioGold else BorderSubtle,
                                ),
                                modifier = Modifier.testTag("sort_${option.name.lowercase()}"),
                            ) {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) StudioGold else TextSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SurfaceDark,
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = null,
                            tint = BorderActive,
                            modifier = Modifier.size(44.dp),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No matching beats found",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Try a different BPM, mood, or clear your active genre and price filters.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        TextButton(
                            onClick = {
                                onQueryChange("")
                                onGenreSelect("All")
                                onPriceFilterSelect(PriceFilter.ALL)
                            },
                        ) {
                            Text("Reset Filters", color = StudioGold)
                        }
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { beat ->
                val isCurrent = uiState.playbackState.beatId == beat.id
                BeatCardRow(
                    beat = beat,
                    isPlaying = isCurrent && uiState.playbackState.isPlaying,
                    isCurrentTrack = isCurrent,
                    progress = if (isCurrent) uiState.playbackState.progress else 0f,
                    isFavorite = beat.id in uiState.favoriteIds,
                    isDownloaded = beat.id in uiState.downloadedBeatIds,
                    isLicensedPaid = beat.id in uiState.licensedPaidBeatIds,
                    onTogglePlay = { onTogglePlay(beat) },
                    onOpenDetail = { onOpenDetail(beat) },
                    onToggleFavorite = { onToggleFavorite(beat.id) },
                    onPrimaryAction = {
                        if (beat.isFree) onDownloadFree(beat) else onOpenDetail(beat)
                    },
                )
            }
        }
    }
}

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Beat
import com.example.data.model.D60Options
import com.example.data.model.StoreConfig
import com.example.ui.D60UiState
import com.example.ui.PriceFilter
import com.example.ui.components.BeatArtwork
import com.example.ui.components.BeatCardRow
import com.example.ui.components.StatusPill
import com.example.ui.theme.BorderActive
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.FreeMint
import com.example.ui.theme.FreeMintDim
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StudioGold
import com.example.ui.theme.StudioGoldDim
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextOnGold
import com.example.ui.theme.TextOnMint
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun DiscoverScreen(
    uiState: D60UiState,
    onTogglePlay: (Beat) -> Unit,
    onOpenDetail: (Beat) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onDownloadFree: (Beat) -> Unit,
    onNavigateCatalog: (PriceFilter, String) -> Unit,
    onOpenLicenses: () -> Unit,
    onAdminPublishBeat: () -> Unit,
    onAdminEditStorefront: () -> Unit,
    contentPadding: PaddingValues,
) {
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
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // Storefront Hero Banner (starts clean/empty — dynamically driven by Admin storeConfig)
        item {
            HeroStudioBanner(
                storeConfig = uiState.storeConfig,
                hasFeaturedBeat = uiState.featuredBeat != null,
                isFeaturedPlaying = uiState.featuredBeat != null &&
                    uiState.playbackState.isPlaying &&
                    uiState.playbackState.beatId == uiState.featuredBeat?.id,
                isAdmin = uiState.isAdmin,
                onExploreClick = { onNavigateCatalog(PriceFilter.ALL, "All") },
                onFreeDropsClick = { onNavigateCatalog(PriceFilter.FREE, "All") },
                onPlayFeatured = { uiState.featuredBeat?.let(onTogglePlay) },
                onEditStorefront = onAdminEditStorefront,
            )
        }

        // Live Catalog Metrics Strip (starts at 0!)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MetricTile("${uiState.beats.size}", "BEATS", StudioGold, Modifier.weight(1f))
                MetricTile("${uiState.freeBeats.size}", "FREE", FreeMint, Modifier.weight(1f))
                MetricTile("${uiState.paidBeats.size}", "PAID", TextPrimary, Modifier.weight(1f))
                MetricTile(
                    "4",
                    "LICENSES",
                    StudioGold,
                    Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenLicenses),
                )
            }
        }

        if (uiState.beats.isEmpty()) {
            // Zero-state when admin hasn't published any beats yet
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SurfaceDark,
                    border = BorderStroke(0.75.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = null,
                            tint = if (uiState.isAdmin) StudioGold else BorderActive,
                            modifier = Modifier.size(48.dp),
                        )
                        Text(
                            text = if (uiState.isAdmin) "Catalog is ready for launch" else "No beats published yet",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = if (uiState.isAdmin) {
                                "Publish your first free drop or licensed beat from Admin Studio and it will appear live for every artist."
                            } else {
                                "D60 Beats starts fresh. New free drops and licensed instrumentals appear here as soon as the studio publishes them."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                        )
                        if (uiState.isAdmin) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = onAdminPublishBeat,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = StudioGold,
                                    contentColor = TextOnGold,
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("discover_admin_publish_button"),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Publish First Beat", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        } else {
            // Genre Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Browse by Genre", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(D60Options.editableGenres) { genre ->
                            Surface(
                                onClick = { onNavigateCatalog(PriceFilter.ALL, genre) },
                                shape = RoundedCornerShape(10.dp),
                                color = SurfaceElevated,
                                border = BorderStroke(0.75.dp, BorderSubtle),
                                modifier = Modifier.testTag("genre_chip_${genre.lowercase()}"),
                            ) {
                                Text(
                                    text = genre,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Free Drops Carousel
            if (uiState.freeBeats.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeader(
                            title = "Free Drops",
                            subtitle = "Instant free downloads from D60 Studio",
                            accent = FreeMint,
                            onSeeAll = { onNavigateCatalog(PriceFilter.FREE, "All") },
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(uiState.freeBeats, key = { it.id }) { beat ->
                                val isCurrent = uiState.playbackState.beatId == beat.id
                                FreeDropCard(
                                    beat = beat,
                                    isPlaying = isCurrent && uiState.playbackState.isPlaying,
                                    isDownloaded = beat.id in uiState.downloadedBeatIds,
                                    onPlay = { onTogglePlay(beat) },
                                    onOpen = { onOpenDetail(beat) },
                                    onDownload = { onDownloadFree(beat) },
                                )
                            }
                        }
                    }
                }
            }

            // License Assurance Strip
            item {
                Surface(
                    onClick = onOpenLicenses,
                    shape = RoundedCornerShape(16.dp),
                    color = StudioGoldDim.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, StudioGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(StudioGold.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = StudioGold, modifier = Modifier.size(22.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Commercial Licensing", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("MP3 • WAV • Trackout Stems • Exclusive Rights", style = MaterialTheme.typography.bodySmall, color = StudioGold)
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "View license tiers", tint = StudioGold, modifier = Modifier.size(20.dp))
                    }
                }
            }

            // Paid Beats Section
            if (uiState.paidBeats.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Licensed Beats",
                        subtitle = "Commercial instrumentals ready for license checkout",
                        accent = StudioGold,
                        onSeeAll = { onNavigateCatalog(PriceFilter.PAID, "All") },
                    )
                }

                items(uiState.paidBeats.take(6), key = { it.id }) { beat ->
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
                        onPrimaryAction = { onOpenDetail(beat) },
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroStudioBanner(
    storeConfig: StoreConfig?,
    hasFeaturedBeat: Boolean,
    isFeaturedPlaying: Boolean,
    isAdmin: Boolean,
    onExploreClick: () -> Unit,
    onFreeDropsClick: () -> Unit,
    onPlayFeatured: () -> Unit,
    onEditStorefront: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_studio)
    } else {
        null
    }

    val badgeText = storeConfig?.heroBadge?.takeIf { it.isNotBlank() } ?: "D60 BEATS"
    val headlineText = storeConfig?.heroTitle?.takeIf { it.isNotBlank() } ?: "D60 Beats Market"
    val subtitleText = storeConfig?.heroSubtitle?.takeIf { it.isNotBlank() }
        ?: "Sign in, explore published beats, download free drops, and license instrumentals."

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(22.dp))
            .border(1.dp, StudioGold.copy(alpha = 0.35f), RoundedCornerShape(22.dp)),
    ) {
        AsyncImage(
            model = R.drawable.img_hero_studio,
            contentDescription = "D60 studio banner",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            ObsidianBg.copy(alpha = 0.96f),
                            ObsidianBg.copy(alpha = 0.78f),
                            Color.Black.copy(alpha = 0.25f),
                        ),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, ObsidianBg.copy(alpha = 0.85f)),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatusPill(text = badgeText, containerColor = StudioGoldDim, contentColor = StudioGold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isAdmin) {
                        Surface(
                            onClick = onEditStorefront,
                            shape = CircleShape,
                            color = SurfaceElevated,
                            border = BorderStroke(1.dp, StudioGold.copy(alpha = 0.5f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Filled.Tune, contentDescription = "Edit banner", tint = StudioGold, modifier = Modifier.size(15.dp))
                                Text("EDIT", style = MaterialTheme.typography.labelSmall, color = StudioGold)
                            }
                        }
                    }
                    if (hasFeaturedBeat) {
                        Surface(
                            onClick = onPlayFeatured,
                            shape = CircleShape,
                            color = StudioGold,
                            modifier = Modifier.testTag("hero_play_featured_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = if (isFeaturedPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = "Play featured beat",
                                    tint = TextOnGold,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = if (isFeaturedPlaying) "PLAYING" else "PREVIEW",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextOnGold,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(text = headlineText, style = MaterialTheme.typography.headlineMedium, color = TextPrimary, maxLines = 2)
                Text(text = subtitleText, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, maxLines = 2)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onExploreClick,
                        colors = ButtonDefaults.buttonColors(containerColor = StudioGold, contentColor = TextOnGold),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("hero_explore_button"),
                    ) {
                        Text("Explore Catalog", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = onFreeDropsClick,
                        border = BorderStroke(1.dp, FreeMint.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = FreeMint),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("hero_free_drops_button"),
                    ) {
                        Text("Free Drops", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(value: String, label: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = SurfaceDark,
        border = BorderStroke(0.75.dp, BorderSubtle),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text = value, style = MaterialTheme.typography.titleLarge, color = accent, fontWeight = FontWeight.Bold)
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextTertiary, maxLines = 1)
        }
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String, accent: Color, onSeeAll: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        TextButton(onClick = onSeeAll) {
            Text(text = "See all", style = MaterialTheme.typography.labelLarge, color = accent)
        }
    }
}

@Composable
private fun FreeDropCard(
    beat: Beat,
    isPlaying: Boolean,
    isDownloaded: Boolean,
    onPlay: () -> Unit,
    onOpen: () -> Unit,
    onDownload: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .width(172.dp)
            .testTag("free_card_${beat.id}")
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceDark,
        border = BorderStroke(if (isPlaying) 1.dp else 0.75.dp, if (isPlaying) FreeMint else BorderSubtle),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(modifier = Modifier.fillMaxWidth().height(142.dp)) {
                BeatArtwork(beat = beat, size = 152.dp, cornerRadius = 12.dp, isPlaying = isPlaying, modifier = Modifier.fillMaxSize())
                StatusPill(
                    text = if (isDownloaded) "SAVED" else "FREE",
                    containerColor = FreeMint,
                    contentColor = TextOnMint,
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                )
                Surface(
                    onClick = onPlay,
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, FreeMint),
                    modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp).size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause ${beat.title}" else "Play ${beat.title}",
                            tint = FreeMint,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(text = beat.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text = "${beat.bpm} BPM • ${beat.musicalKey}", style = MaterialTheme.typography.labelMedium, color = TextSecondary, maxLines = 1)
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                onClick = onDownload,
                shape = RoundedCornerShape(10.dp),
                color = FreeMintDim,
                border = BorderStroke(1.dp, FreeMint.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.height(48.dp).padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, tint = FreeMint, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isDownloaded) "Download Again" else "Free WAV", style = MaterialTheme.typography.labelLarge, color = FreeMint, maxLines = 1)
                }
            }
        }
    }
}

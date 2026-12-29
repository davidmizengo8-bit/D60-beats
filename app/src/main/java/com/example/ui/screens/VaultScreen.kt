package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Beat
import com.example.data.model.LicenseRecord
import com.example.data.model.formatPrice
import com.example.ui.D60UiState
import com.example.ui.PriceFilter
import com.example.ui.VaultSection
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
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun VaultScreen(
    uiState: D60UiState,
    onSelectSection: (VaultSection) -> Unit,
    onTogglePlay: (Beat) -> Unit,
    onOpenDetail: (Beat) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onDownloadFree: (Beat) -> Unit,
    onOpenCertificate: (LicenseRecord) -> Unit,
    onShareWav: (LicenseRecord) -> Unit,
    onBrowseCatalog: (PriceFilter) -> Unit,
    contentPadding: PaddingValues,
) {
    val savedBeats = uiState.beats.filter { it.id in uiState.favoriteIds }
    val paidCount = uiState.licenseRecords.count { it.tier.isPaid }
    val freeCount = uiState.licenseRecords.count { !it.tier.isPaid }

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
                    text = "Studio Vault",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VaultStatCard("$paidCount", "LICENSED", StudioGold, Modifier.weight(1f))
                    VaultStatCard("$freeCount", "FREE WAVS", FreeMint, Modifier.weight(1f))
                    VaultStatCard("${savedBeats.size}", "SAVED", TextPrimary, Modifier.weight(1f))
                }

                // Segmented toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VaultSection.entries.forEach { section ->
                        val selected = uiState.vaultSection == section
                        Surface(
                            onClick = { onSelectSection(section) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) StudioGoldDim else SurfaceDark,
                            border = BorderStroke(
                                1.dp,
                                if (selected) StudioGold else BorderSubtle,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("vault_tab_${section.name.lowercase()}"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (section == VaultSection.DOWNLOADS) "Downloads" else "Saved (${savedBeats.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) StudioGold else TextSecondary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        when (uiState.vaultSection) {
            VaultSection.DOWNLOADS -> {
                if (uiState.licenseRecords.isEmpty()) {
                    item {
                        VaultEmptyCard(
                            icon = Icons.Filled.AudioFile,
                            title = "No downloaded beats yet",
                            subtitle = "Grab a free drop or license a paid beat to unlock offline WAV masters and signed agreements.",
                            ctaText = "Explore Beats",
                            onCtaClick = { onBrowseCatalog(PriceFilter.ALL) },
                        )
                    }
                } else {
                    items(uiState.licenseRecords, key = { it.id }) { record ->
                        val beat = uiState.beats.find { it.id == record.beatId }
                        val isPlaying = beat != null &&
                            uiState.playbackState.beatId == beat.id &&
                            uiState.playbackState.isPlaying
                        LicenseRecordCard(
                            record = record,
                            beat = beat,
                            isPlaying = isPlaying,
                            onPlay = { beat?.let(onTogglePlay) },
                            onViewCertificate = { onOpenCertificate(record) },
                            onShareWav = { onShareWav(record) },
                        )
                    }
                }
            }

            VaultSection.SAVED -> {
                if (savedBeats.isEmpty()) {
                    item {
                        VaultEmptyCard(
                            icon = Icons.Filled.FavoriteBorder,
                            title = "No saved beats yet",
                            subtitle = "Tap the heart icon on any instrumental to shortlist favorites for your next recording session.",
                            ctaText = "Browse Catalog",
                            onCtaClick = { onBrowseCatalog(PriceFilter.ALL) },
                        )
                    }
                } else {
                    items(savedBeats, key = { it.id }) { beat ->
                        val isCurrent = uiState.playbackState.beatId == beat.id
                        BeatCardRow(
                            beat = beat,
                            isPlaying = isCurrent && uiState.playbackState.isPlaying,
                            isCurrentTrack = isCurrent,
                            progress = if (isCurrent) uiState.playbackState.progress else 0f,
                            isFavorite = true,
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
    }
}

@Composable
private fun VaultStatCard(
    value: String,
    label: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = SurfaceDark,
        border = BorderStroke(0.75.dp, BorderSubtle),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = accent,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary,
            )
        }
    }
}

@Composable
private fun LicenseRecordCard(
    record: LicenseRecord,
    beat: Beat?,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onViewCertificate: () -> Unit,
    onShareWav: () -> Unit,
) {
    val isPaid = record.tier.isPaid
    val accent = if (isPaid) StudioGold else FreeMint
    val dimBg = if (isPaid) StudioGoldDim else FreeMintDim
    val dateText = remember(record.purchasedAtMillis) {
        SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date(record.purchasedAtMillis))
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceDark,
        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vault_record_${record.licenseCode}"),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (beat != null) {
                    BeatArtwork(beat = beat, size = 50.dp, cornerRadius = 10.dp, isPlaying = isPlaying)
                    Spacer(modifier = Modifier.width(12.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusPill(
                            text = record.tier.shortName.uppercase(Locale.US),
                            containerColor = dimBg,
                            contentColor = accent,
                        )
                        Text(
                            text = formatPrice(record.pricePaid),
                            style = MaterialTheme.typography.labelMedium,
                            color = accent,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = record.beatTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${record.licenseCode} • $dateText",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                    )
                }

                if (beat != null) {
                    Surface(
                        onClick = onPlay,
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = accent,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onViewCertificate,
                    border = BorderStroke(1.dp, BorderActive),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("view_cert_${record.licenseCode}"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Description,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("License", style = MaterialTheme.typography.labelLarge)
                }

                Button(
                    onClick = onShareWav,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = dimBg,
                        contentColor = accent,
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("share_wav_${record.licenseCode}"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share WAV", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun VaultEmptyCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    ctaText: String,
    onCtaClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SurfaceDark,
        border = BorderStroke(0.75.dp, BorderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = BorderActive,
                modifier = Modifier.size(44.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onCtaClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudioGold,
                    contentColor = TextOnGold,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp),
            ) {
                Text(ctaText, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

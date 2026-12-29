package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.audio.PlaybackState
import com.example.data.model.Beat
import com.example.data.model.LicenseTier
import com.example.data.model.formatDuration
import com.example.data.model.formatPrice
import com.example.ui.components.BeatArtwork
import com.example.ui.components.StatusPill
import com.example.ui.components.WaveformVisualizer
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.FreeMint
import com.example.ui.theme.FreeMintDim
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StudioCoral
import com.example.ui.theme.StudioGold
import com.example.ui.theme.StudioGoldDim
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextOnGold
import com.example.ui.theme.TextOnMint
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BeatDetailSheet(
    beat: Beat,
    selectedTier: LicenseTier,
    playbackState: PlaybackState,
    isFavorite: Boolean,
    isProcessing: Boolean,
    onDismiss: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeek: (Float) -> Unit,
    onToggleFavorite: () -> Unit,
    onSelectTier: (LicenseTier) -> Unit,
    onDownloadFree: () -> Unit,
    onAddToCart: () -> Unit,
    onBuyNow: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isCurrent = playbackState.beatId == beat.id
    val isPlaying = isCurrent && playbackState.isPlaying
    val progress = if (isCurrent) playbackState.progress else 0f
    val accent = if (beat.isFree) FreeMint else StudioGold

    val availableTiers = if (beat.isFree) {
        listOf(LicenseTier.FREE)
    } else {
        listOf(
            LicenseTier.BASIC_MP3,
            LicenseTier.WAV_LEASE,
            LicenseTier.TRACKOUT_STEMS,
            LicenseTier.EXCLUSIVE,
        )
    }

    val effectiveTier = if (selectedTier in availableTiers) selectedTier else availableTiers.first()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceDark,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(BorderSubtle),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Track Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                BeatArtwork(beat = beat, size = 76.dp, cornerRadius = 16.dp, isPlaying = isPlaying)
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    StatusPill(
                        text = beat.releaseLabel,
                        containerColor = if (beat.isFree) FreeMintDim else StudioGoldDim,
                        contentColor = accent,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = beat.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                    )
                    Text(
                        text = "${beat.producer} • ${beat.genre} • ${beat.mood}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("sheet_fav_button"),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Save beat",
                        tint = if (isFavorite) StudioCoral else TextSecondary,
                    )
                }
            }

            // Interactive Waveform Player Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianBg,
                border = BorderStroke(0.75.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            onClick = onTogglePlay,
                            shape = CircleShape,
                            color = accent,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("sheet_play_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = if (beat.isFree) TextOnMint else TextOnGold,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            WaveformVisualizer(
                                bars = beat.waveformBars,
                                progress = progress,
                                accentColor = accent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp),
                                onSeek = onSeek,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = formatDuration((beat.durationSeconds * progress).toInt()),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                )
                                Text(
                                    text = "${beat.bpm} BPM • ${beat.musicalKey} • ${beat.playsCount} plays",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextTertiary,
                                )
                                Text(
                                    text = formatDuration(beat.durationSeconds),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextTertiary,
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = beat.description,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )

            // Tier Selection Header
            Text(
                text = if (beat.isFree) "Free Non-Profit License" else "Choose License Tier",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                availableTiers.forEach { tier ->
                    val isSelected = effectiveTier == tier
                    val price = beat.priceForTier(tier)
                    val tierAccent = if (!tier.isPaid) FreeMint else StudioGold
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) SurfaceElevated else ObsidianBg,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 0.75.dp,
                            color = if (isSelected) tierAccent else BorderSubtle,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tier_option_${tier.code.lowercase()}")
                            .clickable { onSelectTier(tier) },
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = tierAccent,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Text(
                                        text = tier.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                    )
                                }
                                Text(
                                    text = formatPrice(price),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = tierAccent,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${tier.fileFormats} • ${tier.audioStreams}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                            Text(
                                text = "${tier.musicVideos} • ${tier.radioBroadcast}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextTertiary,
                            )
                        }
                    }
                }
            }

            // Bottom Actions
            if (beat.isFree) {
                Button(
                    onClick = onDownloadFree,
                    enabled = !isProcessing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FreeMint,
                        contentColor = TextOnMint,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("sheet_download_free_button"),
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(
                            color = TextOnMint,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Download Free WAV & License",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onAddToCart,
                        border = BorderStroke(1.dp, StudioGold),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioGold),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(0.45f)
                            .height(52.dp)
                            .testTag("sheet_add_to_cart_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddShoppingCart,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cart", style = MaterialTheme.typography.labelLarge)
                    }

                    Button(
                        onClick = onBuyNow,
                        enabled = !isProcessing,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StudioGold,
                            contentColor = TextOnGold,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(0.55f)
                            .height(52.dp)
                            .testTag("sheet_buy_now_button"),
                    ) {
                        Text(
                            text = "License ${formatPrice(beat.priceForTier(effectiveTier))}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

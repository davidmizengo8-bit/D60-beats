package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.audio.PlaybackState
import com.example.data.model.Beat
import com.example.data.model.formatDuration
import com.example.data.model.formatPrice
import com.example.ui.theme.BorderActive
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.FreeMint
import com.example.ui.theme.FreeMintDim
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StudioCoral
import com.example.ui.theme.StudioGold
import com.example.ui.theme.StudioGoldBright
import com.example.ui.theme.StudioGoldDim
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextOnGold
import com.example.ui.theme.TextOnMint
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun BeatArtwork(
    beat: Beat,
    size: Dp,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
    isPlaying: Boolean = false,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(beat.coverArt.drawableRes)
    } else {
        null
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(SurfaceElevated)
            .border(
                width = if (isPlaying) 1.5.dp else 0.75.dp,
                color = if (isPlaying) {
                    if (beat.isFree) FreeMint else StudioGold
                } else {
                    BorderSubtle
                },
                shape = RoundedCornerShape(cornerRadius),
            ),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = beat.coverArt.drawableRes,
            contentDescription = "${beat.title} cover art",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(beat.tintHex),
                            Color.Black.copy(alpha = 0.45f),
                        ),
                    ),
                ),
        )
    }
}

@Composable
fun AnimatedEqualizerBars(
    color: Color,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "eq")
    val bar1 by infinite.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
        label = "b1",
    )
    val bar2 by infinite.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(520, easing = LinearEasing), RepeatMode.Reverse),
        label = "b2",
    )
    val bar3 by infinite.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(370, easing = LinearEasing), RepeatMode.Reverse),
        label = "b3",
    )

    Row(
        modifier = modifier.height(14.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        listOf(bar1, bar2, bar3).forEach { heightFrac ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((14 * heightFrac).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color),
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(containerColor)
            .padding(horizontal = 7.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = 1,
        )
    }
}

@Composable
fun WaveformVisualizer(
    bars: List<Float>,
    progress: Float,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onSeek: ((Float) -> Unit)? = null,
) {
    Canvas(
        modifier = modifier
            .then(
                if (onSeek != null) {
                    Modifier.pointerInput(onSeek) {
                        detectTapGestures { offset ->
                            if (size.width > 0) {
                                onSeek((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                    }
                } else {
                    Modifier
                },
            ),
    ) {
        if (bars.isEmpty()) return@Canvas
        val count = bars.size
        val gap = 3.dp.toPx()
        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
        val centerY = size.height / 2f

        bars.forEachIndexed { index, amplitude ->
            val x = index * (barWidth + gap)
            val frac = index.toFloat() / count.toFloat()
            val isPlayed = frac <= progress
            val barHeight = (amplitude * size.height * 0.88f).coerceAtLeast(4f)
            val top = centerY - barHeight / 2f
            drawRoundRect(
                color = if (isPlayed) accentColor else BorderActive,
                topLeft = Offset(x, top),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}

@Composable
fun BeatCardRow(
    beat: Beat,
    isPlaying: Boolean,
    isCurrentTrack: Boolean,
    progress: Float,
    isFavorite: Boolean,
    isDownloaded: Boolean,
    isLicensedPaid: Boolean,
    onTogglePlay: () -> Unit,
    onOpenDetail: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPrimaryAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = if (beat.isFree) FreeMint else StudioGold
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("beat_row_${beat.id}")
            .clickable(onClick = onOpenDetail),
        shape = RoundedCornerShape(16.dp),
        color = if (isCurrentTrack) SurfaceElevated else SurfaceDark,
        border = BorderStroke(
            width = if (isCurrentTrack) 1.dp else 0.75.dp,
            color = if (isCurrentTrack) accent.copy(alpha = 0.55f) else BorderSubtle,
        ),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                // Playable artwork thumbnail
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .testTag("play_button_${beat.id}")
                        .clickable(onClick = onTogglePlay),
                    contentAlignment = Alignment.Center,
                ) {
                    BeatArtwork(beat = beat, size = 58.dp, isPlaying = isPlaying)
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.65f))
                            .border(1.dp, accent.copy(alpha = 0.8f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause ${beat.title}" else "Play ${beat.title}",
                            tint = accent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = beat.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (isLicensedPaid) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = "Licensed",
                                tint = FreeMint,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "${beat.producer} • ${beat.genre}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Spacer(modifier = Modifier.height(5.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${beat.bpm} BPM",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                        )
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextTertiary,
                        )
                        Text(
                            text = beat.musicalKey,
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                        )
                        if (beat.isFree) {
                            StatusPill(
                                text = if (isDownloaded) "SAVED" else "FREE",
                                containerColor = FreeMintDim,
                                contentColor = FreeMint,
                            )
                        } else if (isLicensedPaid) {
                            StatusPill(
                                text = "OWNED",
                                containerColor = FreeMintDim,
                                contentColor = FreeMint,
                            )
                        }
                    }
                }

                // Accessible 48dp favorite icon button
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("fav_button_${beat.id}"),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (isFavorite) "Remove favorite" else "Save beat",
                        tint = if (isFavorite) StudioCoral else TextTertiary,
                        modifier = Modifier.size(20.dp),
                    )
                }

                // Action pill button (minimum 48dp height touch target wrapper)
                Surface(
                    onClick = onPrimaryAction,
                    shape = RoundedCornerShape(10.dp),
                    color = when {
                        beat.isFree -> FreeMint
                        isLicensedPaid -> FreeMintDim
                        else -> StudioGold
                    },
                    border = if (isLicensedPaid && !beat.isFree) BorderStroke(1.dp, FreeMint.copy(alpha = 0.5f)) else null,
                    modifier = Modifier
                        .testTag("action_button_${beat.id}"),
                ) {
                    Row(
                        modifier = Modifier
                            .height(44.dp)
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (beat.isFree) {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = null,
                                tint = TextOnMint,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = "FREE",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextOnMint,
                                fontWeight = FontWeight.Bold,
                            )
                        } else {
                            Text(
                                text = if (isLicensedPaid) "LICENSE" else formatPrice(beat.startingPrice),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isLicensedPaid) FreeMint else TextOnGold,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            if (isCurrentTrack) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = formatDuration((beat.durationSeconds * progress).toInt()),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                    )
                    WaveformVisualizer(
                        bars = beat.waveformBars,
                        progress = progress,
                        accentColor = accent,
                        modifier = Modifier
                            .weight(1f)
                            .height(22.dp),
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

@Composable
fun MiniAudioPlayer(
    beat: Beat,
    playbackState: PlaybackState,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onOpenDetail: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = if (beat.isFree) FreeMint else StudioGold
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("mini_audio_player")
            .clickable(onClick = onOpenDetail),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF17171D),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.38f)),
        shadowElevation = 10.dp,
    ) {
        Column {
            // Razor-thin playback progress indicator at top edge
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(BorderSubtle),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(playbackState.progress.coerceIn(0f, 1f))
                        .height(2.5.dp)
                        .background(accent),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BeatArtwork(
                    beat = beat,
                    size = 42.dp,
                    cornerRadius = 9.dp,
                    isPlaying = playbackState.isPlaying,
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (playbackState.isPlaying) {
                            AnimatedEqualizerBars(color = accent)
                        }
                        Text(
                            text = beat.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = "${beat.bpm} BPM • ${beat.musicalKey} • ${formatDuration(playbackState.currentSecond)}/${formatDuration(beat.durationSeconds)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                    )
                }

                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier.testTag("mini_player_play_pause"),
                ) {
                    Icon(
                        imageVector = if (playbackState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                        tint = accent,
                        modifier = Modifier.size(26.dp),
                    )
                }

                IconButton(
                    onClick = onNext,
                    modifier = Modifier.testTag("mini_player_next"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = "Next beat",
                        tint = TextPrimary,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun StudioLogoWordmark(
    modifier: Modifier = Modifier,
    tagline: String = "INSTRUMENTAL MARKET",
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(StudioGoldBright, StudioGold),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "D60",
                style = MaterialTheme.typography.labelSmall,
                color = ObsidianBg,
                fontWeight = FontWeight.Bold,
            )
        }
        Column {
            Text(
                text = "D60 BEATS",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = tagline.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = StudioGold,
            )
        }
    }
}

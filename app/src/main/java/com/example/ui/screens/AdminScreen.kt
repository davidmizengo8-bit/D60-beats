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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Beat
import com.example.data.model.OrderRecord
import com.example.data.model.formatPrice
import com.example.ui.D60UiState
import com.example.ui.components.BeatArtwork
import com.example.ui.components.StatusPill
import com.example.ui.theme.BorderActive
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
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun AdminScreen(
    uiState: D60UiState,
    onAddBeat: () -> Unit,
    onEditBeat: (Beat) -> Unit,
    onDeleteBeat: (Beat) -> Unit,
    onEditStorefront: () -> Unit,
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
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Admin Header Badge
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = StudioGoldDim.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, StudioGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(StudioGold.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = StudioGold,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Admin Studio",
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary,
                        )
                        Text(
                            text = uiState.userEmail,
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    StatusPill(
                        text = "VERIFIED",
                        containerColor = FreeMintDim,
                        contentColor = FreeMint,
                    )
                }
            }
        }

        // Live KPI Strip (Starts at 0 / $0)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AdminStatBox("${uiState.beats.size}", "BEATS", StudioGold, Modifier.weight(1f))
                AdminStatBox("${uiState.freeBeats.size}", "FREE", FreeMint, Modifier.weight(1f))
                AdminStatBox("${uiState.allOrders.size}", "ORDERS", TextPrimary, Modifier.weight(1f))
                AdminStatBox(formatPrice(uiState.totalRevenue).let { if (it == "FREE") "\$0" else it }, "SALES", StudioGold, Modifier.weight(1f))
            }
        }

        // Primary Admin Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onAddBeat,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StudioGold,
                        contentColor = TextOnGold,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("admin_publish_beat_button"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Publish Beat", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onEditStorefront,
                    border = BorderStroke(1.dp, BorderActive),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("admin_edit_storefront_button"),
                ) {
                    Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Storefront", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Beats Management Section
        item {
            Text(
                text = "Published Beats (${uiState.beats.size})",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
        }

        if (uiState.beats.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceDark,
                    border = BorderStroke(0.75.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = BorderActive, modifier = Modifier.size(38.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Your catalog starts at zero", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap Publish Beat above to upload your first free drop or licensed instrumental.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            }
        } else {
            items(uiState.beats, key = { it.id }) { beat ->
                AdminBeatRow(
                    beat = beat,
                    onEdit = { onEditBeat(beat) },
                    onDelete = { onDeleteBeat(beat) },
                )
            }
        }

        // Orders & Sales Ledger
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Orders & Downloads (${uiState.allOrders.size})",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
        }

        if (uiState.allOrders.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceDark,
                    border = BorderStroke(0.75.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(Icons.Filled.ReceiptLong, contentDescription = null, tint = BorderActive, modifier = Modifier.size(26.dp))
                        Column {
                            Text("No orders yet", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("Artist downloads and license checkouts appear here live.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
            }
        } else {
            items(uiState.allOrders, key = { it.id }) { order ->
                AdminOrderRow(order = order)
            }
        }
    }
}

@Composable
private fun AdminStatBox(
    value: String,
    label: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = SurfaceDark,
        border = BorderStroke(0.75.dp, BorderSubtle),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun AdminBeatRow(
    beat: Beat,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceDark,
        border = BorderStroke(0.75.dp, BorderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_beat_${beat.id}"),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BeatArtwork(beat = beat, size = 48.dp, cornerRadius = 10.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = beat.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${beat.genre} • ${beat.bpm} BPM • ${if (beat.isFree) "FREE" else formatPrice(beat.startingPrice)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (beat.isFree) FreeMint else StudioGold,
                    maxLines = 1,
                )
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("admin_edit_${beat.id}"),
            ) {
                Icon(Icons.Filled.Edit, contentDescription = "Edit ${beat.title}", tint = StudioGold, modifier = Modifier.size(20.dp))
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("admin_delete_${beat.id}"),
            ) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete ${beat.title}", tint = StudioCoral, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun AdminOrderRow(order: OrderRecord) {
    val isPaid = order.pricePaid > 0.0
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceElevated,
        border = BorderStroke(0.75.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${order.beatTitle} (${order.tierCode})",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${order.buyerArtistName} • ${order.buyerEmail}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = order.licenseCode,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                )
            }
            Text(
                text = formatPrice(order.pricePaid),
                style = MaterialTheme.typography.titleMedium,
                color = if (isPaid) StudioGold else FreeMint,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

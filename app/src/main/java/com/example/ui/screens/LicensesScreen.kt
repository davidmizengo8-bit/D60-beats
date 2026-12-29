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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.LicenseTier
import com.example.ui.PriceFilter
import com.example.ui.components.StatusPill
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

private data class LicenseGuideItem(
    val tier: LicenseTier,
    val priceRange: String,
    val badge: String?,
)

private val guideItems = listOf(
    LicenseGuideItem(LicenseTier.FREE, "FREE", "NON-PROFIT"),
    LicenseGuideItem(LicenseTier.BASIC_MP3, "From \$24", null),
    LicenseGuideItem(LicenseTier.WAV_LEASE, "From \$39", "MOST POPULAR"),
    LicenseGuideItem(LicenseTier.TRACKOUT_STEMS, "From \$79", "PRO STUDIO"),
    LicenseGuideItem(LicenseTier.EXCLUSIVE, "From \$299", "ONE BUYER"),
)

@Composable
fun LicensesScreen(
    onBrowseFree: () -> Unit,
    onBrowsePaid: () -> Unit,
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
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Licensing Terms",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                )
                Text(
                    text = "Every D60 beat ships with transparent usage rights, instant WAV delivery, and a signed digital certificate stored in your Vault.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }
        }

        items(guideItems, key = { it.tier.code }) { item ->
            val tier = item.tier
            val isPopular = tier == LicenseTier.WAV_LEASE
            val isFree = !tier.isPaid
            val accent = when {
                isFree -> FreeMint
                tier == LicenseTier.EXCLUSIVE -> StudioGold
                isPopular -> StudioGold
                else -> TextPrimary
            }
            val pillBg = if (isFree) FreeMintDim else StudioGoldDim
            val pillFg = if (isFree) FreeMint else StudioGold

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (isPopular) SurfaceElevated else SurfaceDark,
                border = BorderStroke(
                    width = if (isPopular || tier == LicenseTier.EXCLUSIVE) 1.25.dp else 0.75.dp,
                    color = when {
                        isFree -> FreeMint.copy(alpha = 0.45f)
                        isPopular || tier == LicenseTier.EXCLUSIVE -> StudioGold.copy(alpha = 0.65f)
                        else -> BorderSubtle
                    },
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            if (item.badge != null) {
                                StatusPill(
                                    text = item.badge,
                                    containerColor = pillBg,
                                    contentColor = pillFg,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                            Text(
                                text = tier.displayName,
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                            )
                        }
                        Text(
                            text = item.priceRange,
                            style = MaterialTheme.typography.headlineSmall,
                            color = accent,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    LicenseSpecRow("Files Included", tier.fileFormats, accent)
                    LicenseSpecRow("Audio Streams", tier.audioStreams, accent)
                    LicenseSpecRow("Copies / Sales", tier.distributionCopies, accent)
                    LicenseSpecRow("Music Videos", tier.musicVideos, accent)
                    LicenseSpecRow("Radio Broadcast", tier.radioBroadcast, accent)
                    LicenseSpecRow("Commercial Rights", tier.commercialProfit, accent)
                    LicenseSpecRow("Credit Clause", tier.producerCredit, accent)

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = if (isFree) onBrowseFree else onBrowsePaid,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isFree) FreeMint else StudioGold,
                            contentColor = if (isFree) TextOnMint else TextOnGold,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("license_browse_${tier.code.lowercase()}"),
                    ) {
                        Text(
                            text = if (isFree) "Browse Free Drops" else "Browse Licensed Beats",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceDark,
                border = BorderStroke(0.75.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioGoldDim),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = StudioGold,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Instant Offline Delivery",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Every download or license checkout inside D60 Beats saves a playable WAV master and full agreement certificate directly to your device Vault.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Text(
                            text = "Note: Paid license checkout runs in Demo Mode with no real payment charged.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextTertiary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LicenseSpecRow(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = accent.copy(alpha = 0.85f),
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextTertiary,
            modifier = Modifier.weight(0.42f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary,
            modifier = Modifier.weight(0.58f),
        )
    }
}

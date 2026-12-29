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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.CartItem
import com.example.data.model.LicenseRecord
import com.example.data.model.formatPrice
import com.example.ui.theme.BorderActive
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.FreeMint
import com.example.ui.theme.FreeMintDim
import com.example.ui.theme.JetBrainsMonoFontFamily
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
fun CartSheet(
    cartItems: List<CartItem>,
    total: Double,
    onDismiss: () -> Unit,
    onRemoveItem: (String) -> Unit,
    onProceedToCheckout: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "License Cart (${cartItems.size})",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
            )

            if (cartItems.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianBg,
                    border = BorderStroke(0.75.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ShoppingBag,
                            contentDescription = null,
                            tint = BorderActive,
                            modifier = Modifier.size(40.dp),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Your cart is empty",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Choose a paid beat license tier to unlock untagged WAV masters and commercial rights.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    cartItems.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ObsidianBg,
                            border = BorderStroke(0.75.dp, BorderSubtle),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.beatTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                    )
                                    Text(
                                        text = "${item.tier.displayName} • ${item.bpm} BPM • ${item.musicalKey}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                    )
                                }
                                Text(
                                    text = formatPrice(item.price),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = StudioGold,
                                    fontWeight = FontWeight.Bold,
                                )
                                IconButton(
                                    onClick = { onRemoveItem(item.beatId) },
                                    modifier = Modifier.testTag("remove_cart_${item.beatId}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "Remove ${item.beatTitle}",
                                        tint = StudioCoral,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = BorderSubtle)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Total Due",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextSecondary,
                    )
                    Text(
                        text = formatPrice(total),
                        style = MaterialTheme.typography.headlineSmall,
                        color = StudioGold,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Button(
                    onClick = onProceedToCheckout,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StudioGold,
                        contentColor = TextOnGold,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("proceed_checkout_button"),
                ) {
                    Text(
                        text = "Proceed to License Checkout",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

private val paymentOptions = listOf(
    "Visa •••• 4242 (Demo)",
    "Google Pay (Demo)",
    "PayPal Express (Demo)",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutSheet(
    cartItems: List<CartItem>,
    total: Double,
    artistName: String,
    email: String,
    selectedPaymentMethod: String,
    acceptedTerms: Boolean,
    isProcessing: Boolean,
    onDismiss: () -> Unit,
    onArtistNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPaymentMethodSelect: (String) -> Unit,
    onAcceptedTermsChange: (Boolean) -> Unit,
    onConfirmCheckout: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = StudioGold, modifier = Modifier.size(20.dp))
                Text(
                    text = "License Checkout",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                )
            }

            // Explicit Demo Mode notice
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = StudioGoldDim,
                border = BorderStroke(1.dp, StudioGold.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Demo Checkout — No real payment is charged. A local license certificate and playable WAV file are issued immediately to your Vault.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioGold,
                    modifier = Modifier.padding(12.dp),
                )
            }

            OutlinedTextField(
                value = artistName,
                onValueChange = onArtistNameChange,
                label = { Text("Artist / Stage Name (on License)") },
                placeholder = { Text("e.g. Kairo Blaze") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = StudioGold,
                    unfocusedBorderColor = BorderSubtle,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedLabelColor = StudioGold,
                    unfocusedLabelColor = TextSecondary,
                    cursorColor = StudioGold,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("checkout_artist_name_input"),
            )

            OutlinedTextField(
                value = email,
                onValueChange = onEmailChange,
                label = { Text("Delivery Email") },
                placeholder = { Text("artist@studio.com") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = StudioGold,
                    unfocusedBorderColor = BorderSubtle,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedLabelColor = StudioGold,
                    unfocusedLabelColor = TextSecondary,
                    cursorColor = StudioGold,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("checkout_email_input"),
            )

            Text(
                text = "Payment Method",
                style = MaterialTheme.typography.titleSmall,
                color = TextSecondary,
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                paymentOptions.forEach { method ->
                    val selected = selectedPaymentMethod == method
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) SurfaceElevated else ObsidianBg,
                        border = BorderStroke(
                            if (selected) 1.5.dp else 0.75.dp,
                            if (selected) StudioGold else BorderSubtle,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPaymentMethodSelect(method) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CreditCard,
                                contentDescription = null,
                                tint = if (selected) StudioGold else TextTertiary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = method,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = StudioGold,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Order Summary
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ObsidianBg,
                border = BorderStroke(0.75.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    cartItems.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "${item.beatTitle} (${item.tier.shortName})",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                            Text(
                                text = formatPrice(item.price),
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                            )
                        }
                    }
                    HorizontalDivider(color = BorderSubtle, modifier = Modifier.padding(vertical = 4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Total",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = formatPrice(total),
                            style = MaterialTheme.typography.titleLarge,
                            color = StudioGold,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Checkbox(
                    checked = acceptedTerms,
                    onCheckedChange = onAcceptedTermsChange,
                    colors = CheckboxDefaults.colors(
                        checkedColor = StudioGold,
                        checkmarkColor = TextOnGold,
                        uncheckedColor = TextSecondary,
                    ),
                )
                Text(
                    text = "I accept the D60 Beats License Agreement terms and distribution limits.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }

            Button(
                onClick = onConfirmCheckout,
                enabled = acceptedTerms && !isProcessing,
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudioGold,
                    contentColor = TextOnGold,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_checkout_button"),
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(
                        color = TextOnGold,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Generating WAV & License…", style = MaterialTheme.typography.labelLarge)
                } else {
                    Text(
                        text = "Complete Demo Checkout • ${formatPrice(total)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LicenseCertificateSheet(
    record: LicenseRecord,
    onDismiss: () -> Unit,
    onShareWav: () -> Unit,
    onShareCertificate: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = if (record.tier.isPaid) StudioGold else FreeMint
    val dimBg = if (record.tier.isPaid) StudioGoldDim else FreeMintDim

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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(dimBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column {
                    Text(
                        text = if (record.tier.isPaid) "License Issued" else "Free Drop Saved",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                    )
                    Text(
                        text = record.licenseCode,
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ObsidianBg,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = record.termsSummary,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                    modifier = Modifier.padding(14.dp),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onShareCertificate,
                    border = BorderStroke(1.dp, BorderActive),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("cert_share_text_button"),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share Cert", style = MaterialTheme.typography.labelLarge)
                }

                Button(
                    onClick = onShareWav,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = if (record.tier.isPaid) TextOnGold else TextOnMint,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("cert_share_wav_button"),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share WAV", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

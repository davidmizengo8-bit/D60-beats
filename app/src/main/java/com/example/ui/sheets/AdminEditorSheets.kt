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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.Beat
import com.example.data.model.BeatCoverArt
import com.example.data.model.BeatSynthPreset
import com.example.data.model.D60Options
import com.example.data.model.StoreConfig
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.FreeMint
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StudioCoral
import com.example.ui.theme.StudioGold
import com.example.ui.theme.StudioGoldDim
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextOnGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
private fun studioFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = StudioGold,
    unfocusedBorderColor = BorderSubtle,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedLabelColor = StudioGold,
    unfocusedLabelColor = TextSecondary,
    cursorColor = StudioGold,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BeatEditorSheet(
    existingBeat: Beat?,
    isProcessing: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        title: String,
        producer: String,
        genre: String,
        mood: String,
        bpm: Int,
        musicalKey: String,
        rootMidi: Int,
        durationSeconds: Int,
        freeDrop: Boolean,
        coverArt: BeatCoverArt,
        synthPreset: BeatSynthPreset,
        releaseLabel: String,
        featured: Boolean,
        tagsRaw: String,
        description: String,
        priceMp3: Double,
        priceWav: Double,
        priceStems: Double,
        priceExclusive: Double,
        audioUrl: String,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(existingBeat) { mutableStateOf(existingBeat?.title ?: "") }
    var producer by remember(existingBeat) { mutableStateOf(existingBeat?.producer ?: "D60 Beats") }
    var genre by remember(existingBeat) { mutableStateOf(existingBeat?.genre ?: "Trap") }
    var mood by remember(existingBeat) { mutableStateOf(existingBeat?.mood ?: "Dark") }
    var bpmText by remember(existingBeat) { mutableStateOf((existingBeat?.bpm ?: 140).toString()) }
    var keyIndex by remember(existingBeat) {
        val found = D60Options.keys.indexOfFirst { it.first == existingBeat?.musicalKey }
        mutableStateOf(if (found >= 0) found else 5)
    }
    var durationText by remember(existingBeat) { mutableStateOf((existingBeat?.durationSeconds ?: 180).toString()) }
    var freeDrop by remember(existingBeat) { mutableStateOf(existingBeat?.freeDrop ?: false) }
    var coverArt by remember(existingBeat) { mutableStateOf(existingBeat?.coverArt ?: BeatCoverArt.TRAP_CITY) }
    var synthPreset by remember(existingBeat) { mutableStateOf(existingBeat?.synthPreset ?: BeatSynthPreset.TRAP_DARK) }
    var releaseLabel by remember(existingBeat) { mutableStateOf(existingBeat?.releaseLabel ?: "") }
    var featured by remember(existingBeat) { mutableStateOf(existingBeat?.featured ?: false) }
    var tagsRaw by remember(existingBeat) { mutableStateOf(existingBeat?.tags?.joinToString(", ") ?: "") }
    var description by remember(existingBeat) { mutableStateOf(existingBeat?.description ?: "") }
    var priceMp3 by remember(existingBeat) { mutableStateOf((existingBeat?.priceMp3 ?: 29.0).toString()) }
    var priceWav by remember(existingBeat) { mutableStateOf((existingBeat?.priceWav ?: 49.0).toString()) }
    var priceStems by remember(existingBeat) { mutableStateOf((existingBeat?.priceStems ?: 99.0).toString()) }
    var priceExclusive by remember(existingBeat) { mutableStateOf((existingBeat?.priceExclusive ?: 399.0).toString()) }
    var audioUrl by remember(existingBeat) { mutableStateOf(existingBeat?.audioUrl ?: "") }
    var formError by remember { mutableStateOf<String?>(null) }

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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (existingBeat == null) "Publish New Beat" else "Edit Beat",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it; formError = null },
                label = { Text("Beat Title *") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = studioFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_title_input"),
            )

            OutlinedTextField(
                value = producer,
                onValueChange = { producer = it },
                label = { Text("Producer Credit") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = studioFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            // Genre Picker
            Text("Genre", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(D60Options.editableGenres) { g ->
                    SelectorPill(text = g, selected = genre == g, onClick = { genre = g })
                }
            }

            // Mood Picker
            Text("Mood", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(D60Options.moods) { m ->
                    SelectorPill(text = m, selected = mood == m, onClick = { mood = m })
                }
            }

            // BPM & Duration
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = bpmText,
                    onValueChange = { bpmText = it.filter { c -> c.isDigit() } },
                    label = { Text("BPM (40-260)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = studioFieldColors(),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { durationText = it.filter { c -> c.isDigit() } },
                    label = { Text("Length (sec)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = studioFieldColors(),
                    modifier = Modifier.weight(1f),
                )
            }

            // Musical Key Picker
            Text("Musical Key", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(D60Options.keys.indices.toList()) { idx ->
                    val label = D60Options.keys[idx].first
                    SelectorPill(text = label, selected = keyIndex == idx, onClick = { keyIndex = idx })
                }
            }

            // Cover Art & Synth Preset
            Text("Cover Art Theme", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(BeatCoverArt.entries) { art ->
                    SelectorPill(text = art.label, selected = coverArt == art, onClick = { coverArt = art })
                }
            }

            Text("Preview Audio Style", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(BeatSynthPreset.entries) { preset ->
                    SelectorPill(text = preset.label, selected = synthPreset == preset, onClick = { synthPreset = preset })
                }
            }

            // Free / Featured Switches
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ObsidianBg,
                border = BorderStroke(0.75.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Free Non-Profit Drop", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("Artists can download WAV free", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Switch(
                            checked = freeDrop,
                            onCheckedChange = { freeDrop = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = FreeMint, checkedTrackColor = FreeMint.copy(alpha = 0.35f)),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Featured Beat", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("Highlight in Discover hero preview", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Switch(
                            checked = featured,
                            onCheckedChange = { featured = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = StudioGold, checkedTrackColor = StudioGoldDim),
                        )
                    }
                }
            }

            if (!freeDrop) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = priceMp3,
                        onValueChange = { priceMp3 = it },
                        label = { Text("MP3 ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = studioFieldColors(),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = priceWav,
                        onValueChange = { priceWav = it },
                        label = { Text("WAV ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = studioFieldColors(),
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = priceStems,
                        onValueChange = { priceStems = it },
                        label = { Text("Stems ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = studioFieldColors(),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = priceExclusive,
                        onValueChange = { priceExclusive = it },
                        label = { Text("Exclusive ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = studioFieldColors(),
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            OutlinedTextField(
                value = releaseLabel,
                onValueChange = { releaseLabel = it },
                label = { Text("Badge Label (optional)") },
                placeholder = { Text(if (freeDrop) "FREE DROP" else "NEW DROP") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = studioFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = tagsRaw,
                onValueChange = { tagsRaw = it },
                label = { Text("Tags (comma separated)") },
                placeholder = { Text("808, Dark, Club") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = studioFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description / Notes") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                colors = studioFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = audioUrl,
                onValueChange = { audioUrl = it },
                label = { Text("External Audio Link (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = studioFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            if (formError != null) {
                Text(formError!!, style = MaterialTheme.typography.bodySmall, color = StudioCoral)
            }

            Button(
                onClick = {
                    val trimmedTitle = title.trim()
                    val bpm = bpmText.toIntOrNull()
                    val dur = durationText.toIntOrNull()
                    when {
                        trimmedTitle.isEmpty() -> formError = "Enter a beat title."
                        bpm == null || bpm !in 40..260 -> formError = "BPM must be between 40 and 260."
                        dur == null || dur !in 10..1800 -> formError = "Duration must be between 10 and 1800 seconds."
                        else -> {
                            val (keyName, rootMidi) = D60Options.keys[keyIndex]
                            onSave(
                                existingBeat?.id,
                                trimmedTitle,
                                producer.trim().ifBlank { "D60 Beats" },
                                genre,
                                mood,
                                bpm,
                                keyName,
                                rootMidi,
                                dur,
                                freeDrop,
                                coverArt,
                                synthPreset,
                                releaseLabel,
                                featured,
                                tagsRaw,
                                description,
                                priceMp3.toDoubleOrNull() ?: 29.0,
                                priceWav.toDoubleOrNull() ?: 49.0,
                                priceStems.toDoubleOrNull() ?: 99.0,
                                priceExclusive.toDoubleOrNull() ?: 399.0,
                                audioUrl,
                            )
                        }
                    }
                },
                enabled = !isProcessing,
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudioGold,
                    contentColor = TextOnGold,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("editor_save_beat_button"),
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(color = TextOnGold, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                } else {
                    Text(
                        text = if (existingBeat == null) "Publish Live to D60 Beats" else "Save Changes",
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
fun StoreConfigEditorSheet(
    current: StoreConfig?,
    isProcessing: Boolean,
    onDismiss: () -> Unit,
    onSave: (heroBadge: String, heroTitle: String, heroSubtitle: String, brandTagline: String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var heroBadge by remember(current) { mutableStateOf(current?.heroBadge ?: "") }
    var heroTitle by remember(current) { mutableStateOf(current?.heroTitle ?: "") }
    var heroSubtitle by remember(current) { mutableStateOf(current?.heroSubtitle ?: "") }
    var brandTagline by remember(current) { mutableStateOf(current?.brandTagline ?: "") }
    var formError by remember { mutableStateOf<String?>(null) }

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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Edit Storefront Banner", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
            Text(
                "Changes publish immediately to every artist's Discover screen.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )

            OutlinedTextField(
                value = brandTagline,
                onValueChange = { brandTagline = it },
                label = { Text("Brand Tagline") },
                placeholder = { Text("Official Beat Store") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = studioFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = heroBadge,
                onValueChange = { heroBadge = it },
                label = { Text("Hero Badge (optional)") },
                placeholder = { Text("NEW DROP") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = studioFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = heroTitle,
                onValueChange = { heroTitle = it; formError = null },
                label = { Text("Hero Title *") },
                placeholder = { Text("D60 Official Beats") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = studioFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("store_hero_title_input"),
            )
            OutlinedTextField(
                value = heroSubtitle,
                onValueChange = { heroSubtitle = it },
                label = { Text("Hero Subtitle") },
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(12.dp),
                colors = studioFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            if (formError != null) {
                Text(formError!!, style = MaterialTheme.typography.bodySmall, color = StudioCoral)
            }

            Button(
                onClick = {
                    if (heroTitle.trim().isEmpty()) {
                        formError = "Hero title is required."
                    } else {
                        onSave(heroBadge, heroTitle, heroSubtitle, brandTagline)
                    }
                },
                enabled = !isProcessing,
                colors = ButtonDefaults.buttonColors(containerColor = StudioGold, contentColor = TextOnGold),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("store_save_button"),
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(color = TextOnGold, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                } else {
                    Text("Save Storefront", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun DeleteBeatConfirmDialog(
    beat: Beat,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        title = { Text("Delete \"${beat.title}\"?", color = TextPrimary) },
        text = {
            Text(
                "This permanently removes the beat from the live D60 Beats catalog for all artists.",
                color = TextSecondary,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = StudioCoral, contentColor = TextPrimary),
            ) {
                Text("Delete")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        },
    )
}

@Composable
private fun SelectorPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) StudioGoldDim else ObsidianBg,
        border = BorderStroke(1.dp, if (selected) StudioGold else BorderSubtle),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) StudioGold else TextSecondary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        )
    }
}

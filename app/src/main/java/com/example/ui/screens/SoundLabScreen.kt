package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.PlaybackUiState
import com.example.data.model.SongwritingProject
import com.example.data.model.SoundLabNote
import com.example.data.model.SoundLabSet
import com.example.data.model.StudyCategory
import com.example.data.model.TrackMetadata
import com.example.ui.components.formatMillis
import com.example.ui.theme.CanvasBlack
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.ConsoleCard
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ElevatedConsole
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.LuminousLavender
import com.example.ui.theme.PrimaryInk
import com.example.ui.theme.RecordingAmber
import com.example.ui.theme.SecondaryInk
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.VioletWash

private data class StudyFocusPreset(val code: String, val title: String)

private val STUDY_FOCUS_PRESETS = listOf(
    StudyFocusPreset("CHORUS", "Compare Choruses"),
    StudyFocusPreset("BREAKDOWN", "Study Breakdowns"),
    StudyFocusPreset("VOCAL", "Compare Vocal Styles"),
    StudyFocusPreset("INSTRUMENTAL", "Learn Arrangements"),
    StudyFocusPreset("INTRO", "Intro Build"),
    StudyFocusPreset("VERSE", "Verse Dynamics"),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SoundLabScreen(
    universeTracks: List<TrackMetadata>,
    soundLabSets: List<SoundLabSet>,
    selectedSetId: String?,
    notes: List<SoundLabNote>,
    projects: List<SongwritingProject>,
    playback: PlaybackUiState,
    onSelectSet: (SoundLabSet) -> Unit,
    onCreateSet: (String, String, String, String, String?) -> Unit,
    onUpdateSetDecksAndLoop: (SoundLabSet, TrackMetadata?, TrackMetadata?, Long, Long, String, String?) -> Unit,
    onSwitchDeck: (String, Boolean) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleLoop: (Boolean) -> Unit,
    onAddNote: (String, String, Long, StudyCategory, String, String) -> Unit,
) {
    val activeSet = soundLabSets.firstOrNull { it.id == selectedSetId } ?: soundLabSets.firstOrNull()

    LaunchedEffect(activeSet?.id, universeTracks.size) {
        if (activeSet != null && selectedSetId != activeSet.id) {
            onSelectSet(activeSet)
        }
    }

    var syncSeekOnSwitch by remember { mutableStateOf(false) }
    var showTechnicalTelemetry by remember { mutableStateOf(false) }
    var pickingDeck by remember { mutableStateOf<String?>(null) }
    var showCreateSetDialog by remember { mutableStateOf(false) }
    var showAddNoteDialog by remember { mutableStateOf(false) }
    var showLinkProjectDialog by remember { mutableStateOf(false) }
    var noteCategoryFilter by remember { mutableStateOf<StudyCategory?>(null) }

    val deckA = playback.deckATrack ?: universeTracks.firstOrNull { it.id == activeSet?.trackAId } ?: universeTracks.firstOrNull()
    val deckB = playback.deckBTrack ?: universeTracks.firstOrNull { it.id == activeSet?.trackBId } ?: universeTracks.getOrNull(1)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBlack),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Practical Header: "Compare Songs"
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Compare Songs", style = MaterialTheme.typography.headlineLarge, color = PrimaryInk)
                    Text(
                        "Intraverse Sound Lab · Learn why great choruses, breakdowns & arrangements work.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryInk,
                    )
                }
                IconButton(
                    onClick = { showCreateSetDialog = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("create_sound_lab_set_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "New comparison session", tint = LuminousLavender)
                }
            }
        }

        // Session Selector
        if (soundLabSets.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    soundLabSets.forEach { s ->
                        FilterChip(
                            selected = s.id == activeSet?.id,
                            onClick = { onSelectSet(s) },
                            label = { Text(s.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VioletWash,
                                selectedLabelColor = LuminousLavender,
                            ),
                        )
                    }
                }
            }
        }

        // Practical Study Focus Pills (Demote academic jargon, promote craft)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                STUDY_FOCUS_PRESETS.forEach { preset ->
                    val selected = activeSet?.comparisonFocus == preset.code
                    FilterChip(
                        selected = selected,
                        onClick = {
                            if (activeSet != null) {
                                onUpdateSetDecksAndLoop(
                                    activeSet, deckA, deckB,
                                    playback.loopStartMs, playback.loopEndMs,
                                    preset.code, activeSet.projectId,
                                )
                            }
                        },
                        label = { Text(preset.title) },
                    )
                }
            }
        }

        // Dual Deck A / B Comparison Console
        item {
            Surface(
                color = ElevatedConsole,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ConsoleBorder, RoundedCornerShape(16.dp)),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DeckCard(
                            deckLabel = "DECK A",
                            track = deckA,
                            isActive = playback.activeDeck == "A",
                            accent = ElectricViolet,
                            onSelectDeck = { onSwitchDeck("A", syncSeekOnSwitch) },
                            onChangeTrack = { pickingDeck = "A" },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sound_lab_deck_a"),
                        )
                        DeckCard(
                            deckLabel = "DECK B",
                            track = deckB,
                            isActive = playback.activeDeck == "B",
                            accent = TelemetryCyan,
                            onSelectDeck = { onSwitchDeck("B", syncSeekOnSwitch) },
                            onChangeTrack = { pickingDeck = "B" },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sound_lab_deck_b"),
                        )
                    }

                    // Transport + Instant A/B Flip + Sync Seek
                    val duration = playback.durationMs.coerceAtLeast(1L)
                    Slider(
                        value = playback.positionMs.toFloat().coerceIn(0f, duration.toFloat()),
                        onValueChange = { onSeekTo(it.toLong()) },
                        valueRange = 0f..duration.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = if (playback.activeDeck == "A") LuminousLavender else TelemetryCyan,
                            activeTrackColor = if (playback.activeDeck == "A") ElectricViolet else TelemetryCyan,
                        ),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(formatMillis(playback.positionMs), style = MaterialTheme.typography.labelMedium, color = SecondaryInk)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = {
                                    val next = if (playback.activeDeck == "A") "B" else "A"
                                    onSwitchDeck(next, syncSeekOnSwitch)
                                },
                                modifier = Modifier.testTag("sound_lab_ab_flip_button"),
                            ) {
                                Icon(Icons.Rounded.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Flip A/B")
                            }
                            Button(
                                onClick = onTogglePlayPause,
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                                modifier = Modifier.testTag("sound_lab_play_pause_button"),
                            ) {
                                Icon(
                                    if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "Play/Pause",
                                )
                            }
                        }
                        Text(formatMillis(playback.durationMs), style = MaterialTheme.typography.labelMedium, color = SecondaryInk)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Match timestamp when flipping A/B", style = MaterialTheme.typography.bodyMedium, color = SecondaryInk)
                        Switch(checked = syncSeekOnSwitch, onCheckedChange = { syncSeekOnSwitch = it })
                    }

                    // A-B Section Loop Bar
                    Surface(
                        color = StudioSurface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.Loop, contentDescription = null, tint = if (playback.loopEnabled) EmeraldActive else SecondaryInk)
                                    Text(
                                        text = "Section Loop: ${formatMillis(playback.loopStartMs)} – ${formatMillis(playback.loopEndMs)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PrimaryInk,
                                    )
                                }
                                Switch(
                                    checked = playback.loopEnabled,
                                    onCheckedChange = { onToggleLoop(it) },
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        val start = playback.positionMs
                                        val end = playback.loopEndMs.coerceAtLeast(start + 4000L)
                                        if (activeSet != null) {
                                            onUpdateSetDecksAndLoop(activeSet, deckA, deckB, start, end, activeSet.comparisonFocus, activeSet.projectId)
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                ) { Text("Set Loop A [") }
                                OutlinedButton(
                                    onClick = {
                                        val end = playback.positionMs.coerceAtLeast(playback.loopStartMs + 500L)
                                        if (activeSet != null) {
                                            onUpdateSetDecksAndLoop(activeSet, deckA, deckB, playback.loopStartMs, end, activeSet.comparisonFocus, activeSet.projectId)
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                ) { Text("Set Loop B ]") }
                            }
                        }
                    }

                    // Expandable Technical Telemetry Comparison (Demoted by default, never invented)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioSurface)
                            .clickable { showTechnicalTelemetry = !showTechnicalTelemetry }
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Technical Specs & Structure Comparison", style = MaterialTheme.typography.labelLarge, color = LuminousLavender)
                        Icon(
                            if (showTechnicalTelemetry) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "Toggle specs",
                            tint = LuminousLavender,
                        )
                    }
                    AnimatedVisibility(visible = showTechnicalTelemetry) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TrackTelemetryColumn("Deck A", deckA, Modifier.weight(1f))
                            TrackTelemetryColumn("Deck B", deckB, Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Save Reference Set to Songwriting Project + Add Timestamped Note
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { showAddNoteDialog = true },
                    enabled = activeSet != null,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("add_timestamp_note_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Note @ ${formatMillis(playback.positionMs)}")
                }
                OutlinedButton(
                    onClick = { showLinkProjectDialog = true },
                    enabled = activeSet != null && projects.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save to Project")
                }
            }
        }

        // Category Filter for Study Notes
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = noteCategoryFilter == null,
                    onClick = { noteCategoryFilter = null },
                    label = { Text("All Notes") },
                )
                StudyCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = noteCategoryFilter == cat,
                        onClick = { noteCategoryFilter = if (noteCategoryFilter == cat) null else cat },
                        label = { Text(cat.label) },
                    )
                }
            }
        }

        val activeCategoryFilter = noteCategoryFilter
        val visibleNotes = notes.filter { activeCategoryFilter == null || it.category == activeCategoryFilter.name }
        if (visibleNotes.isEmpty()) {
            item {
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ConsoleBorder, RoundedCornerShape(12.dp)),
                ) {
                    Text(
                        text = "No timestamp notes yet. Scrub to a chorus, breakdown, or vocal entrance and tap Note to log what makes it work.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryInk,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        } else {
            items(visibleNotes, key = { it.id }) { note ->
                Surface(
                    color = ConsoleCard,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ConsoleBorder, RoundedCornerShape(12.dp))
                        .clickable { onSeekTo(note.timestampMs) },
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "${formatMillis(note.timestampMs)} · ${StudyCategory.fromRaw(note.category).label}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TelemetryCyan,
                            )
                            if (note.sectionTag.isNotBlank()) {
                                Text(note.sectionTag, style = MaterialTheme.typography.labelSmall, color = RecordingAmber)
                            }
                        }
                        Text(note.noteText, style = MaterialTheme.typography.bodyMedium, color = PrimaryInk)
                    }
                }
            }
        }
    }

    // Track Picker for Deck A / B
    pickingDeck?.let { deck ->
        AlertDialog(
            onDismissRequest = { pickingDeck = null },
            containerColor = ElevatedConsole,
            title = { Text("Select Track for Deck $deck", color = PrimaryInk) },
            text = {
                LazyColumn(modifier = Modifier.height(300.dp)) {
                    items(universeTracks, key = { it.id }) { trk ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (activeSet != null) {
                                        val nextA = if (deck == "A") trk else deckA
                                        val nextB = if (deck == "B") trk else deckB
                                        onUpdateSetDecksAndLoop(
                                            activeSet, nextA, nextB,
                                            playback.loopStartMs, playback.loopEndMs,
                                            activeSet.comparisonFocus, activeSet.projectId,
                                        )
                                    }
                                    pickingDeck = null
                                }
                                .padding(vertical = 10.dp),
                        ) {
                            Column {
                                Text(trk.title, style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                                Text(trk.artist, style = MaterialTheme.typography.bodyMedium, color = SecondaryInk)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { pickingDeck = null }) { Text("Close") } },
        )
    }

    if (showCreateSetDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateSetDialog = false },
            containerColor = ElevatedConsole,
            title = { Text("New Sound Lab Comparison", color = PrimaryInk) },
            text = {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Study Name (e.g. Chorus Energy A/B)") }, singleLine = true)
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onCreateSet(name, deckA?.id ?: "", deckB?.id ?: "", "CHORUS", null)
                        showCreateSetDialog = false
                    }
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreateSetDialog = false }) { Text("Cancel") } },
        )
    }

    if (showAddNoteDialog && activeSet != null) {
        var cat by remember { mutableStateOf(StudyCategory.GUITARS) }
        var section by remember { mutableStateOf("") }
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddNoteDialog = false },
            containerColor = ElevatedConsole,
            title = { Text("Log Note @ ${formatMillis(playback.positionMs)}", color = PrimaryInk) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        StudyCategory.entries.forEach { c ->
                            FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c.label) })
                        }
                    }
                    OutlinedTextField(value = section, onValueChange = { section = it }, label = { Text("Section (e.g. Pre-Chorus, Breakdown)") }, singleLine = true)
                    OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Observation") }, minLines = 3)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (text.isNotBlank()) {
                        onAddNote(activeSet.id, playback.currentTrack?.id ?: "", playback.positionMs, cat, section, text)
                        showAddNoteDialog = false
                    }
                }) { Text("Save Note") }
            },
            dismissButton = { TextButton(onClick = { showAddNoteDialog = false }) { Text("Cancel") } },
        )
    }

    if (showLinkProjectDialog && activeSet != null) {
        AlertDialog(
            onDismissRequest = { showLinkProjectDialog = false },
            containerColor = ElevatedConsole,
            title = { Text("Save Reference Set to Project", color = PrimaryInk) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    projects.forEach { proj ->
                        OutlinedButton(
                            onClick = {
                                onUpdateSetDecksAndLoop(
                                    activeSet, deckA, deckB,
                                    playback.loopStartMs, playback.loopEndMs,
                                    activeSet.comparisonFocus, proj.id,
                                )
                                showLinkProjectDialog = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("${proj.title} (${proj.catalogueGroup})")
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showLinkProjectDialog = false }) { Text("Close") } },
        )
    }
}

@Composable
private fun DeckCard(
    deckLabel: String,
    track: TrackMetadata?,
    isActive: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    onSelectDeck: () -> Unit,
    onChangeTrack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = if (isActive) accent.copy(alpha = 0.14f) else StudioSurface,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .border(1.5.dp, if (isActive) accent else ConsoleBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onSelectDeck),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(deckLabel, style = MaterialTheme.typography.labelMedium, color = accent)
                Text(
                    text = "Swap",
                    style = MaterialTheme.typography.labelSmall,
                    color = LuminousLavender,
                    modifier = Modifier.clickable(onClick = onChangeTrack),
                )
            }
            Text(
                text = track?.title ?: "Tap Swap to assign",
                style = MaterialTheme.typography.titleMedium,
                color = PrimaryInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = track?.artist ?: "No track loaded",
                style = MaterialTheme.typography.bodyMedium,
                color = SecondaryInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TrackTelemetryColumn(label: String, track: TrackMetadata?, modifier: Modifier = Modifier) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.border(1.dp, ConsoleBorder, RoundedCornerShape(10.dp)),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = LuminousLavender)
            if (track == null) {
                Text("No track", style = MaterialTheme.typography.bodyMedium, color = SecondaryInk)
            } else {
                Text(
                    "BPM: ${if (track.bpm > 0) "${track.bpm.toInt()} (${track.parsedBpmSource.label})" else "Not analyzed"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryInk,
                )
                Text(
                    "Key: ${track.musicalKey.ifBlank { "Not analyzed" }} (${track.parsedKeySource.label})",
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryInk,
                )
                Text(
                    "Energy: ${track.parsedEnergyLevel.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryInk,
                )
                if (track.guitarTuning.isNotBlank()) {
                    Text("Tuning: ${track.guitarTuning}", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan)
                }
                if (track.timeSignature.isNotBlank()) {
                    Text("Meter: ${track.timeSignature}", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan)
                }
            }
        }
    }
}

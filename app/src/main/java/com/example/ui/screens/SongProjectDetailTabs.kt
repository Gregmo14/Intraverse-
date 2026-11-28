package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.DemoTake
import com.example.data.model.IntraverseSeedData
import com.example.data.model.LyricRevision
import com.example.data.model.MusicalUniverse
import com.example.data.model.SongwritingProject
import com.example.data.model.TrackMetadata
import com.example.ui.components.formatMillis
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
import kotlin.math.roundToLong

@Composable
fun ProjectLyricsAndRevisionsTab(
    project: SongwritingProject,
    revisions: List<LyricRevision>,
    onSaveRevision: (projectId: String, label: String, lyricsText: String, changeNote: String) -> Unit,
) {
    var lyricsDraft by remember(project.id, project.currentLyrics) { mutableStateOf(project.currentLyrics) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var compareRevisions by remember { mutableStateOf<Pair<LyricRevision, LyricRevision>?>(null) }

    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedTextField(
            value = lyricsDraft,
            onValueChange = { lyricsDraft = it },
            label = { Text("Lyrics Workspace (Conversational & Unforced)") },
            minLines = 8,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("studio_lyrics_editor"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { showSaveDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet, contentColor = PrimaryInk),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("studio_save_revision_button"),
            ) {
                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save New Revision")
            }
            if (revisions.size >= 2) {
                OutlinedButton(
                    onClick = { compareRevisions = revisions[0] to revisions[1] },
                    modifier = Modifier.height(48.dp),
                ) {
                    Icon(Icons.Rounded.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Compare Latest")
                }
            }
        }

        Text("Immutable Revision History (${revisions.size})", style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
        revisions.forEach { rev ->
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ConsoleBorder, RoundedCornerShape(12.dp)),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.History, contentDescription = null, tint = TelemetryCyan, modifier = Modifier.size(16.dp))
                            Text("v${rev.versionNumber} · ${rev.label}", style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                        }
                        OutlinedButton(
                            onClick = {
                                lyricsDraft = rev.lyricsText
                                onSaveRevision(
                                    project.id,
                                    "Restored from v${rev.versionNumber}",
                                    rev.lyricsText,
                                    "Non-destructive restore from v${rev.versionNumber}",
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Restore as New")
                        }
                    }
                    if (rev.changeNote.isNotBlank()) {
                        Text(rev.changeNote, style = MaterialTheme.typography.labelSmall, color = LuminousLavender)
                    }
                    Text(rev.lyricsText, style = MaterialTheme.typography.bodyMedium, color = SecondaryInk, maxLines = 4)
                }
            }
        }
    }

    if (showSaveDialog) {
        var label by remember { mutableStateOf("Draft v${revisions.size + 1}") }
        var changeNote by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = ElevatedConsole,
            title = { Text("Save Immutable Lyric Revision", color = PrimaryInk) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Version Label") }, singleLine = true)
                    OutlinedTextField(value = changeNote, onValueChange = { changeNote = it }, label = { Text("Change Note") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveRevision(project.id, label, lyricsDraft, changeNote)
                    showSaveDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") } },
        )
    }

    compareRevisions?.let { (newer, older) ->
        AlertDialog(
            onDismissRequest = { compareRevisions = null },
            containerColor = ElevatedConsole,
            title = { Text("Compare v${newer.versionNumber} vs v${older.versionNumber}", color = PrimaryInk) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Newer (v${newer.versionNumber} · ${newer.label})", style = MaterialTheme.typography.labelMedium, color = EmeraldActive)
                    Text(newer.lyricsText, style = MaterialTheme.typography.bodyMedium, color = PrimaryInk, maxLines = 8)
                    Text("Earlier (v${older.versionNumber} · ${older.label})", style = MaterialTheme.typography.labelMedium, color = RecordingAmber)
                    Text(older.lyricsText, style = MaterialTheme.typography.bodyMedium, color = SecondaryInk, maxLines = 8)
                }
            },
            confirmButton = { TextButton(onClick = { compareRevisions = null }) { Text("Close") } },
        )
    }
}

@Composable
fun ProjectArrangementTab(
    project: SongwritingProject,
    onSaveFields: (String, Map<String, Any>) -> Unit,
) {
    var structure by remember(project.id) { mutableStateOf(project.songStructure) }
    var instrumental by remember(project.id) { mutableStateOf(project.instrumentalDirection) }
    var bpm by remember(project.id) { mutableStateOf(project.targetBpm.toString()) }
    var key by remember(project.id) { mutableStateOf(project.targetKey) }
    var runtimeSec by remember(project.id) { mutableStateOf((project.estimatedDurationMs / 1000L).toString()) }

    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = bpm,
                onValueChange = { bpm = it.filter { ch -> ch.isDigit() } },
                label = { Text("Target BPM") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = key,
                onValueChange = { key = it },
                label = { Text("Target Key") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = runtimeSec,
                onValueChange = { runtimeSec = it.filter { ch -> ch.isDigit() } },
                label = { Text("Est. Sec") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
        OutlinedTextField(
            value = structure,
            onValueChange = { structure = it },
            label = { Text("Song Structure & Transitions") },
            minLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = instrumental,
            onValueChange = { instrumental = it },
            label = { Text("Instrumental Direction (Guitars / Bass / Drums)") },
            minLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = {
                onSaveFields(
                    project.id,
                    mapOf(
                        "targetBpm" to (bpm.toLongOrNull()?.coerceIn(0L, 350L) ?: project.targetBpm),
                        "targetKey" to key,
                        "estimatedDurationMs" to ((runtimeSec.toLongOrNull() ?: 210L) * 1000L),
                        "songStructure" to structure,
                        "instrumentalDirection" to instrumental,
                    ),
                )
            },
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) { Text("Save Arrangement") }
    }
}

@Composable
fun ProjectVocalAndMixTab(
    project: SongwritingProject,
    onSaveFields: (String, Map<String, Any>) -> Unit,
) {
    var vocal by remember(project.id) { mutableStateOf(project.vocalDirection) }
    var production by remember(project.id) { mutableStateOf(project.productionDirection) }
    var notes by remember(project.id) { mutableStateOf(project.notes) }

    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = vocal,
            onValueChange = { vocal = it },
            label = { Text("Vocal Direction & Character") },
            minLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = production,
            onValueChange = { production = it },
            label = { Text("Production & Mix Notes") },
            minLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("General Song Notes") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = {
                onSaveFields(
                    project.id,
                    mapOf(
                        "vocalDirection" to vocal,
                        "productionDirection" to production,
                        "notes" to notes,
                    ),
                )
            },
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) { Text("Save Vocal & Mix Notes") }
    }
}

@Composable
fun ProjectDemosTab(
    project: SongwritingProject,
    demos: List<DemoTake>,
    onEnterFocusToRecord: () -> Unit,
    onPlayDemoFile: (String, String) -> Unit,
) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Button(
            onClick = onEnterFocusToRecord,
            colors = ButtonDefaults.buttonColors(containerColor = RecordingAmber, contentColor = androidx.compose.ui.graphics.Color.Black),
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
            Icon(Icons.Rounded.GraphicEq, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Open Focus Mode to Capture Vocal / Guitar Demo")
        }

        if (demos.isEmpty()) {
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, ConsoleBorder, RoundedCornerShape(12.dp)),
            ) {
                Text(
                    text = "No recorded takes yet. Every recorded demo is permanently locked as an original version.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryInk,
                    modifier = Modifier.padding(16.dp),
                )
            }
        } else {
            demos.forEach { demo ->
                Surface(
                    color = ConsoleCard,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ConsoleBorder, RoundedCornerShape(12.dp))
                        .clickable { onPlayDemoFile(demo.localFilePath, demo.title) },
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = { onPlayDemoFile(demo.localFilePath, demo.title) },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Play ${demo.title}", tint = ElectricViolet)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(demo.title, style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                            Text(
                                "${demo.takeType} · ${formatMillis(demo.durationMs)} · ${demo.bpmAtRecording} BPM",
                                style = MaterialTheme.typography.labelSmall,
                                color = SecondaryInk,
                            )
                        }
                        Surface(color = VioletWash, shape = RoundedCornerShape(6.dp)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = TelemetryCyan, modifier = Modifier.size(12.dp))
                                Text("Original", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProjectReferencesAndCrossoverTab(
    project: SongwritingProject,
    allTracks: List<TrackMetadata>,
    allUniverses: List<MusicalUniverse>,
    onSaveFields: (String, Map<String, Any>) -> Unit,
    onPlayTrack: (TrackMetadata, List<TrackMetadata>) -> Unit,
) {
    val selectedTracks = remember(project.referenceTrackIds) { project.referenceTrackIds.toSet() }
    val selectedCrossovers = remember(project.crossoverUniverseIds) { project.crossoverUniverseIds.toSet() }
    val universeTracks = remember(allTracks, project.universeId, selectedCrossovers) {
        allTracks.filter { it.universeId == project.universeId || it.universeId in selectedCrossovers }
    }

    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Manual Crossover Universes", style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
        Text(
            "Universes remain isolated by default. Select another universe below only when building an intentional hybrid song.",
            style = MaterialTheme.typography.bodyMedium,
            color = SecondaryInk,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            allUniverses.filter { it.id != project.universeId }.forEach { univ ->
                val active = univ.id in selectedCrossovers
                FilterChip(
                    selected = active,
                    onClick = {
                        val next = if (active) selectedCrossovers - univ.id else selectedCrossovers + univ.id
                        onSaveFields(project.id, mapOf("crossoverUniverseIds" to next.toList()))
                    },
                    label = { Text(univ.name) },
                )
            }
        }

        Text("Reference Tracks (${selectedTracks.size} linked)", style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
        universeTracks.forEach { track ->
            val linked = track.id in selectedTracks
            Surface(
                color = if (linked) VioletWash else StudioSurface,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, if (linked) ElectricViolet else ConsoleBorder, RoundedCornerShape(12.dp))
                    .clickable {
                        val next = if (linked) selectedTracks - track.id else selectedTracks + track.id
                        onSaveFields(project.id, mapOf("referenceTrackIds" to next.toList()))
                    },
            ) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onPlayTrack(track, universeTracks) }, modifier = Modifier.size(42.dp)) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Play reference", tint = LuminousLavender)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(track.title, style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                        Text(track.artist, style = MaterialTheme.typography.labelSmall, color = SecondaryInk)
                    }
                    Text(
                        if (linked) "Linked" else "Link",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (linked) EmeraldActive else SecondaryInk,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProjectStructuredSelfEvaluationTab(
    project: SongwritingProject,
    onSaveFields: (String, Map<String, Any>) -> Unit,
) {
    val scores = remember(project.id) {
        mutableStateListOf<Long>().apply {
            for (i in 0 until 13) add(project.arScores.getOrElse(i) { 0L })
        }
    }
    var strengths by remember(project.id) { mutableStateOf(project.arStrengths) }
    var weaknesses by remember(project.id) { mutableStateOf(project.arWeaknesses) }
    var opportunities by remember(project.id) { mutableStateOf(project.arOpportunities) }
    var positioning by remember(project.id) { mutableStateOf(project.arGenrePositioning) }
    var comparisons by remember(project.id) { mutableStateOf(project.arReferenceComparisons) }
    var repeatListen by remember(project.id) { mutableStateOf(project.arRepeatListen) }
    var readiness by remember(project.id) { mutableStateOf(project.arReleaseReadiness) }
    var honestAssessment by remember(project.id) { mutableStateOf(project.arHonestAssessment) }

    val avg = scores.filter { it > 0L }.let { if (it.isEmpty()) 0.0 else it.average() }

    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            color = ElevatedConsole,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, ConsoleBorder, RoundedCornerShape(14.dp)),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Structured Self-Evaluation", style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                    Text(
                        text = if (avg > 0) "%.1f / 10".format(avg) else "Unscored",
                        style = MaterialTheme.typography.titleLarge,
                        color = TelemetryCyan,
                    )
                }
                Text(
                    "Honest self-critique across 13 songwriting & production dimensions — not an objective truth score.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryInk,
                )
            }
        }

        IntraverseSeedData.AR_CRITERIA_NAMES.forEachIndexed { idx, label ->
            val current = scores[idx].toFloat()
            Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(label, style = MaterialTheme.typography.bodyMedium, color = PrimaryInk)
                    Text(if (current > 0f) "${current.toInt()}/10" else "—", style = MaterialTheme.typography.labelLarge, color = LuminousLavender)
                }
                Slider(
                    value = current,
                    onValueChange = { scores[idx] = it.roundToLong().coerceIn(0L, 10L) },
                    valueRange = 0f..10f,
                    steps = 9,
                    colors = SliderDefaults.colors(thumbColor = ElectricViolet, activeTrackColor = ElectricViolet),
                )
            }
        }

        Text("Release Readiness Stage", style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            IntraverseSeedData.RELEASE_READINESS_OPTIONS.forEach { opt ->
                FilterChip(
                    selected = readiness == opt,
                    onClick = { readiness = opt },
                    label = { Text(opt) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VioletWash,
                        selectedLabelColor = LuminousLavender,
                    ),
                )
            }
        }

        OutlinedTextField(value = strengths, onValueChange = { strengths = it }, label = { Text("Strengths") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = weaknesses, onValueChange = { weaknesses = it }, label = { Text("Weaknesses (Honest Critique)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = opportunities, onValueChange = { opportunities = it }, label = { Text("Next Revision Opportunities") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = positioning, onValueChange = { positioning = it }, label = { Text("Genre & Universe Positioning") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = comparisons, onValueChange = { comparisons = it }, label = { Text("Reference Comparisons") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = repeatListen, onValueChange = { repeatListen = it }, label = { Text("Repeat-Listen Potential") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = honestAssessment, onValueChange = { honestAssessment = it }, label = { Text("Overall Honest Assessment") }, minLines = 3, modifier = Modifier.fillMaxWidth())

        Button(
            onClick = {
                onSaveFields(
                    project.id,
                    mapOf(
                        "arScores" to scores.toList(),
                        "arStrengths" to strengths,
                        "arWeaknesses" to weaknesses,
                        "arOpportunities" to opportunities,
                        "arGenrePositioning" to positioning,
                        "arReferenceComparisons" to comparisons,
                        "arRepeatListen" to repeatListen,
                        "arReleaseReadiness" to readiness,
                        "arHonestAssessment" to honestAssessment,
                    ),
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("studio_save_evaluation_button"),
        ) { Text("Save Self-Evaluation") }
    }
}

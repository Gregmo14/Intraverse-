package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ConfidenceTier
import com.example.data.model.FamilyRole
import com.example.data.model.IdentityLayer
import com.example.data.model.MusicalUniverse
import com.example.data.model.SongIdentity
import com.example.data.model.TrackMetadata
import com.example.data.model.VersionMatchStatus
import com.example.data.model.VersionScanProgress
import com.example.data.model.VersionType
import com.example.ui.theme.CanvasBlack
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ElevatedConsole
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.LuminousLavender
import com.example.ui.theme.PrimaryInk
import com.example.ui.theme.RecordingAmber
import com.example.ui.theme.SecondaryInk
import com.example.ui.theme.SignalRed
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.VioletWash
import kotlin.math.roundToInt

private enum class SongPageTab(val label: String) {
    VERSIONS("Versions"),
    EVOLUTION("Evolution"),
    OVERVIEW("Overview"),
    LYRICS("Lyrics"),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SongDetailAndVersionsSheet(
    track: TrackMetadata,
    universe: MusicalUniverse?,
    songIdentity: SongIdentity?,
    allUniverseTracks: List<TrackMetadata>,
    versionScanProgress: VersionScanProgress,
    onDismiss: () -> Unit,
    onPlayTrack: (TrackMetadata, List<TrackMetadata>) -> Unit,
    onScanVersions: () -> Unit,
    onConfirmVersion: (TrackMetadata, IdentityLayer, VersionType, FamilyRole, String) -> Unit,
    onSplitTrack: (TrackMetadata) -> Unit,
    onAddEvolutionStage: (SongIdentity, String, String, String) -> Unit,
    onLinkRelatedLayer3Song: (SongIdentity, TrackMetadata, String, Int, String) -> Unit,
    onCompareInSoundLab: (TrackMetadata, TrackMetadata) -> Unit,
    onOpenMetadataEditor: (TrackMetadata) -> Unit,
) {
    var selectedTab by remember { mutableStateOf(SongPageTab.VERSIONS) }
    var editingVersionTrack by remember { mutableStateOf<TrackMetadata?>(null) }
    var showAddStageDialog by remember { mutableStateOf(false) }
    var showLinkRelatedDialog by remember { mutableStateOf(false) }

    val familyTracks = remember(track, songIdentity, allUniverseTracks) {
        val sid = songIdentity?.id ?: track.songIdentityId
        if (sid.isBlank()) listOf(track)
        else {
            val matched = allUniverseTracks.filter { it.songIdentityId == sid }
            if (matched.isEmpty()) listOf(track) else matched
        }
    }
    val anchorTrack = remember(familyTracks, songIdentity, track) {
        familyTracks.firstOrNull { it.id == songIdentity?.canonicalTrackId } ?: familyTracks.firstOrNull() ?: track
    }
    val canonicalTitle = songIdentity?.canonicalTitle?.ifBlank { track.title } ?: track.title
    val workCode = songIdentity?.musicalWorkId?.ifBlank { "S001" } ?: "Standalone"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = StudioSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
        ) {
            // Song Identity Header
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                Text(
                    text = "${universe?.name ?: "Universe"} → Song Identity ($workCode) → Song Family",
                    style = MaterialTheme.typography.labelSmall,
                    color = TelemetryCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = canonicalTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = PrimaryInk,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${track.artist} · ${familyTracks.size} recording asset(s) · ${formatMillis(track.durationMs)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryInk,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { onOpenMetadataEditor(track) },
                            modifier = Modifier.size(48.dp).testTag("song_page_edit_button"),
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit Track Metadata", tint = SecondaryInk)
                        }
                        IconButton(
                            onClick = { onPlayTrack(track, familyTracks) },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(ElectricViolet)
                                .testTag("song_page_play_button"),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Play Track", tint = PrimaryInk)
                        }
                    }
                }
            }

            // Tab Strip (Versions | Evolution | Overview | Lyrics)
            TabRow(
                selectedTabIndex = selectedTab.ordinal,
                containerColor = StudioSurface,
                contentColor = LuminousLavender,
            ) {
                SongPageTab.entries.forEach { tab ->
                    val label = if (tab == SongPageTab.VERSIONS) "Versions (${familyTracks.size})" else tab.label
                    Tab(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        text = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("song_tab_${tab.name.lowercase()}"),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (selectedTab) {
                    SongPageTab.VERSIONS -> {
                        // Scan bar + 3-layer confidence summary
                        Surface(
                            color = ElevatedConsole,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ConsoleBorder, RoundedCornerShape(14.dp)),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Song Family · ${familyTracks.size} Playable Versions",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = LuminousLavender,
                                        )
                                        Text(
                                            text = "95–100% Auto · 80–94% Suggested · <80% Manual Review. Audio files are never merged.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SecondaryInk,
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Button(
                                        onClick = onScanVersions,
                                        enabled = !versionScanProgress.isScanning,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                                        modifier = Modifier.testTag("song_page_scan_versions_button"),
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Scan")
                                    }
                                }
                                if (versionScanProgress.isScanning) {
                                    LinearProgressIndicator(
                                        progress = {
                                            if (versionScanProgress.totalSteps > 0) {
                                                versionScanProgress.completedSteps.toFloat() / versionScanProgress.totalSteps
                                            } else 0.5f
                                        },
                                        color = TelemetryCyan,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Text(versionScanProgress.statusText, style = MaterialTheme.typography.labelSmall, color = TelemetryCyan)
                                } else if (!versionScanProgress.errorMessage.isNullOrBlank()) {
                                    Text(
                                        text = "Note: ${versionScanProgress.errorMessage}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RecordingAmber,
                                    )
                                }
                            }
                        }

                        // Group Layer 1 & Layer 2 assets by Song Family Role (Recordings, Live, Exports, References)
                        val groupedByRole = remember(familyTracks) {
                            FamilyRole.entries.mapNotNull { role ->
                                val list = familyTracks.filter { it.parsedFamilyRole == role }
                                if (list.isEmpty()) null else role to list
                            }
                        }

                        groupedByRole.forEach { (role, roleTracks) ->
                            Text(
                                text = "${role.label} (${roleTracks.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = LuminousLavender,
                                fontWeight = FontWeight.SemiBold,
                            )
                            roleTracks.forEach { vTrack ->
                                VersionAssetCard(
                                    track = vTrack,
                                    anchorTrack = anchorTrack,
                                    onPlay = { onPlayTrack(vTrack, familyTracks) },
                                    onCompareInSoundLab = {
                                        val other = if (vTrack.id == anchorTrack.id) {
                                            familyTracks.firstOrNull { it.id != vTrack.id } ?: anchorTrack
                                        } else anchorTrack
                                        onCompareInSoundLab(other, vTrack)
                                    },
                                    onConfirm = {
                                        onConfirmVersion(
                                            vTrack,
                                            vTrack.parsedIdentityLayer.let {
                                                if (it == IdentityLayer.UNLINKED) IdentityLayer.SAME_SONG_DIFFERENT_RECORDING else it
                                            },
                                            vTrack.parsedVersionType,
                                            vTrack.parsedFamilyRole,
                                            vTrack.evolutionStage,
                                        )
                                    },
                                    onEditRole = { editingVersionTrack = vTrack },
                                    onSplit = { onSplitTrack(vTrack) },
                                )
                            }
                        }

                        // Layer 3: Similar / Related Songs (strictly separated from Layer 1 & Layer 2 Versions)
                        val relatedLinks = songIdentity?.parsedRelatedSongLinks().orEmpty()
                        Surface(
                            color = CanvasBlack.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ConsoleBorder, RoundedCornerShape(14.dp)),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Layer 3 · Related Songs (${relatedLinks.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = RecordingAmber,
                                        )
                                        Text(
                                            text = "Covers, translations, stem remixes, interpolations & rewrites stay separated from versions.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SecondaryInk,
                                        )
                                    }
                                    if (songIdentity != null) {
                                        TextButton(
                                            onClick = { showLinkRelatedDialog = true },
                                            modifier = Modifier.testTag("link_related_song_button"),
                                        ) {
                                            Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Link")
                                        }
                                    }
                                }
                                if (relatedLinks.isEmpty()) {
                                    Text(
                                        text = "No related Layer-3 adaptations linked yet.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SecondaryInk,
                                    )
                                } else {
                                    relatedLinks.forEach { link ->
                                        val targetTrack = allUniverseTracks.firstOrNull { it.id == link.targetId }
                                        Surface(
                                            color = ElevatedConsole,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable(enabled = targetTrack != null) {
                                                    if (targetTrack != null) onPlayTrack(targetTrack, listOf(targetTrack))
                                                },
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(link.targetTitle, style = MaterialTheme.typography.titleSmall, color = PrimaryInk)
                                                    Text(
                                                        "${link.relationType} · Confidence ${link.confidencePercent}%",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = RecordingAmber,
                                                    )
                                                    if (link.note.isNotBlank()) {
                                                        Text(link.note, style = MaterialTheme.typography.bodySmall, color = SecondaryInk, maxLines = 2)
                                                    }
                                                }
                                                if (targetTrack != null) {
                                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Play Related Song", tint = LuminousLavender)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SongPageTab.EVOLUTION -> {
                        val stages = songIdentity?.parsedEvolutionStages().orEmpty()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Creative Evolution", style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                                Text(
                                    songIdentity?.evolutionSummary?.ifBlank { "Track how this song evolved from sketch to master." }
                                        ?: "Track how this song evolved from sketch to master.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SecondaryInk,
                                )
                            }
                            if (songIdentity != null) {
                                OutlinedButton(
                                    onClick = { showAddStageDialog = true },
                                    modifier = Modifier.testTag("add_evolution_stage_button"),
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Stage")
                                }
                            }
                        }
                        if (stages.isEmpty()) {
                            Text(
                                text = "Run Smart Version Detection or add milestones to trace V1 Demo → Band Demo → Live → Master.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SecondaryInk,
                            )
                        } else {
                            stages.forEachIndexed { idx, stage ->
                                val linkedTrack = allUniverseTracks.firstOrNull { it.id == stage.linkedTrackOrRefId }
                                Surface(
                                    color = ElevatedConsole,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, ConsoleBorder, RoundedCornerShape(12.dp)),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(VioletWash),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text("${idx + 1}", style = MaterialTheme.typography.labelMedium, color = LuminousLavender)
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(stage.stageName, style = MaterialTheme.typography.titleSmall, color = PrimaryInk)
                                            if (stage.detail.isNotBlank()) {
                                                Text(stage.detail, style = MaterialTheme.typography.bodySmall, color = SecondaryInk)
                                            }
                                        }
                                        if (linkedTrack != null) {
                                            IconButton(
                                                onClick = { onPlayTrack(linkedTrack, familyTracks) },
                                                modifier = Modifier.size(48.dp),
                                            ) {
                                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play stage track", tint = ElectricViolet)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SongPageTab.OVERVIEW -> {
                        Surface(
                            color = ElevatedConsole,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().border(1.dp, ConsoleBorder, RoundedCornerShape(12.dp)),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Hierarchy & Audio Telemetry", style = MaterialTheme.typography.titleMedium, color = LuminousLavender)
                                InfoLine("Recording ID", track.recordingFingerprintId.ifBlank { "A001" })
                                InfoLine("Song Identity", "${canonicalTitle} ($workCode)")
                                InfoLine("Folder / Source", track.folderPath.ifBlank { "Device Audio" })
                                InfoLine("Album", track.album.ifBlank { "Single" })
                                InfoLine("Genre", track.genre.ifBlank { "Unspecified" })
                                InfoLine("BPM / Key", "${if (track.bpm > 0) track.bpm.toInt() else "—"} BPM · ${track.musicalKey.ifBlank { "Unanalyzed" }}")
                                InfoLine("Tuning / Meter", "${track.guitarTuning.ifBlank { "—" }} · ${track.timeSignature.ifBlank { "4/4" }}")
                                if (track.musicBrainzRecordingId.isNotBlank()) {
                                    InfoLine("MusicBrainz ID", track.musicBrainzRecordingId)
                                }
                            }
                        }
                        if (track.characteristicTags.isNotEmpty()) {
                            Text("Characteristics", style = MaterialTheme.typography.labelLarge, color = SecondaryInk)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                track.characteristicTags.forEach { tag ->
                                    Surface(color = VioletWash, shape = RoundedCornerShape(8.dp)) {
                                        Text(tag, style = MaterialTheme.typography.labelSmall, color = LuminousLavender, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                    }
                                }
                            }
                        }
                        if (track.notes.isNotBlank()) {
                            Text("Creator Notes", style = MaterialTheme.typography.labelLarge, color = SecondaryInk)
                            Text(track.notes, style = MaterialTheme.typography.bodyMedium, color = PrimaryInk)
                        }
                    }

                    SongPageTab.LYRICS -> {
                        if (track.lyrics.isBlank()) {
                            Text(
                                text = "No lyrics attached to this recording yet. Tap Edit above to add lyrics for stronger Smart Version Detection.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SecondaryInk,
                            )
                        } else {
                            Surface(
                                color = ElevatedConsole,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().border(1.dp, ConsoleBorder, RoundedCornerShape(12.dp)),
                            ) {
                                Text(
                                    text = track.lyrics,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PrimaryInk,
                                    modifier = Modifier.padding(14.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    editingVersionTrack?.let { editTrack ->
        EditVersionClassificationDialog(
            track = editTrack,
            onDismiss = { editingVersionTrack = null },
            onSave = { layer, vType, fRole, stage ->
                onConfirmVersion(editTrack, layer, vType, fRole, stage)
                editingVersionTrack = null
            },
        )
    }

    if (showAddStageDialog && songIdentity != null) {
        var stageName by remember { mutableStateOf("") }
        var detail by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddStageDialog = false },
            containerColor = ElevatedConsole,
            title = { Text("Add Evolution Milestone", color = PrimaryInk) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stageName,
                        onValueChange = { stageName = it },
                        label = { Text("Stage (e.g. V2 Demo, Band Rehearsal, Master)") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = detail,
                        onValueChange = { detail = it },
                        label = { Text("What changed in this stage?") },
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (stageName.isNotBlank()) {
                        onAddEvolutionStage(songIdentity, stageName, detail, track.id)
                        showAddStageDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddStageDialog = false }) { Text("Cancel") } },
        )
    }

    if (showLinkRelatedDialog && songIdentity != null) {
        val candidates = remember(allUniverseTracks, familyTracks) {
            val famIds = familyTracks.map { it.id }.toSet()
            allUniverseTracks.filter { !famIds.contains(it.id) }
        }
        var selectedTarget by remember { mutableStateOf(candidates.firstOrNull()) }
        var relationType by remember { mutableStateOf("Cover") }
        var confidencePct by remember { mutableIntStateOf(72) }
        var note by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showLinkRelatedDialog = false },
            containerColor = ElevatedConsole,
            title = { Text("Link Layer-3 Related Song", color = PrimaryInk) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (candidates.isEmpty()) {
                        Text("No other tracks in this universe to link.", color = SecondaryInk)
                    } else {
                        Text("Select Track", style = MaterialTheme.typography.labelMedium, color = SecondaryInk)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            candidates.take(8).forEach { cand ->
                                FilterChip(
                                    selected = selectedTarget?.id == cand.id,
                                    onClick = { selectedTarget = cand },
                                    label = { Text(cand.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                )
                            }
                        }
                        Text("Relation Type", style = MaterialTheme.typography.labelMedium, color = SecondaryInk)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Cover", "Remix", "Adaptation", "Translation", "Interpolation", "Rewrite").forEach { rel ->
                                FilterChip(
                                    selected = relationType == rel,
                                    onClick = { relationType = rel },
                                    label = { Text(rel) },
                                )
                            }
                        }
                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            label = { Text("Connection Note") },
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = selectedTarget != null,
                    onClick = {
                        selectedTarget?.let { target ->
                            onLinkRelatedLayer3Song(songIdentity, target, relationType, confidencePct, note)
                            showLinkRelatedDialog = false
                        }
                    },
                ) { Text("Link") }
            },
            dismissButton = { TextButton(onClick = { showLinkRelatedDialog = false }) { Text("Cancel") } },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VersionAssetCard(
    track: TrackMetadata,
    anchorTrack: TrackMetadata,
    onPlay: () -> Unit,
    onCompareInSoundLab: () -> Unit,
    onConfirm: () -> Unit,
    onEditRole: () -> Unit,
    onSplit: () -> Unit,
) {
    var expandedSignals by remember { mutableStateOf(false) }
    val pct = (track.versionConfidence * 100.0).roundToInt().coerceIn(0, 100)
    val tier = track.parsedConfidenceTier
    val status = track.parsedVersionMatchStatus

    val confidenceColor = when {
        status == VersionMatchStatus.CONFIRMED || tier == ConfidenceTier.AUTOMATIC -> EmeraldActive
        tier == ConfidenceTier.SUGGESTED_MATCH -> TelemetryCyan
        else -> RecordingAmber
    }

    Surface(
        color = ElevatedConsole,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ConsoleBorder, RoundedCornerShape(14.dp)),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onPlay,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(VioletWash),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Play ${track.title}", tint = LuminousLavender)
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = PrimaryInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${track.recordingFingerprintId.ifBlank { "A001" }} · ${formatMillis(track.durationMs)} · ${track.parsedVersionType.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryInk,
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                BadgeChip(track.parsedIdentityLayer.shortBadge, LuminousLavender)
                BadgeChip(track.parsedVersionType.label, TelemetryCyan)
                val confLabel = if (status == VersionMatchStatus.CONFIRMED) "Confirmed · 100%" else "${tier.label} · $pct%"
                BadgeChip(confLabel, confidenceColor)
                if (track.evolutionStage.isNotBlank()) {
                    BadgeChip(track.evolutionStage, SecondaryInk)
                }
            }

            if (track.detectionMethodSummary.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expandedSignals = !expandedSignals },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Detection Signals", style = MaterialTheme.typography.labelSmall, color = SecondaryInk)
                    Icon(
                        if (expandedSignals) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = "Toggle detection signals",
                        tint = SecondaryInk,
                        modifier = Modifier.size(16.dp),
                    )
                }
                AnimatedVisibility(visible = expandedSignals) {
                    Text(
                        text = track.detectionMethodSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryInk,
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (status != VersionMatchStatus.CONFIRMED) {
                    OutlinedButton(
                        onClick = onConfirm,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("confirm_version_${track.id}"),
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp), tint = EmeraldActive)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Confirm", color = EmeraldActive)
                    }
                }
                OutlinedButton(
                    onClick = onCompareInSoundLab,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("compare_version_${track.id}"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.CompareArrows, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (track.id == anchorTrack.id) "Sound Lab A/B" else "A/B vs Anchor")
                }
                TextButton(
                    onClick = onEditRole,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text("Edit Type")
                }
                TextButton(
                    onClick = onSplit,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.CallSplit, contentDescription = null, modifier = Modifier.size(15.dp), tint = SignalRed)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Not This Song", color = SignalRed)
                }
            }
        }
    }
}

@Composable
private fun BadgeChip(text: String, color: androidx.compose.ui.graphics.Color) {
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(8.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = SecondaryInk)
        Text(value, style = MaterialTheme.typography.bodySmall, color = PrimaryInk, fontWeight = FontWeight.Medium)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditVersionClassificationDialog(
    track: TrackMetadata,
    onDismiss: () -> Unit,
    onSave: (IdentityLayer, VersionType, FamilyRole, String) -> Unit,
) {
    var layer by remember { mutableStateOf(track.parsedIdentityLayer) }
    var versionType by remember { mutableStateOf(track.parsedVersionType) }
    var familyRole by remember { mutableStateOf(track.parsedFamilyRole) }
    var stage by remember { mutableStateOf(track.evolutionStage) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedConsole,
        title = { Text("Classify Version", color = PrimaryInk) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Identity Layer", style = MaterialTheme.typography.labelMedium, color = SecondaryInk)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        IdentityLayer.SAME_RECORDING,
                        IdentityLayer.SAME_SONG_DIFFERENT_RECORDING,
                        IdentityLayer.SIMILAR_SONG,
                    ).forEach { l ->
                        FilterChip(
                            selected = layer == l,
                            onClick = { layer = l },
                            label = { Text(l.shortBadge) },
                        )
                    }
                }
                Text("Song Family Bucket", style = MaterialTheme.typography.labelMedium, color = SecondaryInk)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FamilyRole.entries.forEach { role ->
                        FilterChip(
                            selected = familyRole == role,
                            onClick = { familyRole = role },
                            label = { Text(role.label) },
                        )
                    }
                }
                Text("Version Type", style = MaterialTheme.typography.labelMedium, color = SecondaryInk)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VersionType.entries.forEach { vt ->
                        FilterChip(
                            selected = versionType == vt,
                            onClick = { versionType = vt },
                            label = { Text(vt.label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = stage,
                    onValueChange = { stage = it },
                    label = { Text("Creative Evolution Stage") },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(layer, versionType, familyRole, stage) }) { Text("Confirm") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

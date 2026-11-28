package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.CollectionType
import com.example.data.model.MusicalUniverse
import com.example.data.model.PlaybackUiState
import com.example.data.model.PlaylistCollection
import com.example.data.model.TrackMetadata
import com.example.ui.theme.CanvasBlack
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.ConsoleCard
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ElevatedConsole
import com.example.ui.theme.LuminousLavender
import com.example.ui.theme.PrimaryInk
import com.example.ui.theme.RecordingAmber
import com.example.ui.theme.SecondaryInk
import com.example.ui.theme.SignalRed
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.VioletWash
import kotlin.math.roundToInt

@Composable
fun CollectionsScreen(
    activeUniverse: MusicalUniverse?,
    playlists: List<PlaylistCollection>,
    allTracks: List<TrackMetadata>,
    onCreatePlaylist: (String, String, CollectionType, Boolean, String?) -> Unit,
    onRenamePlaylist: (String, String, String) -> Unit,
    onAddTrackToPlaylist: (PlaylistCollection, String) -> Unit,
    onRemoveTrackFromPlaylist: (PlaylistCollection, String) -> Unit,
    onReorderPlaylistTracks: (String, List<String>) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onPlayTracks: (TrackMetadata, List<TrackMetadata>) -> Unit,
) {
    var filterMode by remember { mutableStateOf("ALL") } // ALL | PLAYLISTS | NESTED | CROSSOVER
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingPlaylist by remember { mutableStateOf<PlaylistCollection?>(null) }
    var managingTracksPlaylist by remember { mutableStateOf<PlaylistCollection?>(null) }

    val trackLookup = remember(allTracks) { allTracks.associateBy { it.id } }
    val filteredPlaylists = remember(playlists, activeUniverse, filterMode) {
        playlists.filter { pl ->
            when (filterMode) {
                "PLAYLISTS" -> pl.collectionType == CollectionType.PLAYLIST.name && !pl.crossover && pl.universeId == activeUniverse?.id
                "NESTED" -> pl.collectionType == CollectionType.COLLECTION.name && !pl.crossover && pl.universeId == activeUniverse?.id
                "CROSSOVER" -> pl.crossover
                else -> pl.crossover || pl.universeId == activeUniverse?.id
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBlack),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Playlists & Collections", style = MaterialTheme.typography.headlineMedium, color = PrimaryInk)
                    Text(
                        text = "Playlists, nested collections & manual Crossover Workspaces",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryInk,
                    )
                }
                Button(
                    onClick = { showCreateDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet, contentColor = PrimaryInk),
                    modifier = Modifier.testTag("collections_create_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Create")
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("ALL" to "All", "PLAYLISTS" to "Playlists", "NESTED" to "Nested Folders", "CROSSOVER" to "Crossovers").forEach { (code, label) ->
                    FilterChip(
                        selected = filterMode == code,
                        onClick = { filterMode = code },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VioletWash,
                            selectedLabelColor = LuminousLavender,
                        ),
                    )
                }
            }
        }

        if (filteredPlaylists.isEmpty()) {
            item {
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ConsoleBorder, RoundedCornerShape(14.dp)),
                ) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("No playlists or collections here yet", style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                        Text(
                            "Create a playlist in your current Universe, nest sub-collections, or open a deliberate Crossover Workspace.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryInk,
                        )
                    }
                }
            }
        } else {
            items(filteredPlaylists, key = { it.id }) { pl ->
                val resolvedTracks = pl.trackIds.mapNotNull { trackLookup[it] }
                val parentName = pl.parentCollectionId?.let { pid -> playlists.firstOrNull { it.id == pid }?.name }
                Surface(
                    color = ConsoleCard,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, if (pl.crossover) TelemetryCyan.copy(alpha = 0.5f) else ConsoleBorder, RoundedCornerShape(14.dp))
                        .testTag("collection_card_${pl.id}"),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = when {
                                        pl.crossover -> Icons.Rounded.MergeType
                                        pl.collectionType == CollectionType.COLLECTION.name -> Icons.Rounded.Folder
                                        else -> Icons.Rounded.QueueMusic
                                    },
                                    contentDescription = null,
                                    tint = if (pl.crossover) TelemetryCyan else LuminousLavender,
                                )
                                Column {
                                    Text(pl.name, style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                                    Text(
                                        buildString {
                                            append("${resolvedTracks.size} track(s)")
                                            if (pl.crossover) append(" · Crossover Workspace")
                                            if (parentName != null) append(" · Inside $parentName")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SecondaryInk,
                                    )
                                }
                            }
                            Row {
                                if (resolvedTracks.isNotEmpty()) {
                                    IconButton(
                                        onClick = { onPlayTracks(resolvedTracks.first(), resolvedTracks) },
                                        modifier = Modifier.size(44.dp),
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Play ${pl.name}", tint = ElectricViolet)
                                    }
                                }
                                IconButton(
                                    onClick = { editingPlaylist = pl },
                                    modifier = Modifier.size(44.dp),
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Rename ${pl.name}", tint = SecondaryInk)
                                }
                                IconButton(
                                    onClick = { onDeletePlaylist(pl.id) },
                                    modifier = Modifier.size(44.dp),
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete ${pl.name}", tint = SecondaryInk)
                                }
                            }
                        }

                        if (pl.description.isNotBlank()) {
                            Text(pl.description, style = MaterialTheme.typography.bodyMedium, color = SecondaryInk)
                        }

                        // Inline track sequence + reorder controls
                        resolvedTracks.forEachIndexed { idx, track ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(StudioSurface)
                                    .clickable { onPlayTracks(track, resolvedTracks) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("${idx + 1}.", style = MaterialTheme.typography.labelMedium, color = LuminousLavender, modifier = Modifier.width(24.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(track.title, style = MaterialTheme.typography.bodyMedium, color = PrimaryInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(track.artist, style = MaterialTheme.typography.labelSmall, color = SecondaryInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(
                                    onClick = {
                                        if (idx > 0) {
                                            val next = pl.trackIds.toMutableList()
                                            val moved = next.removeAt(idx)
                                            next.add(idx - 1, moved)
                                            onReorderPlaylistTracks(pl.id, next)
                                        }
                                    },
                                    enabled = idx > 0,
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = if (idx > 0) PrimaryInk else ConsoleBorder, modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = {
                                        if (idx < resolvedTracks.lastIndex) {
                                            val next = pl.trackIds.toMutableList()
                                            val moved = next.removeAt(idx)
                                            next.add(idx + 1, moved)
                                            onReorderPlaylistTracks(pl.id, next)
                                        }
                                    },
                                    enabled = idx < resolvedTracks.lastIndex,
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = if (idx < resolvedTracks.lastIndex) PrimaryInk else ConsoleBorder, modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = { onRemoveTrackFromPlaylist(pl, track.id) },
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = SecondaryInk, modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = { managingTracksPlaylist = pl },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (pl.crossover) "Pull Reference Track Into Crossover" else "Add Tracks")
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var type by remember { mutableStateOf(CollectionType.PLAYLIST) }
        var crossover by remember { mutableStateOf(false) }
        var parentId by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = ElevatedConsole,
            title = { Text("Create Playlist / Collection", color = PrimaryInk) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = type == CollectionType.PLAYLIST, onClick = { type = CollectionType.PLAYLIST }, label = { Text("Playlist") })
                        FilterChip(selected = type == CollectionType.COLLECTION, onClick = { type = CollectionType.COLLECTION }, label = { Text("Nested Collection") })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Deliberate Crossover Workspace", style = MaterialTheme.typography.bodyMedium, color = PrimaryInk)
                        Switch(checked = crossover, onCheckedChange = { crossover = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onCreatePlaylist(name, desc, type, crossover, parentId)
                        showCreateDialog = false
                    }
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") } },
        )
    }

    editingPlaylist?.let { pl ->
        var newName by remember(pl.id) { mutableStateOf(pl.name) }
        var newDesc by remember(pl.id) { mutableStateOf(pl.description) }
        AlertDialog(
            onDismissRequest = { editingPlaylist = null },
            containerColor = ElevatedConsole,
            title = { Text("Rename Playlist", color = PrimaryInk) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Playlist Name") }, singleLine = true)
                    OutlinedTextField(value = newDesc, onValueChange = { newDesc = it }, label = { Text("Description") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (newName.isNotBlank()) {
                        onRenamePlaylist(pl.id, newName, newDesc)
                        editingPlaylist = null
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingPlaylist = null }) { Text("Cancel") } },
        )
    }

    managingTracksPlaylist?.let { pl ->
        val candidates = remember(pl, allTracks) {
            if (pl.crossover) {
                allTracks.filter { it.id !in pl.trackIds }
            } else {
                allTracks.filter { it.universeId == pl.universeId && it.id !in pl.trackIds }
            }
        }
        AlertDialog(
            onDismissRequest = { managingTracksPlaylist = null },
            containerColor = ElevatedConsole,
            title = { Text("Add Track to \"${pl.name}\"", color = PrimaryInk) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (candidates.isEmpty()) {
                        Text("No more eligible tracks available.", color = SecondaryInk)
                    } else {
                        candidates.forEach { t ->
                            Surface(
                                color = ConsoleCard,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onAddTrackToPlaylist(pl, t.id)
                                        managingTracksPlaylist = null
                                    },
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(t.title, color = PrimaryInk, style = MaterialTheme.typography.titleMedium)
                                    Text(t.artist, color = SecondaryInk, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { managingTracksPlaylist = null }) { Text("Close") } },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    userDisplayName: String,
    userEmail: String,
    playback: PlaybackUiState,
    onOpenEqualizer: () -> Unit,
    onSetCrossfadeSeconds: (Int) -> Unit,
    onSetGaplessEnabled: (Boolean) -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit,
    onScanLocalAudio: () -> Unit,
    onImportAudioUris: (List<Uri>) -> Unit,
    onBuildBackupJson: () -> String,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    var backupPreviewJson by remember { mutableStateOf<String?>(null) }

    val safImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) onImportAudioUris(uris)
    }
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) onScanLocalAudio()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBlack),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text("Profile & Settings", style = MaterialTheme.typography.headlineMedium, color = PrimaryInk)
            Text(
                "Account security, audio DSP engine, local library permissions & workspace backup",
                style = MaterialTheme.typography.bodyMedium,
                color = SecondaryInk,
            )
        }

        // User Profile Card
        item {
            Surface(
                color = ConsoleCard,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ConsoleBorder, RoundedCornerShape(16.dp)),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(VioletWash),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = "Profile avatar", tint = LuminousLavender)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(userDisplayName.ifBlank { "Creator Account" }, style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                        Text(userEmail.ifBlank { "Signed in via Google Credential Manager" }, style = MaterialTheme.typography.bodyMedium, color = SecondaryInk)
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("settings_sign_out_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Sign Out")
                    }
                }
            }
        }

        // Audio Engine & Preferences
        item {
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ConsoleBorder, RoundedCornerShape(16.dp)),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Audio Engine & Preferences", style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                        OutlinedButton(
                            onClick = onOpenEqualizer,
                            modifier = Modifier.testTag("settings_open_eq_button"),
                        ) {
                            Icon(Icons.Rounded.Equalizer, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("5-Band EQ (${playback.activeEqPreset})")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Gapless Playback", style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                            Text("Minimize transition silence across sequenced tracks", style = MaterialTheme.typography.bodyMedium, color = SecondaryInk)
                        }
                        Switch(checked = playback.gaplessEnabled, onCheckedChange = onSetGaplessEnabled)
                    }

                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Crossfade Duration", style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                            Text("${playback.crossfadeSeconds}s", style = MaterialTheme.typography.titleMedium, color = TelemetryCyan)
                        }
                        Slider(
                            value = playback.crossfadeSeconds.toFloat(),
                            onValueChange = { onSetCrossfadeSeconds(it.roundToInt()) },
                            valueRange = 0f..12f,
                            steps = 11,
                            colors = SliderDefaults.colors(thumbColor = ElectricViolet, activeTrackColor = ElectricViolet),
                        )
                    }

                    Text("Playback Speed", style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0.75f, 0.9f, 1.0f, 1.15f, 1.25f, 1.5f).forEach { spd ->
                            FilterChip(
                                selected = playback.playbackSpeed == spd,
                                onClick = { onSetPlaybackSpeed(spd) },
                                label = { Text("${spd}x") },
                            )
                        }
                    }
                }
            }
        }

        // Local Audio & Backup
        item {
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ConsoleBorder, RoundedCornerShape(16.dp)),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Local Library & Backup", style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val perm = if (Build.VERSION.SDK_INT >= 33) {
                                    Manifest.permission.READ_MEDIA_AUDIO
                                } else {
                                    Manifest.permission.READ_EXTERNAL_STORAGE
                                }
                                if (ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED) {
                                    onScanLocalAudio()
                                } else {
                                    audioPermissionLauncher.launch(perm)
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Scan Device")
                        }
                        OutlinedButton(
                            onClick = { safImportLauncher.launch(arrayOf("audio/*")) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Import Files")
                        }
                    }
                    OutlinedButton(
                        onClick = { backupPreviewJson = onBuildBackupJson() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_export_backup_button"),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export Studio JSON Backup")
                    }
                }
            }
        }

        // Privacy & Commercial Architecture Card
        item {
            Surface(
                color = ElevatedConsole,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ConsoleBorder, RoundedCornerShape(16.dp)),
            ) {
                Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = RecordingAmber)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Privacy & Creator Ownership", style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                        Text(
                            "Local audio files and recorded .m4a demos stay on your device. Creative workspaces, albums, immutable lyric revisions, and Sound Lab notes are strictly isolated under your authenticated Google account.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryInk,
                        )
                    }
                }
            }
        }
    }

    backupPreviewJson?.let { json ->
        AlertDialog(
            onDismissRequest = { backupPreviewJson = null },
            containerColor = ElevatedConsole,
            title = { Text("Studio JSON Backup Snapshot", color = PrimaryInk) },
            text = {
                Text(
                    text = json,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryInk,
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
            },
            confirmButton = { TextButton(onClick = { backupPreviewJson = null }) { Text("Done") } },
        )
    }
}

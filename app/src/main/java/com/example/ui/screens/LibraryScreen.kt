package com.example.ui.screens

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AnalysisProgress
import com.example.data.model.CollectionType
import com.example.data.model.EnergyLevel
import com.example.data.model.FamilyRole
import com.example.data.model.IdentityLayer
import com.example.data.model.IntraverseSeedData
import com.example.data.model.MetricSource
import com.example.data.model.MusicalUniverse
import com.example.data.model.PlaylistCollection
import com.example.data.model.SongIdentity
import com.example.data.model.TrackMetadata
import com.example.data.model.VersionMatchStatus
import com.example.data.model.VersionScanProgress
import com.example.data.model.VersionType
import com.example.ui.components.SongDetailAndVersionsSheet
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
import com.example.ui.theme.SignalRed
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.VioletWash

private enum class LibraryTab(val label: String) {
    SONGS("Songs"),
    ARTISTS("Artists"),
    ALBUMS("Albums"),
    GENRES("Genres"),
    PLAYLISTS("Playlists"),
    FAVORITES("Favorites"),
    RECENT("Recent"),
    FOLDERS("Folders"),
}

private enum class TrackSortOption(val label: String) {
    TITLE("Title"),
    BPM("BPM"),
    ENERGY("Sonic Energy"),
    RECENT("Recently Played"),
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    tracks: List<TrackMetadata>,
    songIdentities: List<SongIdentity>,
    playlists: List<PlaylistCollection>,
    universes: List<MusicalUniverse>,
    activeUniverseId: String,
    analysisProgress: AnalysisProgress,
    versionScanProgress: VersionScanProgress,
    onScanDeviceAudio: () -> Unit,
    onImportAudioUris: (List<Uri>) -> Unit,
    onAnalyzeSingleTrack: (TrackMetadata) -> Unit,
    onAnalyzeBatch: (List<TrackMetadata>) -> Unit,
    onRunSmartVersionDetection: () -> Unit,
    onConfirmTrackVersion: (TrackMetadata, IdentityLayer, VersionType, FamilyRole, String) -> Unit,
    onSplitTrackToOwnIdentity: (TrackMetadata) -> Unit,
    onAddEvolutionStage: (SongIdentity, String, String, String) -> Unit,
    onLinkRelatedLayer3Song: (SongIdentity, TrackMetadata, String, Int, String) -> Unit,
    onCompareVersionsInSoundLab: (TrackMetadata, TrackMetadata) -> Unit,
    onPlayTrack: (TrackMetadata, List<TrackMetadata>) -> Unit,
    onAddToQueue: (TrackMetadata) -> Unit,
    onToggleFavorite: (TrackMetadata) -> Unit,
    onUpdateTrackMetadata: (
        trackId: String,
        title: String,
        artist: String,
        album: String,
        genre: String,
        universeId: String,
        bpmManual: Double?,
        keyManual: String?,
        guitarTuning: String,
        timeSignature: String,
        tags: List<String>,
        lyrics: String,
        notes: String,
    ) -> Unit,
    onCreatePlaylist: (String, String, CollectionType, Boolean, String?, List<String>) -> Unit,
    onAddTrackToPlaylist: (PlaylistCollection, String) -> Unit,
) {
    var selectedTab by remember { mutableStateOf(LibraryTab.SONGS) }
    var searchQuery by remember { mutableStateOf("") }
    var showTechFilters by remember { mutableStateOf(false) }
    var sortOption by remember { mutableStateOf(TrackSortOption.TITLE) }
    var energyFilter by remember { mutableStateOf<EnergyLevel?>(null) }
    var keyFilter by remember { mutableStateOf("") }
    var bpmRange by remember { mutableStateOf(60f..200f) }
    var editingTrack by remember { mutableStateOf<TrackMetadata?>(null) }
    var songPageTrack by remember { mutableStateOf<TrackMetadata?>(null) }
    var playlistPickerTrack by remember { mutableStateOf<TrackMetadata?>(null) }
    var showNewPlaylistDialog by remember { mutableStateOf(false) }

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) onScanDeviceAudio()
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) onImportAudioUris(uris)
    }

    val filteredTracks = remember(tracks, searchQuery, sortOption, energyFilter, keyFilter, bpmRange, selectedTab) {
        var list = tracks.filter { t ->
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                t.title.contains(q, ignoreCase = true) ||
                t.artist.contains(q, ignoreCase = true) ||
                t.album.contains(q, ignoreCase = true) ||
                t.musicalKey.contains(q, ignoreCase = true) ||
                t.characteristicTags.any { it.contains(q, ignoreCase = true) }

            val matchesEnergy = energyFilter == null || t.parsedEnergyLevel == energyFilter
            val matchesKey = keyFilter.isBlank() || t.musicalKey.contains(keyFilter, ignoreCase = true)
            val matchesBpm = if (bpmRange.start <= 61f && bpmRange.endInclusive >= 199f) true
            else (t.bpm in bpmRange.start.toDouble()..bpmRange.endInclusive.toDouble())
            val matchesTab = when (selectedTab) {
                LibraryTab.FAVORITES -> t.favorite
                LibraryTab.RECENT -> t.lastPlayedAtMs > 0L || t.bundledAsset
                else -> true
            }
            matchesQuery && matchesEnergy && matchesKey && matchesBpm && matchesTab
        }
        list = when (sortOption) {
            TrackSortOption.TITLE -> list.sortedBy { it.title.lowercase() }
            TrackSortOption.BPM -> list.sortedByDescending { it.bpm }
            TrackSortOption.ENERGY -> list.sortedByDescending { it.energyScore }
            TrackSortOption.RECENT -> list.sortedByDescending { it.lastPlayedAtMs }
        }
        list
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBlack),
    ) {
        // Header + Local Import Actions
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("My Library", style = MaterialTheme.typography.headlineLarge, color = PrimaryInk)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onRunSmartVersionDetection,
                        enabled = !versionScanProgress.isScanning,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("scan_versions_button"),
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp), tint = TelemetryCyan)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Versions", color = TelemetryCyan)
                    }
                    OutlinedButton(
                        onClick = { permissionLauncher.launch(audioPermission) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("scan_device_audio_button"),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Scan")
                    }
                    Button(
                        onClick = { filePickerLauncher.launch(arrayOf("audio/*")) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                        modifier = Modifier.testTag("import_audio_files_button"),
                    ) {
                        Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Import")
                    }
                }
            }

            if (versionScanProgress.isScanning) {
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = {
                        if (versionScanProgress.totalSteps > 0) {
                            versionScanProgress.completedSteps.toFloat() / versionScanProgress.totalSteps
                        } else 0.5f
                    },
                    color = TelemetryCyan,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = versionScanProgress.statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = TelemetryCyan,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Search + Technical Filter Toggle
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search songs, artists, tags, keys...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("library_search_input"),
                )
                IconButton(
                    onClick = { showTechFilters = !showTechFilters },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (showTechFilters) VioletWash else ElevatedConsole)
                        .border(1.dp, ConsoleBorder, RoundedCornerShape(12.dp))
                        .testTag("toggle_tech_filters_button"),
                ) {
                    Icon(
                        Icons.Rounded.FilterList,
                        contentDescription = "Technical characteristic filters",
                        tint = if (showTechFilters) LuminousLavender else SecondaryInk,
                    )
                }
            }

            // Expandable Technical Characteristics & Audio Analysis Engine Panel
            AnimatedVisibility(visible = showTechFilters) {
                Surface(
                    color = ElevatedConsole,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .border(1.dp, ConsoleBorder, RoundedCornerShape(14.dp)),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Audio Analysis & Technical Filters", style = MaterialTheme.typography.titleMedium, color = LuminousLavender)
                            TextButton(
                                onClick = { onAnalyzeBatch(tracks) },
                                enabled = !analysisProgress.isAnalyzing,
                                modifier = Modifier.testTag("analyze_all_tracks_button"),
                            ) {
                                Icon(Icons.Rounded.Analytics, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Analyze All")
                            }
                        }

                        if (analysisProgress.isAnalyzing) {
                            LinearProgressIndicator(
                                progress = {
                                    if (analysisProgress.totalCount > 0) {
                                        analysisProgress.completedCount.toFloat() / analysisProgress.totalCount
                                    } else 0.5f
                                },
                                color = TelemetryCyan,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text(
                                "${analysisProgress.lastStatus} (${analysisProgress.currentTrackTitle})",
                                style = MaterialTheme.typography.labelSmall,
                                color = TelemetryCyan,
                            )
                        }

                        Text("Sort By", style = MaterialTheme.typography.labelMedium, color = SecondaryInk)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TrackSortOption.entries.forEach { opt ->
                                FilterChip(
                                    selected = sortOption == opt,
                                    onClick = { sortOption = opt },
                                    label = { Text(opt.label) },
                                )
                            }
                        }

                        Text("Sonic Energy", style = MaterialTheme.typography.labelMedium, color = SecondaryInk)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = energyFilter == null,
                                onClick = { energyFilter = null },
                                label = { Text("All") },
                            )
                            listOf(EnergyLevel.LOW, EnergyLevel.MID, EnergyLevel.HIGH).forEach { lvl ->
                                FilterChip(
                                    selected = energyFilter == lvl,
                                    onClick = { energyFilter = if (energyFilter == lvl) null else lvl },
                                    label = { Text(lvl.label) },
                                )
                            }
                        }

                        Text(
                            "BPM Range: ${bpmRange.start.toInt()} – ${bpmRange.endInclusive.toInt()} BPM",
                            style = MaterialTheme.typography.labelMedium,
                            color = SecondaryInk,
                        )
                        RangeSlider(
                            value = bpmRange,
                            onValueChange = { bpmRange = it },
                            valueRange = 60f..200f,
                        )

                        OutlinedTextField(
                            value = keyFilter,
                            onValueChange = { keyFilter = it },
                            label = { Text("Filter by Musical Key (e.g. C Minor, G Major)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Library Section Sub-Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LibraryTab.entries.forEach { tab ->
                    FilterChip(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        label = { Text(tab.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VioletWash,
                            selectedLabelColor = LuminousLavender,
                        ),
                    )
                }
            }
        }

        // Tab Content
        when (selectedTab) {
            LibraryTab.ARTISTS -> {
                val grouped = filteredTracks.groupBy { it.artist }.toList().sortedBy { it.first }
                LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 140.dp)) {
                    items(grouped) { (artist, artistTracks) ->
                        GroupRowCard(
                            title = artist,
                            subtitle = "${artistTracks.size} track(s)",
                            onClick = { onPlayTrack(artistTracks.first(), artistTracks) },
                        )
                    }
                }
            }
            LibraryTab.ALBUMS -> {
                val grouped = filteredTracks.groupBy { it.album }.toList().sortedBy { it.first }
                LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 140.dp)) {
                    items(grouped) { (album, albumTracks) ->
                        GroupRowCard(
                            title = album,
                            subtitle = "${albumTracks.size} track(s) · ${albumTracks.firstOrNull()?.artist ?: ""}",
                            onClick = { onPlayTrack(albumTracks.first(), albumTracks) },
                        )
                    }
                }
            }
            LibraryTab.GENRES -> {
                val grouped = filteredTracks.groupBy { it.genre.ifBlank { "Uncategorized" } }.toList()
                LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 140.dp)) {
                    items(grouped) { (genre, gTracks) ->
                        GroupRowCard(
                            title = genre,
                            subtitle = "${gTracks.size} track(s)",
                            onClick = { onPlayTrack(gTracks.first(), gTracks) },
                        )
                    }
                }
            }
            LibraryTab.FOLDERS -> {
                val grouped = filteredTracks.groupBy { it.folderPath.ifBlank { "Device Audio" } }.toList()
                LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 140.dp)) {
                    items(grouped) { (folder, fTracks) ->
                        GroupRowCard(
                            title = folder.substringAfterLast('/').ifBlank { folder },
                            subtitle = "$folder · ${fTracks.size} file(s)",
                            onClick = { onPlayTrack(fTracks.first(), fTracks) },
                            icon = Icons.Rounded.Folder,
                        )
                    }
                }
            }
            LibraryTab.PLAYLISTS -> {
                LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 140.dp)) {
                    item {
                        Button(
                            onClick = { showNewPlaylistDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Create Universe Playlist")
                        }
                    }
                    items(playlists, key = { it.id }) { pl ->
                        val plTracks = tracks.filter { pl.trackIds.contains(it.id) }
                        GroupRowCard(
                            title = pl.name,
                            subtitle = "${plTracks.size} track(s)" + if (pl.crossover) " · Crossover" else "",
                            onClick = {
                                if (plTracks.isNotEmpty()) onPlayTrack(plTracks.first(), plTracks)
                            },
                        )
                    }
                }
            }
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 140.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(filteredTracks, key = { it.id }) { track ->
                        val familyCount = remember(track.songIdentityId, tracks) {
                            if (track.songIdentityId.isBlank()) 1
                            else tracks.count { it.songIdentityId == track.songIdentityId }.coerceAtLeast(1)
                        }
                        TrackListRow(
                            track = track,
                            familyVersionCount = familyCount,
                            onPlay = { onPlayTrack(track, filteredTracks) },
                            onOpenSongPage = { songPageTrack = track },
                            onToggleFavorite = { onToggleFavorite(track) },
                            onAnalyze = { onAnalyzeSingleTrack(track) },
                            onEditMetadata = { editingTrack = track },
                            onAddToPlaylist = { playlistPickerTrack = track },
                            onAddToQueue = { onAddToQueue(track) },
                        )
                    }
                }
            }
        }
    }

    songPageTrack?.let { selected ->
        val latestTrack = tracks.firstOrNull { it.id == selected.id } ?: selected
        val identity = songIdentities.firstOrNull { it.id == latestTrack.songIdentityId }
        val activeUniverse = universes.firstOrNull { it.id == activeUniverseId }
        SongDetailAndVersionsSheet(
            track = latestTrack,
            universe = activeUniverse,
            songIdentity = identity,
            allUniverseTracks = tracks,
            versionScanProgress = versionScanProgress,
            onDismiss = { songPageTrack = null },
            onPlayTrack = onPlayTrack,
            onScanVersions = onRunSmartVersionDetection,
            onConfirmVersion = onConfirmTrackVersion,
            onSplitTrack = onSplitTrackToOwnIdentity,
            onAddEvolutionStage = onAddEvolutionStage,
            onLinkRelatedLayer3Song = onLinkRelatedLayer3Song,
            onCompareInSoundLab = { a, b ->
                songPageTrack = null
                onCompareVersionsInSoundLab(a, b)
            },
            onOpenMetadataEditor = { t ->
                songPageTrack = null
                editingTrack = t
            },
        )
    }

    editingTrack?.let { track ->
        TrackMetadataEditorSheet(
            track = track,
            universes = universes,
            onDismiss = { editingTrack = null },
            onSave = { title, artist, album, genre, univId, bpm, key, tuning, sig, tags, lyrics, notes ->
                onUpdateTrackMetadata(track.id, title, artist, album, genre, univId, bpm, key, tuning, sig, tags, lyrics, notes)
                editingTrack = null
            },
        )
    }

    playlistPickerTrack?.let { track ->
        AlertDialog(
            onDismissRequest = { playlistPickerTrack = null },
            containerColor = ElevatedConsole,
            title = { Text("Add \"${track.title}\" to Playlist", color = PrimaryInk) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (playlists.isEmpty()) {
                        Text("No playlists in this universe yet.", color = SecondaryInk)
                    } else {
                        playlists.forEach { pl ->
                            OutlinedButton(
                                onClick = {
                                    onAddTrackToPlaylist(pl, track.id)
                                    playlistPickerTrack = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(pl.name)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    playlistPickerTrack = null
                    showNewPlaylistDialog = true
                }) { Text("New Playlist") }
            },
            dismissButton = {
                TextButton(onClick = { playlistPickerTrack = null }) { Text("Cancel") }
            },
        )
    }

    if (showNewPlaylistDialog) {
        var plName by remember { mutableStateOf("") }
        var plDesc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewPlaylistDialog = false },
            containerColor = ElevatedConsole,
            title = { Text("New Playlist", color = PrimaryInk) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = plName, onValueChange = { plName = it }, label = { Text("Playlist Name") }, singleLine = true)
                    OutlinedTextField(value = plDesc, onValueChange = { plDesc = it }, label = { Text("Description") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (plName.isNotBlank()) {
                        onCreatePlaylist(plName, plDesc, CollectionType.PLAYLIST, false, null, emptyList())
                        showNewPlaylistDialog = false
                    }
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showNewPlaylistDialog = false }) { Text("Cancel") } },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrackListRow(
    track: TrackMetadata,
    familyVersionCount: Int,
    onPlay: () -> Unit,
    onOpenSongPage: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAnalyze: () -> Unit,
    onEditMetadata: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onAddToQueue: () -> Unit,
) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ConsoleBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onPlay),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(VioletWash),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Play ${track.title}", tint = LuminousLavender)
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.title, style = MaterialTheme.typography.titleMedium, color = PrimaryInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${track.artist} · ${formatMillis(track.durationMs)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onToggleFavorite, modifier = Modifier.size(48.dp)) {
                    Icon(
                        if (track.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (track.favorite) SignalRed else SecondaryInk,
                    )
                }
                IconButton(
                    onClick = onOpenSongPage,
                    modifier = Modifier.size(48.dp).testTag("open_song_page_${track.id}"),
                ) {
                    Icon(Icons.Rounded.Hub, contentDescription = "Versions & Song Family", tint = TelemetryCyan)
                }
                IconButton(onClick = onEditMetadata, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit metadata", tint = SecondaryInk)
                }
            }

            // Auto-hide empty technical fields: show telemetry pills + Song Family Versions pill
            val hasDetectedTelemetry = track.bpm > 0.0 || track.musicalKey.isNotBlank() || track.parsedEnergyLevel != EnergyLevel.UNANALYZED
            FlowRow(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val needsReview = track.parsedVersionMatchStatus == VersionMatchStatus.SUGGESTED ||
                    track.parsedVersionMatchStatus == VersionMatchStatus.MANUAL_REVIEW
                Surface(
                    color = if (familyVersionCount > 1) VioletWash else ElevatedConsole,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .clickable(onClick = onOpenSongPage)
                        .testTag("track_versions_chip_${track.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.Hub,
                            contentDescription = null,
                            tint = if (needsReview) RecordingAmber else LuminousLavender,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = when {
                                familyVersionCount > 1 && needsReview -> "Versions ($familyVersionCount) · Review"
                                familyVersionCount > 1 -> "Versions ($familyVersionCount) · ${track.parsedVersionType.label}"
                                else -> "Song Page"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (needsReview) RecordingAmber else LuminousLavender,
                        )
                    }
                }
                if (track.bpm > 0.0) {
                    TelemetryChip("${track.bpm.toInt()} BPM", track.parsedBpmSource == MetricSource.DETECTED)
                }
                if (track.musicalKey.isNotBlank()) {
                    TelemetryChip(track.musicalKey, track.parsedKeySource == MetricSource.DETECTED)
                }
                if (track.parsedEnergyLevel != EnergyLevel.UNANALYZED) {
                    TelemetryChip(track.parsedEnergyLevel.label, track.parsedEnergySource == MetricSource.DETECTED)
                }
                if (track.guitarTuning.isNotBlank()) {
                    TelemetryChip(track.guitarTuning, isDetected = false)
                }
                if (!hasDetectedTelemetry && track.localUri.isNotBlank()) {
                    Surface(
                        color = ElevatedConsole,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.clickable(onClick = onAnalyze),
                    ) {
                        Text(
                            text = "Analyze Audio",
                            style = MaterialTheme.typography.labelSmall,
                            color = RecordingAmber,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
                Surface(
                    color = ElevatedConsole,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.clickable(onClick = onAddToPlaylist),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null, tint = SecondaryInk, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Playlist", style = MaterialTheme.typography.labelSmall, color = SecondaryInk)
                    }
                }
                Surface(
                    color = ElevatedConsole,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.clickable(onClick = onAddToQueue),
                ) {
                    Text("+ Queue", style = MaterialTheme.typography.labelSmall, color = SecondaryInk, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }
        }
    }
}

@Composable
private fun TelemetryChip(text: String, isDetected: Boolean) {
    Surface(
        color = if (isDetected) TelemetryCyan.copy(alpha = 0.14f) else ElevatedConsole,
        shape = RoundedCornerShape(8.dp),
    ) {
        Text(
            text = if (isDetected) "$text · Auto" else text,
            style = MaterialTheme.typography.labelSmall,
            color = if (isDetected) TelemetryCyan else LuminousLavender,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun GroupRowCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Rounded.MusicNote,
) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .border(1.dp, ConsoleBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = LuminousLavender)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = PrimaryInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = SecondaryInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = ElectricViolet)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TrackMetadataEditorSheet(
    track: TrackMetadata,
    universes: List<MusicalUniverse>,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        artist: String,
        album: String,
        genre: String,
        universeId: String,
        bpmManual: Double?,
        keyManual: String?,
        guitarTuning: String,
        timeSignature: String,
        tags: List<String>,
        lyrics: String,
        notes: String,
    ) -> Unit,
) {
    var title by remember { mutableStateOf(track.title) }
    var artist by remember { mutableStateOf(track.artist) }
    var album by remember { mutableStateOf(track.album) }
    var genre by remember { mutableStateOf(track.genre) }
    var universeId by remember { mutableStateOf(track.universeId) }
    var bpmText by remember { mutableStateOf(if (track.bpm > 0) track.bpm.toInt().toString() else "") }
    var keyText by remember { mutableStateOf(track.musicalKey) }
    var tuning by remember { mutableStateOf(track.guitarTuning) }
    var timeSig by remember { mutableStateOf(track.timeSignature) }
    var selectedTags by remember { mutableStateOf(track.characteristicTags) }
    var lyrics by remember { mutableStateOf(track.lyrics) }
    var notes by remember { mutableStateOf(track.notes) }

    // Auto-hide empty advanced metadata fields unless user already populated them or expands
    var expandAdvanced by remember {
        mutableStateOf(
            track.guitarTuning.isNotBlank() ||
                track.timeSignature.isNotBlank() ||
                track.lyrics.isNotBlank() ||
                track.notes.isNotBlank() ||
                track.characteristicTags.isNotEmpty()
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = StudioSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Edit Track Metadata", style = MaterialTheme.typography.headlineMedium, color = PrimaryInk)

            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = artist, onValueChange = { artist = it }, label = { Text("Artist") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = album, onValueChange = { album = it }, label = { Text("Album") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            Text("Assign Musical Universe", style = MaterialTheme.typography.labelMedium, color = SecondaryInk)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                universes.forEach { u ->
                    FilterChip(
                        selected = universeId == u.id,
                        onClick = { universeId = u.id },
                        label = { Text(u.name) },
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ElevatedConsole)
                    .clickable { expandAdvanced = !expandAdvanced }
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Technical & Studio Fields", style = MaterialTheme.typography.titleMedium, color = LuminousLavender)
                Icon(
                    if (expandAdvanced) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = "Toggle technical fields",
                    tint = LuminousLavender,
                )
            }

            AnimatedVisibility(visible = expandAdvanced) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = genre, onValueChange = { genre = it }, label = { Text("Genre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = bpmText, onValueChange = { bpmText = it }, label = { Text("Manual BPM") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = keyText, onValueChange = { keyText = it }, label = { Text("Musical Key") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = tuning, onValueChange = { tuning = it }, label = { Text("Guitar Tuning") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = timeSig, onValueChange = { timeSig = it }, label = { Text("Time Signature") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Text("Musical Characteristics", style = MaterialTheme.typography.labelMedium, color = SecondaryInk)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        IntraverseSeedData.CHARACTERISTIC_TAGS.take(12).forEach { tag ->
                            val has = selectedTags.contains(tag)
                            FilterChip(
                                selected = has,
                                onClick = {
                                    selectedTags = if (has) selectedTags - tag else (selectedTags + tag).take(25)
                                },
                                label = { Text(tag) },
                            )
                        }
                    }
                    OutlinedTextField(value = lyrics, onValueChange = { lyrics = it }, label = { Text("Lyrics") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Study Notes") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        val manualBpm = bpmText.toDoubleOrNull()?.takeIf { it != track.bpm }
                        val manualKey = keyText.takeIf { it != track.musicalKey && it.isNotBlank() }
                        onSave(title, artist, album, genre, universeId, manualBpm, manualKey, tuning, timeSig, selectedTags, lyrics, notes)
                    },
                ) { Text("Save") }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

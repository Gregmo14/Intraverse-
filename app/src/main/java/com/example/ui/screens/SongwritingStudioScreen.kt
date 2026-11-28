package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AlbumFormat
import com.example.data.model.AlbumStatus
import com.example.data.model.AlbumVersion
import com.example.data.model.AlbumWorkspace
import com.example.data.model.DemoTake
import com.example.data.model.IntraverseSeedData
import com.example.data.model.LyricRevision
import com.example.data.model.MusicalUniverse
import com.example.data.model.ReleaseType
import com.example.data.model.SongStatus
import com.example.data.model.SongwritingProject
import com.example.data.model.TrackMetadata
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

private enum class StudioRootMode(val label: String) {
    ALBUMS("Albums & EPs"),
    SONGS("Standalone Songs"),
}

private enum class SongDetailTab(val label: String) {
    LYRICS("Lyrics & Revisions"),
    ARRANGEMENT("Arrangement"),
    VOCAL_MIX("Vocal & Mix"),
    DEMOS("Demos"),
    REFERENCES("References"),
    EVALUATION("Self-Evaluation"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SongwritingStudioScreen(
    activeUniverse: MusicalUniverse?,
    allUniverses: List<MusicalUniverse>,
    universeAlbums: List<AlbumWorkspace>,
    selectedAlbumId: String?,
    selectedAlbumVersions: List<AlbumVersion>,
    universeProjects: List<SongwritingProject>,
    selectedProjectId: String?,
    revisions: List<LyricRevision>,
    demos: List<DemoTake>,
    allTracks: List<TrackMetadata>,
    onSelectAlbum: (String?) -> Unit,
    onCreateAlbum: (String, String, AlbumFormat, AlbumStatus, String, String, Long, List<String>) -> Unit,
    onUpdateAlbumFields: (String, Map<String, Any>) -> Unit,
    onReorderAlbumTracks: (String, List<String>) -> Unit,
    onAssignSongToAlbum: (SongwritingProject, String?) -> Unit,
    onToggleSongTheme: (AlbumWorkspace, String, String) -> Unit,
    onSaveAlbumVersionSnapshot: (String, List<AlbumVersion>, String, List<String>, String) -> Unit,
    onRestoreAlbumSequenceSnapshot: (String, AlbumVersion) -> Unit,
    onSelectProject: (String?) -> Unit,
    onCreateProject: (String, ReleaseType, String, String, Long, String, String?, SongStatus) -> Unit,
    onUpdateProjectFields: (String, Map<String, Any>) -> Unit,
    onSaveRevision: (String, String, String, String) -> Unit,
    onEnterFocusMode: (SongwritingProject) -> Unit,
    onPlayDemoFile: (String, String) -> Unit,
    onPlayTrack: (TrackMetadata, List<TrackMetadata>) -> Unit,
) {
    var rootMode by remember { mutableStateOf(StudioRootMode.ALBUMS) }
    var showRulesDialog by remember { mutableStateOf(false) }
    var showCreateSongDialog by remember { mutableStateOf(false) }
    var releaseFilter by remember { mutableStateOf<ReleaseType?>(null) }
    var catalogueFilter by remember { mutableStateOf("ALL") }

    val selectedProject = universeProjects.firstOrNull { it.id == selectedProjectId }
    val selectedAlbum = universeAlbums.firstOrNull { it.id == selectedAlbumId }

    // Layer 3: Song Project Detail Workspace
    if (selectedProject != null) {
        BackHandler { onSelectProject(null) }
        SongProjectWorkspaceView(
            project = selectedProject,
            universeAlbums = universeAlbums,
            allUniverses = allUniverses,
            revisions = revisions,
            demos = demos,
            allTracks = allTracks,
            onBack = { onSelectProject(null) },
            onEnterFocusMode = { onEnterFocusMode(selectedProject) },
            onUpdateProjectFields = onUpdateProjectFields,
            onAssignSongToAlbum = onAssignSongToAlbum,
            onSaveRevision = onSaveRevision,
            onPlayDemoFile = onPlayDemoFile,
            onPlayTrack = onPlayTrack,
        )
        return
    }

    // Layer 2: Album Dashboard View
    if (selectedAlbum != null) {
        BackHandler { onSelectAlbum(null) }
        AlbumDashboardView(
            album = selectedAlbum,
            allUniverseProjects = universeProjects,
            universeTracks = allTracks.filter { it.universeId == selectedAlbum.universeId },
            versions = selectedAlbumVersions,
            onBack = { onSelectAlbum(null) },
            onUpdateAlbumFields = onUpdateAlbumFields,
            onReorderAlbumTracks = onReorderAlbumTracks,
            onOpenSongProject = { song -> onSelectProject(song.id) },
            onUpdateSongStatus = { song, status ->
                onUpdateProjectFields(song.id, mapOf("songStatus" to status.name))
            },
            onAssignSongToAlbum = onAssignSongToAlbum,
            onCreateSongInAlbum = { group, rel, title, concept, bpm, key, aid ->
                onCreateProject(group, rel, title, concept, bpm, key, aid, SongStatus.DRAFT)
            },
            onToggleSongTheme = onToggleSongTheme,
            onSaveVersionSnapshot = onSaveAlbumVersionSnapshot,
            onRestoreVersionSnapshot = onRestoreAlbumSequenceSnapshot,
        )
        return
    }

    // Layer 1: Studio Root (Albums & EPs tab + Standalone Songs tab)
    val standaloneSongs = remember(universeProjects, releaseFilter, catalogueFilter) {
        universeProjects.filter { p ->
            val isStandalone = p.albumId.isNullOrBlank()
            val matchesRel = releaseFilter == null || p.releaseType == releaseFilter!!.name
            val matchesCat = catalogueFilter == "ALL" || p.catalogueGroup.equals(catalogueFilter, ignoreCase = true)
            isStandalone && matchesRel && matchesCat
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBlack),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Songwriting Studio", style = MaterialTheme.typography.headlineMedium, color = PrimaryInk)
                Text(
                    text = activeUniverse?.name ?: "Select Universe",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LuminousLavender,
                )
            }
            OutlinedButton(
                onClick = { showRulesDialog = true },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.testTag("studio_creative_rules_button"),
            ) {
                Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Identity Rules")
            }
        }

        // Primary Two-Mode Toggle: Albums & EPs + Standalone Songs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StudioRootMode.entries.forEach { mode ->
                FilterChip(
                    selected = rootMode == mode,
                    onClick = { rootMode = mode },
                    label = { Text(mode.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricViolet,
                        selectedLabelColor = PrimaryInk,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("studio_mode_${mode.name.lowercase()}"),
                )
            }
        }

        if (rootMode == StudioRootMode.ALBUMS) {
            AlbumsOverviewList(
                albums = universeAlbums,
                allProjects = universeProjects,
                onSelectAlbum = { onSelectAlbum(it.id) },
                onCreateAlbum = onCreateAlbum,
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 140.dp, top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Standalone Songs (${standaloneSongs.size})", style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                            Text("Singles, unassigned demos & loose ideas", style = MaterialTheme.typography.bodyMedium, color = SecondaryInk)
                        }
                        Button(
                            onClick = { showCreateSongDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet, contentColor = PrimaryInk),
                            modifier = Modifier.testTag("studio_new_standalone_song_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("New Song")
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("ALL", "Writeous", "Intraverse", "Spilled Ink").forEach { grp ->
                            FilterChip(
                                selected = catalogueFilter == grp,
                                onClick = { catalogueFilter = grp },
                                label = { Text(grp) },
                            )
                        }
                    }
                }

                if (standaloneSongs.isEmpty()) {
                    item {
                        Surface(
                            color = StudioSurface,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .border(1.dp, ConsoleBorder, RoundedCornerShape(14.dp)),
                        ) {
                            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("All current songs in this Universe are inside Albums", style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                                Text(
                                    "Tap \"New Song\" for a standalone single or loose sketch, or open Albums & EPs to work inside an EP/LP.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SecondaryInk,
                                )
                            }
                        }
                    }
                } else {
                    items(standaloneSongs, key = { it.id }) { proj ->
                        Surface(
                            color = ConsoleCard,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .border(1.dp, ConsoleBorder, RoundedCornerShape(14.dp))
                                .clickable { onSelectProject(proj.id) },
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(proj.title, style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                                    Text(proj.parsedSongStatus.badge, style = MaterialTheme.typography.labelSmall, color = TelemetryCyan)
                                }
                                Text(
                                    "${proj.catalogueGroup} · ${ReleaseType.fromRaw(proj.releaseType).label} · ${proj.targetBpm} BPM · ${proj.targetKey}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SecondaryInk,
                                )
                                if (proj.concept.isNotBlank()) {
                                    Text(proj.concept, style = MaterialTheme.typography.bodyMedium, color = SecondaryInk, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateSongDialog) {
        var title by remember { mutableStateOf("") }
        var group by remember { mutableStateOf("Writeous") }
        var relType by remember { mutableStateOf(ReleaseType.SINGLE) }
        var concept by remember { mutableStateOf("") }
        var bpm by remember { mutableStateOf("138") }
        var key by remember { mutableStateOf("C Minor") }
        AlertDialog(
            onDismissRequest = { showCreateSongDialog = false },
            containerColor = ElevatedConsole,
            title = { Text("New Standalone Song Project", color = PrimaryInk) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Song Title") }, singleLine = true)
                    OutlinedTextField(value = group, onValueChange = { group = it }, label = { Text("Catalogue (Writeous / Spilled Ink / Intraverse)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        listOf(ReleaseType.SINGLE, ReleaseType.DEMO, ReleaseType.UNRELEASED, ReleaseType.INSTRUMENTAL).forEach { r ->
                            FilterChip(selected = relType == r, onClick = { relType = r }, label = { Text(r.label) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = bpm, onValueChange = { bpm = it.filter { c -> c.isDigit() } }, label = { Text("BPM") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = key, onValueChange = { key = it }, label = { Text("Key") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = concept, onValueChange = { concept = it }, label = { Text("Concept") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        onCreateProject(group, relType, title, concept, bpm.toLongOrNull() ?: 138L, key, null, SongStatus.DRAFT)
                        showCreateSongDialog = false
                    }
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreateSongDialog = false }) { Text("Cancel") } },
        )
    }

    if (showRulesDialog) {
        AlertDialog(
            onDismissRequest = { showRulesDialog = false },
            containerColor = ElevatedConsole,
            title = { Text("Writeous & Lyric Identity Rules", color = PrimaryInk) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Instrumental Pillars", style = MaterialTheme.typography.titleMedium, color = LuminousLavender)
                    IntraverseSeedData.WRITEOUS_INSTRUMENTAL_RULES.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = SecondaryInk) }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Strict Exclusions", style = MaterialTheme.typography.titleMedium, color = RecordingAmber)
                    IntraverseSeedData.WRITEOUS_EXCLUSIONS.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium, color = SecondaryInk) }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Vocal Identity", style = MaterialTheme.typography.titleMedium, color = TelemetryCyan)
                    IntraverseSeedData.WRITEOUS_VOCAL_IDENTITY.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium, color = SecondaryInk) }
                }
            },
            confirmButton = { TextButton(onClick = { showRulesDialog = false }) { Text("Close") } },
        )
    }
}

@Composable
private fun SongProjectWorkspaceView(
    project: SongwritingProject,
    universeAlbums: List<AlbumWorkspace>,
    allUniverses: List<MusicalUniverse>,
    revisions: List<LyricRevision>,
    demos: List<DemoTake>,
    allTracks: List<TrackMetadata>,
    onBack: () -> Unit,
    onEnterFocusMode: () -> Unit,
    onUpdateProjectFields: (String, Map<String, Any>) -> Unit,
    onAssignSongToAlbum: (SongwritingProject, String?) -> Unit,
    onSaveRevision: (String, String, String, String) -> Unit,
    onPlayDemoFile: (String, String) -> Unit,
    onPlayTrack: (TrackMetadata, List<TrackMetadata>) -> Unit,
) {
    var activeTab by remember { mutableStateOf(SongDetailTab.LYRICS) }
    var showAlbumAssignDialog by remember { mutableStateOf(false) }
    val currentAlbum = universeAlbums.firstOrNull { it.id == project.albumId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBlack),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = PrimaryInk)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(project.title, style = MaterialTheme.typography.titleLarge, color = PrimaryInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    buildString {
                        append(project.catalogueGroup)
                        if (currentAlbum != null) append(" · Album: ${currentAlbum.title}")
                        append(" · ${project.targetBpm} BPM · ${project.targetKey}")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = { showAlbumAssignDialog = true }, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.Album, contentDescription = "Assign Album", tint = TelemetryCyan)
            }
        }

        // Song Status + Enter Focus Mode CTA
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SongStatus.entries.forEach { st ->
                    FilterChip(
                        selected = project.parsedSongStatus == st,
                        onClick = { onUpdateProjectFields(project.id, mapOf("songStatus" to st.name)) },
                        label = { Text(st.badge) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VioletWash,
                            selectedLabelColor = if (st == SongStatus.COMPLETE) EmeraldActive else LuminousLavender,
                        ),
                    )
                }
            }
            Button(
                onClick = onEnterFocusMode,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet, contentColor = PrimaryInk),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier
                    .height(44.dp)
                    .testTag("studio_enter_focus_mode_button"),
            ) {
                Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Focus Mode")
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SongDetailTab.entries.forEach { tab ->
                FilterChip(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    label = { Text(tab.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricViolet,
                        selectedLabelColor = PrimaryInk,
                    ),
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(top = 8.dp, bottom = 140.dp),
        ) {
            item {
                when (activeTab) {
                    SongDetailTab.LYRICS -> ProjectLyricsAndRevisionsTab(project, revisions, onSaveRevision)
                    SongDetailTab.ARRANGEMENT -> ProjectArrangementTab(project, onUpdateProjectFields)
                    SongDetailTab.VOCAL_MIX -> ProjectVocalAndMixTab(project, onUpdateProjectFields)
                    SongDetailTab.DEMOS -> ProjectDemosTab(project, demos, onEnterFocusMode, onPlayDemoFile)
                    SongDetailTab.REFERENCES -> ProjectReferencesAndCrossoverTab(project, allTracks, allUniverses, onUpdateProjectFields, onPlayTrack)
                    SongDetailTab.EVALUATION -> ProjectStructuredSelfEvaluationTab(project, onUpdateProjectFields)
                }
            }
        }
    }

    if (showAlbumAssignDialog) {
        AlertDialog(
            onDismissRequest = { showAlbumAssignDialog = false },
            containerColor = ElevatedConsole,
            title = { Text("Assign Song to Album / EP", color = PrimaryInk) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = if (project.albumId == null) VioletWash else ConsoleCard,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onAssignSongToAlbum(project, null)
                                showAlbumAssignDialog = false
                            },
                    ) {
                        Text("Standalone Song (No Album)", color = PrimaryInk, modifier = Modifier.padding(12.dp))
                    }
                    universeAlbums.forEach { alb ->
                        Surface(
                            color = if (project.albumId == alb.id) VioletWash else ConsoleCard,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onAssignSongToAlbum(project, alb.id)
                                    showAlbumAssignDialog = false
                                },
                        ) {
                            Text("${alb.title} (${alb.parsedFormat.label})", color = PrimaryInk, modifier = Modifier.padding(12.dp))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAlbumAssignDialog = false }) { Text("Close") } },
        )
    }
}

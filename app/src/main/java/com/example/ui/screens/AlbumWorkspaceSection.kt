package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.model.AlbumFormat
import com.example.data.model.AlbumReadinessSummary
import com.example.data.model.AlbumStatus
import com.example.data.model.AlbumVersion
import com.example.data.model.AlbumWorkspace
import com.example.data.model.ReleaseType
import com.example.data.model.SongStatus
import com.example.data.model.SongwritingProject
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

private enum class AlbumDashboardTab(val label: String) {
    TRACKLIST("Track List"),
    THEMES("Song Relationships"),
    NOTES("Album Notes"),
    VERSIONS("Versions"),
}

@Composable
fun AlbumsOverviewList(
    albums: List<AlbumWorkspace>,
    allProjects: List<SongwritingProject>,
    onSelectAlbum: (AlbumWorkspace) -> Unit,
    onCreateAlbum: (String, String, AlbumFormat, AlbumStatus, String, String, Long, List<String>) -> Unit,
) {
    var showCreateDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 140.dp, top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Album & EP Workspaces", style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                    Text(
                        "Universe → Album / EP → Song → Revision → Demo",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryInk,
                    )
                }
                Button(
                    onClick = { showCreateDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet, contentColor = PrimaryInk),
                    modifier = Modifier.testTag("studio_new_album_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New Album")
                }
            }
        }

        if (albums.isEmpty()) {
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
                        Text("No Albums or EPs in this Universe yet", style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                        Text(
                            "Create an Album or EP workspace to organize track sequencing, narrative notes, themes, and completion readiness.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryInk,
                        )
                    }
                }
            }
        } else {
            items(albums, key = { it.id }) { album ->
                val orderedSongs = resolveOrderedAlbumTracks(album, allProjects)
                val readiness = remember(album, orderedSongs) {
                    AlbumReadinessSummary.compute(album, orderedSongs)
                }
                Surface(
                    color = ConsoleCard,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .border(1.dp, ConsoleBorder, RoundedCornerShape(16.dp))
                        .clickable { onSelectAlbum(album) }
                        .testTag("album_card_${album.id}"),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(VioletWash),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.Album, contentDescription = null, tint = LuminousLavender)
                                }
                                Column {
                                    Text(album.title, style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                                    Text(
                                        "${album.catalogueGroup} · ${album.parsedFormat.label} · ${album.parsedStatus.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TelemetryCyan,
                                    )
                                }
                            }
                            Surface(color = VioletWash, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    "${readiness.completionPercent}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = LuminousLavender,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }

                        if (album.concept.isNotBlank()) {
                            Text(
                                album.concept,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SecondaryInk,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        LinearProgressIndicator(
                            progress = { readiness.completionPercent / 100f },
                            color = ElectricViolet,
                            trackColor = ConsoleBorder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                "Tracks ${readiness.currentTracks}/${readiness.targetTracks} · Complete ${readiness.completedTracks}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SecondaryInk,
                            )
                            Text(
                                "Demos ${readiness.totalDemoCount} · ${formatMillis(readiness.estimatedRuntimeMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SecondaryInk,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var title by remember { mutableStateOf("") }
        var group by remember { mutableStateOf("Writeous") }
        var format by remember { mutableStateOf(AlbumFormat.EP) }
        var status by remember { mutableStateOf(AlbumStatus.WRITING) }
        var targetCount by remember { mutableStateOf("4") }
        var concept by remember { mutableStateOf("") }
        var themesCsv by remember { mutableStateOf("Identity, Isolation, Transformation") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = ElevatedConsole,
            title = { Text("Create Album / EP Workspace", color = PrimaryInk) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Album / EP Title") }, singleLine = true)
                    OutlinedTextField(value = group, onValueChange = { group = it }, label = { Text("Artist / Catalogue Group") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        AlbumFormat.entries.forEach { f ->
                            FilterChip(selected = format == f, onClick = { format = f }, label = { Text(f.label) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = targetCount,
                            onValueChange = { targetCount = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Target Tracks") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    OutlinedTextField(value = concept, onValueChange = { concept = it }, label = { Text("Concept / Core Goal") })
                    OutlinedTextField(value = themesCsv, onValueChange = { themesCsv = it }, label = { Text("Themes (comma-separated)") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onCreateAlbum(
                                group,
                                title,
                                format,
                                status,
                                concept,
                                "",
                                targetCount.toLongOrNull()?.coerceIn(1L, 60L) ?: 4L,
                                themesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                            )
                            showCreateDialog = false
                        }
                    },
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AlbumDashboardView(
    album: AlbumWorkspace,
    allUniverseProjects: List<SongwritingProject>,
    universeTracks: List<TrackMetadata>,
    versions: List<AlbumVersion>,
    onBack: () -> Unit,
    onUpdateAlbumFields: (String, Map<String, Any>) -> Unit,
    onReorderAlbumTracks: (String, List<String>) -> Unit,
    onOpenSongProject: (SongwritingProject) -> Unit,
    onUpdateSongStatus: (SongwritingProject, SongStatus) -> Unit,
    onAssignSongToAlbum: (SongwritingProject, String?) -> Unit,
    onCreateSongInAlbum: (String, ReleaseType, String, String, Long, String, String) -> Unit,
    onToggleSongTheme: (AlbumWorkspace, String, String) -> Unit,
    onSaveVersionSnapshot: (String, List<AlbumVersion>, String, List<String>, String) -> Unit,
    onRestoreVersionSnapshot: (String, AlbumVersion) -> Unit,
) {
    var activeTab by remember { mutableStateOf(AlbumDashboardTab.TRACKLIST) }
    var showAddExistingSongDialog by remember { mutableStateOf(false) }
    var showNewSongDialog by remember { mutableStateOf(false) }
    var showSaveSnapshotDialog by remember { mutableStateOf(false) }

    val orderedSongs = remember(album, allUniverseProjects) {
        resolveOrderedAlbumTracks(album, allUniverseProjects)
    }
    val readiness = remember(album, orderedSongs) {
        AlbumReadinessSummary.compute(album, orderedSongs)
    }
    val unassignedUniverseSongs = remember(album, allUniverseProjects) {
        val currentIds = orderedSongs.map { it.id }.toSet()
        allUniverseProjects.filter { it.id !in currentIds }
    }

    // Mutable optimistic ordering state for smooth drag-and-drop gestures
    var localTrackOrder by remember(album.id, orderedSongs.map { it.id }) {
        mutableStateOf(orderedSongs.map { it.id })
    }
    var draggedIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBlack),
    ) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("album_dashboard_back"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Albums", tint = PrimaryInk)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(album.title, style = MaterialTheme.typography.titleLarge, color = PrimaryInk)
                Text(
                    "${album.catalogueGroup} · ${album.parsedFormat.label} · ${album.parsedStatus.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TelemetryCyan,
                )
            }
        }

        // Dashboard sub-tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AlbumDashboardTab.entries.forEach { tab ->
                FilterChip(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    label = { Text(tab.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricViolet,
                        selectedLabelColor = PrimaryInk,
                    ),
                    modifier = Modifier.testTag("album_tab_${tab.name.lowercase()}"),
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 140.dp, top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Data-Driven Album Readiness Meter Card (always visible at top of Dashboard)
            item {
                Surface(
                    color = ElevatedConsole,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .border(1.dp, ConsoleBorder, RoundedCornerShape(16.dp))
                        .testTag("album_readiness_meter"),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Album Readiness Meter", style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                            Text(
                                "${readiness.completionPercent}%",
                                style = MaterialTheme.typography.headlineMedium,
                                color = if (readiness.completionPercent >= 80) EmeraldActive else LuminousLavender,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { readiness.completionPercent / 100f },
                            color = ElectricViolet,
                            trackColor = ConsoleBorder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            ReadinessStat("Tracks", "${readiness.currentTracks}/${readiness.targetTracks}")
                            ReadinessStat("Complete", "${readiness.completedTracks}/${readiness.currentTracks}")
                            ReadinessStat("Lyrics", "${readiness.lyricsCompleteCount}/${readiness.targetTracks}")
                            ReadinessStat("Demos", "${readiness.demosCompleteCount}/${readiness.targetTracks} (${readiness.totalDemoCount} takes)")
                            ReadinessStat("Evaluated", "${readiness.evaluatedCount}/${readiness.targetTracks}")
                            if (readiness.averageScore > 0.0) {
                                ReadinessStat("Avg Eval", "%.1f/10".format(readiness.averageScore))
                            }
                            ReadinessStat("Runtime", formatMillis(readiness.estimatedRuntimeMs))
                        }
                    }
                }
            }

            when (activeTab) {
                AlbumDashboardTab.TRACKLIST -> {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = { showNewSongDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet, contentColor = PrimaryInk),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("album_new_song_button"),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("New Song")
                            }
                            OutlinedButton(
                                onClick = { showAddExistingSongDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("album_assign_song_button"),
                            ) {
                                Text("Assign Existing")
                            }
                        }
                        Text(
                            text = "Hold & drag handle or use arrows to sequence track order.",
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryInk,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
                        )
                    }

                    val songById = orderedSongs.associateBy { it.id }
                    val displayOrder = localTrackOrder.mapNotNull { songById[it] }

                    itemsIndexed(displayOrder, key = { _, song -> song.id }) { index, song ->
                        val isDragging = index == draggedIndex
                        Surface(
                            color = if (isDragging) VioletWash else StudioSurface,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .zIndex(if (isDragging) 2f else 0f)
                                .graphicsLayer {
                                    translationY = if (isDragging) dragOffsetY else 0f
                                    scaleX = if (isDragging) 1.02f else 1f
                                    scaleY = if (isDragging) 1.02f else 1f
                                }
                                .border(
                                    1.dp,
                                    if (isDragging) ElectricViolet else ConsoleBorder,
                                    RoundedCornerShape(14.dp),
                                )
                                .clickable { onOpenSongProject(song) }
                                .testTag("album_track_row_${song.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                // Long-press drag handle
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .pointerInput(displayOrder.size, index) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = {
                                                    draggedIndex = index
                                                    dragOffsetY = 0f
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    dragOffsetY += dragAmount.y
                                                    val thresholdPx = 110f
                                                    if (dragOffsetY > thresholdPx && draggedIndex in 0 until localTrackOrder.lastIndex) {
                                                        val mutable = localTrackOrder.toMutableList()
                                                        val item = mutable.removeAt(draggedIndex)
                                                        mutable.add(draggedIndex + 1, item)
                                                        localTrackOrder = mutable
                                                        draggedIndex += 1
                                                        dragOffsetY -= thresholdPx
                                                    } else if (dragOffsetY < -thresholdPx && draggedIndex > 0) {
                                                        val mutable = localTrackOrder.toMutableList()
                                                        val item = mutable.removeAt(draggedIndex)
                                                        mutable.add(draggedIndex - 1, item)
                                                        localTrackOrder = mutable
                                                        draggedIndex -= 1
                                                        dragOffsetY += thresholdPx
                                                    }
                                                },
                                                onDragEnd = {
                                                    draggedIndex = -1
                                                    dragOffsetY = 0f
                                                    onReorderAlbumTracks(album.id, localTrackOrder)
                                                },
                                                onDragCancel = {
                                                    draggedIndex = -1
                                                    dragOffsetY = 0f
                                                },
                                            )
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.DragHandle, contentDescription = "Reorder ${song.title}", tint = SecondaryInk)
                                }

                                Text(
                                    text = "${index + 1}.",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = LuminousLavender,
                                    modifier = Modifier.width(26.dp),
                                )

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(song.title, style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                                    val status = song.parsedSongStatus
                                    val statusColor = when (status) {
                                        SongStatus.COMPLETE -> EmeraldActive
                                        SongStatus.IN_PROGRESS -> RecordingAmber
                                        SongStatus.DRAFT -> SecondaryInk
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Surface(
                                            color = statusColor.copy(alpha = 0.16f),
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier.clickable {
                                                val next = when (status) {
                                                    SongStatus.DRAFT -> SongStatus.IN_PROGRESS
                                                    SongStatus.IN_PROGRESS -> SongStatus.COMPLETE
                                                    SongStatus.COMPLETE -> SongStatus.DRAFT
                                                }
                                                onUpdateSongStatus(song, next)
                                            },
                                        ) {
                                            Text(
                                                text = status.badge,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = statusColor,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                        Text(
                                            text = "${song.demoCount} demos · ${formatMillis(song.estimatedDurationMs)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SecondaryInk,
                                        )
                                    }
                                }

                                // Accessible move up / down & unlink
                                IconButton(
                                    onClick = {
                                        if (index > 0) {
                                            val next = localTrackOrder.toMutableList()
                                            val item = next.removeAt(index)
                                            next.add(index - 1, item)
                                            localTrackOrder = next
                                            onReorderAlbumTracks(album.id, next)
                                        }
                                    },
                                    enabled = index > 0,
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = if (index > 0) PrimaryInk else ConsoleBorder)
                                }
                                IconButton(
                                    onClick = {
                                        if (index < displayOrder.lastIndex) {
                                            val next = localTrackOrder.toMutableList()
                                            val item = next.removeAt(index)
                                            next.add(index + 1, item)
                                            localTrackOrder = next
                                            onReorderAlbumTracks(album.id, next)
                                        }
                                    },
                                    enabled = index < displayOrder.lastIndex,
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = if (index < displayOrder.lastIndex) PrimaryInk else ConsoleBorder)
                                }
                            }
                        }
                    }
                }

                AlbumDashboardTab.THEMES -> {
                    item {
                        var newThemeName by remember { mutableStateOf("") }
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                "Song Relationship View",
                                style = MaterialTheme.typography.titleMedium,
                                color = PrimaryInk,
                            )
                            Text(
                                "Group tracks under cohesive album themes so the record tells a unified story instead of feeling like random tracks.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SecondaryInk,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedTextField(
                                    value = newThemeName,
                                    onValueChange = { newThemeName = it },
                                    label = { Text("Add Album Theme") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                Button(
                                    onClick = {
                                        val clean = newThemeName.trim()
                                        if (clean.isNotEmpty() && !album.themes.contains(clean)) {
                                            onUpdateAlbumFields(album.id, mapOf("themes" to (album.themes + clean)))
                                            newThemeName = ""
                                        }
                                    },
                                    modifier = Modifier.height(52.dp),
                                ) { Text("Add") }
                            }
                        }
                    }

                    items(album.themes, key = { it }) { theme ->
                        val linkedSongs = orderedSongs.filter { song ->
                            album.songThemeMap[song.id].orEmpty().contains(theme)
                        }
                        Surface(
                            color = StudioSurface,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .border(1.dp, ConsoleBorder, RoundedCornerShape(14.dp)),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(theme, style = MaterialTheme.typography.titleMedium, color = LuminousLavender)
                                if (linkedSongs.isEmpty()) {
                                    Text("No songs assigned to this theme yet.", style = MaterialTheme.typography.bodyMedium, color = SecondaryInk)
                                } else {
                                    linkedSongs.forEachIndexed { idx, s ->
                                        val prefix = if (idx == linkedSongs.lastIndex) "└── " else "├── "
                                        Text(
                                            text = "$prefix${s.title} (${s.parsedSongStatus.badge})",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = PrimaryInk,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onOpenSongProject(s) }
                                                .padding(vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Tag editor per track
                    item {
                        Text(
                            "Assign Themes Per Track",
                            style = MaterialTheme.typography.titleMedium,
                            color = PrimaryInk,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                    }
                    items(orderedSongs, key = { "rel_${it.id}" }) { song ->
                        val assigned = album.songThemeMap[song.id].orEmpty()
                        Surface(
                            color = ConsoleCard,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(song.title, style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    album.themes.forEach { theme ->
                                        val active = assigned.contains(theme)
                                        FilterChip(
                                            selected = active,
                                            onClick = { onToggleSongTheme(album, song.id, theme) },
                                            label = { Text(theme) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = VioletWash,
                                                selectedLabelColor = LuminousLavender,
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                AlbumDashboardTab.NOTES -> {
                    item {
                        var status by remember(album.id) { mutableStateOf(album.parsedStatus) }
                        var format by remember(album.id) { mutableStateOf(album.parsedFormat) }
                        var targetCount by remember(album.id) { mutableStateOf(album.targetTrackCount.toString()) }
                        var concept by remember(album.id) { mutableStateOf(album.concept) }
                        var description by remember(album.id) { mutableStateOf(album.description) }
                        var albumNotes by remember(album.id) { mutableStateOf(album.albumNotes) }
                        var artworkNotes by remember(album.id) { mutableStateOf(album.artworkNotes) }
                        var releaseNotes by remember(album.id) { mutableStateOf(album.releaseNotes) }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("Status & Format", style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                AlbumStatus.entries.forEach { s ->
                                    FilterChip(selected = status == s, onClick = { status = s }, label = { Text(s.label) })
                                }
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                AlbumFormat.entries.forEach { f ->
                                    FilterChip(selected = format == f, onClick = { format = f }, label = { Text(f.label) })
                                }
                            }
                            OutlinedTextField(
                                value = targetCount,
                                onValueChange = { targetCount = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Target Track Count") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = concept,
                                onValueChange = { concept = it },
                                label = { Text("Album Concept") },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = description,
                                onValueChange = { description = it },
                                label = { Text("Description") },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = albumNotes,
                                onValueChange = { albumNotes = it },
                                label = { Text("Album Narrative & Arc Notes") },
                                minLines = 4,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = artworkNotes,
                                onValueChange = { artworkNotes = it },
                                label = { Text("Artwork Notes") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = releaseNotes,
                                onValueChange = { releaseNotes = it },
                                label = { Text("Release Notes") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Button(
                                onClick = {
                                    onUpdateAlbumFields(
                                        album.id,
                                        mapOf(
                                            "status" to status.name,
                                            "releaseFormat" to format.name,
                                            "targetTrackCount" to (targetCount.toLongOrNull()?.coerceIn(1L, 60L) ?: album.targetTrackCount),
                                            "concept" to concept,
                                            "description" to description,
                                            "albumNotes" to albumNotes,
                                            "artworkNotes" to artworkNotes,
                                            "releaseNotes" to releaseNotes,
                                        ),
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("album_save_notes_button"),
                            ) {
                                Text("Save Album Workspace")
                            }
                        }
                    }
                }

                AlbumDashboardTab.VERSIONS -> {
                    item {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = { showSaveSnapshotDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet, contentColor = PrimaryInk),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("album_save_snapshot_button"),
                            ) {
                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save Tracklist Sequence Snapshot")
                            }
                            Text(
                                "Snapshots preserve tracklists and editions (Standard, Deluxe, Acoustic) without losing earlier orders.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SecondaryInk,
                            )
                        }
                    }

                    val songLookup = allUniverseProjects.associateBy { it.id }
                    items(versions, key = { it.id }) { ver ->
                        Surface(
                            color = StudioSurface,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .border(1.dp, ConsoleBorder, RoundedCornerShape(14.dp)),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Rounded.History, contentDescription = null, tint = TelemetryCyan, modifier = Modifier.size(18.dp))
                                        Text("v${ver.versionNumber} · ${ver.editionLabel}", style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                                    }
                                    OutlinedButton(
                                        onClick = { onRestoreVersionSnapshot(album.id, ver) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    ) {
                                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Restore")
                                    }
                                }
                                if (ver.notes.isNotBlank()) {
                                    Text(ver.notes, style = MaterialTheme.typography.bodyMedium, color = SecondaryInk)
                                }
                                ver.trackIdsSnapshot.forEachIndexed { idx, songId ->
                                    val title = songLookup[songId]?.title ?: songId
                                    Text("${idx + 1}. $title", style = MaterialTheme.typography.bodyMedium, color = PrimaryInk)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewSongDialog) {
        var title by remember { mutableStateOf("") }
        var concept by remember { mutableStateOf("") }
        var bpm by remember { mutableStateOf("138") }
        var key by remember { mutableStateOf("C Minor") }
        AlertDialog(
            onDismissRequest = { showNewSongDialog = false },
            containerColor = ElevatedConsole,
            title = { Text("New Song in \"${album.title}\"", color = PrimaryInk) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Song Title") }, singleLine = true)
                    OutlinedTextField(value = concept, onValueChange = { concept = it }, label = { Text("Concept") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = bpm,
                            onValueChange = { bpm = it.filter { ch -> ch.isDigit() } },
                            label = { Text("BPM") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = key,
                            onValueChange = { key = it },
                            label = { Text("Key") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onCreateSongInAlbum(
                                album.catalogueGroup,
                                if (album.parsedFormat == AlbumFormat.EP) ReleaseType.EP else ReleaseType.ALBUM,
                                title,
                                concept,
                                bpm.toLongOrNull() ?: 138L,
                                key,
                                album.id,
                            )
                            showNewSongDialog = false
                        }
                    },
                ) { Text("Create Song") }
            },
            dismissButton = { TextButton(onClick = { showNewSongDialog = false }) { Text("Cancel") } },
        )
    }

    if (showAddExistingSongDialog) {
        AlertDialog(
            onDismissRequest = { showAddExistingSongDialog = false },
            containerColor = ElevatedConsole,
            title = { Text("Assign Song to \"${album.title}\"", color = PrimaryInk) },
            text = {
                if (unassignedUniverseSongs.isEmpty()) {
                    Text("All songs in this Universe are already in this album.", color = SecondaryInk)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        unassignedUniverseSongs.forEach { candidate ->
                            Surface(
                                color = ConsoleCard,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onAssignSongToAlbum(candidate, album.id)
                                        showAddExistingSongDialog = false
                                    },
                            ) {
                                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(candidate.title, color = PrimaryInk, style = MaterialTheme.typography.titleMedium)
                                    Text(candidate.parsedSongStatus.label, color = SecondaryInk, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAddExistingSongDialog = false }) { Text("Close") } },
        )
    }

    if (showSaveSnapshotDialog) {
        var editionLabel by remember { mutableStateOf("Cut v${versions.size + 1}") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveSnapshotDialog = false },
            containerColor = ElevatedConsole,
            title = { Text("Save Album Sequence Snapshot", color = PrimaryInk) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = editionLabel, onValueChange = { editionLabel = it }, label = { Text("Edition / Sequence Label") }, singleLine = true)
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Sequencing Notes") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveVersionSnapshot(album.id, versions, editionLabel, localTrackOrder, notes)
                        showSaveSnapshotDialog = false
                    },
                ) { Text("Save Snapshot") }
            },
            dismissButton = { TextButton(onClick = { showSaveSnapshotDialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ReadinessStat(label: String, value: String) {
    Surface(color = ConsoleCard, shape = RoundedCornerShape(8.dp)) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = SecondaryInk)
            Text(value, style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
        }
    }
}

fun resolveOrderedAlbumTracks(album: AlbumWorkspace, projects: List<SongwritingProject>): List<SongwritingProject> {
    val byId = projects.associateBy { it.id }
    val fromOrder = album.trackIds.mapNotNull { byId[it] }
    val extras = projects.filter { it.albumId == album.id && it.id !in album.trackIds }
    return (fromOrder + extras).distinctBy { it.id }
}

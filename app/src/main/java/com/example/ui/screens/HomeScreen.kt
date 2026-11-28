package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.EnergyLevel
import com.example.data.model.MusicalUniverse
import com.example.data.model.SongwritingProject
import com.example.data.model.SoundLabSet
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    universes: List<MusicalUniverse>,
    activeUniverseId: String,
    universeTracks: List<TrackMetadata>,
    universeProjects: List<SongwritingProject>,
    universeSoundLabSets: List<SoundLabSet>,
    onSelectUniverse: (String) -> Unit,
    onCreateUniverse: (String, String, String, List<String>) -> Unit,
    onStartWritingFocus: (SongwritingProject?) -> Unit,
    onOpenSoundLab: () -> Unit,
    onAnalyzeUnanalyzed: (List<TrackMetadata>) -> Unit,
    onPlayTrack: (TrackMetadata, List<TrackMetadata>) -> Unit,
    onOpenCollections: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val activeUniverse = universes.firstOrNull { it.id == activeUniverseId } ?: universes.firstOrNull()
    var showCreateUniverseDialog by remember { mutableStateOf(false) }
    val unanalyzedTracks = remember(universeTracks) {
        universeTracks.filter { it.parsedEnergyLevel == EnergyLevel.UNANALYZED && it.localUri.isNotBlank() }
    }
    val featuredProject = universeProjects.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBlack),
        contentPadding = PaddingValues(bottom = 140.dp),
    ) {
        // Top Header + Hub links to Collections & Settings
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("INTRAVERSE STUDIO", style = MaterialTheme.typography.headlineLarge, color = PrimaryInk)
                    Text(
                        text = "Your Universe. Your Music.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = LuminousLavender,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onOpenCollections,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_collections_button"),
                    ) {
                        Icon(Icons.Rounded.CollectionsBookmark, contentDescription = "Collections", tint = PrimaryInk)
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_settings_button"),
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = PrimaryInk)
                    }
                }
            }
        }

        // Hero Banner + 1-Tap "Start Writing" Focus Mode CTA
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(ElevatedConsole)
                    .border(1.dp, ConsoleBorder, RoundedCornerShape(20.dp)),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_cosmos),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(0.32f),
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(CanvasBlack.copy(alpha = 0.88f), VioletWash.copy(alpha = 0.7f))
                            )
                        )
                )
                Column(modifier = Modifier.padding(20.dp)) {
                    Surface(
                        color = VioletWash,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = "STUDY → ORGANIZE → WRITE → RECORD → EVOLVE",
                            style = MaterialTheme.typography.labelSmall,
                            color = LuminousLavender,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = featuredProject?.let { "Continue \"${it.title}\"" } ?: "Capture Your Next Song",
                        style = MaterialTheme.typography.headlineMedium,
                        color = PrimaryInk,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Enter distraction-free Focus Mode with lyrics, floating metronome & instant vocal/guitar idea recording.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryInk,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { onStartWritingFocus(featuredProject) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet, contentColor = PrimaryInk),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("home_start_writing_button"),
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Start Writing (Focus Mode)", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }

        // Musical Universes Section with plain-English explanation
        item {
            Spacer(modifier = Modifier.height(22.dp))
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Musical Universes", style = MaterialTheme.typography.titleLarge, color = PrimaryInk)
                    TextButton(
                        onClick = { showCreateUniverseDialog = true },
                        modifier = Modifier.testTag("create_universe_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New Universe")
                    }
                }
                Text(
                    text = "Universes keep influences and projects separated so genres don't blend unintentionally.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryInk,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                universes.forEach { universe ->
                    val selected = universe.id == activeUniverseId
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectUniverse(universe.id) },
                        leadingIcon = if (universe.protectedUniverse) {
                            { Icon(Icons.Rounded.Lock, contentDescription = "Protected universe", modifier = Modifier.size(15.dp)) }
                        } else null,
                        label = {
                            Text(
                                universe.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VioletWash,
                            selectedLabelColor = LuminousLavender,
                            selectedLeadingIconColor = TelemetryCyan,
                        ),
                        modifier = Modifier.testTag("universe_chip_${universe.slug}"),
                    )
                }
            }

            if (activeUniverse != null) {
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .border(1.dp, ConsoleBorder, RoundedCornerShape(14.dp)),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = activeUniverse.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = LuminousLavender,
                            )
                            if (activeUniverse.protectedUniverse) {
                                Surface(color = ElevatedConsole, shape = RoundedCornerShape(6.dp)) {
                                    Text(
                                        "PROTECTED",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TelemetryCyan,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        Text(activeUniverse.description, style = MaterialTheme.typography.bodyMedium, color = SecondaryInk)
                    }
                }
            }
        }

        // Daily Habit: "What Should I Do Right Now?"
        item {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "What Should I Do Right Now?",
                style = MaterialTheme.typography.titleLarge,
                color = PrimaryInk,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                featuredProject?.let { proj ->
                    ActionPromptCard(
                        icon = Icons.Rounded.EditNote,
                        accent = ElectricViolet,
                        title = "Continue writing \"${proj.title}\"",
                        subtitle = "${proj.catalogueGroup} · ${proj.targetBpm} BPM · ${proj.targetKey}",
                        actionLabel = "Write",
                        onClick = { onStartWritingFocus(proj) },
                    )
                }
                universeSoundLabSets.firstOrNull()?.let { set ->
                    ActionPromptCard(
                        icon = Icons.Rounded.CompareArrows,
                        accent = TelemetryCyan,
                        title = "Resume Sound Lab: ${set.name}",
                        subtitle = "Compare songs, study ${set.comparisonFocus.lowercase()}, and log timestamp notes",
                        actionLabel = "Compare",
                        onClick = onOpenSoundLab,
                    )
                }
                if (unanalyzedTracks.isNotEmpty()) {
                    ActionPromptCard(
                        icon = Icons.Rounded.GraphicEq,
                        accent = RecordingAmber,
                        title = "Analyze ${unanalyzedTracks.size} unanalyzed track(s)",
                        subtitle = "Scan local PCM audio to detect BPM, musical key, and sonic energy",
                        actionLabel = "Scan",
                        onClick = { onAnalyzeUnanalyzed(unanalyzedTracks) },
                    )
                }
            }
        }

        // Tracks in Active Universe
        item {
            Spacer(modifier = Modifier.height(22.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Ready to Play (${universeTracks.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = PrimaryInk,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (universeTracks.isEmpty()) {
            item {
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .border(1.dp, ConsoleBorder, RoundedCornerShape(14.dp)),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = SecondaryInk, modifier = Modifier.size(34.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No tracks in this Universe yet", style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                        Text(
                            "Go to Library to scan your device audio or import files directly into ${activeUniverse?.name ?: "this universe"}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryInk,
                        )
                    }
                }
            }
        } else {
            items(universeTracks.take(6), key = { it.id }) { track ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(StudioSurface)
                        .border(1.dp, ConsoleBorder, RoundedCornerShape(12.dp))
                        .clickable { onPlayTrack(track, universeTracks) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(VioletWash),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Play ${track.title}", tint = LuminousLavender)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(track.title, style = MaterialTheme.typography.titleMedium, color = PrimaryInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            buildString {
                                append(track.artist)
                                if (track.bpm > 0) append(" · ${track.bpm.toInt()} BPM")
                                if (track.musicalKey.isNotBlank()) append(" · ${track.musicalKey}")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }

    if (showCreateUniverseDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var rules by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateUniverseDialog = false },
            containerColor = ElevatedConsole,
            title = { Text("Create Musical Universe", color = PrimaryInk) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Create an isolated creative space with its own library, influences, and rules.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryInk,
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Universe Name") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Identity & Purpose") },
                    )
                    OutlinedTextField(
                        value = rules,
                        onValueChange = { rules = it },
                        label = { Text("Creative Rules (optional)") },
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onCreateUniverse(name, desc, rules, emptyList())
                            showCreateUniverseDialog = false
                        }
                    },
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateUniverseDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ActionPromptCard(
    icon: ImageVector,
    accent: androidx.compose.ui.graphics.Color,
    title: String,
    subtitle: String,
    actionLabel: String,
    onClick: () -> Unit,
) {
    Surface(
        color = ConsoleCard,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ConsoleBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accent)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = SecondaryInk)
            }
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(
                onClick = onClick,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

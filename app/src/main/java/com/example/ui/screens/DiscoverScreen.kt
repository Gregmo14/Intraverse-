package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.example.data.model.InfluenceEntry
import com.example.data.model.IntraverseSeedData
import com.example.data.model.MusicalUniverse
import com.example.data.model.TrackMetadata
import com.example.ui.theme.CanvasBlack
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.ConsoleCard
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ElevatedConsole
import com.example.ui.theme.LuminousLavender
import com.example.ui.theme.PrimaryInk
import com.example.ui.theme.SecondaryInk
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.VioletWash

private data class CreativeRecipeQuery(val label: String, val tags: List<String>)

private val CREATIVE_RECIPES = listOf(
    CreativeRecipeQuery("Aggressive Chorus + Low Tuning", listOf("Chorus Construction", "Breakdown Construction", "Melodic Contrast")),
    CreativeRecipeQuery("Conversational Verses + Storytelling", listOf("Lyrics", "Vocal Delivery", "Chorus Construction")),
    CreativeRecipeQuery("Cadence + Pocket Flow", listOf("Groove", "Vocal Delivery", "Drum Patterns")),
    CreativeRecipeQuery("Dynamic Contrast + Vocal Grit", listOf("Dynamics", "Vocal Character", "Emotional Character")),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiscoverScreen(
    activeUniverse: MusicalUniverse?,
    universeInfluences: List<InfluenceEntry>,
    universeTracks: List<TrackMetadata>,
    onAddInfluence: (String, String, List<String>, List<String>, List<String>, String, String) -> Unit,
    onPlayTrack: (TrackMetadata, List<TrackMetadata>) -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedTags by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showAddDialog by remember { mutableStateOf(false) }

    val matchingInfluences = remember(universeInfluences, searchQuery, selectedTags) {
        universeInfluences.filter { inf ->
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                inf.artistName.contains(q, ignoreCase = true) ||
                inf.albumOrSong.contains(q, ignoreCase = true) ||
                inf.studyNotes.contains(q, ignoreCase = true) ||
                inf.characteristicTags.any { it.contains(q, ignoreCase = true) } ||
                inf.vocalStyleTags.any { it.contains(q, ignoreCase = true) } ||
                inf.guitarToneTags.any { it.contains(q, ignoreCase = true) }

            val matchesTags = selectedTags.isEmpty() || selectedTags.all { tag ->
                inf.characteristicTags.any { it.equals(tag, ignoreCase = true) } ||
                    inf.vocalStyleTags.any { it.contains(tag, ignoreCase = true) } ||
                    inf.guitarToneTags.any { it.contains(tag, ignoreCase = true) }
            }
            matchesQuery && matchesTags
        }
    }

    val relatedTracks = remember(universeTracks, searchQuery, selectedTags) {
        universeTracks.filter { trk ->
            val q = searchQuery.trim()
            val matchesQ = q.isEmpty() || trk.title.contains(q, ignoreCase = true) || trk.artist.contains(q, ignoreCase = true)
            val matchesTags = selectedTags.isEmpty() || selectedTags.any { t ->
                trk.characteristicTags.any { it.contains(t, ignoreCase = true) }
            }
            matchesQ && matchesTags
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBlack),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Creative Search", style = MaterialTheme.typography.headlineLarge, color = PrimaryInk)
                    Text(
                        text = "Influence Engine scoped strictly to ${activeUniverse?.name ?: "Active Universe"}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = LuminousLavender,
                    )
                }
                IconButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("add_influence_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add influence", tint = LuminousLavender)
                }
            }
        }

        if (activeUniverse?.protectedUniverse == true) {
            item {
                Surface(
                    color = ElevatedConsole,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, TelemetryCyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = TelemetryCyan)
                        Text(
                            text = "Protected Universe: Only references inside ${activeUniverse.name} appear here. Use Collections > Crossover to combine manually.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryInk,
                        )
                    }
                }
            }
        }

        // Creative Search Box
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search artists, vocal styles, guitar tones, hooks...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("discover_search_input"),
            )
        }

        // 1-Tap Creative Search Recipes ("Show me every influence tagged...")
        item {
            Text("Creative Search Recipes", style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CREATIVE_RECIPES.forEach { recipe ->
                    val isMatch = selectedTags.containsAll(recipe.tags) && selectedTags.isNotEmpty()
                    FilterChip(
                        selected = isMatch,
                        onClick = {
                            selectedTags = if (isMatch) emptySet() else recipe.tags.toSet()
                        },
                        label = { Text(recipe.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VioletWash,
                            selectedLabelColor = LuminousLavender,
                        ),
                    )
                }
            }
        }

        // Multi-Tag Characteristic Filter
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Musical Characteristics", style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                if (selectedTags.isNotEmpty()) {
                    TextButton(onClick = { selectedTags = emptySet() }) { Text("Clear (${selectedTags.size})") }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IntraverseSeedData.CHARACTERISTIC_TAGS.forEach { tag ->
                    val active = selectedTags.contains(tag)
                    FilterChip(
                        selected = active,
                        onClick = {
                            selectedTags = if (active) selectedTags - tag else selectedTags + tag
                        },
                        label = { Text(tag) },
                    )
                }
            }
        }

        // Influence Results
        item {
            Text(
                text = "Matching Influences (${matchingInfluences.size})",
                style = MaterialTheme.typography.titleLarge,
                color = PrimaryInk,
            )
        }

        if (matchingInfluences.isEmpty()) {
            item {
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ConsoleBorder, RoundedCornerShape(12.dp)),
                ) {
                    Text(
                        text = "No influences match those exact tags in this universe yet. Tap + to add a reference artist or clear filters.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryInk,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        } else {
            items(matchingInfluences, key = { it.id }) { inf ->
                Surface(
                    color = ConsoleCard,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ConsoleBorder, RoundedCornerShape(14.dp)),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(inf.artistName, style = MaterialTheme.typography.titleLarge, color = PrimaryInk)
                        if (inf.albumOrSong.isNotBlank()) {
                            Text(inf.albumOrSong, style = MaterialTheme.typography.bodyMedium, color = LuminousLavender)
                        }
                        if (inf.structureNotes.isNotBlank()) {
                            Text(inf.structureNotes, style = MaterialTheme.typography.bodyMedium, color = PrimaryInk)
                        }
                        if (inf.studyNotes.isNotBlank()) {
                            Text(inf.studyNotes, style = MaterialTheme.typography.bodyMedium, color = SecondaryInk)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            (inf.characteristicTags + inf.vocalStyleTags + inf.guitarToneTags).distinct().forEach { tag ->
                                Surface(color = ElevatedConsole, shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        tag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TelemetryCyan,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (relatedTracks.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text("Related Local Tracks in Universe", style = MaterialTheme.typography.titleLarge, color = PrimaryInk)
            }
            items(relatedTracks.take(5), key = { it.id }) { trk ->
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ConsoleBorder, RoundedCornerShape(12.dp))
                        .clickable { onPlayTrack(trk, relatedTracks) },
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = ElectricViolet)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(trk.title, style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                            Text(trk.artist, style = MaterialTheme.typography.bodyMedium, color = SecondaryInk)
                        }
                    }
                }
            }
        }

        // Compliant external provider deep links (never bypasses provider playback restrictions)
        item {
            val context = androidx.compose.ui.platform.LocalContext.current
            val effectiveQuery = searchQuery.trim().ifBlank { activeUniverse?.name ?: "music" }
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ConsoleBorder, RoundedCornerShape(14.dp)),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Open in Supported Music Providers", style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                    Text(
                        "Search \"$effectiveQuery\" in official external provider apps without unauthorized streaming.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryInk,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "Spotify" to "https://open.spotify.com/search/${android.net.Uri.encode(effectiveQuery)}",
                            "YouTube Music" to "https://music.youtube.com/search?q=${android.net.Uri.encode(effectiveQuery)}",
                            "Apple Music" to "https://music.apple.com/search?term=${android.net.Uri.encode(effectiveQuery)}",
                        ).forEach { (provider, url) ->
                            androidx.compose.material3.OutlinedButton(
                                onClick = {
                                    runCatching {
                                        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
                                        context.startActivity(intent)
                                    }
                                },
                                modifier = Modifier.testTag("discover_provider_${provider.lowercase().replace(" ", "_")}"),
                            ) {
                                Text(provider)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var artist by remember { mutableStateOf("") }
        var albumOrSong by remember { mutableStateOf("") }
        var vocalTagsText by remember { mutableStateOf("") }
        var guitarTagsText by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        var chosenTags by remember { mutableStateOf(listOf("Chorus Construction")) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = ElevatedConsole,
            title = { Text("Add Influence Reference", color = PrimaryInk) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = artist, onValueChange = { artist = it }, label = { Text("Artist / Band") }, singleLine = true)
                    OutlinedTextField(value = albumOrSong, onValueChange = { albumOrSong = it }, label = { Text("Album or Song") }, singleLine = true)
                    OutlinedTextField(value = vocalTagsText, onValueChange = { vocalTagsText = it }, label = { Text("Vocal Tags (comma separated)") }, singleLine = true)
                    OutlinedTextField(value = guitarTagsText, onValueChange = { guitarTagsText = it }, label = { Text("Guitar/Sound Tags (comma separated)") }, singleLine = true)
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Study Notes") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (artist.isNotBlank()) {
                        onAddInfluence(
                            artist,
                            albumOrSong,
                            chosenTags,
                            vocalTagsText.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                            guitarTagsText.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                            "",
                            notes,
                        )
                        showAddDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } },
        )
    }
}

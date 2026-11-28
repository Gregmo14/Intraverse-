package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.IntraverseSeedData
import com.example.data.model.PlaybackUiState
import com.example.data.model.RepeatModeState
import com.example.data.model.TrackMetadata
import com.example.ui.theme.CanvasBlack
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.ConsoleCard
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ElevatedConsole
import com.example.ui.theme.LuminousLavender
import com.example.ui.theme.MutedInk
import com.example.ui.theme.PrimaryInk
import com.example.ui.theme.SecondaryInk
import com.example.ui.theme.SignalRed
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.VioletWash

fun formatMillis(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L).toInt()
    val mins = totalSec / 60
    val secs = totalSec % 60
    return "%d:%02d".format(mins, secs)
}

@Composable
fun PersistentMiniPlayer(
    playback: PlaybackUiState,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = playback.currentTrack ?: return
    val progress = if (playback.durationMs > 0L) {
        (playback.positionMs.toFloat() / playback.durationMs).coerceIn(0f, 1f)
    } else 0f

    Surface(
        color = ElevatedConsole,
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .border(1.dp, ConsoleBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onExpand)
            .testTag("persistent_mini_player"),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_album_vinyl),
                    contentDescription = "Album artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(8.dp)),
                )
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
                        text = buildString {
                            append(track.artist)
                            if (playback.loopEnabled) append(" · LOOP")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("mini_player_play_pause"),
                ) {
                    Icon(
                        imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playback.isPlaying) "Pause" else "Play",
                        tint = LuminousLavender,
                    )
                }
                IconButton(
                    onClick = onSkipNext,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("mini_player_next"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next track",
                        tint = PrimaryInk,
                    )
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                color = ElectricViolet,
                trackColor = ConsoleBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullScreenPlayerSheet(
    playback: PlaybackUiState,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (TrackMetadata) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onApplyEqPreset: (String) -> Unit,
    onSetEqBand: (Int, Int) -> Unit,
    onJumpToQueueIndex: (Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
) {
    val track = playback.currentTrack ?: return
    var activeTab by remember { mutableStateOf("PLAYER") } // PLAYER | LYRICS | QUEUE | EQ

    Surface(
        color = CanvasBlack,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("full_screen_player"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Close player", tint = PrimaryInk)
                }
                Text(
                    text = "NOW PLAYING",
                    style = MaterialTheme.typography.labelMedium,
                    color = LuminousLavender,
                )
                Row {
                    IconButton(
                        onClick = { activeTab = if (activeTab == "LYRICS") "PLAYER" else "LYRICS" },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Lyrics,
                            contentDescription = "Lyrics",
                            tint = if (activeTab == "LYRICS") ElectricViolet else SecondaryInk,
                        )
                    }
                    IconButton(
                        onClick = { activeTab = if (activeTab == "EQ") "PLAYER" else "EQ" },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Equalizer,
                            contentDescription = "Equalizer",
                            tint = if (activeTab == "EQ") ElectricViolet else SecondaryInk,
                        )
                    }
                    IconButton(
                        onClick = { activeTab = if (activeTab == "QUEUE") "PLAYER" else "QUEUE" },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.QueueMusic,
                            contentDescription = "Queue",
                            tint = if (activeTab == "QUEUE") ElectricViolet else SecondaryInk,
                        )
                    }
                }
            }

            when (activeTab) {
                "LYRICS" -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 16.dp),
                    ) {
                        Text("Lyrics — ${track.title}", style = MaterialTheme.typography.titleLarge, color = PrimaryInk)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = track.lyrics.ifBlank { "No lyrics attached to this track yet. Edit track metadata in My Library to add lyrics." },
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (track.lyrics.isBlank()) SecondaryInk else PrimaryInk,
                        )
                    }
                }

                "QUEUE" -> {
                    Text(
                        text = "Playback Queue (${playback.queue.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = PrimaryInk,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        itemsIndexed(playback.queue) { index, qTrack ->
                            val isCurrent = index == playback.currentIndex
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isCurrent) VioletWash else StudioSurface)
                                    .clickable { onJumpToQueueIndex(index) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isCurrent) LuminousLavender else MutedInk,
                                    modifier = Modifier.width(26.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        qTrack.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isCurrent) LuminousLavender else PrimaryInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(qTrack.artist, style = MaterialTheme.typography.bodyMedium, color = SecondaryInk)
                                }
                                if (!isCurrent) {
                                    IconButton(onClick = { onRemoveFromQueue(index) }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove from queue", tint = SecondaryInk)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }
                }

                "EQ" -> {
                    EqualizerPanel(
                        playback = playback,
                        onApplyEqPreset = onApplyEqPreset,
                        onSetEqBand = onSetEqBand,
                        onSetSpeed = onSetSpeed,
                        modifier = Modifier.weight(1f),
                    )
                }

                else -> {
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_album_vinyl),
                            contentDescription = "Album artwork for ${track.title}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(260.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .border(1.dp, ConsoleBorder, RoundedCornerShape(24.dp)),
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = PrimaryInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${track.artist} · ${track.album}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = { onToggleFavorite(track) }, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = if (track.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (track.favorite) SignalRed else SecondaryInk,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val duration = playback.durationMs.coerceAtLeast(1L)
            Slider(
                value = playback.positionMs.toFloat().coerceIn(0f, duration.toFloat()),
                onValueChange = { onSeekTo(it.toLong()) },
                valueRange = 0f..duration.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = LuminousLavender,
                    activeTrackColor = ElectricViolet,
                    inactiveTrackColor = ConsoleBorder,
                ),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(formatMillis(playback.positionMs), style = MaterialTheme.typography.labelMedium, color = SecondaryInk)
                Text("${playback.playbackSpeed}x · EQ: ${playback.activeEqPreset}", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan)
                Text(formatMillis(playback.durationMs), style = MaterialTheme.typography.labelMedium, color = SecondaryInk)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onToggleShuffle, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (playback.shuffleEnabled) ElectricViolet else SecondaryInk,
                    )
                }
                IconButton(onClick = onSkipPrevious, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = PrimaryInk, modifier = Modifier.size(34.dp))
                }
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(CircleShape)
                        .background(ElectricViolet)
                        .clickable(onClick = onTogglePlayPause)
                        .testTag("full_player_play_pause"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playback.isPlaying) "Pause" else "Play",
                        tint = PrimaryInk,
                        modifier = Modifier.size(36.dp),
                    )
                }
                IconButton(onClick = onSkipNext, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = PrimaryInk, modifier = Modifier.size(34.dp))
                }
                IconButton(onClick = onCycleRepeat, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = if (playback.repeatMode == RepeatModeState.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Repeat",
                        tint = if (playback.repeatMode != RepeatModeState.OFF) ElectricViolet else SecondaryInk,
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EqualizerPanel(
    playback: PlaybackUiState,
    onApplyEqPreset: (String) -> Unit,
    onSetEqBand: (Int, Int) -> Unit,
    onSetSpeed: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("5-Band Equalizer & Presets", style = MaterialTheme.typography.titleLarge, color = PrimaryInk)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IntraverseSeedData.EQ_PRESETS.forEach { preset ->
                val selected = playback.activeEqPreset == preset.name
                FilterChip(
                    selected = selected,
                    onClick = { onApplyEqPreset(preset.name) },
                    label = { Text(preset.name, style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VioletWash,
                        selectedLabelColor = LuminousLavender,
                    ),
                )
            }
        }

        Surface(
            color = ElevatedConsole,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, ConsoleBorder, RoundedCornerShape(14.dp)),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                playback.eqBandLevelsMb.forEachIndexed { idx, levelMb ->
                    val freq = playback.eqBandFrequenciesHz.getOrElse(idx) { 1000 }
                    val freqLabel = if (freq >= 1000) "${freq / 1000}kHz" else "${freq}Hz"
                    val db = levelMb / 100f
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(freqLabel, style = MaterialTheme.typography.labelMedium, color = TelemetryCyan, modifier = Modifier.width(56.dp))
                        Slider(
                            value = levelMb.toFloat(),
                            onValueChange = { onSetEqBand(idx, it.toInt()) },
                            valueRange = playback.eqMinMb.toFloat()..playback.eqMaxMb.toFloat(),
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(thumbColor = LuminousLavender, activeTrackColor = ElectricViolet),
                        )
                        Text("%+.1fdB".format(db), style = MaterialTheme.typography.labelSmall, color = SecondaryInk, modifier = Modifier.width(54.dp))
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Speed, contentDescription = null, tint = LuminousLavender)
            Text("Playback Speed: ${"%.2f".format(playback.playbackSpeed)}x", style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0.75f, 0.9f, 1.0f, 1.15f, 1.25f, 1.5f).forEach { spd ->
                FilterChip(
                    selected = kotlin.math.abs(playback.playbackSpeed - spd) < 0.02f,
                    onClick = { onSetSpeed(spd) },
                    label = { Text("${spd}x") },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerBottomSheet(
    playback: PlaybackUiState,
    onDismiss: () -> Unit,
    onApplyEqPreset: (String) -> Unit,
    onSetEqBand: (Int, Int) -> Unit,
    onSetSpeed: (Float) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StudioSurface,
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Audio Engine & Equalizer", style = MaterialTheme.typography.headlineMedium, color = PrimaryInk)
                TextButton(onClick = onDismiss) { Text("Done", color = LuminousLavender) }
            }
            EqualizerPanel(playback, onApplyEqPreset, onSetEqBand, onSetSpeed)
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

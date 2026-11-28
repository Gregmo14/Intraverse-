package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TouchApp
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.model.IntraverseSeedData
import com.example.data.model.LyricRevision
import com.example.data.model.MetronomeUiState
import com.example.data.model.QuickRecordUiState
import com.example.data.model.SongwritingProject
import com.example.data.model.TakeType
import com.example.ui.components.formatMillis
import com.example.ui.theme.CanvasBlack
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.ConsoleCard
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ElevatedConsole
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.LuminousLavender
import com.example.ui.theme.MutedInk
import com.example.ui.theme.PrimaryInk
import com.example.ui.theme.RecordingAmber
import com.example.ui.theme.SecondaryInk
import com.example.ui.theme.SignalRed
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.VioletWash
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusModeScreen(
    project: SongwritingProject?,
    revisions: List<LyricRevision>,
    metronome: MetronomeUiState,
    quickRecord: QuickRecordUiState,
    onExitFocusMode: () -> Unit,
    onSaveLyricsRevision: (projectId: String, label: String, lyricsText: String, changeNote: String) -> Unit,
    onToggleMetronome: () -> Unit,
    onSetMetronomeBpm: (Int) -> Unit,
    onSetTimeSignature: (Int, Int) -> Unit,
    onTapTempo: () -> Unit,
    onSelectTakeType: (TakeType) -> Unit,
    onStartQuickRecord: (String) -> Unit,
    onStopAndSaveRecord: (String, String) -> Unit,
    onCreateScratchProjectIfMissing: (String, String) -> Unit,
) {
    BackHandler { onExitFocusMode() }

    val context = LocalContext.current
    var draftLyrics by remember(project?.id) { mutableStateOf(project?.currentLyrics ?: "") }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showPrinciplesSheet by remember { mutableStateOf(false) }
    var showSaveTakeDialog by remember { mutableStateOf(false) }
    var metronomeExpanded by remember { mutableStateOf(false) }
    var showPermissionDeniedBanner by remember { mutableStateOf(false) }

    val activeProjectId = project?.id ?: "scratch_focus"

    val recordPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            showPermissionDeniedBanner = false
            onStartQuickRecord(activeProjectId)
        } else {
            showPermissionDeniedBanner = true
        }
    }

    val wordCount = remember(draftLyrics) {
        draftLyrics.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }
    val lineCount = remember(draftLyrics) {
        if (draftLyrics.isBlank()) 0 else draftLyrics.lines().count { it.isNotBlank() }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .testTag("focus_mode_screen"),
    ) {
        val density = LocalDensity.current
        val maxWidthPx = with(density) { maxWidth.toPx() }
        val maxHeightPx = with(density) { maxHeight.toPx() }
        var widgetOffsetX by remember { mutableFloatStateOf(with(density) { 16.dp.toPx() }) }
        var widgetOffsetY by remember { mutableFloatStateOf(with(density) { 86.dp.toPx() }) }

        Column(modifier = Modifier.fillMaxSize()) {
            // Minimalist distraction-free top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    IconButton(
                        onClick = onExitFocusMode,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("focus_exit_button"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Exit Focus Mode",
                            tint = PrimaryInk,
                        )
                    }
                    Column {
                        Text(
                            text = project?.title ?: "Quick Sketchpad",
                            style = MaterialTheme.typography.titleMedium,
                            color = PrimaryInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "$wordCount words · $lineCount lines · v${revisions.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryInk,
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showPrinciplesSheet = !showPrinciplesSheet },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("focus_principles_button"),
                    ) {
                        Icon(
                            Icons.Rounded.Lightbulb,
                            contentDescription = "Lyric guidelines",
                            tint = if (showPrinciplesSheet) RecordingAmber else SecondaryInk,
                        )
                    }
                    Button(
                        onClick = {
                            if (project == null) {
                                onCreateScratchProjectIfMissing("Untitled Focus Sketch", draftLyrics)
                            } else {
                                showSaveDialog = true
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet, contentColor = PrimaryInk),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("focus_save_revision_button"),
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save v${revisions.size + 1}", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            AnimatedVisibility(visible = showPrinciplesSheet) {
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .border(1.dp, ConsoleBorder, RoundedCornerShape(14.dp)),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Lyric Guardrails", style = MaterialTheme.typography.labelMedium, color = RecordingAmber)
                        IntraverseSeedData.LYRIC_WRITING_PRINCIPLES.forEach { principle ->
                            Text("• $principle", style = MaterialTheme.typography.bodyMedium, color = SecondaryInk)
                        }
                    }
                }
            }

            if (showPermissionDeniedBanner) {
                Surface(
                    color = SignalRed.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "Microphone permission is required for Quick-Record takes. Grant RECORD_AUDIO in Android Settings when ready.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PrimaryInk,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            // Minimalist distraction-free lyric editor
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                if (draftLyrics.isEmpty()) {
                    Text(
                        text = "[Verse 1]\nStart writing the way an actual person speaks...\n\nDrag the metronome pill anywhere on screen or tap Quick-Record below to capture vocal & guitar ideas.",
                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 28.sp),
                        color = MutedInk,
                        modifier = Modifier.padding(top = 72.dp, bottom = 140.dp),
                    )
                }
                BasicTextField(
                    value = draftLyrics,
                    onValueChange = { draftLyrics = it },
                    textStyle = TextStyle(
                        color = PrimaryInk,
                        fontSize = 18.sp,
                        lineHeight = 29.sp,
                        fontFamily = MaterialTheme.typography.bodyLarge.fontFamily,
                    ),
                    cursorBrush = SolidColor(ElectricViolet),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 72.dp, bottom = 140.dp)
                        .testTag("focus_lyrics_editor"),
                )
            }

            // Bottom Quick-Record Bar
            Surface(
                color = ElevatedConsole.copy(alpha = 0.96f),
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ConsoleBorder, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (quickRecord.isRecording) {
                        val pulseTransition = rememberInfiniteTransition(label = "rec_pulse")
                        val pulseScale by pulseTransition.animateFloat(
                            initialValue = 0.94f,
                            targetValue = 1.08f,
                            animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse),
                            label = "rec_scale",
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .scale(pulseScale)
                                        .clip(CircleShape)
                                        .background(SignalRed),
                                )
                                Text(
                                    text = "REC ${quickRecord.selectedTakeType.label} · ${formatMillis(quickRecord.elapsedMs)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SignalRed,
                                )
                            }
                            Button(
                                onClick = {
                                    if (project != null) {
                                        showSaveTakeDialog = true
                                    } else {
                                        onStopAndSaveRecord(activeProjectId, "Focus ${quickRecord.selectedTakeType.label} Idea")
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SignalRed, contentColor = PrimaryInk),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("focus_stop_record_button"),
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = "Stop recording")
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Stop & Save")
                            }
                        }
                        LinearProgressIndicator(
                            progress = { quickRecord.amplitudeNormalized.coerceIn(0.05f, 1f) },
                            color = SignalRed,
                            trackColor = ConsoleBorder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(TakeType.VOCAL, TakeType.INSTRUMENTAL).forEach { type ->
                                    FilterChip(
                                        selected = quickRecord.selectedTakeType == type,
                                        onClick = { onSelectTakeType(type) },
                                        label = { Text(type.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = VioletWash,
                                            selectedLabelColor = LuminousLavender,
                                        ),
                                        modifier = Modifier.testTag("focus_take_type_${type.name.lowercase()}"),
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO,
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        onStartQuickRecord(activeProjectId)
                                    } else {
                                        recordPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = RecordingAmber, contentColor = CanvasBlack),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("focus_quick_record_button"),
                            ) {
                                Icon(Icons.Rounded.Mic, contentDescription = "Quick record idea")
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Quick Record", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        // Floating Draggable Metronome Widget
        Surface(
            color = ElevatedConsole.copy(alpha = 0.96f),
            shape = RoundedCornerShape(18.dp),
            tonalElevation = 10.dp,
            modifier = Modifier
                .offset { IntOffset(widgetOffsetX.roundToInt(), widgetOffsetY.roundToInt()) }
                .border(1.dp, if (metronome.isRunning) ElectricViolet else ConsoleBorder, RoundedCornerShape(18.dp))
                .pointerInput(maxWidthPx, maxHeightPx) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val maxW = (maxWidthPx - 220f).coerceAtLeast(100f)
                        val maxH = (maxHeightPx - 220f).coerceAtLeast(100f)
                        widgetOffsetX = (widgetOffsetX + dragAmount.x).coerceIn(0f, maxW)
                        widgetOffsetY = (widgetOffsetY + dragAmount.y).coerceIn(0f, maxH)
                    }
                }
                .testTag("floating_metronome_widget"),
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .width(if (metronomeExpanded) 276.dp else 210.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            Icons.Rounded.DragIndicator,
                            contentDescription = "Drag metronome",
                            tint = SecondaryInk,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "${metronome.bpm} BPM",
                            style = MaterialTheme.typography.titleMedium,
                            color = PrimaryInk,
                        )
                        Text(
                            text = "${metronome.beatsPerMeasure}/${metronome.beatSubdivision}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TelemetryCyan,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleMetronome,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("metronome_toggle_button"),
                        ) {
                            Icon(
                                imageVector = if (metronome.isRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                contentDescription = if (metronome.isRunning) "Stop metronome" else "Start metronome",
                                tint = if (metronome.isRunning) EmeraldActive else LuminousLavender,
                            )
                        }
                        IconButton(
                            onClick = { metronomeExpanded = !metronomeExpanded },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("metronome_expand_button"),
                        ) {
                            Icon(
                                imageVector = if (metronomeExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = "Toggle metronome controls",
                                tint = SecondaryInk,
                            )
                        }
                    }
                }

                // Pulsing beat dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    for (beat in 1..metronome.beatsPerMeasure) {
                        val isCurrent = metronome.isRunning && metronome.currentBeat == beat
                        val dotColor = when {
                            isCurrent && beat == 1 -> RecordingAmber
                            isCurrent -> ElectricViolet
                            else -> ConsoleBorder
                        }
                        Box(
                            modifier = Modifier
                                .size(if (isCurrent) 11.dp else 8.dp)
                                .clip(CircleShape)
                                .background(dotColor),
                        )
                    }
                }

                AnimatedVisibility(visible = metronomeExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            IconButton(
                                onClick = { onSetMetronomeBpm(metronome.bpm - 1) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("metronome_bpm_minus"),
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease BPM", tint = PrimaryInk)
                            }
                            Slider(
                                value = metronome.bpm.toFloat(),
                                onValueChange = { onSetMetronomeBpm(it.roundToInt()) },
                                valueRange = 40f..240f,
                                colors = SliderDefaults.colors(
                                    thumbColor = ElectricViolet,
                                    activeTrackColor = ElectricViolet,
                                ),
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { onSetMetronomeBpm(metronome.bpm + 1) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("metronome_bpm_plus"),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Increase BPM", tint = PrimaryInk)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(
                                onClick = onTapTempo,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .height(42.dp)
                                    .testTag("metronome_tap_tempo"),
                            ) {
                                Icon(Icons.Rounded.TouchApp, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Tap", style = MaterialTheme.typography.labelLarge)
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(4 to 4, 3 to 4, 6 to 8, 5 to 4, 7 to 8).forEach { (num, den) ->
                                    val active = metronome.beatsPerMeasure == num && metronome.beatSubdivision == den
                                    Surface(
                                        color = if (active) VioletWash else ConsoleCard,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .clickable { onSetTimeSignature(num, den) }
                                            .padding(2.dp),
                                    ) {
                                        Text(
                                            text = "$num/$den",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) LuminousLavender else SecondaryInk,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSaveDialog && project != null) {
        var label by remember { mutableStateOf("Focus Draft v${revisions.size + 1}") }
        var changeNote by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = ElevatedConsole,
            title = { Text("Save Immutable Revision", color = PrimaryInk) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Earlier lyric versions are permanently preserved and never overwritten.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryInk,
                    )
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text("Revision Label") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = changeNote,
                        onValueChange = { changeNote = it },
                        label = { Text("What changed? (optional)") },
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveLyricsRevision(project.id, label, draftLyrics, changeNote)
                        showSaveDialog = false
                    },
                ) { Text("Save Revision") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showSaveTakeDialog) {
        var takeTitle by remember {
            mutableStateOf("Focus ${quickRecord.selectedTakeType.label} Take")
        }
        AlertDialog(
            onDismissRequest = { /* Keep prompt until saved */ },
            containerColor = ElevatedConsole,
            title = { Text("Save Recorded Idea", color = PrimaryInk) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Locked as an original take in \"${project?.title ?: "Project"}\" Demos.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryInk,
                    )
                    OutlinedTextField(
                        value = takeTitle,
                        onValueChange = { takeTitle = it },
                        label = { Text("Take Title") },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onStopAndSaveRecord(activeProjectId, takeTitle)
                        showSaveTakeDialog = false
                    },
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Save Take")
                }
            },
        )
    }
}

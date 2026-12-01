package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CarDisposition
import com.example.data.model.CurrencyFormatter
import com.example.data.model.DetectedCarDraft
import com.example.data.model.PackagingType
import com.example.data.model.StorageBin
import com.example.ui.BatchScanUiState
import com.example.ui.components.CameraAndIntentHelper
import com.example.ui.components.PillBadge
import com.example.ui.components.seriesLineColor
import com.example.ui.theme.ChromeBorder
import com.example.ui.theme.DisplaySurface
import com.example.ui.theme.GunmetalCard
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.MutedInk
import com.example.ui.theme.PitAsphalt
import com.example.ui.theme.PrimaryInk
import com.example.ui.theme.SecondaryInk
import com.example.ui.theme.SignalCoral
import com.example.ui.theme.SpectraBlue
import com.example.ui.theme.SpectraBlueSoft
import com.example.ui.theme.SpectraGold
import com.example.ui.theme.TrackOrange
import com.example.ui.theme.TrackOrangeSoft

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScannerScreen(
    batchScanState: BatchScanUiState,
    isSavingBatch: Boolean,
    bins: List<StorageBin>,
    onScanPhoto: (Uri, PackagingType?) -> Unit,
    onScanTextBatch: (String, PackagingType) -> Unit,
    onUpdateDraft: (String, (DetectedCarDraft) -> DetectedCarDraft) -> Unit,
    onCommitBatch: (StorageBin?, CarDisposition, String) -> Unit,
    onClearReview: () -> Unit,
) {
    val context = LocalContext.current
    var defaultPackaging by remember { mutableStateOf<PackagingType?>(PackagingType.LOOSE) }
    var textBatchNotes by remember { mutableStateOf("") }
    var showTextPasteBox by remember { mutableStateOf(false) }

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    val takePhotoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = pendingCameraUri
        if (ok && uri != null) {
            onScanPhoto(uri, defaultPackaging)
        }
    }
    val pickPhotoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            onScanPhoto(uri, defaultPackaging)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        when (batchScanState) {
            is BatchScanUiState.Idle, is BatchScanUiState.Error -> {
                LazyColumn(
                    modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item {
                        Surface(
                            color = DisplaySurface,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ChromeBorder, RoundedCornerShape(18.dp)),
                        ) {
                            Column {
                                Image(
                                    painter = painterResource(id = R.drawable.img_scan_flatlay),
                                    contentDescription = "Batch flat-lay scanning guide",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(170.dp),
                                )
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = "AI BATCH PHOTO SCANNER",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TrackOrange,
                                    )
                                    Text(
                                        text = "Photograph 20–50 Cars at Once",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = PrimaryInk,
                                    )
                                    Text(
                                        text = "Lay loose cars out in rows on a table or floor under bright light. Gemini counts every car, spots duplicates you already own, flags rare Treasure Hunts, and marks uncertain cars for underside baseplate verification.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SecondaryInk,
                                    )

                                    Text("Default Packaging Mode", style = MaterialTheme.typography.labelMedium, color = SecondaryInk)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(
                                            selected = defaultPackaging == PackagingType.LOOSE,
                                            onClick = { defaultPackaging = PackagingType.LOOSE },
                                            label = { Text("Loose (Default)") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = TrackOrangeSoft,
                                                selectedLabelColor = TrackOrange,
                                            ),
                                        )
                                        FilterChip(
                                            selected = defaultPackaging == PackagingType.CARDED,
                                            onClick = { defaultPackaging = PackagingType.CARDED },
                                            label = { Text("Carded") },
                                        )
                                        FilterChip(
                                            selected = defaultPackaging == null,
                                            onClick = { defaultPackaging = null },
                                            label = { Text("Mixed") },
                                        )
                                    }

                                    if (batchScanState is BatchScanUiState.Error) {
                                        Surface(
                                            color = SignalCoral.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth().border(1.dp, SignalCoral, RoundedCornerShape(10.dp)),
                                        ) {
                                            Text(
                                                text = batchScanState.message,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SignalCoral,
                                                modifier = Modifier.padding(12.dp),
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Button(
                                            onClick = {
                                                val uri = CameraAndIntentHelper.createCaptureUri(context)
                                                pendingCameraUri = uri
                                                takePhotoLauncher.launch(uri)
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = TrackOrange, contentColor = PrimaryInk),
                                            modifier = Modifier.weight(1f).height(52.dp).testTag("take_batch_photo_button"),
                                        ) {
                                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Snap Batch")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                pickPhotoLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            modifier = Modifier.weight(1f).height(52.dp).testTag("pick_batch_photo_button"),
                                        ) {
                                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Pick Photo")
                                        }
                                    }

                                    TextButton(
                                        onClick = { showTextPasteBox = !showTextPasteBox },
                                        modifier = Modifier.align(Alignment.CenterHorizontally),
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp), tint = SpectraBlue)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (showTextPasteBox) "Hide Quick Text Batch" else "Or Paste / Type a Batch List",
                                            color = SpectraBlue,
                                        )
                                    }

                                    if (showTextPasteBox) {
                                        OutlinedTextField(
                                            value = textBatchNotes,
                                            onValueChange = { textBatchNotes = it },
                                            label = { Text("Paste list (e.g. '4x Datsun 510 blue, 12 loose mainlines, 1 STH Skyline')") },
                                            minLines = 3,
                                            maxLines = 6,
                                            modifier = Modifier.fillMaxWidth().testTag("input_text_batch"),
                                        )
                                        Button(
                                            onClick = {
                                                onScanTextBatch(
                                                    textBatchNotes,
                                                    defaultPackaging ?: PackagingType.LOOSE,
                                                )
                                            },
                                            enabled = textBatchNotes.isNotBlank(),
                                            colors = ButtonDefaults.buttonColors(containerColor = SpectraBlue, contentColor = PitAsphalt),
                                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("run_text_batch_button"),
                                        ) {
                                            Text("Parse & Price Batch with AI", fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4-step workflow explainer
                    item {
                        Surface(
                            color = GunmetalCard,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().border(1.dp, ChromeBorder, RoundedCornerShape(16.dp)),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("HOW BATCH SCANNING HANDLES 1,500 CARS", style = MaterialTheme.typography.labelMedium, color = SecondaryInk)
                                StepRow("1", "Batch Photography", "Spread 20–50 loose cars flat without overlapping and snap one frame.")
                                StepRow("2", "Auto-Count & Duplicates", "AI counts each casting and flags cars you already own so you can stack quantities.")
                                StepRow("3", "Underside Verification", "Uncertain castings get flagged so you can snap the baseplate code in 1 tap.")
                                StepRow("4", "Verified vs Estimated Value", "Values start as conservative AI estimates until you link real sold comps.")
                            }
                        }
                    }
                }
            }

            is BatchScanUiState.Scanning -> {
                Column(
                    modifier = Modifier.widthIn(max = 520.dp).fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    batchScanState.photoUri?.let { uri ->
                        AsyncImage(
                            model = uri,
                            contentDescription = "Scanning batch photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, TrackOrange, RoundedCornerShape(16.dp)),
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                    CircularProgressIndicator(color = TrackOrange, modifier = Modifier.size(44.dp))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(batchScanState.message, style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Identifying castings, variations, and checking duplicates against your garage…",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryInk,
                    )
                }
            }

            is BatchScanUiState.Review -> {
                BatchReviewWorkspace(
                    state = batchScanState,
                    isSaving = isSavingBatch,
                    bins = bins,
                    onUpdateDraft = onUpdateDraft,
                    onCommitBatch = onCommitBatch,
                    onCancel = onClearReview,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BatchReviewWorkspace(
    state: BatchScanUiState.Review,
    isSaving: Boolean,
    bins: List<StorageBin>,
    onUpdateDraft: (String, (DetectedCarDraft) -> DetectedCarDraft) -> Unit,
    onCommitBatch: (StorageBin?, CarDisposition, String) -> Unit,
    onCancel: () -> Unit,
) {
    var selectedBinId by remember { mutableStateOf<String?>(bins.firstOrNull()?.id) }
    var disposition by remember { mutableStateOf(CarDisposition.UNSORTED) }
    var sessionTitle by remember { mutableStateOf("Loose Batch (${state.totalCarsCounted} cars)") }

    val selectedDrafts = state.drafts.filter { it.selected }
    val selectedQty = selectedDrafts.sumOf { it.quantity }
    val selectedValue = selectedDrafts.sumOf { it.totalValueCents }
    val duplicateMatchesCount = selectedDrafts.count { it.matchedExistingCarId != null }

    Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxSize()) {
        // Review Summary Header
        Surface(
            color = DisplaySurface,
            modifier = Modifier.fillMaxWidth().border(1.dp, ChromeBorder),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "AI COUNTED $selectedQty CARS · ${CurrencyFormatter.formatCents(selectedValue)} EST",
                            style = MaterialTheme.typography.labelMedium,
                            color = SpectraGold,
                        )
                        Text(
                            text = state.sceneSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryInk,
                        )
                    }
                    IconButton(onClick = onCancel, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Discard scan", tint = SecondaryInk)
                    }
                }

                if (duplicateMatchesCount > 0) {
                    PillBadge(
                        text = "$duplicateMatchesCount DUPLICATE MATCH${if (duplicateMatchesCount == 1) "" else "ES"} DETECTED IN GARAGE",
                        accent = SpectraBlue,
                        background = SpectraBlueSoft,
                    )
                }

                OutlinedTextField(
                    value = sessionTitle,
                    onValueChange = { sessionTitle = it },
                    label = { Text("Batch Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (bins.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = selectedBinId == null,
                            onClick = { selectedBinId = null },
                            label = { Text("No Bin") },
                        )
                        bins.forEach { bin ->
                            FilterChip(
                                selected = selectedBinId == bin.id,
                                onClick = { selectedBinId = bin.id },
                                label = { Text(bin.name) },
                            )
                        }
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CarDisposition.entries.forEach { disp ->
                        FilterChip(
                            selected = disposition == disp,
                            onClick = { disposition = disp },
                            label = { Text(disp.label) },
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(state.drafts, key = { it.draftId }) { draft ->
                Surface(
                    color = GunmetalCard,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (draft.matchedExistingCarId != null) SpectraBlue.copy(alpha = 0.6f) else ChromeBorder,
                            RoundedCornerShape(14.dp),
                        ),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = draft.selected,
                                onCheckedChange = { checked ->
                                    onUpdateDraft(draft.draftId) { it.copy(selected = checked) }
                                },
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(draft.castingName, style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                                val sub = listOfNotNull(
                                    draft.make.takeIf { it.isNotBlank() },
                                    draft.series.takeIf { it.isNotBlank() },
                                    draft.releaseYear?.toString(),
                                    draft.color.takeIf { it.isNotBlank() },
                                ).joinToString(" · ")
                                if (sub.isNotBlank()) {
                                    Text(sub, style = MaterialTheme.typography.bodySmall, color = SecondaryInk)
                                }
                            }
                            Text(
                                text = CurrencyFormatter.formatCents(draft.totalValueCents),
                                style = MaterialTheme.typography.titleMedium,
                                color = SpectraGold,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            PillBadge(draft.seriesLine.shortTag, seriesLineColor(draft.seriesLine))
                            PillBadge(draft.packagingType.label, SpectraBlue)
                            PillBadge("EST", SpectraGold)
                            if (draft.needsVerification) {
                                PillBadge("VERIFY BASEPLATE", TrackOrange, TrackOrangeSoft)
                            }
                        }

                        if (draft.aiConfidenceNote.isNotBlank()) {
                            Text(draft.aiConfidenceNote, style = MaterialTheme.typography.bodySmall, color = MutedInk)
                        }

                        if (draft.matchedExistingCarId != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(SpectraBlueSoft)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Duplicate match (own ×${draft.matchedExistingQuantity}) · Stack?",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SpectraBlue,
                                    modifier = Modifier.weight(1f),
                                )
                                Switch(
                                    checked = draft.stackIntoExisting,
                                    onCheckedChange = { stack ->
                                        onUpdateDraft(draft.draftId) { it.copy(stackIntoExisting = stack) }
                                    },
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(DisplaySurface)
                                    .border(1.dp, ChromeBorder, RoundedCornerShape(10.dp)),
                            ) {
                                IconButton(
                                    onClick = {
                                        onUpdateDraft(draft.draftId) {
                                            it.copy(quantity = (it.quantity - 1).coerceAtLeast(1))
                                        }
                                    },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease count", tint = PrimaryInk, modifier = Modifier.size(18.dp))
                                }
                                Text("×${draft.quantity}", style = MaterialTheme.typography.labelMedium, color = PrimaryInk)
                                IconButton(
                                    onClick = {
                                        onUpdateDraft(draft.draftId) {
                                            it.copy(quantity = (it.quantity + 1).coerceAtMost(500))
                                        }
                                    },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Increase count", tint = TrackOrange, modifier = Modifier.size(18.dp))
                                }
                            }

                            Text(
                                text = "${CurrencyFormatter.formatCents(draft.unitValueCents)} / car",
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryInk,
                            )
                        }
                    }
                }
            }
        }

        // Sticky Commit Footer
        Surface(
            color = DisplaySurface,
            modifier = Modifier.fillMaxWidth().border(1.dp, ChromeBorder),
        ) {
            Button(
                onClick = {
                    val bin = bins.firstOrNull { it.id == selectedBinId }
                    onCommitBatch(bin, disposition, sessionTitle)
                },
                enabled = !isSaving && selectedQty > 0,
                colors = ButtonDefaults.buttonColors(containerColor = TrackOrange, contentColor = PrimaryInk),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
                    .height(52.dp)
                    .testTag("commit_batch_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = PrimaryInk, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save $selectedQty Cars to Garage", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun StepRow(step: String, title: String, body: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(TrackOrangeSoft)
                .border(1.dp, TrackOrange, RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(step, style = MaterialTheme.typography.labelSmall, color = TrackOrange)
        }
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
            Text(body, style = MaterialTheme.typography.bodySmall, color = SecondaryInk)
        }
    }
}

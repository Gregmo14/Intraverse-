package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.BinType
import com.example.data.model.CarCondition
import com.example.data.model.CarDisposition
import com.example.data.model.CurrencyFormatter
import com.example.data.model.HotWheelsCar
import com.example.data.model.PackagingType
import com.example.data.model.SellingStrategy
import com.example.data.model.SeriesLine
import com.example.data.model.StorageBin
import com.example.data.model.ValueSource
import com.example.ui.AppraisalUiState
import com.example.ui.BaseVerifyUiState
import com.example.ui.theme.ChromeBorder
import com.example.ui.theme.DisplaySurface
import com.example.ui.theme.GunmetalCard
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.MintEmeraldSoft
import com.example.ui.theme.PrimaryInk
import com.example.ui.theme.SecondaryInk
import com.example.ui.theme.SignalCoral
import com.example.ui.theme.SpectraBlue
import com.example.ui.theme.SpectraBlueSoft
import com.example.ui.theme.SpectraGold
import com.example.ui.theme.SpectraGoldSoft
import com.example.ui.theme.TrackOrange
import com.example.ui.theme.TrackOrangeSoft
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CarEditorBottomSheet(
    existingCar: HotWheelsCar?,
    bins: List<StorageBin>,
    baseVerifyState: BaseVerifyUiState,
    appraisalState: AppraisalUiState,
    onDismiss: () -> Unit,
    onVerifyUnderside: (HotWheelsCar, Uri) -> Unit,
    onAppraiseCar: (HotWheelsCar) -> Unit,
    onDeleteCar: ((String) -> Unit)? = null,
    onSave: (
        castingName: String,
        make: String?,
        series: String?,
        seriesLine: SeriesLine,
        releaseYear: Int?,
        color: String?,
        variation: String?,
        baseCode: String?,
        baseVerified: Boolean,
        needsVerification: Boolean,
        packagingType: PackagingType,
        condition: CarCondition,
        disposition: CarDisposition,
        sellingStrategy: SellingStrategy,
        quantity: Int,
        unitValueCents: Long,
        costPaidCents: Long?,
        soldPriceCents: Long?,
        soldQuantity: Int?,
        valueSource: ValueSource,
        compSourceNote: String?,
        bin: StorageBin?,
        notes: String?,
    ) -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var castingName by remember(existingCar?.id) { mutableStateOf(existingCar?.castingName ?: "") }
    var make by remember(existingCar?.id) { mutableStateOf(existingCar?.make ?: "") }
    var series by remember(existingCar?.id) { mutableStateOf(existingCar?.series ?: "") }
    var releaseYearText by remember(existingCar?.id) { mutableStateOf(existingCar?.releaseYear?.toString() ?: "") }
    var color by remember(existingCar?.id) { mutableStateOf(existingCar?.color ?: "") }
    var variation by remember(existingCar?.id) { mutableStateOf(existingCar?.variation ?: "") }
    var baseCode by remember(existingCar?.id) { mutableStateOf(existingCar?.baseCode ?: "") }
    var baseVerified by remember(existingCar?.id) { mutableStateOf(existingCar?.baseVerified ?: false) }
    var needsVerification by remember(existingCar?.id) { mutableStateOf(existingCar?.needsVerification ?: false) }

    var seriesLine by remember(existingCar?.id) { mutableStateOf(existingCar?.seriesLineEnum ?: SeriesLine.MAINLINE) }
    var packagingType by remember(existingCar?.id) { mutableStateOf(existingCar?.packagingTypeEnum ?: PackagingType.LOOSE) }
    var condition by remember(existingCar?.id) { mutableStateOf(existingCar?.conditionEnum ?: CarCondition.GOOD) }
    var disposition by remember(existingCar?.id) { mutableStateOf(existingCar?.dispositionEnum ?: CarDisposition.UNSORTED) }
    var sellingStrategy by remember(existingCar?.id) { mutableStateOf(existingCar?.sellingStrategyEnum ?: SellingStrategy.HOLD_KEEP) }

    var quantityText by remember(existingCar?.id) { mutableStateOf((existingCar?.quantity ?: 1L).toString()) }
    var unitPriceText by remember(existingCar?.id) {
        mutableStateOf(
            String.format(Locale.US, "%.2f", (existingCar?.unitValueCents ?: 150L) / 100.0)
        )
    }
    var costPaidText by remember(existingCar?.id) {
        mutableStateOf(
            existingCar?.costPaidCents?.let { String.format(Locale.US, "%.2f", it / 100.0) } ?: ""
        )
    }
    var soldPriceText by remember(existingCar?.id) {
        mutableStateOf(
            existingCar?.soldPriceCents?.let { String.format(Locale.US, "%.2f", it / 100.0) } ?: ""
        )
    }
    var soldQtyText by remember(existingCar?.id) {
        mutableStateOf(existingCar?.soldQuantity?.takeIf { it > 0 }?.toString() ?: "")
    }
    var valueSource by remember(existingCar?.id) { mutableStateOf(existingCar?.valueSourceEnum ?: ValueSource.ESTIMATED) }
    var compSourceNote by remember(existingCar?.id) { mutableStateOf(existingCar?.compSourceNote ?: "") }
    var selectedBinId by remember(existingCar?.id) { mutableStateOf(existingCar?.binId) }
    var notes by remember(existingCar?.id) { mutableStateOf(existingCar?.notes ?: "") }
    var confirmDelete by remember { mutableStateOf(false) }

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    val takeUndersidePhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val uri = pendingCameraUri
        if (success && uri != null && existingCar != null) {
            onVerifyUnderside(existingCar, uri)
        }
    }
    val pickUndersidePhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null && existingCar != null) {
            onVerifyUnderside(existingCar, uri)
        }
    }

    LaunchedEffect(baseVerifyState, existingCar?.id) {
        val success = baseVerifyState as? BaseVerifyUiState.Success
        if (success != null && existingCar != null && success.carId == existingCar.id) {
            val res = success.result
            castingName = res.castingName
            if (res.make.isNotBlank()) make = res.make
            res.releaseYear?.let { releaseYearText = it.toString() }
            seriesLine = res.seriesLine
            baseCode = listOfNotNull(
                res.baseCode.takeIf { it.isNotBlank() && it != "Unreadable" },
                res.plantLocation.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            baseVerified = true
            needsVerification = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DisplaySurface,
        contentColor = PrimaryInk,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (existingCar == null) "Add Hot Wheels Car" else "Car Details & Valuation",
                style = MaterialTheme.typography.headlineMedium,
                color = PrimaryInk,
            )

            // Underside Baseplate Verification & Market Appraisal Bar (for existing cars)
            if (existingCar != null) {
                Surface(
                    color = GunmetalCard,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ChromeBorder, RoundedCornerShape(14.dp)),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (baseVerified) "BASEPLATE VERIFIED" else "UNDERSIDE BASE VERIFICATION",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (baseVerified) MintEmerald else TrackOrange,
                            )
                            if (baseVerified) {
                                Icon(Icons.Rounded.Verified, contentDescription = "Baseplate verified", tint = MintEmerald, modifier = Modifier.size(18.dp))
                            }
                        }
                        Text(
                            text = "Snap or pick an underside chassis photo to read the stamped casting name, copyright year, plant, and Mattel base code.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryInk,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val uri = CameraAndIntentHelper.createCaptureUri(context)
                                    pendingCameraUri = uri
                                    takeUndersidePhoto.launch(uri)
                                },
                                modifier = Modifier.weight(1f).testTag("verify_base_camera_button"),
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Snap Base")
                            }
                            OutlinedButton(
                                onClick = {
                                    pickUndersidePhoto.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.weight(1f).testTag("verify_base_gallery_button"),
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Pick Base")
                            }
                        }

                        when (baseVerifyState) {
                            is BaseVerifyUiState.Verifying -> {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = TrackOrange)
                                    Text("Reading underside base code…", style = MaterialTheme.typography.bodySmall, color = SecondaryInk)
                                }
                            }
                            is BaseVerifyUiState.Success -> if (baseVerifyState.carId == existingCar.id) {
                                val res = baseVerifyState.result
                                Text(
                                    text = "Confirmed: ${res.castingName} · Base ${res.baseCode} (${res.confidenceNote})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MintEmerald,
                                )
                            }
                            is BaseVerifyUiState.Error -> {
                                Text(baseVerifyState.message, style = MaterialTheme.typography.bodySmall, color = SignalCoral)
                            }
                            BaseVerifyUiState.Idle -> Unit
                        }
                    }
                }

                // Market Comps & AI Appraisal Card
                Surface(
                    color = GunmetalCard,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ChromeBorder, RoundedCornerShape(14.dp)),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("MARKET COMPS & APPRAISAL", style = MaterialTheme.typography.labelMedium, color = SpectraGold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    CameraAndIntentHelper.openEbaySoldComps(
                                        context,
                                        castingName.ifBlank { existingCar.castingName },
                                        color.ifBlank { existingCar.color },
                                        releaseYearText.toLongOrNull() ?: existingCar.releaseYear,
                                    )
                                },
                                modifier = Modifier.weight(1f).testTag("ebay_sold_comps_button"),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("eBay Sold")
                            }
                            OutlinedButton(
                                onClick = { onAppraiseCar(existingCar) },
                                modifier = Modifier.weight(1f).testTag("ai_appraise_button"),
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("AI Range")
                            }
                        }
                        when (appraisalState) {
                            is AppraisalUiState.Loading -> {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = SpectraGold)
                                    Text("Estimating market range…", style = MaterialTheme.typography.bodySmall, color = SecondaryInk)
                                }
                            }
                            is AppraisalUiState.Success -> if (appraisalState.carId == existingCar.id) {
                                val r = appraisalState.result
                                Text(
                                    text = "Range ${CurrencyFormatter.formatCents(r.lowCents)}–${CurrencyFormatter.formatCents(r.highCents)} (Est. ${CurrencyFormatter.formatCents(r.estimatedUnitValueCents)}). ${r.rarityNotes}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SpectraGold,
                                )
                                TextButton(
                                    onClick = {
                                        unitPriceText = String.format(Locale.US, "%.2f", r.estimatedUnitValueCents / 100.0)
                                        valueSource = ValueSource.ESTIMATED
                                        seriesLine = r.seriesLine
                                    },
                                ) {
                                    Text("Apply ${CurrencyFormatter.formatCents(r.estimatedUnitValueCents)} Estimate", color = TrackOrange)
                                }
                            }
                            is AppraisalUiState.Error -> {
                                Text(appraisalState.message, style = MaterialTheme.typography.bodySmall, color = SignalCoral)
                            }
                            AppraisalUiState.Idle -> Unit
                        }
                    }
                }
            }

            OutlinedTextField(
                value = castingName,
                onValueChange = { castingName = it },
                label = { Text("Casting / Model Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("input_casting_name"),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = make,
                    onValueChange = { make = it },
                    label = { Text("Make") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = releaseYearText,
                    onValueChange = { releaseYearText = it.filter { c -> c.isDigit() }.take(4) },
                    label = { Text("Year") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.6f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = color,
                    onValueChange = { color = it },
                    label = { Text("Color / Livery") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = series,
                    onValueChange = { series = it },
                    label = { Text("Series / Mix") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = variation,
                    onValueChange = { variation = it },
                    label = { Text("Variation / Wheels") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = baseCode,
                    onValueChange = { baseCode = it },
                    label = { Text("Base Code") },
                    singleLine = true,
                    modifier = Modifier.weight(0.75f),
                )
            }

            Text("Series / Rarity Tier", style = MaterialTheme.typography.labelMedium, color = SecondaryInk)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SeriesLine.entries.forEach { line ->
                    FilterChip(
                        selected = seriesLine == line,
                        onClick = { seriesLine = line },
                        label = { Text(line.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TrackOrangeSoft,
                            selectedLabelColor = TrackOrange,
                        ),
                    )
                }
            }

            Text("Packaging & Condition", style = MaterialTheme.typography.labelMedium, color = SecondaryInk)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PackagingType.entries.forEach { pkg ->
                    FilterChip(
                        selected = packagingType == pkg,
                        onClick = { packagingType = pkg },
                        label = { Text(pkg.label) },
                    )
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CarCondition.entries.forEach { cond ->
                    FilterChip(
                        selected = condition == cond,
                        onClick = { condition = cond },
                        label = { Text(cond.label) },
                    )
                }
            }

            Text("Sort Disposition & Selling Strategy", style = MaterialTheme.typography.labelMedium, color = SecondaryInk)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CarDisposition.entries.forEach { disp ->
                    FilterChip(
                        selected = disposition == disp,
                        onClick = {
                            disposition = disp
                            if (disp == CarDisposition.KEEP) sellingStrategy = SellingStrategy.HOLD_KEEP
                            else if (disp == CarDisposition.SELL && sellingStrategy == SellingStrategy.HOLD_KEEP) {
                                val cents = CurrencyFormatter.parseDollarsToCents(unitPriceText) ?: 150L
                                sellingStrategy = SellingStrategy.recommendedFor(seriesLine, cents, disp)
                            }
                        },
                        label = { Text(disp.label) },
                    )
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SellingStrategy.entries.forEach { strat ->
                    FilterChip(
                        selected = sellingStrategy == strat,
                        onClick = { sellingStrategy = strat },
                        label = { Text(strat.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SpectraBlueSoft,
                            selectedLabelColor = SpectraBlue,
                        ),
                    )
                }
            }

            HorizontalDivider(color = ChromeBorder)

            Text("Quantity, Valuation & Profit Tracker", style = MaterialTheme.typography.labelMedium, color = SpectraGold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = quantityText,
                    onValueChange = { quantityText = it.filter { c -> c.isDigit() }.take(5) },
                    label = { Text("Qty Owned") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.75f).testTag("input_quantity"),
                )
                OutlinedTextField(
                    value = unitPriceText,
                    onValueChange = { unitPriceText = it },
                    label = { Text("Unit Value ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("input_unit_value"),
                )
            }

            Text("Value Source (Distinguish Verified Comps vs Estimates)", style = MaterialTheme.typography.bodySmall, color = SecondaryInk)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ValueSource.entries.forEach { src ->
                    FilterChip(
                        selected = valueSource == src,
                        onClick = { valueSource = src },
                        label = { Text(src.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (src == ValueSource.VERIFIED_COMP) MintEmeraldSoft else SpectraGoldSoft,
                            selectedLabelColor = if (src == ValueSource.VERIFIED_COMP) MintEmerald else SpectraGold,
                        ),
                    )
                }
            }

            if (valueSource == ValueSource.VERIFIED_COMP) {
                OutlinedTextField(
                    value = compSourceNote,
                    onValueChange = { compSourceNote = it },
                    label = { Text("Comp Source (e.g. eBay Sold Comps 11/28)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = costPaidText,
                    onValueChange = { costPaidText = it },
                    label = { Text("Paid / Unit ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = soldPriceText,
                    onValueChange = { soldPriceText = it },
                    label = { Text("Sold Price ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = soldQtyText,
                    onValueChange = { soldQtyText = it.filter { c -> c.isDigit() }.take(4) },
                    label = { Text("Sold Qty") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.75f),
                )
            }

            if (bins.isNotEmpty()) {
                Text("Storage Bin / Case", style = MaterialTheme.typography.labelMedium, color = SecondaryInk)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedBinId == null,
                        onClick = { selectedBinId = null },
                        label = { Text("Unassigned") },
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

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Collector Notes") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (existingCar != null && onDeleteCar != null) {
                    OutlinedButton(
                        onClick = { confirmDelete = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SignalCoral),
                        modifier = Modifier.height(50.dp).testTag("delete_car_button"),
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete car")
                    }
                }
                Button(
                    onClick = {
                        val qty = (quantityText.toIntOrNull() ?: 1).coerceIn(1, 10000)
                        val unitCents = CurrencyFormatter.parseDollarsToCents(unitPriceText) ?: 150L
                        val costCents = CurrencyFormatter.parseDollarsToCents(costPaidText)
                        val soldCents = CurrencyFormatter.parseDollarsToCents(soldPriceText)
                        val soldQty = soldQtyText.toIntOrNull()?.coerceIn(0, 10000)
                        val binObj = bins.firstOrNull { it.id == selectedBinId }
                        onSave(
                            castingName,
                            make.ifBlank { null },
                            series.ifBlank { null },
                            seriesLine,
                            releaseYearText.toIntOrNull(),
                            color.ifBlank { null },
                            variation.ifBlank { null },
                            baseCode.ifBlank { null },
                            baseVerified,
                            needsVerification,
                            packagingType,
                            condition,
                            disposition,
                            sellingStrategy,
                            qty,
                            unitCents,
                            costCents,
                            soldCents,
                            soldQty,
                            valueSource,
                            compSourceNote.ifBlank { null },
                            binObj,
                            notes.ifBlank { null },
                        )
                    },
                    enabled = castingName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = TrackOrange, contentColor = PrimaryInk),
                    modifier = Modifier.weight(1f).height(50.dp).testTag("save_car_button"),
                ) {
                    Text(if (existingCar == null) "Save to Garage" else "Save Changes", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (confirmDelete && existingCar != null && onDeleteCar != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Remove ${existingCar.castingName}?") },
            text = { Text("This will delete this stack (×${existingCar.quantity}) from your garage.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDeleteCar(existingCar.id)
                    },
                ) {
                    Text("Delete", color = SignalCoral)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateBinDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, binType: BinType, locationNote: String?) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var locationNote by remember { mutableStateOf("") }
    var binType by remember { mutableStateOf(BinType.TOTE_BOX) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Storage Bin / Case") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Bin Name *") },
                    placeholder = { Text("e.g. Loose Tote #2, JDM Case") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_bin_name"),
                )
                OutlinedTextField(
                    value = locationNote,
                    onValueChange = { locationNote = it },
                    label = { Text("Location Note") },
                    placeholder = { Text("e.g. Closet top shelf") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Container Type", style = MaterialTheme.typography.labelMedium, color = SecondaryInk)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BinType.entries.forEach { t ->
                        FilterChip(
                            selected = binType == t,
                            onClick = { binType = t },
                            label = { Text(t.label) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name, binType, locationNote.ifBlank { null }) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = TrackOrange),
                modifier = Modifier.testTag("confirm_create_bin_button"),
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

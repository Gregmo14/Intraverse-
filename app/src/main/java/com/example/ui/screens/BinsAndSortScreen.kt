package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CarDisposition
import com.example.data.model.CurrencyFormatter
import com.example.data.model.GarageStats
import com.example.data.model.HotWheelsCar
import com.example.data.model.SellingStrategy
import com.example.data.model.StorageBin
import com.example.ui.components.CameraAndIntentHelper
import com.example.ui.components.PillBadge
import com.example.ui.components.seriesLineColor
import com.example.ui.theme.ChromeBorder
import com.example.ui.theme.DisplaySurface
import com.example.ui.theme.GunmetalCard
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.MintEmeraldSoft
import com.example.ui.theme.MutedInk
import com.example.ui.theme.PitAsphalt
import com.example.ui.theme.PrimaryInk
import com.example.ui.theme.SecondaryInk
import com.example.ui.theme.SignalCoral
import com.example.ui.theme.SpectraBlue
import com.example.ui.theme.SpectraBlueSoft
import com.example.ui.theme.SpectraGold
import com.example.ui.theme.SpectraGoldSoft
import com.example.ui.theme.TrackOrange
import com.example.ui.theme.TrackOrangeSoft

enum class BinsTab(val label: String) {
    SORT_QUEUE("Sort Queue (A/B/C/D)"),
    BINS_AND_PROFIT("Bins & Profit"),
}

@Composable
fun BinsAndSortScreen(
    selectedTab: BinsTab,
    onTabChange: (BinsTab) -> Unit,
    cars: List<HotWheelsCar>,
    bins: List<StorageBin>,
    stats: GarageStats,
    userDisplayName: String,
    userEmail: String,
    onTriageCar: (carId: String, disposition: CarDisposition, strategy: SellingStrategy, bin: StorageBin?) -> Unit,
    onOpenCarEditor: (HotWheelsCar) -> Unit,
    onOpenCreateBin: () -> Unit,
    onCreateStarterBins: () -> Unit,
    onDeleteBin: (String) -> Unit,
    onSignOut: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Top Segmented Switcher
        Surface(
            color = DisplaySurface,
            modifier = Modifier.fillMaxWidth().border(1.dp, ChromeBorder),
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BinsTab.entries.forEach { tab ->
                    val active = selectedTab == tab
                    Surface(
                        color = if (active) TrackOrange else GunmetalCard,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .border(1.dp, if (active) TrackOrange else ChromeBorder, RoundedCornerShape(12.dp))
                            .clickable { onTabChange(tab) }
                            .testTag("bins_tab_${tab.name.lowercase()}"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = PrimaryInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        when (selectedTab) {
            BinsTab.SORT_QUEUE -> RapidSortQueueSection(
                cars = cars,
                bins = bins,
                onTriageCar = onTriageCar,
                onOpenCarEditor = onOpenCarEditor,
            )
            BinsTab.BINS_AND_PROFIT -> BinsAndProfitSection(
                cars = cars,
                bins = bins,
                stats = stats,
                userDisplayName = userDisplayName,
                userEmail = userEmail,
                onOpenCreateBin = onOpenCreateBin,
                onCreateStarterBins = onCreateStarterBins,
                onDeleteBin = onDeleteBin,
                onSignOut = onSignOut,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RapidSortQueueSection(
    cars: List<HotWheelsCar>,
    bins: List<StorageBin>,
    onTriageCar: (carId: String, disposition: CarDisposition, strategy: SellingStrategy, bin: StorageBin?) -> Unit,
    onOpenCarEditor: (HotWheelsCar) -> Unit,
) {
    val context = LocalContext.current
    var queueScopeBinId by remember { mutableStateOf<String?>(null) }
    var includeAlreadySorted by remember { mutableStateOf(false) }
    var skipOffset by remember { mutableIntStateOf(0) }

    val queueCars = remember(cars, queueScopeBinId, includeAlreadySorted) {
        cars.filter { car ->
            val binOk = queueScopeBinId == null || car.binId == queueScopeBinId
            val statusOk = includeAlreadySorted ||
                car.dispositionEnum == CarDisposition.UNSORTED ||
                (car.needsVerification && !car.baseVerified)
            binOk && statusOk
        }.sortedByDescending { it.unitValueCents }
    }

    val currentCar = if (queueCars.isEmpty()) null else queueCars[skipOffset % queueCars.size]
    var targetBinId by remember(currentCar?.id) { mutableStateOf(currentCar?.binId) }

    val groupACount = remember(cars) {
        cars.filter { it.dispositionEnum == CarDisposition.SELL && it.sellingStrategyEnum == SellingStrategy.INDIVIDUAL_LISTING }.sumOf { it.quantity }
    }
    val groupBCount = remember(cars) {
        cars.filter { it.dispositionEnum == CarDisposition.SELL && it.sellingStrategyEnum == SellingStrategy.BULK_LOT }.sumOf { it.quantity }
    }
    val groupCCount = remember(cars) {
        cars.filter { it.dispositionEnum == CarDisposition.KEEP }.sumOf { it.quantity }
    }
    val groupDCount = remember(cars) {
        cars.filter { it.dispositionEnum == CarDisposition.UNSORTED || (it.needsVerification && !it.baseVerified) }.sumOf { it.quantity }
    }

    LazyColumn(
        modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 4-Group Summary Bar (A / B / C / D)
        item {
            Surface(
                color = GunmetalCard,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, ChromeBorder, RoundedCornerShape(16.dp)),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("4-GROUP SORT PROGRESS", style = MaterialTheme.typography.labelMedium, color = SecondaryInk)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GroupPill("A · Single", groupACount, TrackOrange, Modifier.weight(1f))
                        GroupPill("B · Bundle", groupBCount, SpectraBlue, Modifier.weight(1f))
                        GroupPill("C · Keep", groupCCount, MintEmerald, Modifier.weight(1f))
                        GroupPill("D · Research", groupDCount, SpectraGold, Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${queueCars.size} stack${if (queueCars.size == 1) "" else "s"} in queue",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryInk,
                        )
                        TextButton(onClick = { includeAlreadySorted = !includeAlreadySorted }) {
                            Text(
                                text = if (includeAlreadySorted) "Show Research/Unsorted Only" else "Review All Cars",
                                color = SpectraBlue,
                            )
                        }
                    }
                    if (bins.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            FilterChip(
                                selected = queueScopeBinId == null,
                                onClick = { queueScopeBinId = null; skipOffset = 0 },
                                label = { Text("All Bins") },
                            )
                            bins.forEach { bin ->
                                FilterChip(
                                    selected = queueScopeBinId == bin.id,
                                    onClick = { queueScopeBinId = bin.id; skipOffset = 0 },
                                    label = { Text(bin.name) },
                                )
                            }
                        }
                    }
                }
            }
        }

        if (currentCar == null) {
            item {
                Surface(
                    color = GunmetalCard,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, MintEmerald.copy(alpha = 0.5f), RoundedCornerShape(18.dp)),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MintEmerald, modifier = Modifier.size(40.dp))
                        Text("Research / Sort Queue Clear!", style = MaterialTheme.typography.titleLarge, color = PrimaryInk)
                        Text(
                            text = "Every car in this scope has been sorted into Group A (Sell Individually), Group B (Sell in Bundles), or Group C (Keep).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryInk,
                        )
                    }
                }
            }
        } else {
            item {
                val selectedBin = bins.firstOrNull { it.id == targetBinId }
                Surface(
                    color = DisplaySurface,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ChromeBorder, RoundedCornerShape(20.dp))
                        .testTag("sort_queue_active_card"),
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                PillBadge(
                                    text = currentCar.seriesLineEnum.label.uppercase(),
                                    accent = seriesLineColor(currentCar.seriesLineEnum),
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(currentCar.castingName, style = MaterialTheme.typography.headlineMedium, color = PrimaryInk)
                                val details = listOfNotNull(
                                    currentCar.make,
                                    currentCar.series,
                                    currentCar.releaseYear?.toString(),
                                    currentCar.color,
                                    currentCar.variation,
                                ).joinToString(" · ")
                                if (details.isNotBlank()) {
                                    Text(details, style = MaterialTheme.typography.bodyMedium, color = SecondaryInk)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = CurrencyFormatter.formatCents(currentCar.unitValueCents),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = SpectraGold,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "Qty ×${currentCar.quantity} (${CurrencyFormatter.formatCents(currentCar.totalValueCents)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SecondaryInk,
                                )
                            }
                        }

                        if (currentCar.needsVerification && !currentCar.baseVerified) {
                            Surface(
                                color = TrackOrangeSoft,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().border(1.dp, TrackOrange.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                            ) {
                                Text(
                                    text = "Group D Research Flag: Snap underside baseplate or check eBay Sold Comps before deciding to sell.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TrackOrange,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }

                        if (bins.isNotEmpty()) {
                            Text("Assign Bin / Case", style = MaterialTheme.typography.labelMedium, color = SecondaryInk)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                bins.forEach { bin ->
                                    FilterChip(
                                        selected = targetBinId == bin.id,
                                        onClick = { targetBinId = if (targetBinId == bin.id) null else bin.id },
                                        label = { Text(bin.name) },
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onOpenCarEditor(currentCar) },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("sort_verify_edit_button"),
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Verify Base / Edit")
                            }
                            OutlinedButton(
                                onClick = {
                                    CameraAndIntentHelper.openEbaySoldComps(
                                        context,
                                        currentCar.castingName,
                                        currentCar.color,
                                        currentCar.releaseYear,
                                    )
                                },
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("eBay Sold")
                            }
                        }

                        HorizontalDivider(color = ChromeBorder)

                        Text("Assign Group (Sorting First, Never Sell by Mistake)", style = MaterialTheme.typography.labelMedium, color = SecondaryInk)

                        // Group C: Keep (Prominent safe action)
                        Button(
                            onClick = {
                                onTriageCar(currentCar.id, CarDisposition.KEEP, SellingStrategy.HOLD_KEEP, selectedBin)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MintEmerald, contentColor = PitAsphalt),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("triage_group_c_keep"),
                        ) {
                            Text("Group C · Keep in Personal Collection", fontWeight = FontWeight.Bold)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    onTriageCar(currentCar.id, CarDisposition.SELL, SellingStrategy.INDIVIDUAL_LISTING, selectedBin)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = TrackOrange, contentColor = PrimaryInk),
                                modifier = Modifier.weight(1f).height(50.dp).testTag("triage_group_a_single"),
                            ) {
                                Text("Group A · Sell Single", fontWeight = FontWeight.SemiBold)
                            }
                            Button(
                                onClick = {
                                    onTriageCar(currentCar.id, CarDisposition.SELL, SellingStrategy.BULK_LOT, selectedBin)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SpectraBlue, contentColor = PitAsphalt),
                                modifier = Modifier.weight(1f).height(50.dp).testTag("triage_group_b_bundle"),
                            ) {
                                Text("Group B · Bundle", fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            TextButton(
                                onClick = {
                                    onTriageCar(currentCar.id, CarDisposition.UNSORTED, SellingStrategy.HOLD_KEEP, selectedBin)
                                    skipOffset++
                                },
                                modifier = Modifier.testTag("triage_group_d_research"),
                            ) {
                                Text("Keep in Group D (Research)", color = SpectraGold)
                            }
                            TextButton(
                                onClick = { skipOffset++ },
                                modifier = Modifier.testTag("sort_skip_button"),
                            ) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Skip", color = SecondaryInk)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupPill(title: String, count: Long, accent: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Surface(
        color = accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
    ) {
        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(count.toString(), style = MaterialTheme.typography.titleMedium, color = accent, fontWeight = FontWeight.Bold)
            Text(title, style = MaterialTheme.typography.labelSmall, color = PrimaryInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun BinsAndProfitSection(
    cars: List<HotWheelsCar>,
    bins: List<StorageBin>,
    stats: GarageStats,
    userDisplayName: String,
    userEmail: String,
    onOpenCreateBin: () -> Unit,
    onCreateStarterBins: () -> Unit,
    onDeleteBin: (String) -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Selling Lots & Profit Tracker Summary
        item {
            Surface(
                color = DisplaySurface,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, ChromeBorder, RoundedCornerShape(18.dp)),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Sell, contentDescription = null, tint = MintEmerald, modifier = Modifier.size(18.dp))
                        Text("SELLING LOTS & PROFIT TRACKER", style = MaterialTheme.typography.labelMedium, color = MintEmerald)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(color = GunmetalCard, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("GROUP A · SINGLE", style = MaterialTheme.typography.labelSmall, color = TrackOrange)
                                Text(CurrencyFormatter.formatCents(stats.individualListingValueCents), style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                                Text("${stats.individualListingCount} rare / higher value", style = MaterialTheme.typography.bodySmall, color = SecondaryInk)
                            }
                        }
                        Surface(color = GunmetalCard, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("GROUP B · BUNDLES", style = MaterialTheme.typography.labelSmall, color = SpectraBlue)
                                Text(CurrencyFormatter.formatCents(stats.bulkLotValueCents), style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                                Text("${stats.bulkLotCount} ordinary / lot pool", style = MaterialTheme.typography.bodySmall, color = SecondaryInk)
                            }
                        }
                    }
                    HorizontalDivider(color = ChromeBorder)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("TOTAL PAID", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                            Text(CurrencyFormatter.formatCents(stats.totalCostPaidCents), style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                        }
                        Column {
                            Text("SOLD (${stats.totalSoldUnits})", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                            Text(CurrencyFormatter.formatCents(stats.totalSoldRevenueCents), style = MaterialTheme.typography.titleMedium, color = SpectraGold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("NET PROFIT", style = MaterialTheme.typography.labelSmall, color = MutedInk)
                            Text(
                                text = CurrencyFormatter.formatSignedCents(stats.totalRealizedProfitCents),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (stats.totalRealizedProfitCents >= 0L) MintEmerald else SignalCoral,
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            val csv = CameraAndIntentHelper.buildCsvExport(cars)
                            CameraAndIntentHelper.shareInventorySummary(context, csv)
                        },
                        enabled = cars.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("export_csv_button"),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export Inventory & Profit CSV")
                    }
                }
            }
        }

        // Storage Bins Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("STORAGE BINS & CASES (${bins.size})", style = MaterialTheme.typography.labelMedium, color = SecondaryInk)
                Button(
                    onClick = onOpenCreateBin,
                    colors = ButtonDefaults.buttonColors(containerColor = TrackOrange),
                    modifier = Modifier.height(48.dp).testTag("new_bin_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New Bin")
                }
            }
        }

        if (bins.isEmpty()) {
            item {
                Surface(
                    color = GunmetalCard,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, ChromeBorder, RoundedCornerShape(16.dp)),
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("No Storage Bins Yet", style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                        Text(
                            text = "Track which tote, wall case, or sell box holds each of your ~1,500 cars.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryInk,
                        )
                        OutlinedButton(
                            onClick = onCreateStarterBins,
                            modifier = Modifier.height(48.dp).testTag("create_starter_bins_button"),
                        ) {
                            Text("Create 4 Starter Bins")
                        }
                    }
                }
            }
        } else {
            items(bins, key = { it.id }) { bin ->
                val binCars = remember(cars, bin.id) { cars.filter { it.binId == bin.id } }
                val binUnits = remember(binCars) { binCars.sumOf { it.quantity } }
                val binValue = remember(binCars) { binCars.sumOf { it.totalValueCents } }

                Surface(
                    color = GunmetalCard,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, ChromeBorder, RoundedCornerShape(16.dp)),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(TrackOrangeSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = TrackOrange)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(bin.name, style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                            Text(
                                text = listOfNotNull(bin.binTypeEnum.label, bin.locationNote).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryInk,
                            )
                            Text(
                                text = "${binCars.size} castings · $binUnits cars · ${CurrencyFormatter.formatCents(binValue)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SpectraGold,
                            )
                        }
                        IconButton(
                            onClick = { onDeleteBin(bin.id) },
                            modifier = Modifier.size(48.dp).testTag("delete_bin_${bin.id}"),
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete bin", tint = MutedInk)
                        }
                    }
                }
            }
        }

        // Cloud Sync Account Card
        item {
            Surface(
                color = GunmetalCard,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, ChromeBorder, RoundedCornerShape(16.dp)),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = MintEmerald, modifier = Modifier.size(16.dp))
                            Text("CLOUD GARAGE SYNCED", style = MaterialTheme.typography.labelSmall, color = MintEmerald)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(userDisplayName, style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                        if (userEmail.isNotBlank()) {
                            Text(userEmail, style = MaterialTheme.typography.bodySmall, color = SecondaryInk)
                        }
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.height(48.dp).testTag("sign_out_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sign Out")
                    }
                }
            }
        }
    }
}

package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CurrencyFormatter
import com.example.data.model.GarageStats
import com.example.data.model.HotWheelsCar
import com.example.data.model.ScanSession
import com.example.data.model.SeriesLine
import com.example.data.model.StorageBin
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
import com.example.ui.theme.SpectraBlue
import com.example.ui.theme.SpectraBlueSoft
import com.example.ui.theme.SpectraGold
import com.example.ui.theme.SpectraGoldSoft
import com.example.ui.theme.TrackOrange
import com.example.ui.theme.TrackOrangeSoft

@Composable
fun GarageDashboardScreen(
    stats: GarageStats,
    cars: List<HotWheelsCar>,
    bins: List<StorageBin>,
    scanSessions: List<ScanSession>,
    onOpenBatchScanner: () -> Unit,
    onOpenSortQueue: () -> Unit,
    onFilterRareFinds: () -> Unit,
    onFilterNeedsVerification: () -> Unit,
    onFilterDuplicates: () -> Unit,
    onCreateStarterBins: () -> Unit,
    onSelectCar: (HotWheelsCar) -> Unit,
) {
    val tierBreakdown = remember(cars) {
        SeriesLine.entries.mapNotNull { line ->
            val matching = cars.filter { it.seriesLineEnum == line }
            if (matching.isEmpty()) null
            else Triple(
                line,
                matching.sumOf { it.quantity },
                matching.sumOf { it.totalValueCents },
            )
        }.sortedByDescending { it.third }
    }

    val topValuableCars = remember(cars) {
        cars.sortedByDescending { it.unitValueCents }.take(6)
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Live Collection Value Dashboard Hero
            item {
                Surface(
                    color = DisplaySurface,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ChromeBorder, RoundedCornerShape(20.dp)),
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_garage_hero),
                            contentDescription = "Collector display showcase",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .matchParentSize()
                                .alpha(0.26f),
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            PitAsphalt.copy(alpha = 0.55f),
                                            DisplaySurface.copy(alpha = 0.94f),
                                        )
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "LIVE GARAGE VALUE",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TrackOrange,
                                )
                                PillBadge(
                                    text = "${stats.totalCars} CARS · ${stats.uniqueCastings} CASTINGS",
                                    accent = SpectraBlue,
                                    background = SpectraBlueSoft,
                                )
                            }

                            Text(
                                text = CurrencyFormatter.formatCents(stats.totalValueCents),
                                style = MaterialTheme.typography.displayLarge,
                                color = SpectraGold,
                                modifier = Modifier.testTag("dashboard_total_value"),
                            )

                            // Verified Comps vs Estimated split
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    color = MintEmeraldSoft.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("VERIFIED COMPS", style = MaterialTheme.typography.labelSmall, color = MintEmerald)
                                        Text(
                                            text = CurrencyFormatter.formatCents(stats.verifiedValueCents),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = PrimaryInk,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text("${stats.verifiedCarCount} cars", style = MaterialTheme.typography.bodySmall, color = SecondaryInk)
                                    }
                                }
                                Surface(
                                    color = SpectraGoldSoft.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("AI ESTIMATES", style = MaterialTheme.typography.labelSmall, color = SpectraGold)
                                        Text(
                                            text = CurrencyFormatter.formatCents(stats.estimatedValueCents),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = PrimaryInk,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text("${(stats.totalCars - stats.verifiedCarCount).coerceAtLeast(0L)} cars", style = MaterialTheme.typography.bodySmall, color = SecondaryInk)
                                    }
                                }
                            }

                            // Loose / Carded / Duplicate / Rare quick strip
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                MetricMini("Loose", stats.looseCount.toString(), SpectraBlue)
                                MetricMini("Carded", stats.cardedCount.toString(), SpectraGold)
                                MetricMini(
                                    "Duplicates",
                                    stats.duplicateCarsCount.toString(),
                                    TrackOrange,
                                    onClick = onFilterDuplicates,
                                )
                                MetricMini(
                                    "Rare Finds",
                                    stats.rareCount.toString(),
                                    MintEmerald,
                                    onClick = onFilterRareFinds,
                                )
                            }
                        }
                    }
                }
            }

            // 2. Primary Batch Photo Scanner CTA
            item {
                Surface(
                    color = TrackOrangeSoft,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, TrackOrange.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenBatchScanner)
                        .testTag("dashboard_scan_cta"),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(TrackOrange),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.CameraAlt,
                                contentDescription = "Batch photo scanner",
                                tint = PrimaryInk,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "Scan a Batch of 20–50 Loose Cars",
                                style = MaterialTheme.typography.titleMedium,
                                color = PrimaryInk,
                            )
                            Text(
                                text = "Photograph a group, auto-count every casting, detect duplicates, and build your digital garage.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryInk,
                            )
                        }
                    }
                }
            }

            // 3. Action Alerts: Unsorted & Underside Baseplate Verification
            if (stats.unsortedCount > 0L || stats.needsBaseVerificationCount > 0L) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (stats.unsortedCount > 0L) {
                            Surface(
                                color = GunmetalCard,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .border(1.dp, SpectraBlue.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                    .clickable(onClick = onOpenSortQueue)
                                    .testTag("dashboard_sort_alert"),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Rounded.Sort, contentDescription = null, tint = SpectraBlue, modifier = Modifier.size(16.dp))
                                        Text("SORT QUEUE", style = MaterialTheme.typography.labelSmall, color = SpectraBlue)
                                    }
                                    Text("${stats.unsortedCount} Unsorted", style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                                    Text("Tap to triage Keep / Sell", style = MaterialTheme.typography.bodySmall, color = SecondaryInk)
                                }
                            }
                        }
                        if (stats.needsBaseVerificationCount > 0L) {
                            Surface(
                                color = GunmetalCard,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .border(1.dp, TrackOrange.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                    .clickable(onClick = onFilterNeedsVerification)
                                    .testTag("dashboard_verify_alert"),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Rounded.Search, contentDescription = null, tint = TrackOrange, modifier = Modifier.size(16.dp))
                                        Text("BASE CHECK", style = MaterialTheme.typography.labelSmall, color = TrackOrange)
                                    }
                                    Text("${stats.needsBaseVerificationCount} Need Base", style = MaterialTheme.typography.titleMedium, color = PrimaryInk)
                                    Text("Confirm via underside", style = MaterialTheme.typography.bodySmall, color = SecondaryInk)
                                }
                            }
                        }
                    }
                }
            }

            // 4. Selling Strategy & Profit Tracker Card
            item {
                Surface(
                    color = GunmetalCard,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ChromeBorder, RoundedCornerShape(16.dp)),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = MintEmerald, modifier = Modifier.size(18.dp))
                                Text("SELLING STRATEGY & PROFIT", style = MaterialTheme.typography.labelMedium, color = MintEmerald)
                            }
                            if (stats.totalSoldUnits > 0L) {
                                PillBadge(
                                    text = "NET ${CurrencyFormatter.formatSignedCents(stats.totalRealizedProfitCents)}",
                                    accent = if (stats.totalRealizedProfitCents >= 0L) MintEmerald else TrackOrange,
                                )
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                color = DisplaySurface,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("INDIVIDUAL LISTINGS", style = MaterialTheme.typography.labelSmall, color = TrackOrange)
                                    Text(
                                        text = CurrencyFormatter.formatCents(stats.individualListingValueCents),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PrimaryInk,
                                    )
                                    Text("${stats.individualListingCount} higher-value cars", style = MaterialTheme.typography.bodySmall, color = SecondaryInk)
                                }
                            }
                            Surface(
                                color = DisplaySurface,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("BULK LOT POOL", style = MaterialTheme.typography.labelSmall, color = SpectraBlue)
                                    Text(
                                        text = CurrencyFormatter.formatCents(stats.bulkLotValueCents),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PrimaryInk,
                                    )
                                    Text("${stats.bulkLotCount} common mainlines", style = MaterialTheme.typography.bodySmall, color = SecondaryInk)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Paid: ${CurrencyFormatter.formatCents(stats.totalCostPaidCents)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryInk,
                            )
                            Text(
                                text = "Sold (${stats.totalSoldUnits}): ${CurrencyFormatter.formatCents(stats.totalSoldRevenueCents)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryInk,
                            )
                            Text(
                                text = "Profit: ${CurrencyFormatter.formatSignedCents(stats.totalRealizedProfitCents)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (stats.totalRealizedProfitCents >= 0L) MintEmerald else TrackOrange,
                            )
                        }
                    }
                }
            }

            // 5. Empty Garage Onboarding OR Rarity Breakdown
            if (cars.isEmpty()) {
                item {
                    Surface(
                        color = GunmetalCard,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ChromeBorder, RoundedCornerShape(16.dp)),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Rounded.DirectionsCar, contentDescription = null, tint = TrackOrange, modifier = Modifier.size(40.dp))
                            Text("Ready for Your ~1,500 Loose Cars", style = MaterialTheme.typography.titleLarge, color = PrimaryInk)
                            Text(
                                text = "Lay out 20–50 loose cars on a table or mat, snap a batch photo, and let the scanner count, identify, spot duplicates, and build your permanent garage.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SecondaryInk,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = onOpenBatchScanner,
                                    colors = ButtonDefaults.buttonColors(containerColor = TrackOrange),
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Text("Start First Scan")
                                }
                                if (bins.isEmpty()) {
                                    OutlinedButton(
                                        onClick = onCreateStarterBins,
                                        modifier = Modifier.weight(1f).height(48.dp),
                                    ) {
                                        Text("Add Starter Bins")
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Rarity Breakdown Bars
                if (tierBreakdown.isNotEmpty()) {
                    item {
                        Surface(
                            color = GunmetalCard,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ChromeBorder, RoundedCornerShape(16.dp)),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("VALUE BY SERIES TIER", style = MaterialTheme.typography.labelMedium, color = SecondaryInk)
                                val maxVal = tierBreakdown.maxOf { it.third }.coerceAtLeast(1L)
                                tierBreakdown.forEach { (line, count, cents) ->
                                    val accent = seriesLineColor(line)
                                    val fraction = (cents.toFloat() / maxVal.toFloat()).coerceIn(0.04f, 1f)
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text("${line.label} ($count)", style = MaterialTheme.typography.bodySmall, color = PrimaryInk)
                                            Text(
                                                CurrencyFormatter.formatCents(cents),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = accent,
                                            )
                                        }
                                        Canvas(modifier = Modifier.fillMaxWidth().height(7.dp)) {
                                            drawRoundRect(
                                                color = DisplaySurface,
                                                cornerRadius = CornerRadius(6f, 6f),
                                                size = size,
                                            )
                                            drawRoundRect(
                                                color = accent,
                                                cornerRadius = CornerRadius(6f, 6f),
                                                size = Size(size.width * fraction, size.height),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Top Valuable Castings
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("TOP VALUABLE CASTINGS", style = MaterialTheme.typography.labelMedium, color = SecondaryInk)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(topValuableCars, key = { it.id }) { car ->
                                Surface(
                                    color = GunmetalCard,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .width(205.dp)
                                        .border(1.dp, ChromeBorder, RoundedCornerShape(14.dp))
                                        .clickable { onSelectCar(car) },
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            PillBadge(car.seriesLineEnum.shortTag, seriesLineColor(car.seriesLineEnum))
                                            Text(
                                                CurrencyFormatter.formatCents(car.unitValueCents),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = SpectraGold,
                                            )
                                        }
                                        Text(
                                            text = car.castingName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = PrimaryInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "×${car.quantity} · ${car.packagingTypeEnum.label}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SecondaryInk,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recent Scan Batches
            if (scanSessions.isNotEmpty()) {
                item {
                    Surface(
                        color = GunmetalCard,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ChromeBorder, RoundedCornerShape(16.dp)),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("RECENT SCAN BATCHES", style = MaterialTheme.typography.labelMedium, color = SecondaryInk)
                            scanSessions.take(4).forEach { session ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(session.title, style = MaterialTheme.typography.bodyMedium, color = PrimaryInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        session.binName?.let {
                                            Text("Bin: $it", style = MaterialTheme.typography.bodySmall, color = MutedInk)
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("${session.totalCounted} cars", style = MaterialTheme.typography.labelMedium, color = SpectraBlue)
                                        Text(
                                            CurrencyFormatter.formatCents(session.totalEstimatedValueCents),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SpectraGold,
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
}

@Composable
private fun MetricMini(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
    onClick: (() -> Unit)? = null,
) {
    Column(
        horizontalAlignment = Alignment.Start,
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick).padding(4.dp) else Modifier.padding(4.dp),
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = color, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.bodySmall, color = SecondaryInk)
    }
}

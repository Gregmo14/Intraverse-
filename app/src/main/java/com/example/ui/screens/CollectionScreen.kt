package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CarDisposition
import com.example.data.model.CurrencyFormatter
import com.example.data.model.HotWheelsCar
import com.example.data.model.PackagingType
import com.example.data.model.SellingStrategy
import com.example.data.model.SortOption
import com.example.data.model.StorageBin
import com.example.data.model.ValueSource
import com.example.ui.components.CarInventoryCard
import com.example.ui.theme.ChromeBorder
import com.example.ui.theme.DisplaySurface
import com.example.ui.theme.GunmetalCard
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.MintEmeraldSoft
import com.example.ui.theme.PrimaryInk
import com.example.ui.theme.SecondaryInk
import com.example.ui.theme.SpectraBlue
import com.example.ui.theme.SpectraBlueSoft
import com.example.ui.theme.SpectraGold
import com.example.ui.theme.TrackOrange
import com.example.ui.theme.TrackOrangeSoft

enum class CollectionFilter(val label: String) {
    ALL("All"),
    GROUP_A_INDIVIDUAL("A: Sell Single"),
    GROUP_B_BULK("B: Sell Bundle"),
    GROUP_C_KEEP("C: Keep"),
    GROUP_D_RESEARCH("D: Research"),
    RARE_FINDS("Rare Finds"),
    NEEDS_BASE_CHECK("Needs Base Check"),
    DUPLICATES("Duplicates (×2+)"),
    LOOSE("Loose"),
    CARDED("Carded"),
    VERIFIED_VALUE("Verified $"),
    ESTIMATED_VALUE("Est $"),
    SOLD_ITEMS("Sold"),
}

@Composable
fun CollectionScreen(
    cars: List<HotWheelsCar>,
    bins: List<StorageBin>,
    activeFilter: CollectionFilter,
    onFilterChange: (CollectionFilter) -> Unit,
    onSelectCar: (HotWheelsCar) -> Unit,
    onVerifyBaseForCar: (HotWheelsCar) -> Unit,
    onIncrementQty: (HotWheelsCar) -> Unit,
    onDecrementQty: (HotWheelsCar) -> Unit,
    onAddManualCar: () -> Unit,
    onOpenScanner: () -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedBinId by remember { mutableStateOf<String?>(null) }
    var sortOption by remember { mutableStateOf(SortOption.TOTAL_VALUE_DESC) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    val filteredCars = remember(cars, searchQuery, activeFilter, selectedBinId, sortOption) {
        val q = searchQuery.trim().lowercase()
        val matched = cars.filter { car ->
            val matchesQuery = q.isEmpty() || listOfNotNull(
                car.castingName,
                car.make,
                car.series,
                car.color,
                car.variation,
                car.baseCode,
                car.binName,
                car.notes,
            ).any { it.lowercase().contains(q) }

            val matchesBin = selectedBinId == null || car.binId == selectedBinId

            val matchesFilter = when (activeFilter) {
                CollectionFilter.ALL -> true
                CollectionFilter.GROUP_A_INDIVIDUAL ->
                    car.dispositionEnum == CarDisposition.SELL &&
                        car.sellingStrategyEnum == SellingStrategy.INDIVIDUAL_LISTING
                CollectionFilter.GROUP_B_BULK ->
                    car.dispositionEnum == CarDisposition.SELL &&
                        car.sellingStrategyEnum == SellingStrategy.BULK_LOT
                CollectionFilter.GROUP_C_KEEP -> car.dispositionEnum == CarDisposition.KEEP
                CollectionFilter.GROUP_D_RESEARCH ->
                    car.dispositionEnum == CarDisposition.UNSORTED ||
                        (car.needsVerification && !car.baseVerified)
                CollectionFilter.RARE_FINDS -> car.rareFindWorthResearch
                CollectionFilter.NEEDS_BASE_CHECK -> car.needsVerification && !car.baseVerified
                CollectionFilter.DUPLICATES -> car.quantity > 1L
                CollectionFilter.LOOSE -> car.packagingTypeEnum == PackagingType.LOOSE
                CollectionFilter.CARDED -> car.packagingTypeEnum == PackagingType.CARDED
                CollectionFilter.VERIFIED_VALUE -> car.valueSourceEnum == ValueSource.VERIFIED_COMP
                CollectionFilter.ESTIMATED_VALUE -> car.valueSourceEnum != ValueSource.VERIFIED_COMP
                CollectionFilter.SOLD_ITEMS -> (car.soldQuantity ?: 0L) > 0L
            }

            matchesQuery && matchesBin && matchesFilter
        }

        when (sortOption) {
            SortOption.TOTAL_VALUE_DESC -> matched.sortedByDescending { it.totalValueCents }
            SortOption.UNIT_VALUE_DESC -> matched.sortedByDescending { it.unitValueCents }
            SortOption.QUANTITY_DESC -> matched.sortedByDescending { it.quantity }
            SortOption.NAME_ASC -> matched.sortedBy { it.castingName.lowercase() }
            SortOption.YEAR_DESC -> matched.sortedByDescending { it.releaseYear ?: 0L }
            SortOption.NEWEST -> matched.sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    }

    val totalUnits = remember(filteredCars) { filteredCars.sumOf { it.quantity } }
    val totalCents = remember(filteredCars) { filteredCars.sumOf { it.totalValueCents } }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxSize()) {
            // Search + Sort Header
            Surface(
                color = DisplaySurface,
                modifier = Modifier.fillMaxWidth().border(1.dp, ChromeBorder),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search casting, color, series, bin…") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("collection_search_input"),
                        )

                        Box {
                            IconButton(
                                onClick = { sortMenuExpanded = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(GunmetalCard, RoundedCornerShape(12.dp))
                                    .border(1.dp, ChromeBorder, RoundedCornerShape(12.dp))
                                    .testTag("collection_sort_button"),
                            ) {
                                Icon(Icons.Rounded.SwapVert, contentDescription = "Sort collection", tint = PrimaryInk)
                            }
                            DropdownMenu(
                                expanded = sortMenuExpanded,
                                onDismissRequest = { sortMenuExpanded = false },
                            ) {
                                SortOption.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = option.label,
                                                color = if (sortOption == option) TrackOrange else PrimaryInk,
                                                fontWeight = if (sortOption == option) FontWeight.SemiBold else FontWeight.Normal,
                                            )
                                        },
                                        onClick = {
                                            sortOption = option
                                            sortMenuExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                    }

                    // Filter Chips Row (including Groups A / B / C / D)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CollectionFilter.entries.forEach { filter ->
                            val selected = activeFilter == filter
                            FilterChip(
                                selected = selected,
                                onClick = { onFilterChange(filter) },
                                label = { Text(filter.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = when (filter) {
                                        CollectionFilter.GROUP_C_KEEP, CollectionFilter.VERIFIED_VALUE -> MintEmeraldSoft
                                        CollectionFilter.GROUP_B_BULK, CollectionFilter.DUPLICATES -> SpectraBlueSoft
                                        else -> TrackOrangeSoft
                                    },
                                    selectedLabelColor = when (filter) {
                                        CollectionFilter.GROUP_C_KEEP, CollectionFilter.VERIFIED_VALUE -> MintEmerald
                                        CollectionFilter.GROUP_B_BULK, CollectionFilter.DUPLICATES -> SpectraBlue
                                        else -> TrackOrange
                                    },
                                ),
                                modifier = Modifier.testTag("filter_${filter.name.lowercase()}"),
                            )
                        }
                    }

                    // Optional Bin Filter Row
                    if (bins.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            FilterChip(
                                selected = selectedBinId == null,
                                onClick = { selectedBinId = null },
                                label = { Text("All Bins") },
                            )
                            bins.forEach { bin ->
                                FilterChip(
                                    selected = selectedBinId == bin.id,
                                    onClick = { selectedBinId = if (selectedBinId == bin.id) null else bin.id },
                                    label = { Text(bin.name) },
                                )
                            }
                        }
                    }

                    // Live Filtered Totals Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${filteredCars.size} casting${if (filteredCars.size == 1) "" else "s"} · $totalUnits car${if (totalUnits == 1L) "" else "s"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryInk,
                        )
                        Text(
                            text = CurrencyFormatter.formatCents(totalCents),
                            style = MaterialTheme.typography.labelMedium,
                            color = SpectraGold,
                        )
                    }
                }
            }

            if (filteredCars.isEmpty()) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        color = GunmetalCard,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, ChromeBorder, RoundedCornerShape(18.dp)),
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Rounded.DirectionsCar, contentDescription = null, tint = TrackOrange, modifier = Modifier.size(38.dp))
                            Text(
                                text = if (cars.isEmpty()) "Your Garage Is Empty" else "No Matching Cars",
                                style = MaterialTheme.typography.titleLarge,
                                color = PrimaryInk,
                            )
                            Text(
                                text = if (cars.isEmpty()) {
                                    "Snap a photo of 20–50 loose cars or add a casting manually to start tracking quantities and value."
                                } else {
                                    "Clear the active filter or search term to view the rest of your collection."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = SecondaryInk,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (cars.isEmpty()) {
                                    Button(
                                        onClick = onOpenScanner,
                                        colors = ButtonDefaults.buttonColors(containerColor = TrackOrange),
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Text("Open Scanner")
                                    }
                                } else {
                                    TextButton(
                                        onClick = {
                                            searchQuery = ""
                                            selectedBinId = null
                                            onFilterChange(CollectionFilter.ALL)
                                        },
                                    ) {
                                        Text("Reset Filters", color = TrackOrange)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filteredCars, key = { it.id }) { car ->
                        CarInventoryCard(
                            car = car,
                            onClick = { onSelectCar(car) },
                            onIncrementQty = { onIncrementQty(car) },
                            onDecrementQty = { onDecrementQty(car) },
                            onVerifyBaseClick = { onVerifyBaseForCar(car) },
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onAddManualCar,
            containerColor = TrackOrange,
            contentColor = PrimaryInk,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("add_car_fab"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add car manually")
        }
    }
}

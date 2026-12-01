package com.example

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.ai.DiecastAiScanner
import com.example.data.firebase.DiecastRepository
import com.example.data.model.HotWheelsCar
import com.example.data.model.UiState
import com.example.ui.DiecastViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.components.CarEditorBottomSheet
import com.example.ui.components.CreateBinDialog
import com.example.ui.screens.BinsAndSortScreen
import com.example.ui.screens.BinsTab
import com.example.ui.screens.CollectionFilter
import com.example.ui.screens.CollectionScreen
import com.example.ui.screens.GarageDashboardScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.theme.ChromeBorder
import com.example.ui.theme.DiecastVaultTheme
import com.example.ui.theme.DisplaySurface
import com.example.ui.theme.GunmetalCard
import com.example.ui.theme.PitAsphalt
import com.example.ui.theme.PrimaryInk
import com.example.ui.theme.SecondaryInk
import com.example.ui.theme.SignalCoral
import com.example.ui.theme.TrackOrange
import com.example.ui.theme.TrackOrangeSoft
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow

const val ROUTE_GARAGE = "garage"
const val ROUTE_SCANNER = "scanner"
const val ROUTE_COLLECTION = "collection"
const val ROUTE_BINS_SORT = "bins_sort"

private data class DiecastNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String,
)

private val DIECAST_NAV_ITEMS = listOf(
    DiecastNavItem(ROUTE_GARAGE, "Garage", Icons.Rounded.Dashboard, "nav_garage"),
    DiecastNavItem(ROUTE_SCANNER, "Scanner", Icons.Rounded.CameraAlt, "nav_scanner"),
    DiecastNavItem(ROUTE_COLLECTION, "Collection", Icons.Rounded.DirectionsCar, "nav_collection"),
    DiecastNavItem(ROUTE_BINS_SORT, "Sort & Bins", Icons.Rounded.Inventory2, "nav_bins_sort"),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            DiecastVaultTheme {
                DiecastRoot()
            }
        }
    }
}

@Composable
private fun DiecastRoot() {
    val authFlow = remember {
        callbackFlow {
            val auth = Firebase.auth
            val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                trySend(firebaseAuth.currentUser)
            }
            auth.addAuthStateListener(listener)
            trySend(auth.currentUser)
            awaitClose { auth.removeAuthStateListener(listener) }
        }
    }
    val currentUser by authFlow.collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { /* AuthStateListener updates automatically */ })
    } else {
        key(user.uid) {
            DiecastAppShell(user = user)
        }
    }
}

@Composable
private fun DiecastAppShell(user: FirebaseUser) {
    val context = LocalContext.current
    val app = context.applicationContext as Application
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: DiecastViewModel = viewModel(
        key = user.uid,
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                return DiecastViewModel(
                    appContext = app,
                    repository = DiecastRepository(db),
                    aiScanner = DiecastAiScanner(),
                    currentUserId = user.uid,
                ) as T
            }
        },
    )

    val carsState by viewModel.carsState.collectAsStateWithLifecycle()
    val binsState by viewModel.binsState.collectAsStateWithLifecycle()
    val scanSessionsState by viewModel.scanSessionsState.collectAsStateWithLifecycle()
    val garageStats by viewModel.garageStats.collectAsStateWithLifecycle()
    val batchScanState by viewModel.batchScanState.collectAsStateWithLifecycle()
    val baseVerifyState by viewModel.baseVerifyState.collectAsStateWithLifecycle()
    val appraisalState by viewModel.appraisalState.collectAsStateWithLifecycle()
    val isSavingBatch by viewModel.isSavingBatch.collectAsStateWithLifecycle()

    val cars = (carsState as? UiState.Success)?.data.orEmpty()
    val bins = (binsState as? UiState.Success)?.data.orEmpty()
    val scanSessions = (scanSessionsState as? UiState.Success)?.data.orEmpty()

    val isLoadingInitial = carsState is UiState.Loading || binsState is UiState.Loading
    val firstError = listOfNotNull(
        (carsState as? UiState.Error)?.message,
        (binsState as? UiState.Error)?.message,
        (scanSessionsState as? UiState.Error)?.message,
    ).firstOrNull()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.statusMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    var activeFilter by remember { mutableStateOf(CollectionFilter.ALL) }
    var activeBinsTab by remember { mutableStateOf(BinsTab.SORT_QUEUE) }
    var editorOpen by remember { mutableStateOf(false) }
    var editingCarId by remember { mutableStateOf<String?>(null) }
    var showCreateBinDialog by remember { mutableStateOf(false) }

    val editingCar: HotWheelsCar? = remember(cars, editingCarId) {
        editingCarId?.let { id -> cars.firstOrNull { it.id == id } }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_GARAGE

    val navigateTo: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(PitAsphalt),
    ) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = PitAsphalt,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = DisplaySurface,
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ChromeBorder)
                            .navigationBarsPadding(),
                    ) {
                        DIECAST_NAV_ITEMS.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = { Icon(imageVector = item.icon, contentDescription = item.label) },
                                label = {
                                    Text(
                                        text = item.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = TrackOrange,
                                    selectedTextColor = TrackOrange,
                                    indicatorColor = TrackOrangeSoft,
                                    unselectedIconColor = SecondaryInk,
                                    unselectedTextColor = SecondaryInk,
                                ),
                                modifier = Modifier.testTag(item.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = DisplaySurface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .border(1.dp, ChromeBorder),
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        DIECAST_NAV_ITEMS.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = { Icon(imageVector = item.icon, contentDescription = item.label) },
                                label = {
                                    Text(
                                        text = item.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = TrackOrange,
                                    selectedTextColor = TrackOrange,
                                    indicatorColor = TrackOrangeSoft,
                                    unselectedIconColor = SecondaryInk,
                                    unselectedTextColor = SecondaryInk,
                                ),
                                modifier = Modifier.testTag(item.testTag),
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (isLoadingInitial && cars.isEmpty()) {
                        LinearProgressIndicator(
                            color = TrackOrange,
                            trackColor = ChromeBorder,
                            modifier = Modifier.fillMaxWidth().height(2.dp),
                        )
                    }

                    if (firstError != null) {
                        Surface(
                            color = GunmetalCard,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .border(1.dp, SignalCoral.copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.Warning, contentDescription = null, tint = SignalCoral, modifier = Modifier.size(18.dp))
                                Text(
                                    text = firstError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PrimaryInk,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                TextButton(onClick = { signOut(credentialManager, scope) }) {
                                    Text("Switch Account", color = TrackOrange)
                                }
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_GARAGE,
                        ) {
                            composable(ROUTE_GARAGE) {
                                GarageDashboardScreen(
                                    stats = garageStats,
                                    cars = cars,
                                    bins = bins,
                                    scanSessions = scanSessions,
                                    onOpenBatchScanner = { navigateTo(ROUTE_SCANNER) },
                                    onOpenSortQueue = {
                                        activeBinsTab = BinsTab.SORT_QUEUE
                                        navigateTo(ROUTE_BINS_SORT)
                                    },
                                    onFilterRareFinds = {
                                        activeFilter = CollectionFilter.RARE_FINDS
                                        navigateTo(ROUTE_COLLECTION)
                                    },
                                    onFilterNeedsVerification = {
                                        activeFilter = CollectionFilter.NEEDS_BASE_CHECK
                                        navigateTo(ROUTE_COLLECTION)
                                    },
                                    onFilterDuplicates = {
                                        activeFilter = CollectionFilter.DUPLICATES
                                        navigateTo(ROUTE_COLLECTION)
                                    },
                                    onCreateStarterBins = { viewModel.createStarterBins() },
                                    onSelectCar = { car ->
                                        editingCarId = car.id
                                        editorOpen = true
                                    },
                                )
                            }

                            composable(ROUTE_SCANNER) {
                                ScannerScreen(
                                    batchScanState = batchScanState,
                                    isSavingBatch = isSavingBatch,
                                    bins = bins,
                                    onScanPhoto = { uri, defaultPkg ->
                                        viewModel.scanBatchPhoto(uri, defaultPkg)
                                    },
                                    onScanTextBatch = { notes, defaultPkg ->
                                        viewModel.scanBatchText(notes, defaultPkg)
                                    },
                                    onUpdateDraft = { id, transform ->
                                        viewModel.updateDraft(id, transform)
                                    },
                                    onCommitBatch = { bin, disposition, title ->
                                        viewModel.commitBatchToGarage(bin, disposition, title)
                                    },
                                    onClearReview = { viewModel.clearBatchReview() },
                                )
                            }

                            composable(ROUTE_COLLECTION) {
                                CollectionScreen(
                                    cars = cars,
                                    bins = bins,
                                    activeFilter = activeFilter,
                                    onFilterChange = { activeFilter = it },
                                    onSelectCar = { car ->
                                        editingCarId = car.id
                                        editorOpen = true
                                    },
                                    onVerifyBaseForCar = { car ->
                                        editingCarId = car.id
                                        editorOpen = true
                                    },
                                    onIncrementQty = { car -> viewModel.adjustQuantity(car, +1L) },
                                    onDecrementQty = { car -> viewModel.adjustQuantity(car, -1L) },
                                    onAddManualCar = {
                                        editingCarId = null
                                        editorOpen = true
                                    },
                                    onOpenScanner = { navigateTo(ROUTE_SCANNER) },
                                )
                            }

                            composable(ROUTE_BINS_SORT) {
                                BinsAndSortScreen(
                                    selectedTab = activeBinsTab,
                                    onTabChange = { activeBinsTab = it },
                                    cars = cars,
                                    bins = bins,
                                    stats = garageStats,
                                    userDisplayName = user.displayName ?: "Hot Wheels Collector",
                                    userEmail = user.email ?: "",
                                    onTriageCar = { carId, disp, strat, bin ->
                                        viewModel.updateSortTriage(carId, disp, strat, bin)
                                    },
                                    onOpenCarEditor = { car ->
                                        editingCarId = car.id
                                        editorOpen = true
                                    },
                                    onOpenCreateBin = { showCreateBinDialog = true },
                                    onCreateStarterBins = { viewModel.createStarterBins() },
                                    onDeleteBin = { binId -> viewModel.deleteBin(binId) },
                                    onSignOut = { signOut(credentialManager, scope) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (editorOpen) {
        CarEditorBottomSheet(
            existingCar = editingCar,
            bins = bins,
            baseVerifyState = baseVerifyState,
            appraisalState = appraisalState,
            onDismiss = {
                editorOpen = false
                editingCarId = null
                viewModel.clearBaseVerifyState()
                viewModel.clearAppraisalState()
            },
            onVerifyUnderside = { car, uri ->
                viewModel.verifyCarUnderside(car, uri)
            },
            onAppraiseCar = { car ->
                viewModel.appraiseCar(car)
            },
            onDeleteCar = { carId ->
                viewModel.deleteCar(carId)
                editorOpen = false
                editingCarId = null
                viewModel.clearBaseVerifyState()
                viewModel.clearAppraisalState()
            },
            onSave = { castingName, make, series, seriesLine, releaseYear, color, variation, baseCode,
                       baseVerified, needsVerification, packagingType, condition, disposition,
                       sellingStrategy, quantity, unitValueCents, costPaidCents, soldPriceCents,
                       soldQuantity, valueSource, compSourceNote, bin, notes ->
                val targetId = editingCar?.id
                if (targetId == null) {
                    viewModel.createCar(
                        castingName = castingName,
                        make = make,
                        series = series,
                        seriesLine = seriesLine,
                        releaseYear = releaseYear,
                        color = color,
                        variation = variation,
                        baseCode = baseCode,
                        baseVerified = baseVerified,
                        needsVerification = needsVerification,
                        packagingType = packagingType,
                        condition = condition,
                        disposition = disposition,
                        sellingStrategy = sellingStrategy,
                        quantity = quantity,
                        unitValueCents = unitValueCents,
                        costPaidCents = costPaidCents,
                        soldPriceCents = soldPriceCents,
                        soldQuantity = soldQuantity,
                        valueSource = valueSource,
                        compSourceNote = compSourceNote,
                        bin = bin,
                        notes = notes,
                    )
                } else {
                    viewModel.updateCar(
                        carId = targetId,
                        castingName = castingName,
                        make = make,
                        series = series,
                        seriesLine = seriesLine,
                        releaseYear = releaseYear,
                        color = color,
                        variation = variation,
                        baseCode = baseCode,
                        baseVerified = baseVerified,
                        needsVerification = needsVerification,
                        packagingType = packagingType,
                        condition = condition,
                        disposition = disposition,
                        sellingStrategy = sellingStrategy,
                        quantity = quantity,
                        unitValueCents = unitValueCents,
                        costPaidCents = costPaidCents,
                        soldPriceCents = soldPriceCents,
                        soldQuantity = soldQuantity,
                        valueSource = valueSource,
                        compSourceNote = compSourceNote,
                        bin = bin,
                        notes = notes,
                    )
                }
                editorOpen = false
                editingCarId = null
                viewModel.clearBaseVerifyState()
                viewModel.clearAppraisalState()
            },
        )
    }

    if (showCreateBinDialog) {
        CreateBinDialog(
            onDismiss = { showCreateBinDialog = false },
            onCreate = { name, type, locationNote ->
                viewModel.createBin(name, type, locationNote, colorHex = "#FF5A1F")
                showCreateBinDialog = false
            },
        )
    }
}

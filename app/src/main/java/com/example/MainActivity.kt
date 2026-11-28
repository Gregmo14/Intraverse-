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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.audio.SettingsDataStore
import com.example.data.firebase.IntraverseRepository
import com.example.data.model.ReleaseType
import com.example.data.model.UiState
import com.example.ui.IntraverseViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.components.EqualizerBottomSheet
import com.example.ui.components.FullScreenPlayerSheet
import com.example.ui.components.PersistentMiniPlayer
import com.example.ui.screens.CollectionsScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.FocusModeScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SongwritingStudioScreen
import com.example.ui.screens.SoundLabScreen
import com.example.ui.theme.CanvasBlack
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ElevatedConsole
import com.example.ui.theme.IntraverseTheme
import com.example.ui.theme.LuminousLavender
import com.example.ui.theme.PrimaryInk
import com.example.ui.theme.SecondaryInk
import com.example.ui.theme.SignalRed
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.VioletWash
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow

const val ROUTE_HOME = "home"
const val ROUTE_LIBRARY = "library"
const val ROUTE_SOUND_LAB = "sound_lab"
const val ROUTE_STUDIO = "studio"
const val ROUTE_DISCOVER = "discover"
const val ROUTE_COLLECTIONS = "collections"
const val ROUTE_SETTINGS = "settings"

private data class PrimaryNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String,
)

private val PRIMARY_NAV_ITEMS = listOf(
    PrimaryNavItem(ROUTE_HOME, "Home", Icons.Rounded.Home, "nav_home"),
    PrimaryNavItem(ROUTE_LIBRARY, "Library", Icons.Rounded.LibraryMusic, "nav_library"),
    PrimaryNavItem(ROUTE_SOUND_LAB, "Sound Lab", Icons.AutoMirrored.Rounded.CompareArrows, "nav_sound_lab"),
    PrimaryNavItem(ROUTE_STUDIO, "Studio", Icons.Rounded.EditNote, "nav_studio"),
    PrimaryNavItem(ROUTE_DISCOVER, "Discover", Icons.Rounded.Explore, "nav_discover"),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            IntraverseTheme {
                IntraverseRoot()
            }
        }
    }
}

@Composable
private fun IntraverseRoot() {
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
            IntraverseAppShell(user = user)
        }
    }
}

@Composable
private fun IntraverseAppShell(user: FirebaseUser) {
    val context = LocalContext.current
    val app = context.applicationContext as Application
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: IntraverseViewModel = viewModel(
        key = user.uid,
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                return IntraverseViewModel(
                    appContext = app,
                    repository = IntraverseRepository(db),
                    currentUserId = user.uid,
                    settingsDataStore = SettingsDataStore(app),
                ) as T
            }
        },
    )

    val universesState by viewModel.universesState.collectAsStateWithLifecycle()
    val tracksState by viewModel.tracksState.collectAsStateWithLifecycle()
    val songIdentitiesState by viewModel.songIdentitiesState.collectAsStateWithLifecycle()
    val playlistsState by viewModel.playlistsState.collectAsStateWithLifecycle()
    val soundLabSetsState by viewModel.soundLabSetsState.collectAsStateWithLifecycle()
    val albumsState by viewModel.albumsState.collectAsStateWithLifecycle()
    val projectsState by viewModel.projectsState.collectAsStateWithLifecycle()
    val influencesState by viewModel.influencesState.collectAsStateWithLifecycle()

    val selectedAlbumVersions by viewModel.selectedAlbumVersions.collectAsStateWithLifecycle()
    val selectedProjectRevisions by viewModel.selectedProjectRevisions.collectAsStateWithLifecycle()
    val selectedProjectDemos by viewModel.selectedProjectDemos.collectAsStateWithLifecycle()
    val selectedSoundLabNotes by viewModel.selectedSoundLabNotes.collectAsStateWithLifecycle()

    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val metronomeState by viewModel.metronomeState.collectAsStateWithLifecycle()
    val quickRecordState by viewModel.quickRecordState.collectAsStateWithLifecycle()
    val analysisProgress by viewModel.analysisProgress.collectAsStateWithLifecycle()
    val versionScanProgress by viewModel.versionScanProgress.collectAsStateWithLifecycle()
    val isFocusMode by viewModel.isFocusMode.collectAsStateWithLifecycle()

    val activeUniverseId by viewModel.activeUniverseId.collectAsStateWithLifecycle()
    val selectedProjectId by viewModel.selectedProjectId.collectAsStateWithLifecycle()
    val selectedAlbumId by viewModel.selectedAlbumId.collectAsStateWithLifecycle()
    val selectedSoundLabSetId by viewModel.selectedSoundLabSetId.collectAsStateWithLifecycle()

    val universes = (universesState as? UiState.Success)?.data.orEmpty()
    val allTracks = (tracksState as? UiState.Success)?.data.orEmpty()
    val allSongIdentities = (songIdentitiesState as? UiState.Success)?.data.orEmpty()
    val allPlaylists = (playlistsState as? UiState.Success)?.data.orEmpty()
    val allSoundLabSets = (soundLabSetsState as? UiState.Success)?.data.orEmpty()
    val allAlbums = (albumsState as? UiState.Success)?.data.orEmpty()
    val allProjects = (projectsState as? UiState.Success)?.data.orEmpty()
    val allInfluences = (influencesState as? UiState.Success)?.data.orEmpty()

    val isLoadingAny = listOf(
        universesState,
        tracksState,
        albumsState,
        projectsState,
    ).any { it is UiState.Loading }

    val firstError = listOfNotNull(
        (universesState as? UiState.Error)?.message,
        (tracksState as? UiState.Error)?.message,
        (playlistsState as? UiState.Error)?.message,
        (albumsState as? UiState.Error)?.message,
        (projectsState as? UiState.Error)?.message,
        (influencesState as? UiState.Error)?.message,
    ).firstOrNull()

    // Non-negotiable musical universe separation
    val activeUniverse = remember(universes, activeUniverseId) {
        universes.firstOrNull { it.id == activeUniverseId } ?: universes.firstOrNull()
    }
    val effectiveUniverseId = activeUniverse?.id ?: activeUniverseId

    val universeTracks = remember(allTracks, effectiveUniverseId) {
        allTracks.filter { it.universeId == effectiveUniverseId }
    }
    val universeSongIdentities = remember(allSongIdentities, effectiveUniverseId) {
        allSongIdentities.filter { it.universeId == effectiveUniverseId }
    }
    val universePlaylists = remember(allPlaylists, effectiveUniverseId) {
        allPlaylists.filter { it.universeId == effectiveUniverseId && !it.crossover }
    }
    val universeSoundLabSets = remember(allSoundLabSets, effectiveUniverseId) {
        allSoundLabSets.filter { it.universeId == effectiveUniverseId }
    }
    val universeAlbums = remember(allAlbums, effectiveUniverseId) {
        allAlbums.filter { it.universeId == effectiveUniverseId }
    }
    val universeProjects = remember(allProjects, effectiveUniverseId) {
        allProjects.filter { it.universeId == effectiveUniverseId }
    }
    val universeInfluences = remember(allInfluences, effectiveUniverseId) {
        allInfluences.filter { it.universeId == effectiveUniverseId }
    }

    val selectedProject = remember(allProjects, selectedProjectId) {
        allProjects.firstOrNull { it.id == selectedProjectId }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.statusMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    var showFullPlayer by remember { mutableStateOf(false) }
    var showEqualizerSheet by remember { mutableStateOf(false) }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME

    val navigateToPrimary: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    if (isFocusMode) {
        FocusModeScreen(
            project = selectedProject,
            revisions = selectedProjectRevisions,
            metronome = metronomeState,
            quickRecord = quickRecordState,
            onExitFocusMode = { viewModel.setFocusMode(false) },
            onSaveLyricsRevision = { pid, label, text, changeNote ->
                viewModel.saveImmutableLyricRevision(
                    projectId = pid,
                    existingRevisions = selectedProjectRevisions,
                    label = label,
                    lyricsText = text,
                    changeNote = changeNote,
                )
            },
            onToggleMetronome = { viewModel.metronomeEngine.toggle() },
            onSetMetronomeBpm = { viewModel.metronomeEngine.setBpm(it) },
            onSetTimeSignature = { beats, sub -> viewModel.metronomeEngine.setTimeSignature(beats, sub) },
            onTapTempo = { viewModel.metronomeEngine.registerTap() },
            onSelectTakeType = { viewModel.quickRecorder.setTakeType(it) },
            onStartQuickRecord = { pid -> viewModel.startQuickRecord(pid) },
            onStopAndSaveRecord = { pid, takeTitle -> viewModel.stopAndSaveQuickRecord(pid, takeTitle) },
            onCreateScratchProjectIfMissing = { title, lyrics ->
                viewModel.createProject(
                    catalogueGroup = "Writeous",
                    releaseType = ReleaseType.DEMO,
                    title = title,
                    concept = lyrics.trim().take(180).ifBlank { "Captured in Focus Mode" },
                    targetBpm = metronomeState.bpm.toLong(),
                    targetKey = "C Minor",
                )
            },
        )
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBlack),
    ) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = CanvasBlack,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(StudioSurface)
                            .navigationBarsPadding(),
                    ) {
                        PersistentMiniPlayer(
                            playback = playbackState,
                            onTogglePlayPause = { viewModel.playbackController.togglePlayPause() },
                            onSkipNext = { viewModel.playbackController.skipNext() },
                            onExpand = { showFullPlayer = true },
                        )
                        NavigationBar(
                            containerColor = StudioSurface,
                            tonalElevation = 0.dp,
                            modifier = Modifier.border(1.dp, ConsoleBorder),
                        ) {
                            PRIMARY_NAV_ITEMS.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToPrimary(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = item.label,
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = item.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = LuminousLavender,
                                        selectedTextColor = LuminousLavender,
                                        indicatorColor = VioletWash,
                                        unselectedIconColor = SecondaryInk,
                                        unselectedTextColor = SecondaryInk,
                                    ),
                                    modifier = Modifier.testTag(item.testTag),
                                )
                            }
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
                        containerColor = StudioSurface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .border(1.dp, ConsoleBorder),
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        PRIMARY_NAV_ITEMS.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToPrimary(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.label,
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = LuminousLavender,
                                    selectedTextColor = LuminousLavender,
                                    indicatorColor = VioletWash,
                                    unselectedIconColor = SecondaryInk,
                                    unselectedTextColor = SecondaryInk,
                                ),
                                modifier = Modifier.testTag(item.testTag),
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (isLoadingAny && universes.isEmpty()) {
                        LinearProgressIndicator(
                            color = ElectricViolet,
                            trackColor = ConsoleBorder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp),
                        )
                    }

                    if (firstError != null) {
                        Surface(
                            color = ElevatedConsole,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .border(1.dp, SignalRed.copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.Warning, contentDescription = null, tint = SignalRed, modifier = Modifier.size(18.dp))
                                Text(
                                    text = firstError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PrimaryInk,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                TextButton(
                                    onClick = { signOut(credentialManager, scope) },
                                ) {
                                    Text("Switch Account", color = LuminousLavender)
                                }
                            }
                        }
                    }

                    if (currentRoute == ROUTE_COLLECTIONS || currentRoute == ROUTE_SETTINGS) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(StudioSurface)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = { navController.popBackStack() },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("secondary_back_button"),
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    tint = PrimaryInk,
                                )
                            }
                            Text(
                                text = if (currentRoute == ROUTE_COLLECTIONS) "Collections & Crossovers" else "Profile & Settings",
                                style = MaterialTheme.typography.titleMedium,
                                color = PrimaryInk,
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_HOME,
                        ) {
                            composable(ROUTE_HOME) {
                                HomeScreen(
                                    universes = universes,
                                    activeUniverseId = effectiveUniverseId,
                                    universeTracks = universeTracks,
                                    universeProjects = universeProjects,
                                    universeSoundLabSets = universeSoundLabSets,
                                    onSelectUniverse = { viewModel.selectUniverse(it) },
                                    onCreateUniverse = { name, desc, rules, exclusions ->
                                        viewModel.createCustomUniverse(name, desc, rules, exclusions)
                                    },
                                    onStartWritingFocus = { project ->
                                        viewModel.selectProject(project?.id)
                                        viewModel.setFocusMode(true)
                                    },
                                    onOpenSoundLab = { navigateToPrimary(ROUTE_SOUND_LAB) },
                                    onAnalyzeUnanalyzed = { list -> viewModel.analyzeLibraryBatch(list) },
                                    onPlayTrack = { track, queue -> viewModel.playbackController.playTrack(track, queue) },
                                    onOpenCollections = { navController.navigate(ROUTE_COLLECTIONS) },
                                    onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                                )
                            }

                            composable(ROUTE_LIBRARY) {
                                LibraryScreen(
                                    tracks = universeTracks,
                                    songIdentities = universeSongIdentities,
                                    playlists = universePlaylists,
                                    universes = universes,
                                    activeUniverseId = effectiveUniverseId,
                                    analysisProgress = analysisProgress,
                                    versionScanProgress = versionScanProgress,
                                    onScanDeviceAudio = { viewModel.scanDeviceAudioLibrary() },
                                    onImportAudioUris = { uris -> viewModel.importAudioUris(uris) },
                                    onAnalyzeSingleTrack = { track -> viewModel.analyzeSingleTrack(track) },
                                    onAnalyzeBatch = { list -> viewModel.analyzeLibraryBatch(list) },
                                    onRunSmartVersionDetection = { viewModel.runSmartVersionDetection(useAiAndOnlineLookup = true) },
                                    onConfirmTrackVersion = { track, layer, vType, fRole, stage ->
                                        viewModel.confirmTrackVersion(track, layer, vType, fRole, stage)
                                    },
                                    onSplitTrackToOwnIdentity = { track -> viewModel.splitTrackToOwnIdentity(track) },
                                    onAddEvolutionStage = { identity, stage, detail, refId ->
                                        viewModel.addEvolutionStage(identity, stage, detail, refId)
                                    },
                                    onLinkRelatedLayer3Song = { identity, target, relType, confPct, note ->
                                        viewModel.linkRelatedLayer3Song(identity, target, relType, confPct, note)
                                    },
                                    onCompareVersionsInSoundLab = { trackA, trackB ->
                                        viewModel.launchVersionComparisonInSoundLab(trackA, trackB)
                                        navigateToPrimary(ROUTE_SOUND_LAB)
                                    },
                                    onPlayTrack = { track, queue -> viewModel.playbackController.playTrack(track, queue) },
                                    onAddToQueue = { track -> viewModel.playbackController.addToQueue(track) },
                                    onToggleFavorite = { track -> viewModel.toggleFavorite(track) },
                                    onUpdateTrackMetadata = { trackId, title, artist, album, genre, universeId, bpmManual, keyManual, guitarTuning, timeSignature, tags, lyrics, notes ->
                                        viewModel.updateTrackMetadata(
                                            trackId = trackId,
                                            title = title,
                                            artist = artist,
                                            album = album,
                                            genre = genre,
                                            universeId = universeId,
                                            bpmManual = bpmManual,
                                            keyManual = keyManual,
                                            guitarTuning = guitarTuning,
                                            timeSignature = timeSignature,
                                            tags = tags,
                                            lyrics = lyrics,
                                            notes = notes,
                                        )
                                    },
                                    onCreatePlaylist = { name, desc, type, isCrossover, parentId, initialTracks ->
                                        viewModel.createPlaylist(name, desc, type, isCrossover, parentId, initialTracks)
                                    },
                                    onAddTrackToPlaylist = { playlist, trackId ->
                                        viewModel.addTrackToPlaylist(playlist, trackId)
                                    },
                                )
                            }

                            composable(ROUTE_SOUND_LAB) {
                                SoundLabScreen(
                                    universeTracks = universeTracks,
                                    soundLabSets = universeSoundLabSets,
                                    selectedSetId = selectedSoundLabSetId,
                                    notes = selectedSoundLabNotes,
                                    projects = universeProjects,
                                    playback = playbackState,
                                    onSelectSet = { set -> viewModel.selectSoundLabSet(set, universeTracks) },
                                    onCreateSet = { name, trackAId, trackBId, focus, projectId ->
                                        viewModel.createSoundLabSet(name, trackAId, trackBId, focus, projectId)
                                    },
                                    onUpdateSetDecksAndLoop = { set, deckA, deckB, startMs, endMs, focus, projectId ->
                                        viewModel.updateSoundLabSession(set, deckA, deckB, startMs, endMs, focus, projectId)
                                    },
                                    onSwitchDeck = { deck, sync ->
                                        viewModel.playbackController.switchSoundLabDeck(deck, sync)
                                    },
                                    onTogglePlayPause = { viewModel.playbackController.togglePlayPause() },
                                    onSeekTo = { pos -> viewModel.playbackController.seekTo(pos) },
                                    onToggleLoop = { enabled -> viewModel.playbackController.toggleLoop(enabled) },
                                    onAddNote = { setId, trackId, ts, cat, tag, note ->
                                        viewModel.addSoundLabNote(setId, trackId, ts, cat, tag, note)
                                    },
                                )
                            }

                            composable(ROUTE_STUDIO) {
                                SongwritingStudioScreen(
                                    activeUniverse = activeUniverse,
                                    allUniverses = universes,
                                    universeAlbums = universeAlbums,
                                    selectedAlbumId = selectedAlbumId,
                                    selectedAlbumVersions = selectedAlbumVersions,
                                    universeProjects = universeProjects,
                                    selectedProjectId = selectedProjectId,
                                    revisions = selectedProjectRevisions,
                                    demos = selectedProjectDemos,
                                    allTracks = allTracks,
                                    onSelectAlbum = { viewModel.selectAlbum(it) },
                                    onCreateAlbum = { cat, title, fmt, status, concept, desc, targetCount, themes ->
                                        viewModel.createAlbum(cat, title, fmt, status, concept, desc, targetCount, themes)
                                    },
                                    onUpdateAlbumFields = { aid, updates ->
                                        viewModel.updateAlbumFields(aid, updates)
                                    },
                                    onReorderAlbumTracks = { aid, orderedIds ->
                                        viewModel.reorderAlbumTracks(aid, orderedIds)
                                    },
                                    onAssignSongToAlbum = { proj, targetAlbumId ->
                                        viewModel.assignSongToAlbum(proj, targetAlbumId)
                                    },
                                    onToggleSongTheme = { album, songId, theme ->
                                        viewModel.toggleSongTheme(album, songId, theme)
                                    },
                                    onSaveAlbumVersionSnapshot = { aid, versions, label, trackIds, notes ->
                                        viewModel.saveAlbumVersionSnapshot(aid, versions, label, trackIds, notes)
                                    },
                                    onRestoreAlbumSequenceSnapshot = { aid, version ->
                                        viewModel.restoreAlbumSequenceSnapshot(aid, version)
                                    },
                                    onSelectProject = { viewModel.selectProject(it) },
                                    onCreateProject = { cat, releaseType, title, concept, bpm, key, albumId, songStatus ->
                                        viewModel.createProject(cat, releaseType, title, concept, bpm, key, albumId, songStatus)
                                    },
                                    onUpdateProjectFields = { pid, updates ->
                                        viewModel.updateProjectFields(pid, updates)
                                    },
                                    onSaveRevision = { pid, label, text, changeNote ->
                                        viewModel.saveImmutableLyricRevision(
                                            projectId = pid,
                                            existingRevisions = selectedProjectRevisions,
                                            label = label,
                                            lyricsText = text,
                                            changeNote = changeNote,
                                        )
                                    },
                                    onEnterFocusMode = { proj ->
                                        viewModel.selectProject(proj.id)
                                        viewModel.setFocusMode(true)
                                    },
                                    onPlayDemoFile = { path, title ->
                                        viewModel.playbackController.playLocalFile(path, title)
                                    },
                                    onPlayTrack = { track, queue ->
                                        viewModel.playbackController.playTrack(track, queue)
                                    },
                                )
                            }

                            composable(ROUTE_DISCOVER) {
                                DiscoverScreen(
                                    activeUniverse = activeUniverse,
                                    universeInfluences = universeInfluences,
                                    universeTracks = universeTracks,
                                    onAddInfluence = { artist, albumOrSong, charTags, vocalTags, guitarTags, structNotes, studyNotes ->
                                        viewModel.addInfluenceEntry(
                                            artistName = artist,
                                            albumOrSong = albumOrSong,
                                            characteristicTags = charTags,
                                            vocalTags = vocalTags,
                                            guitarTags = guitarTags,
                                            structureNotes = structNotes,
                                            studyNotes = studyNotes,
                                        )
                                    },
                                    onPlayTrack = { track, queue ->
                                        viewModel.playbackController.playTrack(track, queue)
                                    },
                                )
                            }

                            composable(ROUTE_COLLECTIONS) {
                                CollectionsScreen(
                                    activeUniverse = activeUniverse,
                                    playlists = allPlaylists,
                                    allTracks = allTracks,
                                    onCreatePlaylist = { name, desc, type, crossover, parentId ->
                                        viewModel.createPlaylist(name, desc, type, crossover, parentId)
                                    },
                                    onRenamePlaylist = { pid, newName, newDesc ->
                                        viewModel.renamePlaylist(pid, newName, newDesc)
                                    },
                                    onAddTrackToPlaylist = { pl, trackId ->
                                        viewModel.addTrackToPlaylist(pl, trackId)
                                    },
                                    onRemoveTrackFromPlaylist = { pl, trackId ->
                                        viewModel.removeTrackFromPlaylist(pl, trackId)
                                    },
                                    onReorderPlaylistTracks = { pid, orderedIds ->
                                        viewModel.reorderPlaylistTracks(pid, orderedIds)
                                    },
                                    onDeletePlaylist = { pid ->
                                        viewModel.deletePlaylist(pid)
                                    },
                                    onPlayTracks = { track, queue ->
                                        viewModel.playbackController.playTrack(track, queue)
                                    },
                                )
                            }

                            composable(ROUTE_SETTINGS) {
                                SettingsScreen(
                                    userDisplayName = user.displayName ?: "Intraverse Creator",
                                    userEmail = user.email ?: "",
                                    playback = playbackState,
                                    onOpenEqualizer = { showEqualizerSheet = true },
                                    onSetCrossfadeSeconds = { viewModel.setCrossfadeSeconds(it) },
                                    onSetGaplessEnabled = { viewModel.setGaplessEnabled(it) },
                                    onSetPlaybackSpeed = { viewModel.setPlaybackSpeed(it) },
                                    onScanLocalAudio = { viewModel.scanDeviceAudioLibrary() },
                                    onImportAudioUris = { uris -> viewModel.importAudioUris(uris) },
                                    onBuildBackupJson = { viewModel.buildBackupJson() },
                                    onSignOut = { signOut(credentialManager, scope) },
                                )
                            }
                        }
                    }

                    if (useNavigationRail) {
                        PersistentMiniPlayer(
                            playback = playbackState,
                            onTogglePlayPause = { viewModel.playbackController.togglePlayPause() },
                            onSkipNext = { viewModel.playbackController.skipNext() },
                            onExpand = { showFullPlayer = true },
                        )
                    }
                }
            }
        }
    }

    if (showFullPlayer) {
        FullScreenPlayerSheet(
            playback = playbackState,
            onDismiss = { showFullPlayer = false },
            onTogglePlayPause = { viewModel.playbackController.togglePlayPause() },
            onSeekTo = { viewModel.playbackController.seekTo(it) },
            onSkipNext = { viewModel.playbackController.skipNext() },
            onSkipPrevious = { viewModel.playbackController.skipPrevious() },
            onToggleShuffle = { viewModel.playbackController.toggleShuffle() },
            onCycleRepeat = { viewModel.playbackController.cycleRepeatMode() },
            onToggleFavorite = { track -> viewModel.toggleFavorite(track) },
            onSetSpeed = { viewModel.setPlaybackSpeed(it) },
            onApplyEqPreset = { viewModel.applyEqPreset(it) },
            onSetEqBand = { idx, level -> viewModel.setEqBand(idx, level) },
            onJumpToQueueIndex = { idx -> viewModel.playbackController.jumpToQueueIndex(idx) },
            onRemoveFromQueue = { idx -> viewModel.playbackController.removeFromQueue(idx) },
        )
    }

    if (showEqualizerSheet) {
        EqualizerBottomSheet(
            playback = playbackState,
            onDismiss = { showEqualizerSheet = false },
            onApplyEqPreset = { viewModel.applyEqPreset(it) },
            onSetEqBand = { idx, level -> viewModel.setEqBand(idx, level) },
            onSetSpeed = { viewModel.setPlaybackSpeed(it) },
        )
    }
}

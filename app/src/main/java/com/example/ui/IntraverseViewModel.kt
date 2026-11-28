package com.example.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioAnalyzer
import com.example.audio.BundledStemGenerator
import com.example.audio.LocalAudioScanner
import com.example.audio.MetronomeEngine
import com.example.audio.PlaybackController
import com.example.audio.QuickRecorder
import com.example.audio.SettingsDataStore
import com.example.audio.VersionDetectionEngine
import com.example.data.firebase.IntraverseRepository
import com.example.data.model.AlbumFormat
import com.example.data.model.AlbumStatus
import com.example.data.model.AlbumVersion
import com.example.data.model.AlbumWorkspace
import com.example.data.model.AnalysisProgress
import com.example.data.model.CollectionType
import com.example.data.model.DemoTake
import com.example.data.model.FamilyRole
import com.example.data.model.IdentityLayer
import com.example.data.model.InfluenceEntry
import com.example.data.model.IntraverseSeedData
import com.example.data.model.LyricRevision
import com.example.data.model.MetronomeUiState
import com.example.data.model.MusicalUniverse
import com.example.data.model.PlaybackUiState
import com.example.data.model.PlaylistCollection
import com.example.data.model.QuickRecordUiState
import com.example.data.model.ReleaseType
import com.example.data.model.SongIdentity
import com.example.data.model.SongStatus
import com.example.data.model.SongwritingProject
import com.example.data.model.SoundLabNote
import com.example.data.model.SoundLabSet
import com.example.data.model.StudyCategory
import com.example.data.model.TakeType
import com.example.data.model.TrackMetadata
import com.example.data.model.UiState
import com.example.data.model.VersionMatchStatus
import com.example.data.model.VersionScanProgress
import com.example.data.model.VersionType
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class IntraverseViewModel(
    private val appContext: Application,
    private val repository: IntraverseRepository,
    private val currentUserId: String,
    private val settingsDataStore: SettingsDataStore,
) : ViewModel() {

    private val _statusMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val statusMessages: SharedFlow<String> = _statusMessages.asSharedFlow()

    private val _activeUniverseId = MutableStateFlow(IntraverseSeedData.UNIVERSE_POST_MODERNCORE)
    val activeUniverseId: StateFlow<String> = _activeUniverseId.asStateFlow()

    private val _selectedProjectId = MutableStateFlow<String?>(null)
    val selectedProjectId: StateFlow<String?> = _selectedProjectId.asStateFlow()

    private val _selectedAlbumId = MutableStateFlow<String?>(null)
    val selectedAlbumId: StateFlow<String?> = _selectedAlbumId.asStateFlow()

    private val _selectedSoundLabSetId = MutableStateFlow<String?>(null)
    val selectedSoundLabSetId: StateFlow<String?> = _selectedSoundLabSetId.asStateFlow()

    private val _isFocusMode = MutableStateFlow(false)
    val isFocusMode: StateFlow<Boolean> = _isFocusMode.asStateFlow()

    private val _analysisProgress = MutableStateFlow(AnalysisProgress())
    val analysisProgress: StateFlow<AnalysisProgress> = _analysisProgress.asStateFlow()

    private val _versionScanProgress = MutableStateFlow(VersionScanProgress())
    val versionScanProgress: StateFlow<VersionScanProgress> = _versionScanProgress.asStateFlow()

    val playbackController = PlaybackController(
        context = appContext,
        scope = viewModelScope,
        onTrackPlayed = { track ->
            if (!track.id.startsWith("demo_")) {
                viewModelScope.launch { repository.recordTrackPlayed(track.id) }
            }
        },
    )
    val playbackState: StateFlow<PlaybackUiState> = playbackController.state

    val metronomeEngine = MetronomeEngine(viewModelScope)
    val metronomeState: StateFlow<MetronomeUiState> = metronomeEngine.state

    val quickRecorder = QuickRecorder(appContext, viewModelScope)
    val quickRecordState: StateFlow<QuickRecordUiState> = quickRecorder.state

    val universesState: StateFlow<UiState<List<MusicalUniverse>>> =
        repository.observeUniverses(currentUserId)
            .toUiState("universes")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val tracksState: StateFlow<UiState<List<TrackMetadata>>> =
        repository.observeTracks(currentUserId)
            .toUiState("tracks")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val songIdentitiesState: StateFlow<UiState<List<SongIdentity>>> =
        repository.observeSongIdentities(currentUserId)
            .toUiState("songIdentities")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val playlistsState: StateFlow<UiState<List<PlaylistCollection>>> =
        repository.observePlaylists(currentUserId)
            .toUiState("playlists")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val soundLabSetsState: StateFlow<UiState<List<SoundLabSet>>> =
        repository.observeSoundLabSets(currentUserId)
            .toUiState("soundLabSets")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val albumsState: StateFlow<UiState<List<AlbumWorkspace>>> =
        repository.observeAlbums(currentUserId)
            .toUiState("albums")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val selectedAlbumVersions: StateFlow<List<AlbumVersion>> =
        _selectedAlbumId.flatMapLatest { aid ->
            if (aid.isNullOrBlank()) flowOf(emptyList())
            else repository.observeAlbumVersions(currentUserId, aid).catch { emit(emptyList()) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val projectsState: StateFlow<UiState<List<SongwritingProject>>> =
        repository.observeProjects(currentUserId)
            .toUiState("projects")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val influencesState: StateFlow<UiState<List<InfluenceEntry>>> =
        repository.observeInfluences(currentUserId)
            .toUiState("influences")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val selectedProjectRevisions: StateFlow<List<LyricRevision>> =
        _selectedProjectId.flatMapLatest { pid ->
            if (pid.isNullOrBlank()) flowOf(emptyList())
            else repository.observeRevisions(currentUserId, pid).catch { emit(emptyList()) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val selectedProjectDemos: StateFlow<List<DemoTake>> =
        _selectedProjectId.flatMapLatest { pid ->
            if (pid.isNullOrBlank()) flowOf(emptyList())
            else repository.observeDemos(currentUserId, pid).catch { emit(emptyList()) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val selectedSoundLabNotes: StateFlow<List<SoundLabNote>> =
        _selectedSoundLabSetId.flatMapLatest { sid ->
            if (sid.isNullOrBlank()) flowOf(emptyList())
            else repository.observeSoundLabNotes(currentUserId, sid).catch { emit(emptyList()) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    init {
        viewModelScope.launch {
            settingsDataStore.preferencesFlow.collect { prefs ->
                _activeUniverseId.value = prefs.activeUniverseId
                val bands = prefs.eqBandsCsv.split(",").mapNotNull { it.trim().toIntOrNull() }
                if (bands.isNotEmpty()) {
                    playbackController.setEqBands(bands, prefs.eqPreset)
                }
                playbackController.setCrossfadeSeconds(prefs.crossfadeSeconds)
                playbackController.setGaplessEnabled(prefs.gaplessEnabled)
                playbackController.setPlaybackSpeed(prefs.playbackSpeed)
            }
        }
        viewModelScope.launch {
            val stems = BundledStemGenerator.ensureBundledStems(appContext)
            repository.seedDefaultWorkspaceIfNeeded(stems).onFailure { err ->
                _statusMessages.tryEmit(err.localizedMessage ?: "Failed to initialize workspace")
            }
        }
    }

    fun selectUniverse(universeId: String) {
        _activeUniverseId.value = universeId
        viewModelScope.launch { settingsDataStore.setActiveUniverseId(universeId) }
    }

    fun createCustomUniverse(
        name: String,
        description: String,
        rulesSummary: String,
        exclusions: List<String>,
    ) {
        viewModelScope.launch {
            repository.createCustomUniverse(name, description, rulesSummary, exclusions)
                .onSuccess { newId ->
                    selectUniverse(newId)
                    _statusMessages.tryEmit("Universe \"$name\" created")
                }
                .onFailure { _statusMessages.tryEmit(it.localizedMessage ?: "Could not create universe") }
        }
    }

    // --- Local Library Scanning & SAF Import ---

    fun scanDeviceAudioLibrary() {
        viewModelScope.launch {
            val found = LocalAudioScanner.scanDeviceMediaStore(
                context = appContext,
                userId = currentUserId,
                targetUniverseId = _activeUniverseId.value,
            )
            if (found.isEmpty()) {
                _statusMessages.tryEmit("No new MediaStore audio files found. Use Import Files to pick local tracks.")
            } else {
                repository.upsertLocalTracks(found)
                    .onSuccess { _statusMessages.tryEmit("Scanned ${found.size} local audio file(s)") }
                    .onFailure { _statusMessages.tryEmit(it.localizedMessage ?: "Library scan failed") }
            }
        }
    }

    fun importAudioUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val imported = uris.mapNotNull { uri ->
                runCatching {
                    appContext.contentResolver.takePersistableUriPermission(
                        uri,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                }
                LocalAudioScanner.extractMetadataFromUri(
                    context = appContext,
                    uri = uri,
                    userId = currentUserId,
                    targetUniverseId = _activeUniverseId.value,
                )
            }
            if (imported.isEmpty()) {
                _statusMessages.tryEmit("Could not read metadata from selected file(s)")
            } else {
                repository.upsertLocalTracks(imported)
                    .onSuccess { _statusMessages.tryEmit("Imported ${imported.size} track(s) into current universe") }
                    .onFailure { _statusMessages.tryEmit(it.localizedMessage ?: "Import failed") }
            }
        }
    }

    // --- On-Device PCM Audio Analysis Engine ---

    fun analyzeSingleTrack(track: TrackMetadata) {
        if (track.localUri.isBlank()) {
            _statusMessages.tryEmit("Track has no accessible local audio URI")
            return
        }
        viewModelScope.launch {
            _analysisProgress.value = AnalysisProgress(
                isAnalyzing = true,
                currentTrackTitle = track.title,
                completedCount = 0,
                totalCount = 1,
                lastStatus = "Decoding PCM...",
            )
            val result = AudioAnalyzer.analyzeUri(appContext, track.localUri)
            if (result.success) {
                repository.saveAudioAnalysis(track.id, result)
                _analysisProgress.value = AnalysisProgress(
                    isAnalyzing = false,
                    currentTrackTitle = track.title,
                    completedCount = 1,
                    totalCount = 1,
                    lastStatus = "${result.bpm.toInt()} BPM · ${result.musicalKey} · ${result.energyLevel.label}",
                )
                _statusMessages.tryEmit("Analyzed ${track.title}: ${result.bpm.toInt()} BPM, ${result.musicalKey}")
            } else {
                _analysisProgress.value = AnalysisProgress(
                    isAnalyzing = false,
                    lastStatus = "Unable to decode PCM for ${track.title}",
                )
                _statusMessages.tryEmit("Could not decode PCM audio for ${track.title}")
            }
        }
    }

    fun analyzeLibraryBatch(tracks: List<TrackMetadata>) {
        val candidates = tracks.filter { it.localUri.isNotBlank() }
        if (candidates.isEmpty()) {
            _statusMessages.tryEmit("No local playable tracks to analyze")
            return
        }
        viewModelScope.launch {
            var completed = 0
            for (track in candidates) {
                _analysisProgress.value = AnalysisProgress(
                    isAnalyzing = true,
                    currentTrackTitle = track.title,
                    completedCount = completed,
                    totalCount = candidates.size,
                    lastStatus = "Scanning ${completed + 1} of ${candidates.size}...",
                )
                val result = AudioAnalyzer.analyzeUri(appContext, track.localUri)
                if (result.success) {
                    repository.saveAudioAnalysis(track.id, result)
                }
                completed++
            }
            _analysisProgress.value = AnalysisProgress(
                isAnalyzing = false,
                completedCount = completed,
                totalCount = candidates.size,
                lastStatus = "Completed $completed track(s)",
            )
            _statusMessages.tryEmit("Audio analysis finished for $completed track(s)")
        }
    }

    // --- Smart Version Detection, Song Families & Creative Evolution ---

    fun runSmartVersionDetection(useAiAndOnlineLookup: Boolean = true) {
        val tracks = (tracksState.value as? UiState.Success)?.data.orEmpty()
        val projects = (projectsState.value as? UiState.Success)?.data.orEmpty()
        val existingIdentities = (songIdentitiesState.value as? UiState.Success)?.data.orEmpty()
        if (tracks.isEmpty()) {
            _statusMessages.tryEmit("Add or load tracks before running Smart Version Detection")
            return
        }
        viewModelScope.launch {
            _versionScanProgress.value = VersionScanProgress(
                isScanning = true,
                statusText = "Starting 5-method Smart Version Detection...",
                completedSteps = 0,
                totalSteps = tracks.size * 2 + 2,
            )
            try {
                val output = VersionDetectionEngine.scanTracks(
                    context = appContext,
                    userId = currentUserId,
                    tracks = tracks,
                    projects = projects,
                    existingIdentities = existingIdentities,
                    useAiAndOnlineLookup = useAiAndOnlineLookup,
                    onProgress = { step, total, label ->
                        _versionScanProgress.value = VersionScanProgress(
                            isScanning = true,
                            statusText = label,
                            completedSteps = step,
                            totalSteps = total,
                        )
                    },
                )
                repository.applySmartVersionDetectionResults(
                    updatedTracks = output.updatedTracks,
                    identities = output.songIdentities,
                ).onSuccess {
                    val summary = "Detected ${output.songIdentities.size} Song Identities · " +
                        "${output.autoCount} auto · ${output.suggestedCount} suggested · ${output.manualReviewCount} review"
                    _versionScanProgress.value = VersionScanProgress(
                        isScanning = false,
                        statusText = summary,
                        completedSteps = 1,
                        totalSteps = 1,
                        errorMessage = output.aiErrorMessage,
                    )
                    _statusMessages.tryEmit(summary)
                }.onFailure { err ->
                    val msg = err.localizedMessage ?: "Failed to save detected versions"
                    _versionScanProgress.value = VersionScanProgress(isScanning = false, errorMessage = msg)
                    _statusMessages.tryEmit(msg)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Smart Version Detection failed"
                _versionScanProgress.value = VersionScanProgress(isScanning = false, errorMessage = msg)
                _statusMessages.tryEmit(msg)
            }
        }
    }

    fun confirmTrackVersion(
        track: TrackMetadata,
        layer: IdentityLayer,
        versionType: VersionType,
        familyRole: FamilyRole,
        evolutionStage: String,
    ) {
        viewModelScope.launch {
            repository.confirmOrUpdateTrackVersion(
                trackId = track.id,
                identityLayer = layer,
                versionType = versionType,
                familyRole = familyRole,
                evolutionStage = evolutionStage,
                status = VersionMatchStatus.CONFIRMED,
            ).onSuccess {
                _statusMessages.tryEmit("Confirmed \"${track.title}\" as ${versionType.label}")
            }.onFailure {
                _statusMessages.tryEmit(it.localizedMessage ?: "Could not confirm version")
            }
        }
    }

    fun splitTrackToOwnIdentity(track: TrackMetadata) {
        viewModelScope.launch {
            repository.splitTrackToOwnIdentity(track)
                .onSuccess { _statusMessages.tryEmit("Split \"${track.title}\" into its own Song Identity") }
                .onFailure { _statusMessages.tryEmit(it.localizedMessage ?: "Could not split track") }
        }
    }

    fun addEvolutionStage(
        identity: SongIdentity,
        stageName: String,
        detail: String,
        linkedTrackOrRefId: String = "",
    ) {
        viewModelScope.launch {
            repository.addEvolutionStage(identity, stageName, detail, linkedTrackOrRefId)
                .onSuccess { _statusMessages.tryEmit("Logged \"$stageName\" in Creative Evolution") }
                .onFailure { _statusMessages.tryEmit(it.localizedMessage ?: "Failed to add evolution stage") }
        }
    }

    fun linkRelatedLayer3Song(
        identity: SongIdentity,
        targetTrack: TrackMetadata,
        relationType: String,
        confidencePercent: Int,
        note: String,
    ) {
        viewModelScope.launch {
            repository.linkRelatedLayer3Song(identity, targetTrack, relationType, confidencePercent, note)
                .onSuccess { _statusMessages.tryEmit("Linked \"${targetTrack.title}\" as Layer 3 Related ($relationType)") }
                .onFailure { _statusMessages.tryEmit(it.localizedMessage ?: "Failed to link related song") }
        }
    }

    fun launchVersionComparisonInSoundLab(trackA: TrackMetadata, trackB: TrackMetadata) {
        viewModelScope.launch {
            val cleanName = "${trackA.title.substringBefore(" (").take(30)}: A/B Versions"
            repository.createSoundLabSet(
                universeId = trackA.universeId,
                name = cleanName,
                trackAId = trackA.id,
                trackBId = trackB.id,
                comparisonFocus = "FULL",
                projectId = null,
            ).onSuccess { newSetId ->
                _selectedSoundLabSetId.value = newSetId
                playbackController.assignSoundLabDecks(trackA, trackB)
                _statusMessages.tryEmit("Loaded both versions into Sound Lab A/B decks")
            }.onFailure {
                _statusMessages.tryEmit(it.localizedMessage ?: "Failed to launch Sound Lab comparison")
            }
        }
    }

    // --- Track Metadata & Playlists ---

    fun toggleFavorite(track: TrackMetadata) {
        viewModelScope.launch {
            repository.toggleFavorite(track.id, !track.favorite)
        }
    }

    fun updateTrackMetadata(
        trackId: String,
        title: String,
        artist: String,
        album: String,
        genre: String,
        universeId: String,
        bpmManual: Double?,
        keyManual: String?,
        guitarTuning: String,
        timeSignature: String,
        tags: List<String>,
        lyrics: String,
        notes: String,
    ) {
        viewModelScope.launch {
            repository.updateTrackMetadata(
                trackId, title, artist, album, genre, universeId,
                bpmManual, keyManual, guitarTuning, timeSignature, tags, lyrics, notes,
            ).onSuccess {
                _statusMessages.tryEmit("Saved track metadata")
            }.onFailure {
                _statusMessages.tryEmit(it.localizedMessage ?: "Failed to update track")
            }
        }
    }

    fun createPlaylist(
        name: String,
        description: String,
        collectionType: CollectionType,
        isCrossover: Boolean,
        parentCollectionId: String? = null,
        initialTrackIds: List<String> = emptyList(),
    ) {
        viewModelScope.launch {
            repository.createPlaylistOrCollection(
                universeId = _activeUniverseId.value,
                name = name,
                description = description,
                collectionType = collectionType,
                isCrossover = isCrossover,
                parentCollectionId = parentCollectionId,
                initialTrackIds = initialTrackIds,
            ).onSuccess {
                _statusMessages.tryEmit("Created \"$name\"")
            }.onFailure {
                _statusMessages.tryEmit(it.localizedMessage ?: "Failed to create playlist")
            }
        }
    }

    fun addTrackToPlaylist(playlist: PlaylistCollection, trackId: String) {
        if (playlist.trackIds.contains(trackId)) return
        viewModelScope.launch {
            repository.updatePlaylistTracks(playlist.id, playlist.trackIds + trackId)
                .onSuccess { _statusMessages.tryEmit("Added to ${playlist.name}") }
        }
    }

    fun removeTrackFromPlaylist(playlist: PlaylistCollection, trackId: String) {
        viewModelScope.launch {
            repository.updatePlaylistTracks(playlist.id, playlist.trackIds.filterNot { it == trackId })
        }
    }

    fun reorderPlaylistTracks(playlistId: String, orderedTrackIds: List<String>) {
        viewModelScope.launch {
            repository.updatePlaylistTracks(playlistId, orderedTrackIds)
        }
    }

    fun renamePlaylist(playlistId: String, newName: String, newDescription: String) {
        viewModelScope.launch {
            repository.renamePlaylist(playlistId, newName, newDescription)
                .onSuccess { _statusMessages.tryEmit("Renamed playlist to \"$newName\"") }
                .onFailure { _statusMessages.tryEmit(it.localizedMessage ?: "Rename failed") }
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch { repository.deletePlaylist(playlistId) }
    }

    // --- Equalizer & Audio Engine Preferences ---

    fun applyEqPreset(presetName: String) {
        playbackController.applyEqPreset(presetName)
        viewModelScope.launch {
            settingsDataStore.setEqSettings(presetName, playbackState.value.eqBandLevelsMb)
        }
    }

    fun setEqBand(index: Int, levelMb: Int) {
        playbackController.setEqBandLevel(index, levelMb)
        viewModelScope.launch {
            settingsDataStore.setEqSettings("Custom", playbackState.value.eqBandLevelsMb)
        }
    }

    fun setCrossfadeSeconds(seconds: Int) {
        playbackController.setCrossfadeSeconds(seconds)
        viewModelScope.launch { settingsDataStore.setCrossfadeSeconds(seconds) }
    }

    fun setGaplessEnabled(enabled: Boolean) {
        playbackController.setGaplessEnabled(enabled)
        viewModelScope.launch { settingsDataStore.setGaplessEnabled(enabled) }
    }

    fun setPlaybackSpeed(speed: Float) {
        playbackController.setPlaybackSpeed(speed)
        viewModelScope.launch { settingsDataStore.setPlaybackSpeed(speed) }
    }

    // --- Intraverse Sound Lab ---

    fun selectSoundLabSet(set: SoundLabSet, tracks: List<TrackMetadata>) {
        _selectedSoundLabSetId.value = set.id
        val trackA = tracks.firstOrNull { it.id == set.trackAId }
        val trackB = tracks.firstOrNull { it.id == set.trackBId }
        playbackController.assignSoundLabDecks(trackA, trackB)
        playbackController.setLoopPoints(set.loopStartMs, set.loopEndMs, set.loopEndMs > set.loopStartMs + 250L)
    }

    fun createSoundLabSet(name: String, trackAId: String, trackBId: String, focus: String, projectId: String? = null) {
        viewModelScope.launch {
            repository.createSoundLabSet(_activeUniverseId.value, name, trackAId, trackBId, focus, projectId)
                .onSuccess { newId ->
                    _selectedSoundLabSetId.value = newId
                    _statusMessages.tryEmit("Sound Lab session \"$name\" saved")
                }
                .onFailure { _statusMessages.tryEmit(it.localizedMessage ?: "Failed to create Sound Lab session") }
        }
    }

    fun updateSoundLabSession(
        set: SoundLabSet,
        trackA: TrackMetadata?,
        trackB: TrackMetadata?,
        loopStartMs: Long,
        loopEndMs: Long,
        comparisonFocus: String,
        projectId: String? = set.projectId,
    ) {
        playbackController.assignSoundLabDecks(trackA, trackB)
        playbackController.setLoopPoints(loopStartMs, loopEndMs, playbackState.value.loopEnabled)
        viewModelScope.launch {
            repository.updateSoundLabSetDecksAndLoop(
                setId = set.id,
                trackAId = trackA?.id ?: "",
                trackBId = trackB?.id ?: "",
                loopStartMs = loopStartMs,
                loopEndMs = loopEndMs,
                comparisonFocus = comparisonFocus,
                projectId = projectId,
            )
        }
    }

    fun addSoundLabNote(
        setId: String,
        trackId: String,
        timestampMs: Long,
        category: StudyCategory,
        sectionTag: String,
        noteText: String,
    ) {
        viewModelScope.launch {
            repository.addSoundLabNote(setId, trackId, timestampMs, category, sectionTag, noteText)
                .onSuccess { _statusMessages.tryEmit("Timestamp note logged") }
                .onFailure { _statusMessages.tryEmit(it.localizedMessage ?: "Failed to save note") }
        }
    }

    // --- Album Workspaces & Songwriting Studio ---

    fun selectAlbum(albumId: String?) {
        _selectedAlbumId.value = albumId
    }

    fun createAlbum(
        catalogueGroup: String,
        title: String,
        format: AlbumFormat,
        status: AlbumStatus,
        concept: String,
        description: String,
        targetTrackCount: Long,
        themes: List<String>,
    ) {
        viewModelScope.launch {
            repository.createAlbumWorkspace(
                universeId = _activeUniverseId.value,
                catalogueGroup = catalogueGroup,
                title = title,
                format = format,
                status = status,
                concept = concept,
                description = description,
                targetTrackCount = targetTrackCount,
                themes = themes,
            ).onSuccess { newId ->
                _selectedAlbumId.value = newId
                _statusMessages.tryEmit("Created ${format.label} \"$title\"")
            }.onFailure {
                _statusMessages.tryEmit(it.localizedMessage ?: "Failed to create album")
            }
        }
    }

    fun updateAlbumFields(albumId: String, updates: Map<String, Any>) {
        viewModelScope.launch {
            repository.updateAlbumDetails(albumId, updates)
                .onSuccess { _statusMessages.tryEmit("Album workspace saved") }
                .onFailure { _statusMessages.tryEmit(it.localizedMessage ?: "Failed to save album") }
        }
    }

    fun reorderAlbumTracks(albumId: String, orderedTrackIds: List<String>) {
        viewModelScope.launch {
            repository.reorderAlbumTracks(albumId, orderedTrackIds)
        }
    }

    fun assignSongToAlbum(project: SongwritingProject, targetAlbumId: String?) {
        viewModelScope.launch {
            repository.assignSongToAlbum(project.id, targetAlbumId, project.albumId)
                .onSuccess {
                    _statusMessages.tryEmit(
                        if (targetAlbumId == null) "Moved \"${project.title}\" to Standalone Songs"
                        else "Added \"${project.title}\" to album",
                    )
                }
        }
    }

    fun toggleSongTheme(album: AlbumWorkspace, songId: String, theme: String) {
        val currentForSong = album.songThemeMap[songId].orEmpty()
        val updatedForSong = if (currentForSong.contains(theme)) {
            currentForSong - theme
        } else {
            currentForSong + theme
        }
        val nextMap = album.songThemeMap.toMutableMap().apply {
            if (updatedForSong.isEmpty()) remove(songId) else put(songId, updatedForSong)
        }
        val nextThemes = (album.themes + theme).distinct()
        updateAlbumFields(album.id, mapOf("themes" to nextThemes, "songThemeMap" to nextMap))
    }

    fun saveAlbumVersionSnapshot(
        albumId: String,
        existingVersions: List<AlbumVersion>,
        editionLabel: String,
        trackIdsSnapshot: List<String>,
        notes: String,
    ) {
        val nextVersion = (existingVersions.maxOfOrNull { it.versionNumber } ?: 0L) + 1L
        viewModelScope.launch {
            repository.saveAlbumVersionSnapshot(albumId, nextVersion, editionLabel, trackIdsSnapshot, notes)
                .onSuccess { _statusMessages.tryEmit("Saved album sequence snapshot v$nextVersion") }
                .onFailure { _statusMessages.tryEmit(it.localizedMessage ?: "Failed to save snapshot") }
        }
    }

    fun restoreAlbumSequenceSnapshot(albumId: String, version: AlbumVersion) {
        viewModelScope.launch {
            repository.reorderAlbumTracks(albumId, version.trackIdsSnapshot)
                .onSuccess { _statusMessages.tryEmit("Restored sequence from \"${version.editionLabel}\"") }
        }
    }

    fun selectProject(projectId: String?) {
        _selectedProjectId.value = projectId
    }

    fun setFocusMode(enabled: Boolean) {
        _isFocusMode.value = enabled
        if (!enabled) {
            metronomeEngine.stop()
            if (quickRecordState.value.isRecording) {
                quickRecorder.stopRecording()
            }
        }
    }

    fun createProject(
        catalogueGroup: String,
        releaseType: ReleaseType,
        title: String,
        concept: String,
        targetBpm: Long,
        targetKey: String,
        albumId: String? = null,
        songStatus: SongStatus = SongStatus.DRAFT,
    ) {
        viewModelScope.launch {
            repository.createSongwritingProject(
                universeId = _activeUniverseId.value,
                catalogueGroup = catalogueGroup,
                releaseType = releaseType,
                title = title,
                concept = concept,
                targetBpm = targetBpm,
                targetKey = targetKey,
                albumId = albumId,
                songStatus = songStatus,
            ).onSuccess { newId ->
                _selectedProjectId.value = newId
                _statusMessages.tryEmit("Created project \"$title\"")
            }.onFailure {
                _statusMessages.tryEmit(it.localizedMessage ?: "Failed to create project")
            }
        }
    }

    fun updateProjectFields(projectId: String, updates: Map<String, Any>) {
        viewModelScope.launch {
            repository.updateProjectDetails(projectId, updates)
                .onSuccess { _statusMessages.tryEmit("Project updated") }
                .onFailure { _statusMessages.tryEmit(it.localizedMessage ?: "Failed to update project") }
        }
    }

    fun saveImmutableLyricRevision(
        projectId: String,
        existingRevisions: List<LyricRevision>,
        label: String,
        lyricsText: String,
        changeNote: String,
    ) {
        val nextVersion = (existingRevisions.maxOfOrNull { it.versionNumber } ?: 0L) + 1L
        viewModelScope.launch {
            repository.saveImmutableLyricRevision(projectId, nextVersion, label, lyricsText, changeNote)
                .onSuccess { _statusMessages.tryEmit("Saved immutable revision v$nextVersion") }
                .onFailure { _statusMessages.tryEmit(it.localizedMessage ?: "Failed to save revision") }
        }
    }

    fun startQuickRecord(projectId: String) {
        quickRecorder.startRecording(projectId)
    }

    fun stopAndSaveQuickRecord(projectId: String, takeTitle: String) {
        val result = quickRecorder.stopRecording() ?: return
        viewModelScope.launch {
            repository.saveDemoTake(
                projectId = projectId,
                title = takeTitle.ifBlank { "Focus ${result.takeType.label} Take" },
                takeType = result.takeType,
                localFilePath = result.filePath,
                durationMs = result.durationMs,
                bpmAtRecording = metronomeState.value.bpm,
            ).onSuccess {
                _statusMessages.tryEmit("Saved ${result.takeType.label} idea to project Demos")
            }.onFailure {
                _statusMessages.tryEmit(it.localizedMessage ?: "Failed to save recorded take")
            }
        }
    }

    // --- Influence Engine ---

    fun addInfluenceEntry(
        artistName: String,
        albumOrSong: String,
        characteristicTags: List<String>,
        vocalTags: List<String>,
        guitarTags: List<String>,
        structureNotes: String,
        studyNotes: String,
    ) {
        viewModelScope.launch {
            repository.addInfluenceEntry(
                universeId = _activeUniverseId.value,
                artistName = artistName,
                albumOrSong = albumOrSong,
                characteristicTags = characteristicTags,
                vocalStyleTags = vocalTags,
                guitarToneTags = guitarTags,
                structureNotes = structureNotes,
                studyNotes = studyNotes,
            ).onSuccess {
                _statusMessages.tryEmit("Added \"$artistName\" to Influence Engine")
            }.onFailure {
                _statusMessages.tryEmit(it.localizedMessage ?: "Failed to add influence")
            }
        }
    }

    fun buildBackupJson(): String {
        val universes = (universesState.value as? UiState.Success)?.data ?: emptyList()
        val tracks = (tracksState.value as? UiState.Success)?.data ?: emptyList()
        val playlists = (playlistsState.value as? UiState.Success)?.data ?: emptyList()
        val albums = (albumsState.value as? UiState.Success)?.data ?: emptyList()
        val projects = (projectsState.value as? UiState.Success)?.data ?: emptyList()
        val influences = (influencesState.value as? UiState.Success)?.data ?: emptyList()
        return repository.buildBackupExportJson(universes, tracks, playlists, albums, projects, influences)
    }

    private fun <T> Flow<T>.toUiState(label: String): Flow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("IntraverseVM", "Error observing $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
            }

    override fun onCleared() {
        super.onCleared()
        metronomeEngine.release()
        quickRecorder.release()
        playbackController.release()
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5000L
    }
}

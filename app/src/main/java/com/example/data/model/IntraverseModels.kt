package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class EnergyLevel(val label: String) {
    UNANALYZED("Unanalyzed"),
    LOW("Low Energy"),
    MID("Mid Energy"),
    HIGH("High Energy");

    companion object {
        fun fromRaw(raw: String?): EnergyLevel =
            entries.firstOrNull { it.name == raw } ?: UNANALYZED
    }
}

enum class MetricSource(val label: String) {
    UNAVAILABLE("Unavailable"),
    DETECTED("Detected"),
    MANUAL("Manual");

    companion object {
        fun fromRaw(raw: String?): MetricSource =
            entries.firstOrNull { it.name == raw } ?: UNAVAILABLE
    }
}

enum class CollectionType {
    PLAYLIST,
    COLLECTION;

    companion object {
        fun fromRaw(raw: String?): CollectionType =
            entries.firstOrNull { it.name == raw } ?: PLAYLIST
    }
}

enum class StudyCategory(val label: String) {
    GUITARS("Guitars"),
    DRUMS("Drums"),
    VOCALS("Vocals"),
    MELODIES("Melodies"),
    BREAKDOWNS("Breakdowns"),
    PRODUCTION("Production"),
    SONGWRITING("Songwriting");

    companion object {
        fun fromRaw(raw: String?): StudyCategory =
            entries.firstOrNull { it.name == raw } ?: PRODUCTION
    }
}

enum class ReleaseType(val label: String) {
    SINGLE("Single"),
    EP("EP"),
    ALBUM("Album"),
    UNRELEASED("Unreleased"),
    INSTRUMENTAL("Instrumental"),
    DEMO("Demo"),
    ALTERNATE("Alternate"),
    ARCHIVED("Archived");

    companion object {
        fun fromRaw(raw: String?): ReleaseType =
            entries.firstOrNull { it.name == raw } ?: DEMO
    }
}

enum class AlbumFormat(val label: String) {
    EP("EP"),
    ALBUM("Album"),
    MIXTAPE("Mixtape"),
    COMPILATION("Compilation");

    companion object {
        fun fromRaw(raw: String?): AlbumFormat =
            entries.firstOrNull { it.name == raw } ?: EP
    }
}

enum class AlbumStatus(val label: String) {
    CONCEPT("Concept"),
    WRITING("Writing"),
    PRE_PRODUCTION("Pre-Production"),
    RECORDING("Recording"),
    MIXING("Mixing"),
    MASTERED("Mastered"),
    RELEASED("Released");

    companion object {
        fun fromRaw(raw: String?): AlbumStatus =
            entries.firstOrNull { it.name == raw } ?: WRITING
    }
}

enum class SongStatus(val label: String, val badge: String) {
    DRAFT("Draft", "Draft"),
    IN_PROGRESS("In Progress", "In Progress"),
    COMPLETE("Complete", "✓ Complete");

    companion object {
        fun fromRaw(raw: String?): SongStatus =
            entries.firstOrNull { it.name == raw } ?: DRAFT
    }
}

enum class TakeType(val label: String) {
    VOCAL("Vocal"),
    INSTRUMENTAL("Instrumental"),
    FULL_DEMO("Full Demo"),
    ALT_MIX("Alternate Mix");

    companion object {
        fun fromRaw(raw: String?): TakeType =
            entries.firstOrNull { it.name == raw } ?: VOCAL
    }
}

enum class IdentityLayer(val label: String, val shortBadge: String) {
    UNLINKED("Unlinked File", "Standalone"),
    SAME_RECORDING("Layer 1 · Same Recording", "Same Audio"),
    SAME_SONG_DIFFERENT_RECORDING("Layer 2 · Same Song, Different Recording", "Version"),
    SIMILAR_SONG("Layer 3 · Similar / Related Song", "Related");

    companion object {
        fun fromRaw(raw: String?): IdentityLayer =
            entries.firstOrNull { it.name == raw } ?: UNLINKED
    }
}

enum class VersionType(val label: String) {
    ORIGINAL("Original"),
    REMIX("Remix"),
    EXTENDED_MIX("Extended Mix"),
    RADIO_EDIT("Radio Edit"),
    LIVE("Live"),
    ACOUSTIC("Acoustic"),
    COVER("Cover"),
    INSTRUMENTAL("Instrumental"),
    KARAOKE("Karaoke"),
    REMASTER("Remaster"),
    SPED_UP("Sped-Up"),
    SLOWED_REVERB("Slowed & Reverb"),
    ALTERNATE_RECORDING("Alternate Recording"),
    DEMO("Demo"),
    EXPLICIT_EDIT("Explicit Edit"),
    CLEAN_EDIT("Clean Edit");

    companion object {
        fun fromRaw(raw: String?): VersionType =
            entries.firstOrNull { it.name == raw } ?: ORIGINAL
    }
}

enum class FamilyRole(val label: String) {
    RECORDINGS("Recordings"),
    LIVE("Live"),
    EXPORTS("Exports"),
    REFERENCES("References");

    companion object {
        fun fromRaw(raw: String?): FamilyRole =
            entries.firstOrNull { it.name == raw } ?: RECORDINGS
    }
}

enum class ConfidenceTier(val label: String, val rangeLabel: String) {
    AUTOMATIC("Automatic", "95–100%"),
    SUGGESTED_MATCH("Suggested Match", "80–94%"),
    MANUAL_REVIEW("Manual Review", "Below 80%");

    companion object {
        fun fromConfidence(confidence: Double): ConfidenceTier = when {
            confidence >= 0.95 -> AUTOMATIC
            confidence >= 0.80 -> SUGGESTED_MATCH
            else -> MANUAL_REVIEW
        }

        fun fromRaw(raw: String?): ConfidenceTier =
            entries.firstOrNull { it.name == raw } ?: MANUAL_REVIEW
    }
}

enum class VersionMatchStatus(val label: String) {
    UNSCANNED("Not Scanned"),
    AUTO_GROUPED("Auto-Grouped"),
    SUGGESTED("Suggested Match"),
    MANUAL_REVIEW("Manual Review"),
    CONFIRMED("Confirmed"),
    REJECTED("Split / Distinct");

    companion object {
        fun fromRaw(raw: String?): VersionMatchStatus =
            entries.firstOrNull { it.name == raw } ?: UNSCANNED
    }
}

data class EvolutionStageEntry(
    val stageName: String,
    val detail: String,
    val linkedTrackOrRefId: String = "",
) {
    fun serialize(): String = listOf(
        stageName.replace("|", "/").trim(),
        detail.replace("|", "/").trim(),
        linkedTrackOrRefId.replace("|", "/").trim(),
    ).joinToString("|")

    companion object {
        fun parse(raw: String): EvolutionStageEntry {
            val parts = raw.split("|")
            return EvolutionStageEntry(
                stageName = parts.getOrNull(0).orEmpty().ifBlank { "Stage" },
                detail = parts.getOrNull(1).orEmpty(),
                linkedTrackOrRefId = parts.getOrNull(2).orEmpty(),
            )
        }
    }
}

data class RelatedSongLink(
    val targetId: String,
    val targetTitle: String,
    val relationType: String,
    val confidencePercent: Int,
    val note: String = "",
) {
    fun serialize(): String = listOf(
        targetId.replace("|", "/").trim(),
        targetTitle.replace("|", "/").trim(),
        relationType.replace("|", "/").trim(),
        confidencePercent.coerceIn(0, 100).toString(),
        note.replace("|", "/").trim(),
    ).joinToString("|")

    companion object {
        fun parse(raw: String): RelatedSongLink {
            val parts = raw.split("|")
            return RelatedSongLink(
                targetId = parts.getOrNull(0).orEmpty(),
                targetTitle = parts.getOrNull(1).orEmpty().ifBlank { "Related Track" },
                relationType = parts.getOrNull(2).orEmpty().ifBlank { "Adaptation" },
                confidencePercent = parts.getOrNull(3)?.toIntOrNull() ?: 70,
                note = parts.getOrNull(4).orEmpty(),
            )
        }
    }
}

data class VersionScanProgress(
    val isScanning: Boolean = false,
    val statusText: String = "",
    val completedSteps: Int = 0,
    val totalSteps: Int = 0,
    val errorMessage: String? = null,
)

@Keep
@IgnoreExtraProperties
data class MusicalUniverse(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val slug: String = "",
    val description: String = "",
    val rulesSummary: String = "",
    val exclusions: List<String> = emptyList(),
    val protectedUniverse: Boolean = false,
    val systemDefault: Boolean = false,
    val accentHex: String = "#8B5CF6",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TrackMetadata(
    @DocumentId val id: String = "",
    val userId: String = "",
    val universeId: String = "",
    val localUri: String = "",
    val title: String = "",
    val artist: String = "Unknown Artist",
    val album: String = "Local Audio",
    val genre: String = "",
    val durationMs: Long = 0L,
    val folderPath: String = "",
    val favorite: Boolean = false,
    val playCount: Long = 0L,
    val lastPlayedAtMs: Long = 0L,
    val bpm: Double = 0.0,
    val musicalKey: String = "",
    val energyScore: Double = 0.0,
    val energyLevel: String = EnergyLevel.UNANALYZED.name,
    val bpmSource: String = MetricSource.UNAVAILABLE.name,
    val keySource: String = MetricSource.UNAVAILABLE.name,
    val energySource: String = MetricSource.UNAVAILABLE.name,
    val guitarTuning: String = "",
    val timeSignature: String = "",
    val characteristicTags: List<String> = emptyList(),
    val lyrics: String = "",
    val notes: String = "",
    val bundledAsset: Boolean = false,
    val songIdentityId: String = "",
    val recordingFingerprintId: String = "",
    val identityLayer: String = IdentityLayer.UNLINKED.name,
    val versionType: String = VersionType.ORIGINAL.name,
    val familyRole: String = FamilyRole.RECORDINGS.name,
    val confidenceTier: String = ConfidenceTier.MANUAL_REVIEW.name,
    val versionConfidence: Double = 0.0,
    val versionMatchStatus: String = VersionMatchStatus.UNSCANNED.name,
    val evolutionStage: String = "",
    val audioFingerprintHex: String = "",
    val chromaSignature: String = "",
    val composer: String = "",
    val isrc: String = "",
    val musicBrainzRecordingId: String = "",
    val musicBrainzWorkId: String = "",
    val detectionMethodSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedEnergyLevel: EnergyLevel get() = EnergyLevel.fromRaw(energyLevel)
    val parsedBpmSource: MetricSource get() = MetricSource.fromRaw(bpmSource)
    val parsedKeySource: MetricSource get() = MetricSource.fromRaw(keySource)
    val parsedEnergySource: MetricSource get() = MetricSource.fromRaw(energySource)
    val parsedIdentityLayer: IdentityLayer get() = IdentityLayer.fromRaw(identityLayer)
    val parsedVersionType: VersionType get() = VersionType.fromRaw(versionType)
    val parsedFamilyRole: FamilyRole get() = FamilyRole.fromRaw(familyRole)
    val parsedConfidenceTier: ConfidenceTier get() = ConfidenceTier.fromRaw(confidenceTier)
    val parsedVersionMatchStatus: VersionMatchStatus get() = VersionMatchStatus.fromRaw(versionMatchStatus)
}

@Keep
@IgnoreExtraProperties
data class SongIdentity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val universeId: String = "",
    val projectId: String = "",
    val canonicalTitle: String = "",
    val primaryArtist: String = "",
    val canonicalTrackId: String = "",
    val composer: String = "",
    val musicalWorkId: String = "",
    val familyNotes: String = "",
    val evolutionSummary: String = "",
    val evolutionStages: List<String> = emptyList(),
    val relatedSongLinks: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun parsedEvolutionStages(): List<EvolutionStageEntry> =
        evolutionStages.map { EvolutionStageEntry.parse(it) }

    fun parsedRelatedSongLinks(): List<RelatedSongLink> =
        relatedSongLinks.map { RelatedSongLink.parse(it) }
}

@Keep
@IgnoreExtraProperties
data class PlaylistCollection(
    @DocumentId val id: String = "",
    val userId: String = "",
    val universeId: String = "",
    val crossover: Boolean = false,
    val collectionType: String = CollectionType.PLAYLIST.name,
    val parentCollectionId: String? = null,
    val name: String = "",
    val description: String = "",
    val trackIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SoundLabSet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val universeId: String = "",
    val projectId: String? = null,
    val name: String = "",
    val trackAId: String = "",
    val trackBId: String = "",
    val loopStartMs: Long = 0L,
    val loopEndMs: Long = 0L,
    val comparisonFocus: String = "FULL",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SoundLabNote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val setId: String = "",
    val trackId: String = "",
    val timestampMs: Long = 0L,
    val category: String = StudyCategory.PRODUCTION.name,
    val sectionTag: String = "",
    val noteText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AlbumWorkspace(
    @DocumentId val id: String = "",
    val userId: String = "",
    val universeId: String = "",
    val catalogueGroup: String = "Writeous",
    val title: String = "",
    val releaseFormat: String = AlbumFormat.EP.name,
    val status: String = AlbumStatus.WRITING.name,
    val concept: String = "",
    val description: String = "",
    val albumNotes: String = "",
    val artworkNotes: String = "",
    val releaseNotes: String = "",
    val targetTrackCount: Long = 4L,
    val themes: List<String> = emptyList(),
    val songThemeMap: Map<String, List<String>> = emptyMap(),
    val trackIds: List<String> = emptyList(),
    val referenceTrackIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedFormat: AlbumFormat get() = AlbumFormat.fromRaw(releaseFormat)
    val parsedStatus: AlbumStatus get() = AlbumStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class AlbumVersion(
    @DocumentId val id: String = "",
    val userId: String = "",
    val albumId: String = "",
    val versionNumber: Long = 1L,
    val editionLabel: String = "Original Sequence",
    val trackIdsSnapshot: List<String> = emptyList(),
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SongwritingProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val universeId: String = "",
    val albumId: String? = null,
    val catalogueGroup: String = "Writeous",
    val releaseType: String = ReleaseType.DEMO.name,
    val songStatus: String = SongStatus.DRAFT.name,
    val title: String = "",
    val concept: String = "",
    val currentLyrics: String = "",
    val songStructure: String = "",
    val instrumentalDirection: String = "",
    val vocalDirection: String = "",
    val productionDirection: String = "",
    val notes: String = "",
    val referenceTrackIds: List<String> = emptyList(),
    val crossoverUniverseIds: List<String> = emptyList(),
    val targetBpm: Long = 138L,
    val targetKey: String = "C Minor",
    val demoCount: Long = 0L,
    val revisionCount: Long = 0L,
    val estimatedDurationMs: Long = 210000L,
    val arScores: List<Long> = List(13) { 0L },
    val arStrengths: String = "",
    val arWeaknesses: String = "",
    val arOpportunities: String = "",
    val arGenrePositioning: String = "",
    val arReferenceComparisons: String = "",
    val arRepeatListen: String = "",
    val arReleaseReadiness: String = "Early Development",
    val arHonestAssessment: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedSongStatus: SongStatus get() = SongStatus.fromRaw(songStatus)
    val hasLyricsContent: Boolean get() = currentLyrics.trim().length >= 20
    val hasRecordedDemo: Boolean get() = demoCount > 0L
    val hasSelfEvaluation: Boolean get() = arScores.any { it > 0L }
    val arAverageScore: Double
        get() {
            val scored = arScores.filter { it > 0L }
            return if (scored.isEmpty()) 0.0 else scored.average()
        }
}

data class AlbumReadinessSummary(
    val currentTracks: Int,
    val targetTracks: Int,
    val completedTracks: Int,
    val lyricsCompleteCount: Int,
    val demosCompleteCount: Int,
    val evaluatedCount: Int,
    val totalDemoCount: Int,
    val averageScore: Double,
    val estimatedRuntimeMs: Long,
    val completionPercent: Int,
) {
    companion object {
        fun compute(album: AlbumWorkspace, tracks: List<SongwritingProject>): AlbumReadinessSummary {
            val target = maxOf(album.targetTrackCount.toInt().coerceAtLeast(1), tracks.size)
            val completed = tracks.count { it.parsedSongStatus == SongStatus.COMPLETE }
            val lyricsOk = tracks.count { it.hasLyricsContent }
            val demosOk = tracks.count { it.hasRecordedDemo }
            val evaluatedOk = tracks.count { it.hasSelfEvaluation }
            val totalDemos = tracks.sumOf { it.demoCount.toInt().coerceAtLeast(0) }
            val scoredSongs = tracks.filter { it.hasSelfEvaluation }
            val avgScore = if (scoredSongs.isEmpty()) 0.0 else scoredSongs.map { it.arAverageScore }.average()
            val runtime = tracks.sumOf { it.estimatedDurationMs.coerceAtLeast(0L) }

            // Hybrid data-driven completion: per target slot, track presence + lyrics + demo + A&R + explicit Complete status
            val trackScore = tracks.sumOf { p ->
                var pts = 0.25 // assigned/created song
                if (p.hasLyricsContent) pts += 0.25
                if (p.hasRecordedDemo) pts += 0.20
                if (p.hasSelfEvaluation) pts += 0.15
                if (p.parsedSongStatus == SongStatus.COMPLETE) pts += 0.15
                else if (p.parsedSongStatus == SongStatus.IN_PROGRESS) pts += 0.07
                pts.coerceAtMost(1.0)
            }
            val pct = ((trackScore / target.toDouble()) * 100.0).toInt().coerceIn(0, 100)
            return AlbumReadinessSummary(
                currentTracks = tracks.size,
                targetTracks = target,
                completedTracks = completed,
                lyricsCompleteCount = lyricsOk,
                demosCompleteCount = demosOk,
                evaluatedCount = evaluatedOk,
                totalDemoCount = totalDemos,
                averageScore = avgScore,
                estimatedRuntimeMs = runtime,
                completionPercent = pct,
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class LyricRevision(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val versionNumber: Long = 1L,
    val label: String = "",
    val lyricsText: String = "",
    val changeNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DemoTake(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val title: String = "",
    val takeType: String = TakeType.VOCAL.name,
    val localFilePath: String = "",
    val durationMs: Long = 0L,
    val bpmAtRecording: Long = 0L,
    val lockedOriginal: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class InfluenceEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val universeId: String = "",
    val artistName: String = "",
    val albumOrSong: String = "",
    val characteristicTags: List<String> = emptyList(),
    val vocalStyleTags: List<String> = emptyList(),
    val guitarToneTags: List<String> = emptyList(),
    val structureNotes: String = "",
    val studyNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class RepeatModeState { OFF, ALL, ONE }

data class EqualizerPreset(
    val name: String,
    val bandLevelsMb: List<Int>,
)

data class PlaybackUiState(
    val currentTrack: TrackMetadata? = null,
    val queue: List<TrackMetadata> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeState = RepeatModeState.OFF,
    val playbackSpeed: Float = 1.0f,
    val crossfadeSeconds: Int = 0,
    val gaplessEnabled: Boolean = true,
    val audioSessionId: Int = 0,
    val activeEqPreset: String = "Flat",
    val eqBandCount: Int = 5,
    val eqBandFrequenciesHz: List<Int> = listOf(60, 230, 910, 3600, 14000),
    val eqBandLevelsMb: List<Int> = listOf(0, 0, 0, 0, 0),
    val eqMinMb: Int = -1500,
    val eqMaxMb: Int = 1500,
    val deckATrack: TrackMetadata? = null,
    val deckBTrack: TrackMetadata? = null,
    val activeDeck: String = "A",
    val deckAPositionMs: Long = 0L,
    val deckBPositionMs: Long = 0L,
    val loopEnabled: Boolean = false,
    val loopStartMs: Long = 0L,
    val loopEndMs: Long = 0L,
)

data class AnalysisProgress(
    val isAnalyzing: Boolean = false,
    val currentTrackTitle: String = "",
    val completedCount: Int = 0,
    val totalCount: Int = 0,
    val lastStatus: String = "",
)

data class MetronomeUiState(
    val isRunning: Boolean = false,
    val bpm: Int = 138,
    val beatsPerMeasure: Int = 4,
    val beatSubdivision: Int = 4,
    val currentBeat: Int = 0,
    val accentFirstBeat: Boolean = true,
)

data class QuickRecordUiState(
    val isRecording: Boolean = false,
    val elapsedMs: Long = 0L,
    val amplitudeNormalized: Float = 0f,
    val selectedTakeType: TakeType = TakeType.VOCAL,
    val lastSavedPath: String? = null,
    val errorMessage: String? = null,
)

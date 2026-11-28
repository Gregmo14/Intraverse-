package com.example.data.firebase

import android.net.Uri
import com.example.audio.AudioAnalysisResult
import com.example.audio.BundledStemGenerator
import com.example.audio.BundledStemSpec
import com.example.data.model.AlbumFormat
import com.example.data.model.AlbumStatus
import com.example.data.model.AlbumVersion
import com.example.data.model.AlbumWorkspace
import com.example.data.model.CollectionType
import com.example.data.model.ConfidenceTier
import com.example.data.model.DemoTake
import com.example.data.model.EnergyLevel
import com.example.data.model.EvolutionStageEntry
import com.example.data.model.FamilyRole
import com.example.data.model.IdentityLayer
import com.example.data.model.InfluenceEntry
import com.example.data.model.IntraverseSeedData
import com.example.data.model.LyricRevision
import com.example.data.model.MetricSource
import com.example.data.model.MusicalUniverse
import com.example.data.model.PlaylistCollection
import com.example.data.model.RelatedSongLink
import com.example.data.model.ReleaseType
import com.example.data.model.SongIdentity
import com.example.data.model.SongStatus
import com.example.data.model.SongwritingProject
import com.example.data.model.SoundLabNote
import com.example.data.model.SoundLabSet
import com.example.data.model.StudyCategory
import com.example.data.model.TakeType
import com.example.data.model.TrackMetadata
import com.example.data.model.VersionMatchStatus
import com.example.data.model.VersionType
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class IntraverseRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google.")

    private fun userRoot(uid: String) = db.collection("users").document(uid)

    private fun <T> safeSnapshotsFlow(
        uid: String,
        path: String,
        source: Flow<List<T>>,
    ): Flow<List<T>> = flow {
        emitAll(
            source.catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val ex = firestoreError ?: (error as? Exception)
                if (ex != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(ex, OperationType.LIST, path)
                }
                throw error
            }
        )
    }

    fun observeUniverses(uid: String): Flow<List<MusicalUniverse>> = safeSnapshotsFlow(
        uid,
        "users/$uid/universes",
        userRoot(uid).collection("universes").snapshots().map { snap ->
            snap.toObjects(MusicalUniverse::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        },
    )

    fun observeTracks(uid: String): Flow<List<TrackMetadata>> = safeSnapshotsFlow(
        uid,
        "users/$uid/tracks",
        userRoot(uid).collection("tracks").snapshots().map { snap ->
            snap.toObjects(TrackMetadata::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        },
    )

    fun observeSongIdentities(uid: String): Flow<List<SongIdentity>> = safeSnapshotsFlow(
        uid,
        "users/$uid/songIdentities",
        userRoot(uid).collection("songIdentities").snapshots().map { snap ->
            snap.toObjects(SongIdentity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        },
    )

    fun observePlaylists(uid: String): Flow<List<PlaylistCollection>> = safeSnapshotsFlow(
        uid,
        "users/$uid/playlists",
        userRoot(uid).collection("playlists").snapshots().map { snap ->
            snap.toObjects(PlaylistCollection::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        },
    )

    fun observeSoundLabSets(uid: String): Flow<List<SoundLabSet>> = safeSnapshotsFlow(
        uid,
        "users/$uid/soundLabSets",
        userRoot(uid).collection("soundLabSets").snapshots().map { snap ->
            snap.toObjects(SoundLabSet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        },
    )

    fun observeSoundLabNotes(uid: String, setId: String): Flow<List<SoundLabNote>> = safeSnapshotsFlow(
        uid,
        "users/$uid/soundLabSets/$setId/notes",
        userRoot(uid).collection("soundLabSets").document(setId).collection("notes")
            .snapshots()
            .map { snap ->
                snap.toObjects(SoundLabNote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.timestampMs }
            },
    )

    fun observeAlbums(uid: String): Flow<List<AlbumWorkspace>> = safeSnapshotsFlow(
        uid,
        "users/$uid/albums",
        userRoot(uid).collection("albums").snapshots().map { snap ->
            snap.toObjects(AlbumWorkspace::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        },
    )

    fun observeAlbumVersions(uid: String, albumId: String): Flow<List<AlbumVersion>> = safeSnapshotsFlow(
        uid,
        "users/$uid/albums/$albumId/versions",
        userRoot(uid).collection("albums").document(albumId).collection("versions")
            .snapshots()
            .map { snap ->
                snap.toObjects(AlbumVersion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.versionNumber }
            },
    )

    fun observeProjects(uid: String): Flow<List<SongwritingProject>> = safeSnapshotsFlow(
        uid,
        "users/$uid/projects",
        userRoot(uid).collection("projects").snapshots().map { snap ->
            snap.toObjects(SongwritingProject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        },
    )

    fun observeRevisions(uid: String, projectId: String): Flow<List<LyricRevision>> = safeSnapshotsFlow(
        uid,
        "users/$uid/projects/$projectId/revisions",
        userRoot(uid).collection("projects").document(projectId).collection("revisions")
            .snapshots()
            .map { snap ->
                snap.toObjects(LyricRevision::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.versionNumber }
            },
    )

    fun observeDemos(uid: String, projectId: String): Flow<List<DemoTake>> = safeSnapshotsFlow(
        uid,
        "users/$uid/projects/$projectId/demos",
        userRoot(uid).collection("projects").document(projectId).collection("demos")
            .snapshots()
            .map { snap ->
                snap.toObjects(DemoTake::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            },
    )

    fun observeInfluences(uid: String): Flow<List<InfluenceEntry>> = safeSnapshotsFlow(
        uid,
        "users/$uid/influences",
        userRoot(uid).collection("influences").snapshots().map { snap ->
            snap.toObjects(InfluenceEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        },
    )

    suspend fun seedDefaultWorkspaceIfNeeded(bundledStems: Map<BundledStemSpec, Uri>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val existingUniverses = userRoot(uid).collection("universes").limit(1).get().await()
            if (existingUniverses.isEmpty) {
                val batch = db.batch()
                IntraverseSeedData.defaultUniverses(uid).forEach { (docId, payload) ->
                    val ref = userRoot(uid).collection("universes").document(docId)
                    batch.set(
                        ref,
                        payload + mapOf(
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
                IntraverseSeedData.defaultInfluences(uid).forEach { (docId, payload) ->
                    val ref = userRoot(uid).collection("influences").document(docId)
                    batch.set(
                        ref,
                        payload + mapOf(
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
                IntraverseSeedData.defaultProjects(uid).forEach { (docId, payload) ->
                    val ref = userRoot(uid).collection("projects").document(docId)
                    batch.set(
                        ref,
                        payload + mapOf(
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                    val initialLyrics = payload["currentLyrics"] as? String ?: ""
                    val revRef = ref.collection("revisions").document("rev_1")
                    batch.set(
                        revRef,
                        mapOf(
                            "userId" to uid,
                            "projectId" to docId,
                            "versionNumber" to 1L,
                            "label" to "Seed Draft v1",
                            "lyricsText" to initialLyrics,
                            "changeNote" to "Initial workspace creation",
                            "createdAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
                val defaultSetRef = userRoot(uid).collection("soundLabSets").document("set_writeous_study")
                batch.set(
                    defaultSetRef,
                    mapOf(
                        "userId" to uid,
                        "universeId" to IntraverseSeedData.UNIVERSE_POST_MODERNCORE,
                        "projectId" to "proj_writeous_1",
                        "name" to "Writeous Riff & Contrast Study",
                        "trackAId" to "bundled_writeous_riff",
                        "trackBId" to "bundled_hebrew_posthc",
                        "loopStartMs" to 0L,
                        "loopEndMs" to 6500L,
                        "comparisonFocus" to "INSTRUMENTAL",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                batch.commit().await()
            }

            // Seed default Album Workspaces if none exist yet (supports upgrading existing accounts cleanly)
            val existingAlbums = userRoot(uid).collection("albums").limit(1).get().await()
            if (existingAlbums.isEmpty) {
                val albumBatch = db.batch()
                val existingProjectIds = userRoot(uid).collection("projects").get().await().documents.map { it.id }.toSet()
                IntraverseSeedData.defaultProjects(uid).forEach { (docId, payload) ->
                    if (!existingProjectIds.contains(docId)) {
                        val ref = userRoot(uid).collection("projects").document(docId)
                        albumBatch.set(
                            ref,
                            payload + mapOf(
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            ),
                        )
                        val initialLyrics = payload["currentLyrics"] as? String ?: ""
                        albumBatch.set(
                            ref.collection("revisions").document("rev_1"),
                            mapOf(
                                "userId" to uid,
                                "projectId" to docId,
                                "versionNumber" to 1L,
                                "label" to "Seed Draft v1",
                                "lyricsText" to initialLyrics,
                                "changeNote" to "Initial workspace creation",
                                "createdAt" to FieldValue.serverTimestamp(),
                            ),
                        )
                    } else if (docId == "proj_writeous_1" || docId == "proj_spilled_ink_1") {
                        val albumId = payload["albumId"] as? String
                        if (!albumId.isNullOrBlank()) {
                            albumBatch.update(
                                userRoot(uid).collection("projects").document(docId),
                                mapOf("albumId" to albumId, "updatedAt" to FieldValue.serverTimestamp()),
                            )
                        }
                    }
                }
                IntraverseSeedData.defaultAlbums(uid).forEach { (albumId, payload) ->
                    val albumRef = userRoot(uid).collection("albums").document(albumId)
                    albumBatch.set(
                        albumRef,
                        payload + mapOf(
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                    @Suppress("UNCHECKED_CAST")
                    val trackIds = (payload["trackIds"] as? List<String>) ?: emptyList()
                    albumBatch.set(
                        albumRef.collection("versions").document("ver_1"),
                        mapOf(
                            "userId" to uid,
                            "albumId" to albumId,
                            "versionNumber" to 1L,
                            "editionLabel" to "Original Sequence",
                            "trackIdsSnapshot" to trackIds,
                            "notes" to "Initial album pacing & track order",
                            "createdAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
                albumBatch.commit().await()
            }

            // Ensure bundled audio stems & My Songs MP3s exist in tracks collection with real duration & URI
            val existingTracks = userRoot(uid).collection("tracks").get().await()
                .associateBy { it.id }
            val stemBatch = db.batch()
            var hasStemWrites = false
            bundledStems.forEach { (spec, uri) ->
                val existingDoc = existingTracks[spec.id]
                val realDurationMs = BundledStemGenerator.readDurationMs(uri, spec.durationMs)
                val folderLabel = if (spec.assetPath != null) "My Songs" else "Bundled Studio Stems"

                val seededVersionInfo: Map<String, Any> = when (spec.id) {
                    "my_song_silence_melodic" -> mapOf(
                        "songIdentityId" to "sid_let_the_silence_speak",
                        "recordingFingerprintId" to "A001",
                        "identityLayer" to IdentityLayer.SAME_RECORDING.name,
                        "versionType" to VersionType.ORIGINAL.name,
                        "familyRole" to FamilyRole.RECORDINGS.name,
                        "confidenceTier" to ConfidenceTier.AUTOMATIC.name,
                        "versionConfidence" to 1.0,
                        "versionMatchStatus" to VersionMatchStatus.AUTO_GROUPED.name,
                        "evolutionStage" to "V1 Demo / Melodic Mix",
                        "detectionMethodSummary" to "Anchor recording · Canonical work identity (S001)",
                    )
                    "my_song_silence_rise" -> mapOf(
                        "songIdentityId" to "sid_let_the_silence_speak",
                        "recordingFingerprintId" to "A002",
                        "identityLayer" to IdentityLayer.SAME_SONG_DIFFERENT_RECORDING.name,
                        "versionType" to VersionType.ALTERNATE_RECORDING.name,
                        "familyRole" to FamilyRole.RECORDINGS.name,
                        "confidenceTier" to ConfidenceTier.AUTOMATIC.name,
                        "versionConfidence" to 0.96,
                        "versionMatchStatus" to VersionMatchStatus.AUTO_GROUPED.name,
                        "evolutionStage" to "Band Demo / Rise Mix",
                        "detectionMethodSummary" to "Layer 2 Version · Lyrics 100% · Duration 99% · Rise-era alternate arrangement",
                    )
                    "my_song_silence_alt2" -> mapOf(
                        "songIdentityId" to "sid_let_the_silence_speak",
                        "recordingFingerprintId" to "A003",
                        "identityLayer" to IdentityLayer.SAME_SONG_DIFFERENT_RECORDING.name,
                        "versionType" to VersionType.ALTERNATE_RECORDING.name,
                        "familyRole" to FamilyRole.EXPORTS.name,
                        "confidenceTier" to ConfidenceTier.AUTOMATIC.name,
                        "versionConfidence" to 0.95,
                        "versionMatchStatus" to VersionMatchStatus.AUTO_GROUPED.name,
                        "evolutionStage" to "Full Arrangement (Alt v2)",
                        "detectionMethodSummary" to "Layer 2 Version · Lyrics 100% · Duration 99% · Alt bounce #2",
                    )
                    "my_song_silence_live" -> mapOf(
                        "songIdentityId" to "sid_let_the_silence_speak",
                        "recordingFingerprintId" to "A004",
                        "identityLayer" to IdentityLayer.SAME_SONG_DIFFERENT_RECORDING.name,
                        "versionType" to VersionType.LIVE.name,
                        "familyRole" to FamilyRole.LIVE.name,
                        "confidenceTier" to ConfidenceTier.SUGGESTED_MATCH.name,
                        "versionConfidence" to 0.91,
                        "versionMatchStatus" to VersionMatchStatus.SUGGESTED.name,
                        "evolutionStage" to "Live Performance",
                        "detectionMethodSummary" to "Layer 2 Version (Live) · Lyrics 100% · Suggested Match awaiting confirmation",
                    )
                    "my_song_silence_slow_live" -> mapOf(
                        "songIdentityId" to "sid_let_the_silence_speak",
                        "recordingFingerprintId" to "A005",
                        "identityLayer" to IdentityLayer.SAME_SONG_DIFFERENT_RECORDING.name,
                        "versionType" to VersionType.SLOWED_REVERB.name,
                        "familyRole" to FamilyRole.LIVE.name,
                        "confidenceTier" to ConfidenceTier.SUGGESTED_MATCH.name,
                        "versionConfidence" to 0.87,
                        "versionMatchStatus" to VersionMatchStatus.SUGGESTED.name,
                        "evolutionStage" to "Live Slow Adaptation",
                        "detectionMethodSummary" to "Layer 2 Version (Slowed/Live) · Tempo-shifted vocal & chord profile",
                    )
                    "my_song_gatekeepers_nightmare" -> mapOf(
                        "songIdentityId" to "sid_gatekeepers_nightmare",
                        "recordingFingerprintId" to "A001",
                        "identityLayer" to IdentityLayer.SAME_RECORDING.name,
                        "versionType" to VersionType.ORIGINAL.name,
                        "familyRole" to FamilyRole.RECORDINGS.name,
                        "confidenceTier" to ConfidenceTier.AUTOMATIC.name,
                        "versionConfidence" to 1.0,
                        "versionMatchStatus" to VersionMatchStatus.CONFIRMED.name,
                        "evolutionStage" to "Original Master",
                        "detectionMethodSummary" to "Distinct composition (S002) · Kept separate from Let The Silence Speak",
                    )
                    else -> emptyMap()
                }

                if (existingDoc == null) {
                    val ref = userRoot(uid).collection("tracks").document(spec.id)
                    stemBatch.set(
                        ref,
                        mapOf(
                            "userId" to uid,
                            "universeId" to spec.universeId,
                            "localUri" to uri.toString(),
                            "title" to spec.title,
                            "artist" to spec.artist,
                            "album" to spec.album,
                            "genre" to spec.genre,
                            "durationMs" to realDurationMs,
                            "folderPath" to folderLabel,
                            "favorite" to (spec.assetPath != null),
                            "playCount" to 0L,
                            "lastPlayedAtMs" to 0L,
                            "bpm" to 0.0,
                            "musicalKey" to "",
                            "energyScore" to 0.0,
                            "energyLevel" to EnergyLevel.UNANALYZED.name,
                            "bpmSource" to MetricSource.UNAVAILABLE.name,
                            "keySource" to MetricSource.UNAVAILABLE.name,
                            "energySource" to MetricSource.UNAVAILABLE.name,
                            "guitarTuning" to spec.guitarTuning,
                            "timeSignature" to spec.timeSignature,
                            "characteristicTags" to spec.characteristicTags,
                            "lyrics" to spec.lyrics,
                            "notes" to spec.notes,
                            "bundledAsset" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ) + seededVersionInfo,
                    )
                    hasStemWrites = true
                } else {
                    val patch = mutableMapOf<String, Any>()
                    if (existingDoc.getString("localUri") != uri.toString()) {
                        patch["localUri"] = uri.toString()
                    }
                    if ((existingDoc.getLong("durationMs") ?: 0L) <= 12000L && realDurationMs > 12000L) {
                        patch["durationMs"] = realDurationMs
                    }
                    if (seededVersionInfo.isNotEmpty() && existingDoc.getString("songIdentityId").isNullOrBlank()) {
                        patch.putAll(seededVersionInfo)
                    }
                    if (patch.isNotEmpty()) {
                        patch["updatedAt"] = FieldValue.serverTimestamp()
                        stemBatch.update(existingDoc.reference, patch)
                        hasStemWrites = true
                    }
                }
            }

            // Seed My Songs playlist, Sound Lab comparison set, and Song Identity families idempotently
            val existingMySongsPlaylist = userRoot(uid).collection("playlists").document("pl_my_songs").get().await()
            if (!existingMySongsPlaylist.exists()) {
                stemBatch.set(
                    userRoot(uid).collection("playlists").document("pl_my_songs"),
                    mapOf(
                        "userId" to uid,
                        "universeId" to IntraverseSeedData.UNIVERSE_POST_MODERNCORE,
                        "crossover" to false,
                        "collectionType" to CollectionType.PLAYLIST.name,
                        "name" to "My Songs",
                        "description" to "Your uploaded tracks ready for playback, Song Family evolution tracking & Sound Lab A/B.",
                        "trackIds" to BundledStemGenerator.MY_SONG_IDS,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                hasStemWrites = true
            }

            val existingMySongsLabSet = userRoot(uid).collection("soundLabSets").document("set_my_songs_ab").get().await()
            if (!existingMySongsLabSet.exists()) {
                stemBatch.set(
                    userRoot(uid).collection("soundLabSets").document("set_my_songs_ab"),
                    mapOf(
                        "userId" to uid,
                        "universeId" to IntraverseSeedData.UNIVERSE_POST_MODERNCORE,
                        "name" to "Silence Speak: Melodic vs Rise Mix",
                        "trackAId" to "my_song_silence_melodic",
                        "trackBId" to "my_song_silence_rise",
                        "loopStartMs" to 45000L,
                        "loopEndMs" to 72000L,
                        "comparisonFocus" to "CHORUS",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                hasStemWrites = true
            }

            val existingSilenceIdentity = userRoot(uid).collection("songIdentities").document("sid_let_the_silence_speak").get().await()
            if (!existingSilenceIdentity.exists()) {
                stemBatch.set(
                    userRoot(uid).collection("songIdentities").document("sid_let_the_silence_speak"),
                    mapOf(
                        "userId" to uid,
                        "universeId" to IntraverseSeedData.UNIVERSE_POST_MODERNCORE,
                        "canonicalTitle" to "Let The Silence Speak",
                        "primaryArtist" to "My Songs",
                        "canonicalTrackId" to "my_song_silence_melodic",
                        "musicalWorkId" to "S001",
                        "familyNotes" to "5 related bounces & live takes grouped into one Song Family without merging original audio files.",
                        "evolutionSummary" to "Evolved from V1 Melodic Mix -> Rise Mix -> Alt Mix v2 -> Live Cut -> Live Slow Cut.",
                        "evolutionStages" to listOf(
                            EvolutionStageEntry("V1 Demo / Melodic Mix", "Original Early-2010s melodic post-hardcore cut", "my_song_silence_melodic").serialize(),
                            EvolutionStageEntry("Band Demo / Rise Mix", "Rise-era punchier snare & guitar take", "my_song_silence_rise").serialize(),
                            EvolutionStageEntry("Full Arrangement (Alt v2)", "Alternate bounce #2 export", "my_song_silence_alt2").serialize(),
                            EvolutionStageEntry("Live Performance", "Live energy cut (Suggested Match 91%)", "my_song_silence_live").serialize(),
                            EvolutionStageEntry("Live Slow Adaptation", "Slowed live feel cut (Suggested Match 87%)", "my_song_silence_slow_live").serialize(),
                        ),
                        "relatedSongLinks" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                stemBatch.set(
                    userRoot(uid).collection("songIdentities").document("sid_gatekeepers_nightmare"),
                    mapOf(
                        "userId" to uid,
                        "universeId" to IntraverseSeedData.UNIVERSE_POST_MODERNCORE,
                        "canonicalTitle" to "Gatekeeper's Nightmare",
                        "primaryArtist" to "My Songs",
                        "canonicalTrackId" to "my_song_gatekeepers_nightmare",
                        "musicalWorkId" to "S002",
                        "familyNotes" to "Distinct original composition.",
                        "evolutionSummary" to "Standalone original master recording.",
                        "evolutionStages" to listOf(
                            EvolutionStageEntry("Original Master", "Uploaded original master cut", "my_song_gatekeepers_nightmare").serialize(),
                        ),
                        "relatedSongLinks" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                hasStemWrites = true
            }

            if (hasStemWrites) stemBatch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/seed")
            Result.failure(e)
        }
    }

    suspend fun createCustomUniverse(
        name: String,
        description: String,
        rulesSummary: String,
        exclusions: List<String>,
        accentHex: String = "#8B5CF6",
    ): Result<String> {
        val cleanName = name.trim().take(80)
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Universe name required"))
        val slug = cleanName.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifEmpty { "custom-universe" }.take(60)
        val id = "univ_${UUID.randomUUID().toString().take(8)}"
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/universes/$id"
        return try {
            requireUserId()
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "slug" to slug,
                "description" to description.trim().take(600),
                "rulesSummary" to rulesSummary.trim().take(1500),
                "exclusions" to exclusions.map { it.trim() }.filter { it.isNotEmpty() }.take(20),
                "protectedUniverse" to false,
                "systemDefault" to false,
                "accentHex" to accentHex.take(16),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            userRoot(uid).collection("universes").document(id).set(payload).await()
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertLocalTracks(tracks: List<TrackMetadata>): Result<Unit> {
        if (tracks.isEmpty()) return Result.success(Unit)
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            requireUserId()
            val existingDocs = userRoot(uid).collection("tracks").get().await().documents.associateBy { it.id }
            val chunks = tracks.chunked(350)
            for (chunk in chunks) {
                val batch = db.batch()
                var ops = 0
                for (t in chunk) {
                    val safeId = t.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
                    val ref = userRoot(uid).collection("tracks").document(safeId)
                    val existing = existingDocs[safeId]
                    if (existing == null) {
                        batch.set(
                            ref,
                            mapOf(
                                "userId" to uid,
                                "universeId" to t.universeId.ifBlank { IntraverseSeedData.UNIVERSE_POST_MODERNCORE },
                                "localUri" to t.localUri.take(1000),
                                "title" to t.title.ifBlank { "Untitled" }.take(160),
                                "artist" to t.artist.take(120),
                                "album" to t.album.take(120),
                                "genre" to t.genre.take(80),
                                "durationMs" to t.durationMs.coerceAtLeast(0L),
                                "folderPath" to t.folderPath.take(500),
                                "favorite" to t.favorite,
                                "playCount" to 0L,
                                "lastPlayedAtMs" to 0L,
                                "bpm" to 0.0,
                                "musicalKey" to "",
                                "energyScore" to 0.0,
                                "energyLevel" to EnergyLevel.UNANALYZED.name,
                                "bpmSource" to MetricSource.UNAVAILABLE.name,
                                "keySource" to MetricSource.UNAVAILABLE.name,
                                "energySource" to MetricSource.UNAVAILABLE.name,
                                "guitarTuning" to t.guitarTuning.take(40),
                                "timeSignature" to t.timeSignature.take(16),
                                "characteristicTags" to t.characteristicTags.take(25),
                                "lyrics" to t.lyrics.take(12000),
                                "notes" to t.notes.take(3000),
                                "bundledAsset" to t.bundledAsset,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            ),
                        )
                        ops++
                    } else if (existing.getString("localUri") != t.localUri && t.localUri.isNotBlank()) {
                        batch.update(
                            ref,
                            mapOf("localUri" to t.localUri.take(1000), "updatedAt" to FieldValue.serverTimestamp()),
                        )
                        ops++
                    }
                }
                if (ops > 0) batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/tracks")
            Result.failure(e)
        }
    }

    suspend fun saveAudioAnalysis(trackId: String, result: AudioAnalysisResult): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/tracks/$trackId"
        return try {
            requireUserId()
            val bpmSource = if (result.bpm > 0.0) MetricSource.DETECTED.name else MetricSource.UNAVAILABLE.name
            val keySource = if (result.musicalKey.isNotBlank()) MetricSource.DETECTED.name else MetricSource.UNAVAILABLE.name
            val energySource = if (result.success) MetricSource.DETECTED.name else MetricSource.UNAVAILABLE.name

            val updates = mutableMapOf<String, Any>(
                "bpm" to result.bpm.coerceIn(0.0, 350.0),
                "musicalKey" to result.musicalKey.take(32),
                "energyScore" to result.energyScore.coerceIn(0.0, 1.0),
                "energyLevel" to result.energyLevel.name,
                "bpmSource" to bpmSource,
                "keySource" to keySource,
                "energySource" to energySource,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (result.audioFingerprintHex.isNotBlank()) {
                updates["audioFingerprintHex"] = result.audioFingerprintHex.take(512)
            }
            if (result.chromaSignature.isNotBlank()) {
                updates["chromaSignature"] = result.chromaSignature.take(256)
            }
            userRoot(uid).collection("tracks").document(trackId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Smart Version Detection, Song Families & Creative Evolution ---

    suspend fun applySmartVersionDetectionResults(
        updatedTracks: List<TrackMetadata>,
        identities: List<SongIdentity>,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            requireUserId()
            val existingIdentityIds = userRoot(uid).collection("songIdentities").get().await().documents.map { it.id }.toSet()
            val batch = db.batch()
            var ops = 0

            for (identity in identities) {
                val ref = userRoot(uid).collection("songIdentities").document(identity.id)
                val data = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "universeId" to identity.universeId,
                    "canonicalTitle" to identity.canonicalTitle.ifBlank { "Untitled Song" }.take(160),
                    "primaryArtist" to identity.primaryArtist.take(120),
                    "canonicalTrackId" to identity.canonicalTrackId.take(128),
                    "composer" to identity.composer.take(160),
                    "musicalWorkId" to identity.musicalWorkId.take(64),
                    "familyNotes" to identity.familyNotes.take(2000),
                    "evolutionSummary" to identity.evolutionSummary.take(2000),
                    "evolutionStages" to identity.evolutionStages.take(40),
                    "relatedSongLinks" to identity.relatedSongLinks.take(40),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (identity.projectId.isNotBlank()) data["projectId"] = identity.projectId.take(128)

                if (existingIdentityIds.contains(identity.id)) {
                    data.remove("userId")
                    batch.update(ref, data)
                } else {
                    data["createdAt"] = FieldValue.serverTimestamp()
                    batch.set(ref, data)
                }
                ops++
                if (ops >= 380) {
                    batch.commit().await()
                    ops = 0
                }
            }

            val trackBatch = db.batch()
            var tOps = 0
            for (t in updatedTracks) {
                val ref = userRoot(uid).collection("tracks").document(t.id)
                val patch = mutableMapOf<String, Any>(
                    "songIdentityId" to t.songIdentityId.take(128),
                    "recordingFingerprintId" to t.recordingFingerprintId.take(128),
                    "identityLayer" to t.identityLayer,
                    "versionType" to t.versionType,
                    "familyRole" to t.familyRole,
                    "confidenceTier" to t.confidenceTier,
                    "versionConfidence" to t.versionConfidence.coerceIn(0.0, 1.0),
                    "versionMatchStatus" to t.versionMatchStatus,
                    "evolutionStage" to t.evolutionStage.take(80),
                    "detectionMethodSummary" to t.detectionMethodSummary.take(1200),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (t.audioFingerprintHex.isNotBlank()) patch["audioFingerprintHex"] = t.audioFingerprintHex.take(512)
                if (t.chromaSignature.isNotBlank()) patch["chromaSignature"] = t.chromaSignature.take(256)
                if (t.musicBrainzRecordingId.isNotBlank()) patch["musicBrainzRecordingId"] = t.musicBrainzRecordingId.take(64)
                if (t.musicBrainzWorkId.isNotBlank()) patch["musicBrainzWorkId"] = t.musicBrainzWorkId.take(64)
                if (t.isrc.isNotBlank()) patch["isrc"] = t.isrc.take(32)
                if (t.bpm > 0.0) {
                    patch["bpm"] = t.bpm.coerceIn(0.0, 350.0)
                    patch["bpmSource"] = MetricSource.DETECTED.name
                }
                if (t.musicalKey.isNotBlank()) {
                    patch["musicalKey"] = t.musicalKey.take(32)
                    patch["keySource"] = MetricSource.DETECTED.name
                }
                if (t.energyLevel != EnergyLevel.UNANALYZED.name) {
                    patch["energyScore"] = t.energyScore.coerceIn(0.0, 1.0)
                    patch["energyLevel"] = t.energyLevel
                    patch["energySource"] = MetricSource.DETECTED.name
                }
                trackBatch.update(ref, patch)
                tOps++
                if (tOps >= 380) {
                    trackBatch.commit().await()
                    tOps = 0
                }
            }
            if (ops > 0) batch.commit().await()
            if (tOps > 0) trackBatch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/songIdentities")
            Result.failure(e)
        }
    }

    suspend fun confirmOrUpdateTrackVersion(
        trackId: String,
        identityLayer: IdentityLayer,
        versionType: VersionType,
        familyRole: FamilyRole,
        evolutionStage: String,
        status: VersionMatchStatus,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/tracks/$trackId"
        return try {
            requireUserId()
            val conf = if (status == VersionMatchStatus.CONFIRMED) 1.0 else 0.85
            userRoot(uid).collection("tracks").document(trackId).update(
                mapOf(
                    "identityLayer" to identityLayer.name,
                    "versionType" to versionType.name,
                    "familyRole" to familyRole.name,
                    "evolutionStage" to evolutionStage.trim().take(80),
                    "versionMatchStatus" to status.name,
                    "versionConfidence" to conf,
                    "confidenceTier" to ConfidenceTier.fromConfidence(conf).name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun splitTrackToOwnIdentity(track: TrackMetadata): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val newIdentityId = "sid_${UUID.randomUUID().toString().take(8)}"
        return try {
            requireUserId()
            val batch = db.batch()
            val cleanTitle = track.title.substringBefore(" (").trim().ifEmpty { track.title }.take(160)
            batch.set(
                userRoot(uid).collection("songIdentities").document(newIdentityId),
                mapOf(
                    "userId" to uid,
                    "universeId" to track.universeId,
                    "canonicalTitle" to cleanTitle,
                    "primaryArtist" to track.artist.take(120),
                    "canonicalTrackId" to track.id,
                    "musicalWorkId" to "S${newIdentityId.takeLast(3).uppercase()}",
                    "familyNotes" to "Split into an independent Song Identity by creator.",
                    "evolutionSummary" to "$cleanTitle · Standalone song identity",
                    "evolutionStages" to listOf(
                        EvolutionStageEntry("Original Recording", track.title, track.id).serialize(),
                    ),
                    "relatedSongLinks" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.update(
                userRoot(uid).collection("tracks").document(track.id),
                mapOf(
                    "songIdentityId" to newIdentityId,
                    "recordingFingerprintId" to "A001",
                    "identityLayer" to IdentityLayer.SAME_RECORDING.name,
                    "versionType" to VersionType.ORIGINAL.name,
                    "familyRole" to FamilyRole.RECORDINGS.name,
                    "versionMatchStatus" to VersionMatchStatus.CONFIRMED.name,
                    "versionConfidence" to 1.0,
                    "confidenceTier" to ConfidenceTier.AUTOMATIC.name,
                    "detectionMethodSummary" to "Manually split into independent Song Identity",
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(newIdentityId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/songIdentities/$newIdentityId")
            Result.failure(e)
        }
    }

    suspend fun addEvolutionStage(
        identity: SongIdentity,
        stageName: String,
        detail: String,
        linkedTrackOrRefId: String = "",
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanStage = stageName.trim()
        if (cleanStage.isEmpty()) return Result.failure(IllegalArgumentException("Stage name required"))
        return try {
            requireUserId()
            val entry = EvolutionStageEntry(cleanStage, detail.trim(), linkedTrackOrRefId).serialize()
            val updated = (identity.evolutionStages + entry).distinct().take(40)
            userRoot(uid).collection("songIdentities").document(identity.id).update(
                mapOf(
                    "evolutionStages" to updated,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/songIdentities/${identity.id}")
            Result.failure(e)
        }
    }

    suspend fun linkRelatedLayer3Song(
        identity: SongIdentity,
        targetTrack: TrackMetadata,
        relationType: String,
        confidencePercent: Int,
        note: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            requireUserId()
            val link = RelatedSongLink(
                targetId = targetTrack.id,
                targetTitle = targetTrack.title,
                relationType = relationType.ifBlank { "Adaptation" },
                confidencePercent = confidencePercent.coerceIn(0, 100),
                note = note.trim(),
            ).serialize()
            val updated = (identity.relatedSongLinks.filterNot { it.startsWith("${targetTrack.id}|") } + link).take(40)
            userRoot(uid).collection("songIdentities").document(identity.id).update(
                mapOf(
                    "relatedSongLinks" to updated,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/songIdentities/${identity.id}")
            Result.failure(e)
        }
    }

    suspend fun updateTrackMetadata(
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
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/tracks/$trackId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "title" to title.trim().ifEmpty { "Untitled" }.take(160),
                "artist" to artist.trim().take(120),
                "album" to album.trim().take(120),
                "genre" to genre.trim().take(80),
                "universeId" to universeId,
                "guitarTuning" to guitarTuning.trim().take(40),
                "timeSignature" to timeSignature.trim().take(16),
                "characteristicTags" to tags.take(25),
                "lyrics" to lyrics.take(12000),
                "notes" to notes.take(3000),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (bpmManual != null && bpmManual > 0.0) {
                updates["bpm"] = bpmManual.coerceIn(0.0, 350.0)
                updates["bpmSource"] = MetricSource.MANUAL.name
            }
            if (!keyManual.isNullOrBlank()) {
                updates["musicalKey"] = keyManual.trim().take(32)
                updates["keySource"] = MetricSource.MANUAL.name
            }
            userRoot(uid).collection("tracks").document(trackId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFavorite(trackId: String, newFavorite: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/tracks/$trackId"
        return try {
            requireUserId()
            userRoot(uid).collection("tracks").document(trackId).update(
                mapOf("favorite" to newFavorite, "updatedAt" to FieldValue.serverTimestamp()),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordTrackPlayed(trackId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/tracks/$trackId"
        return try {
            requireUserId()
            userRoot(uid).collection("tracks").document(trackId).update(
                mapOf(
                    "playCount" to FieldValue.increment(1),
                    "lastPlayedAtMs" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createPlaylistOrCollection(
        universeId: String,
        name: String,
        description: String,
        collectionType: CollectionType,
        isCrossover: Boolean,
        parentCollectionId: String? = null,
        initialTrackIds: List<String> = emptyList(),
    ): Result<String> {
        val cleanName = name.trim().take(100)
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Name cannot be empty"))
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val id = "pl_${UUID.randomUUID().toString().take(8)}"
        val path = "users/$uid/playlists/$id"
        return try {
            requireUserId()
            val payload = mapOf(
                "userId" to uid,
                "universeId" to universeId,
                "crossover" to isCrossover,
                "collectionType" to collectionType.name,
                "parentCollectionId" to parentCollectionId?.takeIf { it.isNotBlank() },
                "name" to cleanName,
                "description" to description.trim().take(500),
                "trackIds" to initialTrackIds.distinct().take(200),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as Map<String, Any>
            userRoot(uid).collection("playlists").document(id).set(payload).await()
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePlaylistTracks(playlistId: String, trackIds: List<String>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/playlists/$playlistId"
        return try {
            requireUserId()
            userRoot(uid).collection("playlists").document(playlistId).update(
                mapOf(
                    "trackIds" to trackIds.distinct().take(200),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun renamePlaylist(playlistId: String, newName: String, newDescription: String): Result<Unit> {
        val cleanName = newName.trim().take(100)
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Playlist name cannot be empty"))
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/playlists/$playlistId"
        return try {
            requireUserId()
            userRoot(uid).collection("playlists").document(playlistId).update(
                mapOf(
                    "name" to cleanName,
                    "description" to newDescription.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePlaylist(playlistId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/playlists/$playlistId"
        return try {
            requireUserId()
            userRoot(uid).collection("playlists").document(playlistId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createSoundLabSet(
        universeId: String,
        name: String,
        trackAId: String,
        trackBId: String,
        comparisonFocus: String,
        projectId: String? = null,
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val id = "set_${UUID.randomUUID().toString().take(8)}"
        val path = "users/$uid/soundLabSets/$id"
        return try {
            requireUserId()
            val payload = mapOf(
                "userId" to uid,
                "universeId" to universeId,
                "projectId" to projectId?.takeIf { it.isNotBlank() },
                "name" to name.trim().ifEmpty { "Untitled Study" }.take(100),
                "trackAId" to trackAId.take(128),
                "trackBId" to trackBId.take(128),
                "loopStartMs" to 0L,
                "loopEndMs" to 0L,
                "comparisonFocus" to comparisonFocus.ifBlank { "FULL" }.take(40),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as Map<String, Any>
            userRoot(uid).collection("soundLabSets").document(id).set(payload).await()
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSoundLabSetDecksAndLoop(
        setId: String,
        trackAId: String,
        trackBId: String,
        loopStartMs: Long,
        loopEndMs: Long,
        comparisonFocus: String,
        projectId: String? = null,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/soundLabSets/$setId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "trackAId" to trackAId.take(128),
                "trackBId" to trackBId.take(128),
                "loopStartMs" to loopStartMs.coerceAtLeast(0L),
                "loopEndMs" to loopEndMs.coerceAtLeast(0L),
                "comparisonFocus" to comparisonFocus.ifBlank { "FULL" }.take(40),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (!projectId.isNullOrBlank()) updates["projectId"] = projectId.take(128)
            userRoot(uid).collection("soundLabSets").document(setId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addSoundLabNote(
        setId: String,
        trackId: String,
        timestampMs: Long,
        category: StudyCategory,
        sectionTag: String,
        noteText: String,
    ): Result<String> {
        val cleanText = noteText.trim().take(1000)
        if (cleanText.isEmpty()) return Result.failure(IllegalArgumentException("Note text required"))
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val noteId = "note_${UUID.randomUUID().toString().take(8)}"
        val path = "users/$uid/soundLabSets/$setId/notes/$noteId"
        return try {
            requireUserId()
            val payload = mapOf(
                "userId" to uid,
                "setId" to setId,
                "trackId" to trackId.take(128),
                "timestampMs" to timestampMs.coerceAtLeast(0L),
                "category" to category.name,
                "sectionTag" to sectionTag.trim().take(60),
                "noteText" to cleanText,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            userRoot(uid).collection("soundLabSets").document(setId).collection("notes").document(noteId)
                .set(payload).await()
            Result.success(noteId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Album Workspaces & Tracklist Versions ---

    suspend fun createAlbumWorkspace(
        universeId: String,
        catalogueGroup: String,
        title: String,
        format: AlbumFormat,
        status: AlbumStatus,
        concept: String,
        description: String,
        targetTrackCount: Long,
        themes: List<String>,
    ): Result<String> {
        val cleanTitle = title.trim().take(120)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Album title required"))
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val albumId = "album_${UUID.randomUUID().toString().take(8)}"
        val albumRef = userRoot(uid).collection("albums").document(albumId)
        return try {
            requireUserId()
            val batch = db.batch()
            batch.set(
                albumRef,
                mapOf(
                    "userId" to uid,
                    "universeId" to universeId,
                    "catalogueGroup" to catalogueGroup.trim().ifEmpty { "Writeous" }.take(60),
                    "title" to cleanTitle,
                    "releaseFormat" to format.name,
                    "status" to status.name,
                    "concept" to concept.trim().take(1500),
                    "description" to description.trim().take(2000),
                    "albumNotes" to "",
                    "artworkNotes" to "",
                    "releaseNotes" to "",
                    "targetTrackCount" to targetTrackCount.coerceIn(1L, 60L),
                    "themes" to themes.map { it.trim() }.filter { it.isNotEmpty() }.take(30),
                    "songThemeMap" to emptyMap<String, List<String>>(),
                    "trackIds" to emptyList<String>(),
                    "referenceTrackIds" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.set(
                albumRef.collection("versions").document("ver_1"),
                mapOf(
                    "userId" to uid,
                    "albumId" to albumId,
                    "versionNumber" to 1L,
                    "editionLabel" to "Initial Sequence",
                    "trackIdsSnapshot" to emptyList<String>(),
                    "notes" to "Album workspace initialized",
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(albumId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, albumRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateAlbumDetails(
        albumId: String,
        updates: Map<String, Any>,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/albums/$albumId"
        return try {
            requireUserId()
            val safeUpdates = updates.toMutableMap().apply {
                remove("id")
                remove("userId")
                remove("createdAt")
                put("updatedAt", FieldValue.serverTimestamp())
            }
            userRoot(uid).collection("albums").document(albumId).update(safeUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun reorderAlbumTracks(albumId: String, orderedTrackIds: List<String>): Result<Unit> =
        updateAlbumDetails(albumId, mapOf("trackIds" to orderedTrackIds.distinct().take(100)))

    suspend fun assignSongToAlbum(
        projectId: String,
        targetAlbumId: String?,
        previousAlbumId: String?,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            requireUserId()
            val batch = db.batch()
            val projRef = userRoot(uid).collection("projects").document(projectId)
            val projUpdate = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            if (targetAlbumId.isNullOrBlank()) {
                projUpdate["albumId"] = FieldValue.delete()
            } else {
                projUpdate["albumId"] = targetAlbumId
            }
            batch.update(projRef, projUpdate)
            if (!previousAlbumId.isNullOrBlank() && previousAlbumId != targetAlbumId) {
                batch.update(
                    userRoot(uid).collection("albums").document(previousAlbumId),
                    mapOf(
                        "trackIds" to FieldValue.arrayRemove(projectId),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            if (!targetAlbumId.isNullOrBlank()) {
                batch.update(
                    userRoot(uid).collection("albums").document(targetAlbumId),
                    mapOf(
                        "trackIds" to FieldValue.arrayUnion(projectId),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/projects/$projectId")
            Result.failure(e)
        }
    }

    suspend fun saveAlbumVersionSnapshot(
        albumId: String,
        nextVersionNumber: Long,
        editionLabel: String,
        trackIdsSnapshot: List<String>,
        notes: String,
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val verId = "ver_${nextVersionNumber}_${UUID.randomUUID().toString().take(6)}"
        val verRef = userRoot(uid).collection("albums").document(albumId)
            .collection("versions").document(verId)
        return try {
            requireUserId()
            verRef.set(
                mapOf(
                    "userId" to uid,
                    "albumId" to albumId,
                    "versionNumber" to nextVersionNumber.coerceAtLeast(1L),
                    "editionLabel" to editionLabel.trim().ifEmpty { "Sequence v$nextVersionNumber" }.take(80),
                    "trackIdsSnapshot" to trackIdsSnapshot.distinct().take(100),
                    "notes" to notes.trim().take(1500),
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(verId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, verRef.path)
            Result.failure(e)
        }
    }

    // --- Songwriting Projects, Revisions & Demos ---

    suspend fun createSongwritingProject(
        universeId: String,
        catalogueGroup: String,
        releaseType: ReleaseType,
        title: String,
        concept: String,
        targetBpm: Long,
        targetKey: String,
        albumId: String? = null,
        songStatus: SongStatus = SongStatus.DRAFT,
    ): Result<String> {
        val cleanTitle = title.trim().take(120)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Project title required"))
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val id = "proj_${UUID.randomUUID().toString().take(8)}"
        val projRef = userRoot(uid).collection("projects").document(id)
        return try {
            requireUserId()
            val batch = db.batch()
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "universeId" to universeId,
                "catalogueGroup" to catalogueGroup.trim().ifEmpty { "Intraverse" }.take(60),
                "releaseType" to releaseType.name,
                "songStatus" to songStatus.name,
                "title" to cleanTitle,
                "concept" to concept.trim().take(1000),
                "currentLyrics" to "",
                "songStructure" to "",
                "instrumentalDirection" to "",
                "vocalDirection" to "",
                "productionDirection" to "",
                "notes" to "",
                "referenceTrackIds" to emptyList<String>(),
                "crossoverUniverseIds" to emptyList<String>(),
                "targetBpm" to targetBpm.coerceIn(0L, 350L),
                "targetKey" to targetKey.trim().take(32),
                "demoCount" to 0L,
                "revisionCount" to 0L,
                "estimatedDurationMs" to 210000L,
                "arScores" to List(13) { 0L },
                "arStrengths" to "",
                "arWeaknesses" to "",
                "arOpportunities" to "",
                "arGenrePositioning" to "",
                "arReferenceComparisons" to "",
                "arRepeatListen" to "",
                "arReleaseReadiness" to "Early Development",
                "arHonestAssessment" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (!albumId.isNullOrBlank()) {
                payload["albumId"] = albumId
            }
            batch.set(projRef, payload)
            if (!albumId.isNullOrBlank()) {
                batch.update(
                    userRoot(uid).collection("albums").document(albumId),
                    mapOf(
                        "trackIds" to FieldValue.arrayUnion(id),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.commit().await()
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, projRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateProjectDetails(
        projectId: String,
        updates: Map<String, Any>,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/projects/$projectId"
        return try {
            requireUserId()
            val safeUpdates = updates.toMutableMap().apply {
                remove("id")
                remove("userId")
                remove("createdAt")
                put("updatedAt", FieldValue.serverTimestamp())
            }
            userRoot(uid).collection("projects").document(projectId).update(safeUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveImmutableLyricRevision(
        projectId: String,
        nextVersionNumber: Long,
        label: String,
        lyricsText: String,
        changeNote: String,
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val revId = "rev_${nextVersionNumber}_${UUID.randomUUID().toString().take(6)}"
        val projRef = userRoot(uid).collection("projects").document(projectId)
        val revRef = projRef.collection("revisions").document(revId)
        return try {
            requireUserId()
            val batch = db.batch()
            batch.set(
                revRef,
                mapOf(
                    "userId" to uid,
                    "projectId" to projectId,
                    "versionNumber" to nextVersionNumber.coerceAtLeast(1L),
                    "label" to label.trim().ifEmpty { "Revision v$nextVersionNumber" }.take(80),
                    "lyricsText" to lyricsText.take(20000),
                    "changeNote" to changeNote.trim().take(400),
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.update(
                projRef,
                mapOf(
                    "currentLyrics" to lyricsText.take(20000),
                    "revisionCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(revId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, revRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveDemoTake(
        projectId: String,
        title: String,
        takeType: TakeType,
        localFilePath: String,
        durationMs: Long,
        bpmAtRecording: Int,
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val demoId = "demo_${UUID.randomUUID().toString().take(8)}"
        val projRef = userRoot(uid).collection("projects").document(projectId)
        val demoRef = projRef.collection("demos").document(demoId)
        return try {
            requireUserId()
            val batch = db.batch()
            batch.set(
                demoRef,
                mapOf(
                    "userId" to uid,
                    "projectId" to projectId,
                    "title" to title.trim().ifEmpty { "${takeType.label} Take" }.take(120),
                    "takeType" to takeType.name,
                    "localFilePath" to localFilePath.take(500),
                    "durationMs" to durationMs.coerceAtLeast(0L),
                    "bpmAtRecording" to bpmAtRecording.coerceIn(0, 350).toLong(),
                    "lockedOriginal" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.update(
                projRef,
                mapOf(
                    "demoCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(demoId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, demoRef.path)
            Result.failure(e)
        }
    }

    suspend fun addInfluenceEntry(
        universeId: String,
        artistName: String,
        albumOrSong: String,
        characteristicTags: List<String>,
        vocalStyleTags: List<String>,
        guitarToneTags: List<String>,
        structureNotes: String,
        studyNotes: String,
    ): Result<String> {
        val cleanArtist = artistName.trim().take(100)
        if (cleanArtist.isEmpty()) return Result.failure(IllegalArgumentException("Artist name required"))
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val id = "inf_${UUID.randomUUID().toString().take(8)}"
        val path = "users/$uid/influences/$id"
        return try {
            requireUserId()
            val payload = mapOf(
                "userId" to uid,
                "universeId" to universeId,
                "artistName" to cleanArtist,
                "albumOrSong" to albumOrSong.trim().take(140),
                "characteristicTags" to characteristicTags.take(25),
                "vocalStyleTags" to vocalStyleTags.take(15),
                "guitarToneTags" to guitarToneTags.take(15),
                "structureNotes" to structureNotes.trim().take(1000),
                "studyNotes" to studyNotes.trim().take(2000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            userRoot(uid).collection("influences").document(id).set(payload).await()
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun buildBackupExportJson(
        universes: List<MusicalUniverse>,
        tracks: List<TrackMetadata>,
        playlists: List<PlaylistCollection>,
        albums: List<AlbumWorkspace>,
        projects: List<SongwritingProject>,
        influences: List<InfluenceEntry>,
    ): String {
        return JSONObject().apply {
            put("app", "Intraverse Studio")
            put("exportedAtMs", System.currentTimeMillis())
            put("universes", JSONArray(universes.map { u -> JSONObject().put("id", u.id).put("name", u.name).put("protected", u.protectedUniverse) }))
            put("tracksCount", tracks.size)
            put("playlistsCount", playlists.size)
            put("albums", JSONArray(albums.map { a ->
                JSONObject().put("id", a.id).put("title", a.title).put("format", a.releaseFormat).put("status", a.status).put("trackIds", JSONArray(a.trackIds))
            }))
            put("projects", JSONArray(projects.map { p -> JSONObject().put("id", p.id).put("title", p.title).put("albumId", p.albumId ?: "").put("songStatus", p.songStatus).put("catalogueGroup", p.catalogueGroup).put("lyrics", p.currentLyrics) }))
            put("influencesCount", influences.size)
        }.toString(2)
    }
}

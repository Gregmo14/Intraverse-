package com.example.audio

import android.content.Context
import com.example.data.model.ConfidenceTier
import com.example.data.model.EvolutionStageEntry
import com.example.data.model.FamilyRole
import com.example.data.model.IdentityLayer
import com.example.data.model.RelatedSongLink
import com.example.data.model.SongIdentity
import com.example.data.model.SongwritingProject
import com.example.data.model.TrackMetadata
import com.example.data.model.VersionMatchStatus
import com.example.data.model.VersionType
import java.security.MessageDigest
import kotlin.math.abs
import kotlin.math.roundToInt

data class PairMatchEvaluation(
    val layer: IdentityLayer,
    val confidence: Double,
    val confidenceTier: ConfidenceTier,
    val matchStatus: VersionMatchStatus,
    val versionType: VersionType,
    val familyRole: FamilyRole,
    val canonicalTitle: String,
    val evolutionStage: String,
    val relatedRelationLabel: String,
    val signalBreakdown: String,
)

data class VersionScanOutput(
    val updatedTracks: List<TrackMetadata>,
    val songIdentities: List<SongIdentity>,
    val autoCount: Int,
    val suggestedCount: Int,
    val manualReviewCount: Int,
    val relatedLinksCount: Int,
    val aiErrorMessage: String? = null,
)

/**
 * 5-Method Smart Version Detection Engine:
 * 1. On-device PCM Audio Fingerprinting & Chromagram Similarity
 * 2. Metadata, Filename Pattern, Duration/Tempo & Lyric Overlap Analysis
 * 3. Permitted Music Metadata API Lookup (MusicBrainz)
 * 4. Structured AI Version & Evolution Classification (Firebase AI Logic)
 * 5. Confidence-Based Grouping (95-100% Automatic, 80-94% Suggested, <80% Manual Review)
 *    with strict separation of Layer 1 (Same Recording), Layer 2 (Same Song), Layer 3 (Similar Song).
 */
object VersionDetectionEngine {

    private val VERSION_MODIFIER_REGEX = Regex(
        """\(([^)]+)\)|\[([^\]]+)\]|-\s*(live|remix|acoustic|instrumental|karaoke|remaster(?:ed)?|radio edit|extended(?: mix)?|sped up|slowed(?:\s*&\s*reverb)?|clean|explicit|demo|cover|alt(?:ernate)?(?:\s+mix)?(?:\s+v?\d+)?|rise mix|melodic mix|live cut|live slow cut)\b""",
        RegexOption.IGNORE_CASE,
    )

    private val NOISE_TOKEN_REGEX = Regex(
        """\b(genre|era|p|v\d+|mix|cut|take|version|ver|edit|track|demo|live|slow|slowed|reverb|sped|up|remix|acoustic|instrumental|karaoke|remaster|remastered|clean|explicit|radio|extended|cover|alt|alternate|original|rise|melodic)\b""",
        RegexOption.IGNORE_CASE,
    )

    suspend fun scanTracks(
        context: Context,
        userId: String,
        tracks: List<TrackMetadata>,
        projects: List<SongwritingProject>,
        existingIdentities: List<SongIdentity>,
        useAiAndOnlineLookup: Boolean,
        onProgress: (step: Int, total: Int, status: String) -> Unit,
    ): VersionScanOutput {
        if (tracks.isEmpty()) {
            return VersionScanOutput(emptyList(), emptyList(), 0, 0, 0, 0)
        }

        val totalSteps = tracks.size * 2 + 2
        var step = 0

        // Method 1: Ensure acoustic fingerprints & chromagrams exist for playable tracks
        val fingerprintedTracks = tracks.map { track ->
            step++
            onProgress(step, totalSteps, "Fingerprinting ${track.title}...")
            if (track.audioFingerprintHex.isNotBlank() && track.chromaSignature.isNotBlank()) {
                track
            } else if (track.localUri.isNotBlank()) {
                val res = AudioAnalyzer.analyzeUri(context, track.localUri)
                if (res.success || res.audioFingerprintHex.isNotBlank()) {
                    track.copy(
                        bpm = if (res.bpm > 0.0) res.bpm else track.bpm,
                        musicalKey = res.musicalKey.ifBlank { track.musicalKey },
                        energyScore = if (res.success) res.energyScore else track.energyScore,
                        energyLevel = if (res.success) res.energyLevel.name else track.energyLevel,
                        audioFingerprintHex = res.audioFingerprintHex,
                        chromaSignature = res.chromaSignature,
                    )
                } else {
                    track
                }
            } else {
                track
            }
        }

        // Method 3: Optional MusicBrainz enrichment when online lookup enabled
        val enrichedTracks = fingerprintedTracks.map { track ->
            step++
            if (useAiAndOnlineLookup && track.musicBrainzRecordingId.isBlank()) {
                onProgress(step, totalSteps, "Checking MusicBrainz for ${extractCanonicalTitle(track)}...")
                val mb = MusicBrainzClient.lookupRecording(extractCanonicalTitle(track), track.artist)
                if (mb != null) {
                    track.copy(
                        musicBrainzRecordingId = mb.recordingId,
                        musicBrainzWorkId = mb.workId,
                        isrc = mb.isrc.ifBlank { track.isrc },
                    )
                } else {
                    track
                }
            } else {
                track
            }
        }

        onProgress(++step, totalSteps, "Clustering Song Identities & Versions...")

        // Partition by Musical Universe — never cross-pollute separate Musical Universes automatically!
        val tracksByUniverse = enrichedTracks.groupBy { it.universeId }
        val updatedTracks = mutableListOf<TrackMetadata>()
        val resultIdentities = mutableListOf<SongIdentity>()
        var autoCount = 0
        var suggestedCount = 0
        var manualCount = 0
        var relatedCount = 0
        var aiError: String? = null

        val existingMap = existingIdentities.associateBy { it.id }

        for ((universeId, uniTracks) in tracksByUniverse) {
            val remaining = uniTracks.toMutableList()
            val handledIds = mutableSetOf<String>()

            // First anchor on existing confirmed tracks or Original tracks
            val sortedAnchors = remaining.sortedWith(
                compareBy<TrackMetadata>(
                    { it.parsedVersionMatchStatus != VersionMatchStatus.CONFIRMED },
                    { inferVersionTypeFromMetadata(it) != VersionType.ORIGINAL },
                    { it.title.length },
                ),
            )

            for (anchor in sortedAnchors) {
                if (handledIds.contains(anchor.id)) continue
                handledIds.add(anchor.id)

                val canonicalTitle = extractCanonicalTitle(anchor)
                val matchedMembers = mutableListOf<Pair<TrackMetadata, PairMatchEvaluation>>()
                val relatedLayer3Links = mutableListOf<RelatedSongLink>()

                val anchorEval = PairMatchEvaluation(
                    layer = IdentityLayer.SAME_SONG_DIFFERENT_RECORDING,
                    confidence = 1.0,
                    confidenceTier = ConfidenceTier.AUTOMATIC,
                    matchStatus = if (anchor.parsedVersionMatchStatus == VersionMatchStatus.CONFIRMED) {
                        VersionMatchStatus.CONFIRMED
                    } else {
                        VersionMatchStatus.AUTO_GROUPED
                    },
                    versionType = inferVersionTypeFromMetadata(anchor),
                    familyRole = inferFamilyRole(inferVersionTypeFromMetadata(anchor), anchor),
                    canonicalTitle = canonicalTitle,
                    evolutionStage = inferEvolutionStage(anchor, inferVersionTypeFromMetadata(anchor)),
                    relatedRelationLabel = "",
                    signalBreakdown = "Anchor recording · Canonical work identity",
                )
                matchedMembers.add(anchor to anchorEval)

                for (candidate in uniTracks) {
                    if (candidate.id == anchor.id || handledIds.contains(candidate.id)) continue
                    if (candidate.parsedVersionMatchStatus == VersionMatchStatus.REJECTED) continue

                    var eval = evaluatePair(anchor, candidate, canonicalTitle)

                    // Method 4: Use Firebase AI Logic for ambiguous / mid-confidence pairs or uncleaned filenames
                    val isAmbiguous = eval.confidence in 0.48..0.94
                    if (useAiAndOnlineLookup && isAmbiguous && aiError == null) {
                        val acousticPct = (AudioAnalyzer.computeAcousticSimilarity(
                            anchor.audioFingerprintHex,
                            candidate.audioFingerprintHex,
                            anchor.chromaSignature,
                            candidate.chromaSignature,
                        ).transposedChromaSimilarity * 100.0).roundToInt()
                        val lyricPct = (lyricJaccardSimilarity(anchor.lyrics, candidate.lyrics) * 100.0).roundToInt()
                        val durDiffSec = (abs(anchor.durationMs - candidate.durationMs) / 1000L).toInt()

                        val aiRes = VersionAiClassifier.classifyPair(
                            anchor = anchor,
                            candidate = candidate,
                            acousticSimPercent = acousticPct,
                            lyricSimPercent = lyricPct,
                            durationDiffSec = durDiffSec,
                        )
                        aiRes.onSuccess { ai ->
                            val blendedConf = ((eval.confidence * 0.55) + (ai.confidencePercent / 100.0 * 0.45))
                                .coerceIn(0.0, 1.0)
                            val finalTier = ConfidenceTier.fromConfidence(blendedConf)
                            val finalStatus = when (finalTier) {
                                ConfidenceTier.AUTOMATIC -> VersionMatchStatus.AUTO_GROUPED
                                ConfidenceTier.SUGGESTED_MATCH -> VersionMatchStatus.SUGGESTED
                                ConfidenceTier.MANUAL_REVIEW -> VersionMatchStatus.MANUAL_REVIEW
                            }
                            eval = eval.copy(
                                layer = ai.identityLayer,
                                confidence = blendedConf,
                                confidenceTier = finalTier,
                                matchStatus = finalStatus,
                                versionType = ai.versionType,
                                familyRole = ai.familyRole,
                                canonicalTitle = ai.canonicalTitle.ifBlank { canonicalTitle },
                                evolutionStage = ai.evolutionStage,
                                signalBreakdown = "${eval.signalBreakdown} · Gemini AI: ${ai.rationale}",
                            )
                        }.onFailure { err ->
                            aiError = err.localizedMessage ?: "AI classification unavailable"
                        }
                    }

                    when {
                        // Layer 3: Similar / Related Song (Cover, Translation, Tribute, Rewrite, Stem Remix)
                        // Kept strictly separated from Layer 1 & Layer 2 versions!
                        eval.layer == IdentityLayer.SIMILAR_SONG && eval.confidence >= 0.55 -> {
                            relatedLayer3Links.add(
                                RelatedSongLink(
                                    targetId = candidate.id,
                                    targetTitle = candidate.title,
                                    relationType = eval.relatedRelationLabel.ifBlank { eval.versionType.label },
                                    confidencePercent = (eval.confidence * 100.0).roundToInt(),
                                    note = eval.signalBreakdown.take(140),
                                ),
                            )
                            relatedCount++
                        }

                        // Layer 1 & Layer 2: Same Recording or Same Song Different Recording
                        (eval.layer == IdentityLayer.SAME_RECORDING ||
                            eval.layer == IdentityLayer.SAME_SONG_DIFFERENT_RECORDING) &&
                            eval.confidence >= 0.62 -> {
                            handledIds.add(candidate.id)
                            matchedMembers.add(candidate to eval)
                        }
                    }
                }

                // Assign deterministic Song Identity ID + Recording IDs
                val identityId = anchor.songIdentityId.ifBlank {
                    "sid_${shortStableHash("$universeId:$canonicalTitle")}"
                }

                // Link matching SongwritingProject in the same universe if title matches
                val linkedProject = projects.firstOrNull { proj ->
                    proj.universeId == universeId &&
                        normalizeTitleTokens(proj.title) == normalizeTitleTokens(canonicalTitle)
                }

                val recordingIdByAudio = mutableMapOf<String, String>()
                var recCounter = 1
                val anchorFpKey = anchor.audioFingerprintHex.ifBlank { anchor.id }
                recordingIdByAudio[anchorFpKey] = "A${recCounter.toString().padStart(3, '0')}"

                val evolutionEntries = mutableListOf<EvolutionStageEntry>()
                if (linkedProject != null) {
                    evolutionEntries.add(
                        EvolutionStageEntry(
                            stageName = "Lyric / Concept (${linkedProject.parsedSongStatus.label})",
                            detail = "${linkedProject.revisionCount} lyric rev(s) · ${linkedProject.demoCount} studio demo(s)",
                            linkedTrackOrRefId = linkedProject.id,
                        ),
                    )
                }

                matchedMembers.forEach { (track, eval) ->
                    val resolvedLayer = if (track.id == anchor.id && matchedMembers.any { it.first.id != anchor.id && it.second.layer == IdentityLayer.SAME_RECORDING }) {
                        IdentityLayer.SAME_RECORDING
                    } else if (track.id == anchor.id) {
                        IdentityLayer.SAME_RECORDING
                    } else {
                        eval.layer
                    }

                    val recId = if (resolvedLayer == IdentityLayer.SAME_RECORDING) {
                        recordingIdByAudio[anchorFpKey]!!
                    } else {
                        val fpKey = track.audioFingerprintHex.ifBlank { track.id }
                        recordingIdByAudio.getOrPut(fpKey) {
                            recCounter++
                            "A${recCounter.toString().padStart(3, '0')}"
                        }
                    }

                    // Preserve user manual confirmation if already confirmed for this identity
                    val keepConfirmed = track.parsedVersionMatchStatus == VersionMatchStatus.CONFIRMED &&
                        (track.songIdentityId.isBlank() || track.songIdentityId == identityId)

                    val finalStatus = if (keepConfirmed) VersionMatchStatus.CONFIRMED else eval.matchStatus
                    val finalConf = if (keepConfirmed) 1.0 else eval.confidence
                    val finalTier = ConfidenceTier.fromConfidence(finalConf)

                    when (finalTier) {
                        ConfidenceTier.AUTOMATIC -> autoCount++
                        ConfidenceTier.SUGGESTED_MATCH -> suggestedCount++
                        ConfidenceTier.MANUAL_REVIEW -> manualCount++
                    }

                    updatedTracks.add(
                        track.copy(
                            songIdentityId = identityId,
                            recordingFingerprintId = recId,
                            identityLayer = resolvedLayer.name,
                            versionType = eval.versionType.name,
                            familyRole = eval.familyRole.name,
                            confidenceTier = finalTier.name,
                            versionConfidence = finalConf,
                            versionMatchStatus = finalStatus.name,
                            evolutionStage = eval.evolutionStage,
                            detectionMethodSummary = eval.signalBreakdown.take(1150),
                        ),
                    )

                    evolutionEntries.add(
                        EvolutionStageEntry(
                            stageName = eval.evolutionStage,
                            detail = "${eval.versionType.label} · ${eval.familyRole.label} ($recId)",
                            linkedTrackOrRefId = track.id,
                        ),
                    )
                }

                val existingIdentity = existingMap[identityId]
                val mergedRelated = (existingIdentity?.relatedSongLinks.orEmpty() +
                    relatedLayer3Links.map { it.serialize() }).distinct().take(40)

                val workCode = existingIdentity?.musicalWorkId?.ifBlank { null }
                    ?: anchor.musicBrainzWorkId.ifBlank { null }
                    ?: "S${shortStableHash(identityId).take(3).uppercase()}"

                resultIdentities.add(
                    SongIdentity(
                        id = identityId,
                        userId = userId,
                        universeId = universeId,
                        projectId = linkedProject?.id ?: existingIdentity?.projectId.orEmpty(),
                        canonicalTitle = canonicalTitle,
                        primaryArtist = anchor.artist,
                        canonicalTrackId = anchor.id,
                        composer = anchor.composer.ifBlank { existingIdentity?.composer.orEmpty() },
                        musicalWorkId = workCode,
                        familyNotes = existingIdentity?.familyNotes.orEmpty(),
                        evolutionSummary = buildEvolutionSummary(canonicalTitle, matchedMembers.size, relatedLayer3Links.size),
                        evolutionStages = evolutionEntries.distinctBy { "${it.stageName}:${it.linkedTrackOrRefId}" }.map { it.serialize() },
                        relatedSongLinks = mergedRelated,
                    ),
                )
            }
        }

        onProgress(totalSteps, totalSteps, "Smart Version Detection complete")
        return VersionScanOutput(
            updatedTracks = updatedTracks,
            songIdentities = resultIdentities,
            autoCount = autoCount,
            suggestedCount = suggestedCount,
            manualReviewCount = manualCount,
            relatedLinksCount = relatedCount,
            aiErrorMessage = aiError,
        )
    }

    /**
     * Pure-Kotlin multi-signal pair evaluator (tested directly in Robolectric unit tests).
     * Distinguishes:
     * 1. Layer 1: SAME_RECORDING (identical audio fingerprint & duration, even if titles/folders differ)
     * 2. Layer 2: SAME_SONG_DIFFERENT_RECORDING (Studio/Live/Acoustic/Demo/Slowed/Remix/Alt mixes of same song)
     * 3. Layer 3: SIMILAR_SONG (Cover, Translation, Tribute, Stem Remix, Rewrite, Interpolation)
     * 4. DIFFERENT_SONG (Avoids false grouping even if title words are similar!)
     */
    fun evaluatePair(
        anchor: TrackMetadata,
        candidate: TrackMetadata,
        anchorCanonicalTitle: String = extractCanonicalTitle(anchor),
    ): PairMatchEvaluation {
        val candidateCanonical = extractCanonicalTitle(candidate)
        val versionType = inferVersionTypeFromMetadata(candidate)
        val familyRole = inferFamilyRole(versionType, candidate)
        val evolutionStage = inferEvolutionStage(candidate, versionType)

        // 1. Audio Fingerprinting & Acoustic Similarity
        val acoustic = AudioAnalyzer.computeAcousticSimilarity(
            fpA = anchor.audioFingerprintHex,
            fpB = candidate.audioFingerprintHex,
            chromaSigA = anchor.chromaSignature,
            chromaSigB = candidate.chromaSignature,
        )
        val hasAudioFp = anchor.audioFingerprintHex.isNotBlank() && candidate.audioFingerprintHex.isNotBlank()

        // 2. Metadata, Title, Artist, Duration & Lyric Overlap
        val titleSim = tokenJaccard(
            normalizeTitleTokens(anchorCanonicalTitle),
            normalizeTitleTokens(candidateCanonical),
        )
        val rawFolderCueSim = tokenJaccard(
            normalizeRawFilenameTokens(anchor.notes + " " + anchor.title + " " + anchor.genre),
            normalizeRawFilenameTokens(candidate.notes + " " + candidate.title + " " + candidate.genre),
        )
        val lyricSim = lyricJaccardSimilarity(anchor.lyrics, candidate.lyrics)
        val hasBothLyrics = anchor.lyrics.trim().length >= 30 && candidate.lyrics.trim().length >= 30
        val sameArtist = anchor.artist.isNotBlank() &&
            anchor.artist.equals(candidate.artist, ignoreCase = true)
        val sameComposer = anchor.composer.isNotBlank() &&
            anchor.composer.equals(candidate.composer, ignoreCase = true)
        val sameMbWork = anchor.musicBrainzWorkId.isNotBlank() &&
            anchor.musicBrainzWorkId == candidate.musicBrainzWorkId
        val sameIsrc = anchor.isrc.isNotBlank() && anchor.isrc == candidate.isrc

        val durMax = maxOf(anchor.durationMs, candidate.durationMs, 1L).toDouble()
        val durDiffMs = abs(anchor.durationMs - candidate.durationMs)
        val durationRatio = minOf(anchor.durationMs, candidate.durationMs).toDouble() / durMax
        val closeDuration = anchor.durationMs > 0L && candidate.durationMs > 0L && durDiffMs <= 4_500L
        val reasonableDuration = anchor.durationMs <= 0L || candidate.durationMs <= 0L ||
            durationRatio >= 0.72 || (versionType in listOf(VersionType.EXTENDED_MIX, VersionType.RADIO_EDIT, VersionType.SLOWED_REVERB, VersionType.SPED_UP) && durationRatio >= 0.45)

        // Anti-false-positive guard: if both tracks have lyrics and they share almost nothing (< 0.18),
        // AND audio fingerprints don't match identically, they are NOT the same song even with a similar title!
        if (hasBothLyrics && lyricSim < 0.18 && acoustic.fingerprintSimilarity < 0.90 && !sameMbWork) {
            return PairMatchEvaluation(
                layer = IdentityLayer.UNLINKED,
                confidence = (0.28 + titleSim * 0.25).coerceAtMost(0.54),
                confidenceTier = ConfidenceTier.MANUAL_REVIEW,
                matchStatus = VersionMatchStatus.MANUAL_REVIEW,
                versionType = VersionType.ORIGINAL,
                familyRole = FamilyRole.RECORDINGS,
                canonicalTitle = anchorCanonicalTitle,
                evolutionStage = "Distinct Song",
                relatedRelationLabel = "",
                signalBreakdown = "Title tokens partially overlap (${(titleSim * 100).roundToInt()}%) but lyrics (${(lyricSim * 100).roundToInt()}%) & audio diverge — kept separate",
            )
        }

        // Check Layer 1: Exact Same Recording (same audio fingerprint + close duration, no distinct-version cue)
        val isExactAudioMatch = (sameIsrc ||
            (hasAudioFp && acoustic.fingerprintSimilarity >= 0.94 && acoustic.chromaSimilarity >= 0.95 && closeDuration)) &&
            versionType in listOf(VersionType.ORIGINAL, VersionType.REMASTER, VersionType.EXPLICIT_EDIT, VersionType.CLEAN_EDIT)

        if (isExactAudioMatch) {
            val exactConf = if (sameIsrc || acoustic.fingerprintSimilarity >= 0.98) 0.99 else 0.96
            val signals = buildSignalSummary(acoustic, titleSim, lyricSim, durationRatio, sameMbWork, "Layer 1 Same Recording")
            return PairMatchEvaluation(
                layer = IdentityLayer.SAME_RECORDING,
                confidence = exactConf,
                confidenceTier = ConfidenceTier.fromConfidence(exactConf),
                matchStatus = VersionMatchStatus.AUTO_GROUPED,
                versionType = if (versionType == VersionType.ORIGINAL) VersionType.ORIGINAL else versionType,
                familyRole = if (anchor.folderPath != candidate.folderPath) FamilyRole.EXPORTS else FamilyRole.RECORDINGS,
                canonicalTitle = anchorCanonicalTitle,
                evolutionStage = "Exact Master / Duplicate File",
                relatedRelationLabel = "",
                signalBreakdown = signals,
            )
        }

        // Check Layer 3: Similar / Related Song (Cover by different artist, Translation, Tribute, Rewrite, Interpolation)
        val isCoverOrDerivative = versionType == VersionType.COVER ||
            candidate.notes.contains("tribute", ignoreCase = true) ||
            candidate.notes.contains("interpolation", ignoreCase = true) ||
            candidate.notes.contains("translation", ignoreCase = true) ||
            candidate.notes.contains("rewrite", ignoreCase = true) ||
            (titleSim >= 0.85 && !sameArtist && !sameComposer && acoustic.fingerprintSimilarity < 0.72 && (!hasBothLyrics || lyricSim < 0.75))

        if (isCoverOrDerivative) {
            var simScore = 0.0
            simScore += titleSim * 0.42
            simScore += (if (hasBothLyrics) lyricSim else 0.35) * 0.25
            simScore += acoustic.transposedChromaSimilarity * 0.23
            if (versionType == VersionType.COVER) simScore += 0.12
            val clamped = simScore.coerceIn(0.45, 0.91)
            val relType = when {
                candidate.notes.contains("translation", ignoreCase = true) -> "Translation"
                candidate.notes.contains("interpolation", ignoreCase = true) -> "Interpolation"
                candidate.notes.contains("tribute", ignoreCase = true) -> "Tribute Arrangement"
                candidate.notes.contains("rewrite", ignoreCase = true) -> "Rewrite"
                else -> "Cover / Adaptation"
            }
            return PairMatchEvaluation(
                layer = IdentityLayer.SIMILAR_SONG,
                confidence = clamped,
                confidenceTier = ConfidenceTier.fromConfidence(clamped),
                matchStatus = if (clamped >= 0.80) VersionMatchStatus.SUGGESTED else VersionMatchStatus.MANUAL_REVIEW,
                versionType = VersionType.COVER,
                familyRole = FamilyRole.REFERENCES,
                canonicalTitle = anchorCanonicalTitle,
                evolutionStage = relType,
                relatedRelationLabel = relType,
                signalBreakdown = buildSignalSummary(acoustic, titleSim, lyricSim, durationRatio, sameMbWork, "Layer 3 Related ($relType)"),
            )
        }

        // Layer 2: Same Song, Different Recording (Live, Remix, Demo, Acoustic, Slowed, Instrumental, Alt Mix)
        var score = 0.0
        if (sameMbWork) score += 0.45
        if (sameComposer) score += 0.15
        if (hasBothLyrics) {
            score += lyricSim * 0.44
        } else {
            score += rawFolderCueSim * 0.18
        }
        score += titleSim * 0.34
        if (sameArtist) score += 0.10
        if (reasonableDuration) score += durationRatio * 0.12
        if (hasAudioFp) {
            val acousticLift = maxOf(acoustic.chromaSimilarity, acoustic.transposedChromaSimilarity * 0.92)
            score += acousticLift * 0.22
        }

        // Prevent unverified title-only collisions when artist differs and lyrics/audio aren't strong
        if (!sameArtist && !sameComposer && !sameMbWork && lyricSim < 0.55 && acoustic.transposedChromaSimilarity < 0.75) {
            score *= 0.65
        }

        val finalConf = score.coerceIn(0.0, 0.99)
        val tier = ConfidenceTier.fromConfidence(finalConf)
        val matchStatus = when (tier) {
            ConfidenceTier.AUTOMATIC -> VersionMatchStatus.AUTO_GROUPED
            ConfidenceTier.SUGGESTED_MATCH -> VersionMatchStatus.SUGGESTED
            ConfidenceTier.MANUAL_REVIEW -> VersionMatchStatus.MANUAL_REVIEW
        }

        return PairMatchEvaluation(
            layer = if (finalConf >= 0.58) IdentityLayer.SAME_SONG_DIFFERENT_RECORDING else IdentityLayer.UNLINKED,
            confidence = finalConf,
            confidenceTier = tier,
            matchStatus = matchStatus,
            versionType = if (versionType == VersionType.ORIGINAL && finalConf >= 0.58) VersionType.ALTERNATE_RECORDING else versionType,
            familyRole = familyRole,
            canonicalTitle = anchorCanonicalTitle,
            evolutionStage = evolutionStage,
            relatedRelationLabel = "",
            signalBreakdown = buildSignalSummary(acoustic, titleSim, lyricSim, durationRatio, sameMbWork, "Layer 2 Version (${versionType.label})"),
        )
    }

    fun extractCanonicalTitle(track: TrackMetadata): String {
        var cleaned = track.title
            .replace(VERSION_MODIFIER_REGEX, " ")
            .replace(Regex("""#\d+\b"""), " ")
            .replace(Regex("""\(\d+\)"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim(' ', '-', '_', '·')
        if (cleaned.isBlank()) cleaned = track.title.trim()
        return cleaned
    }

    fun inferVersionTypeFromMetadata(track: TrackMetadata): VersionType {
        val text = "${track.title} ${track.album} ${track.notes}".lowercase()
        return when {
            text.contains("slow") && (text.contains("reverb") || text.contains("live slow")) -> VersionType.SLOWED_REVERB
            text.contains("sped up") || text.contains("sped-up") || text.contains("nightcore") -> VersionType.SPED_UP
            text.contains("acoustic") -> VersionType.ACOUSTIC
            text.contains("live") -> VersionType.LIVE
            text.contains("karaoke") -> VersionType.KARAOKE
            text.contains("instrumental") -> VersionType.INSTRUMENTAL
            text.contains("extended") -> VersionType.EXTENDED_MIX
            text.contains("radio edit") -> VersionType.RADIO_EDIT
            text.contains("remaster") -> VersionType.REMASTER
            text.contains("cover") -> VersionType.COVER
            text.contains("remix") -> VersionType.REMIX
            text.contains("clean") -> VersionType.CLEAN_EDIT
            text.contains("explicit") -> VersionType.EXPLICIT_EDIT
            text.contains("demo") -> VersionType.DEMO
            text.contains("rise mix") || text.contains("alt mix") || text.contains("alternate") || text.contains("#2") -> VersionType.ALTERNATE_RECORDING
            else -> VersionType.ORIGINAL
        }
    }

    fun inferFamilyRole(versionType: VersionType, track: TrackMetadata): FamilyRole {
        val text = "${track.title} ${track.album} ${track.folderPath} ${track.notes}".lowercase()
        return when {
            versionType == VersionType.LIVE || text.contains("rehearsal") -> FamilyRole.LIVE
            versionType == VersionType.REMASTER || versionType == VersionType.ALTERNATE_RECORDING ||
                text.contains("master candidate") || text.contains("export") || text.contains("bounce") -> FamilyRole.EXPORTS
            versionType == VersionType.COVER || text.contains("reference") || text.contains("comparison") -> FamilyRole.REFERENCES
            else -> FamilyRole.RECORDINGS
        }
    }

    fun inferEvolutionStage(track: TrackMetadata, versionType: VersionType): String {
        if (track.evolutionStage.isNotBlank()) return track.evolutionStage
        val text = "${track.title} ${track.notes}".lowercase()
        return when {
            text.contains("melodic mix") -> "V1 Demo / Melodic Mix"
            text.contains("rise mix") -> "Band Demo / Rise Mix"
            text.contains("alt mix") || text.contains("#2") -> "Full Arrangement (Alt v2)"
            versionType == VersionType.SLOWED_REVERB -> "Live Slow Adaptation"
            versionType == VersionType.LIVE -> "Live Performance"
            versionType == VersionType.ACOUSTIC -> "Acoustic Arrangement"
            versionType == VersionType.DEMO -> "Studio Demo"
            versionType == VersionType.REMASTER -> "Master Candidate"
            versionType == VersionType.INSTRUMENTAL -> "Instrumental Backing"
            else -> "Primary Recording"
        }
    }

    private fun buildSignalSummary(
        acoustic: AudioAnalyzer.AcousticMatchScores,
        titleSim: Double,
        lyricSim: Double,
        durationRatio: Double,
        mbMatch: Boolean,
        header: String,
    ): String {
        val parts = mutableListOf(header)
        if (acoustic.fingerprintSimilarity > 0.0) {
            parts.add("Audio FP ${(acoustic.fingerprintSimilarity * 100).roundToInt()}%")
        }
        if (acoustic.transposedChromaSimilarity > 0.0) {
            parts.add("Harmonic ${(acoustic.transposedChromaSimilarity * 100).roundToInt()}%")
        }
        parts.add("Title ${(titleSim * 100).roundToInt()}%")
        if (lyricSim > 0.0) parts.add("Lyrics ${(lyricSim * 100).roundToInt()}%")
        parts.add("Len ${(durationRatio * 100).roundToInt()}%")
        if (mbMatch) parts.add("MusicBrainz Work ID")
        return parts.joinToString(" · ")
    }

    private fun buildEvolutionSummary(title: String, versionCount: Int, relatedCount: Int): String =
        "$title · $versionCount tracked asset(s)" +
            if (relatedCount > 0) " · $relatedCount related Layer-3 adaptation(s)" else ""

    internal fun lyricJaccardSimilarity(a: String, b: String): Double {
        val tokensA = a.lowercase().split(Regex("[^a-z0-9']+")).filter { it.length >= 3 }.toSet()
        val tokensB = b.lowercase().split(Regex("[^a-z0-9']+")).filter { it.length >= 3 }.toSet()
        return tokenJaccard(tokensA, tokensB)
    }

    private fun normalizeTitleTokens(title: String): Set<String> =
        title.lowercase()
            .split(Regex("[^a-z0-9']+"))
            .filter { it.length >= 2 }
            .toSet()

    private fun normalizeRawFilenameTokens(text: String): Set<String> =
        text.lowercase()
            .replace(NOISE_TOKEN_REGEX, " ")
            .split(Regex("[^a-z0-9']+"))
            .filter { it.length >= 3 }
            .toSet()

    private fun tokenJaccard(a: Set<String>, b: Set<String>): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        val inter = a.intersect(b).size.toDouble()
        val union = a.union(b).size.toDouble()
        return if (union <= 0.0) 0.0 else (inter / union).coerceIn(0.0, 1.0)
    }

    private fun shortStableHash(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.lowercase().toByteArray())
        return bytes.take(5).joinToString("") { "%02x".format(it) }
    }
}

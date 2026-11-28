package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AudioAnalyzer
import com.example.audio.MetronomeEngine
import com.example.audio.VersionDetectionEngine
import com.example.data.model.AlbumReadinessSummary
import com.example.data.model.AlbumWorkspace
import com.example.data.model.ConfidenceTier
import com.example.data.model.FamilyRole
import com.example.data.model.IdentityLayer
import com.example.data.model.IntraverseSeedData
import com.example.data.model.SongStatus
import com.example.data.model.SongwritingProject
import com.example.data.model.TrackMetadata
import com.example.data.model.VersionType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.PI
import kotlin.math.sin

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context matches Intraverse Studio`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Intraverse Studio", appName)
    }

    @Test
    fun `seed universes preserve Hebrew Metal protected separation`() {
        val universes = IntraverseSeedData.defaultUniverses("test_user")
        val hebrewEntry = universes.first { it.first == IntraverseSeedData.UNIVERSE_HEBREW_METAL }
        assertEquals(true, hebrewEntry.second["protectedUniverse"])
        assertTrue(universes.size >= 5)

        val influences = IntraverseSeedData.defaultInfluences("test_user")
        val writeousInfluences = influences.filter {
            it.second["universeId"] == IntraverseSeedData.UNIVERSE_POST_MODERNCORE
        }
        val altRockInfluences = influences.filter {
            it.second["universeId"] == IntraverseSeedData.UNIVERSE_ALT_ROCK
        }
        assertTrue(writeousInfluences.isNotEmpty())
        assertTrue(altRockInfluences.isNotEmpty())
        assertTrue(
            writeousInfluences.none {
                it.second["universeId"] == IntraverseSeedData.UNIVERSE_HEBREW_METAL
            },
        )
    }

    @Test
    @Suppress("UNCHECKED_CAST")
    fun `album readiness meter computes accurate completion and runtime`() {
        val albumSeed = IntraverseSeedData.defaultAlbums("test_user")
            .first { it.first == "album_who_are_you_now" }
        val albumMap = albumSeed.second
        val album = AlbumWorkspace(
            id = albumSeed.first,
            userId = "test_user",
            universeId = albumMap["universeId"] as String,
            title = albumMap["title"] as String,
            targetTrackCount = albumMap["targetTrackCount"] as Long,
            trackIds = albumMap["trackIds"] as List<String>,
        )

        val projects = IntraverseSeedData.defaultProjects("test_user")
            .filter { it.second["albumId"] == album.id }
            .map { (id, m) ->
                SongwritingProject(
                    id = id,
                    userId = "test_user",
                    universeId = m["universeId"] as String,
                    albumId = m["albumId"] as String?,
                    songStatus = m["songStatus"] as String,
                    title = m["title"] as String,
                    currentLyrics = m["currentLyrics"] as String,
                    demoCount = m["demoCount"] as Long,
                    revisionCount = m["revisionCount"] as Long,
                    estimatedDurationMs = m["estimatedDurationMs"] as Long,
                    arScores = m["arScores"] as List<Long>,
                )
            }

        val summary = AlbumReadinessSummary.compute(album, projects)
        assertEquals(3, summary.currentTracks)
        assertEquals(4, summary.targetTracks)
        assertEquals(2, projects.count { it.parsedSongStatus == SongStatus.COMPLETE })
        assertEquals(2, summary.completedTracks)
        assertEquals(3, summary.lyricsCompleteCount)
        assertTrue(summary.completionPercent in 50..90)
        assertEquals(647000L, summary.estimatedRuntimeMs)
    }

    @Test
    fun `metronome tap tempo computes 120 BPM from 500ms intervals`() {
        val engine = MetronomeEngine(CoroutineScope(SupervisorJob() + Dispatchers.Unconfined))
        engine.registerTap(1000L)
        engine.registerTap(1500L)
        val detected = engine.registerTap(2000L)
        assertEquals(120, detected)
        engine.release()
    }

    @Test
    fun `audio analyzer detects BPM, A4 harmonic pitch, and energy on synthetic PCM`() {
        val sampleRate = 22050
        val durationSec = 8
        val totalSamples = sampleRate * durationSec
        val samples = FloatArray(totalSamples)
        val beatIntervalSamples = sampleRate / 2 // 120 BPM (0.5s per beat)

        for (i in 0 until totalSamples) {
            val posInBeat = i % beatIntervalSamples
            val envelope = if (posInBeat < sampleRate / 12) 0.85 else 0.15
            val tone = sin(2.0 * PI * 440.0 * i / sampleRate)
            samples[i] = (tone * envelope).toFloat()
        }

        val result = AudioAnalyzer.analyzePcmSamples(samples, sampleRate)
        assertTrue(result.success)
        assertTrue("Expected BPM near 120, got ${result.bpm}", result.bpm in 114.0..126.0)
        assertTrue("Expected A root key, got ${result.musicalKey}", result.musicalKey.startsWith("A "))
        assertTrue(result.energyScore in 0.1..0.95)
        assertTrue(result.audioFingerprintHex.isNotBlank())
        assertTrue(result.chromaSignature.isNotBlank())
    }

    @Test
    fun `confidence tier boundaries match exact specification`() {
        assertEquals(ConfidenceTier.AUTOMATIC, ConfidenceTier.fromConfidence(1.0))
        assertEquals(ConfidenceTier.AUTOMATIC, ConfidenceTier.fromConfidence(0.95))
        assertEquals(ConfidenceTier.SUGGESTED_MATCH, ConfidenceTier.fromConfidence(0.949))
        assertEquals(ConfidenceTier.SUGGESTED_MATCH, ConfidenceTier.fromConfidence(0.80))
        assertEquals(ConfidenceTier.MANUAL_REVIEW, ConfidenceTier.fromConfidence(0.799))
        assertEquals(ConfidenceTier.MANUAL_REVIEW, ConfidenceTier.fromConfidence(0.35))
    }

    @Test
    fun `layer 1 detects identical recording even across different titles and folders`() {
        val sharedFp = "a1b2c3d4e5f60718293a4b5c6d7e"
        val sharedChroma = "0.900,0.050,0.100,0.650,0.050,0.250,0.050,0.800,0.100,0.050,0.350,0.050"
        val anchor = TrackMetadata(
            id = "trk_orig",
            universeId = IntraverseSeedData.UNIVERSE_POST_MODERNCORE,
            title = "Who Are You Now",
            artist = "Writeous",
            album = "Who Are You Now EP",
            durationMs = 214_000L,
            folderPath = "/Masters",
            audioFingerprintHex = sharedFp,
            chromaSignature = sharedChroma,
        )
        val duplicateExport = TrackMetadata(
            id = "trk_dup",
            universeId = IntraverseSeedData.UNIVERSE_POST_MODERNCORE,
            title = "Final Bounce Copy 02",
            artist = "Unknown Artist",
            album = "Downloads",
            durationMs = 215_200L,
            folderPath = "/Downloads",
            audioFingerprintHex = sharedFp,
            chromaSignature = sharedChroma,
        )

        val eval = VersionDetectionEngine.evaluatePair(anchor, duplicateExport)
        assertEquals(IdentityLayer.SAME_RECORDING, eval.layer)
        assertEquals(ConfidenceTier.AUTOMATIC, eval.confidenceTier)
        assertTrue(eval.confidence >= 0.95)
        assertEquals(FamilyRole.EXPORTS, eval.familyRole)
    }

    @Test
    fun `layer 2 groups live and slowed mixes of Let The Silence Speak while separating Gatekeepers Nightmare`() {
        val chromaMain = "0.850,0.080,0.120,0.620,0.070,0.300,0.060,0.780,0.120,0.050,0.380,0.060"
        val chromaSlow = "0.820,0.090,0.110,0.600,0.080,0.310,0.060,0.760,0.130,0.060,0.360,0.060"
        val chromaOther = "0.050,0.880,0.040,0.090,0.720,0.050,0.600,0.080,0.040,0.520,0.050,0.700"
        val sharedLyrics = "Let the silence speak when the room goes cold and the static fades inside my chest"

        val melodicAnchor = TrackMetadata(
            id = "my_song_silence_melodic",
            universeId = IntraverseSeedData.UNIVERSE_POST_MODERNCORE,
            title = "Let The Silence Speak (Melodic Mix)",
            artist = "Writeous",
            durationMs = 205_000L,
            lyrics = sharedLyrics,
            audioFingerprintHex = "11223344556677889900aabbccdd",
            chromaSignature = chromaMain,
        )
        val liveCut = TrackMetadata(
            id = "my_song_silence_live",
            universeId = IntraverseSeedData.UNIVERSE_POST_MODERNCORE,
            title = "Let The Silence Speak (Live Cut)",
            artist = "Writeous",
            durationMs = 211_000L,
            lyrics = sharedLyrics,
            audioFingerprintHex = "11223344556677889900aabbccee",
            chromaSignature = chromaMain,
        )
        val slowLiveCut = TrackMetadata(
            id = "my_song_silence_slow_live",
            universeId = IntraverseSeedData.UNIVERSE_POST_MODERNCORE,
            title = "Let The Silence Speak (Live Slow Cut)",
            artist = "Writeous",
            durationMs = 248_000L,
            lyrics = sharedLyrics,
            audioFingerprintHex = "11223344556677889900aabbff11",
            chromaSignature = chromaSlow,
        )
        val gatekeepers = TrackMetadata(
            id = "my_song_gatekeepers_nightmare",
            universeId = IntraverseSeedData.UNIVERSE_POST_MODERNCORE,
            title = "Gatekeeper's Nightmare",
            artist = "Writeous",
            durationMs = 198_000L,
            lyrics = "Open up the iron gate watch the shadows break before the morning fire burns the stone",
            audioFingerprintHex = "ffeeddccbbaa9988776655443322",
            chromaSignature = chromaOther,
        )

        assertEquals("Let The Silence Speak", VersionDetectionEngine.extractCanonicalTitle(melodicAnchor))

        val liveEval = VersionDetectionEngine.evaluatePair(melodicAnchor, liveCut)
        assertEquals(IdentityLayer.SAME_SONG_DIFFERENT_RECORDING, liveEval.layer)
        assertEquals(VersionType.LIVE, liveEval.versionType)
        assertEquals(FamilyRole.LIVE, liveEval.familyRole)
        assertTrue("Expected high confidence for live cut, got ${liveEval.confidence}", liveEval.confidence >= 0.80)

        val slowEval = VersionDetectionEngine.evaluatePair(melodicAnchor, slowLiveCut)
        assertEquals(IdentityLayer.SAME_SONG_DIFFERENT_RECORDING, slowEval.layer)
        assertEquals(VersionType.SLOWED_REVERB, slowEval.versionType)
        assertTrue("Expected high confidence for slowed cut, got ${slowEval.confidence}", slowEval.confidence >= 0.80)

        val distinctEval = VersionDetectionEngine.evaluatePair(melodicAnchor, gatekeepers)
        assertEquals(IdentityLayer.UNLINKED, distinctEval.layer)
        assertEquals(ConfidenceTier.MANUAL_REVIEW, distinctEval.confidenceTier)
        assertTrue(distinctEval.confidence < 0.60)
    }

    @Test
    fun `layer 3 separates covers and adaptations from canonical versions and prevents title-only false positives`() {
        val anchor = TrackMetadata(
            id = "trk_anchor",
            universeId = IntraverseSeedData.UNIVERSE_ALT_ROCK,
            title = "Static Between The Stations",
            artist = "Writeous",
            durationMs = 220_000L,
            lyrics = "Static between the stations tonight I am tuning out the noise in the dark hall",
            audioFingerprintHex = "00112233445566778899aabbccdd",
            chromaSignature = "0.800,0.100,0.200,0.500,0.100,0.300,0.100,0.700,0.100,0.100,0.200,0.100",
        )
        val tributeCover = TrackMetadata(
            id = "trk_cover",
            universeId = IntraverseSeedData.UNIVERSE_ALT_ROCK,
            title = "Static Between The Stations (Acoustic Cover)",
            artist = "Night Signal",
            durationMs = 215_000L,
            lyrics = "Static between the stations tonight I am tuning out the noise in the dark hall",
            notes = "Tribute acoustic cover",
            audioFingerprintHex = "aa11bb22cc33dd44ee55ff660011",
            chromaSignature = "0.780,0.120,0.180,0.510,0.110,0.290,0.090,0.720,0.110,0.090,0.190,0.110",
        )
        val unrelatedTitleOverlap = TrackMetadata(
            id = "trk_false_pos",
            universeId = IntraverseSeedData.UNIVERSE_ALT_ROCK,
            title = "Static Between Midnight Trains",
            artist = "Writeous",
            durationMs = 190_000L,
            lyrics = "Midnight trains carry heavy cargo down the coastal valley far away from home",
            audioFingerprintHex = "99887766554433221100ffeeddcc",
            chromaSignature = "0.100,0.750,0.050,0.100,0.650,0.050,0.800,0.050,0.100,0.500,0.050,0.600",
        )

        val coverEval = VersionDetectionEngine.evaluatePair(anchor, tributeCover)
        assertEquals(IdentityLayer.SIMILAR_SONG, coverEval.layer)
        assertEquals(VersionType.COVER, coverEval.versionType)
        assertEquals(FamilyRole.REFERENCES, coverEval.familyRole)
        assertNotEquals(IdentityLayer.SAME_SONG_DIFFERENT_RECORDING, coverEval.layer)

        val unrelatedEval = VersionDetectionEngine.evaluatePair(anchor, unrelatedTitleOverlap)
        assertEquals(IdentityLayer.UNLINKED, unrelatedEval.layer)
        assertEquals(ConfidenceTier.MANUAL_REVIEW, unrelatedEval.confidenceTier)
        assertTrue(unrelatedEval.confidence < 0.55)
    }
}

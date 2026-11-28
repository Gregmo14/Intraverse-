package com.example.audio

import com.example.data.model.FamilyRole
import com.example.data.model.IdentityLayer
import com.example.data.model.TrackMetadata
import com.example.data.model.VersionType
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class AiVersionClassification(
    val identityLayer: IdentityLayer,
    val versionType: VersionType,
    val familyRole: FamilyRole,
    val canonicalTitle: String,
    val evolutionStage: String,
    val confidencePercent: Int,
    val rationale: String,
)

/**
 * Structured Gemini AI version classifier via Firebase AI Logic (zero API keys required).
 * Classifies track pairs into Layer 1 (Same Recording), Layer 2 (Same Song, Different Recording),
 * Layer 3 (Similar / Related Song), or Distinct Songs, plus Song Family bucket & Creative Evolution stage.
 */
object VersionAiClassifier {

    private val responseSchema by lazy {
        Schema.obj(
            mapOf(
                "identityLayer" to Schema.enumeration(
                    listOf(
                        "SAME_RECORDING",
                        "SAME_SONG_DIFFERENT_RECORDING",
                        "SIMILAR_SONG",
                        "DIFFERENT_SONG",
                    ),
                ),
                "versionType" to Schema.enumeration(VersionType.entries.map { it.name }),
                "familyRole" to Schema.enumeration(FamilyRole.entries.map { it.name }),
                "canonicalTitle" to Schema.string(),
                "evolutionStage" to Schema.string(),
                "confidencePercent" to Schema.integer(),
                "rationale" to Schema.string(),
            ),
        )
    }

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = this@VersionAiClassifier.responseSchema
                temperature = 0.1f
            },
        )
    }

    suspend fun classifyPair(
        anchor: TrackMetadata,
        candidate: TrackMetadata,
        acousticSimPercent: Int,
        lyricSimPercent: Int,
        durationDiffSec: Int,
    ): Result<AiVersionClassification> {
        val prompt = buildString {
            appendLine("Classify the musical relationship between two audio recordings for Intraverse Smart Version Detection.")
            appendLine("Strictly separate 3 layers:")
            appendLine("- SAME_RECORDING: identical master/bounce/file even if metadata or folder differs.")
            appendLine("- SAME_SONG_DIFFERENT_RECORDING: same composition (Studio, Demo, Live, Acoustic, Remix, Extended, Radio Edit, Instrumental, Karaoke, Remaster, Sped-Up, Slowed & Reverb, Alternate Mix, Clean/Explicit Edit).")
            appendLine("- SIMILAR_SONG: related creative derivative kept separate from versions (Cover, Translation, Tribute, Rewrite, Interpolation, Remix built from source stems).")
            appendLine("- DIFFERENT_SONG: completely distinct songs (even if title words overlap).")
            appendLine()
            appendLine("ANCHOR TRACK:")
            appendLine("Title: ${anchor.title} | RawFile/Notes: ${anchor.notes.take(120)}")
            appendLine("Artist: ${anchor.artist} | Album: ${anchor.album} | Genre: ${anchor.genre}")
            appendLine("BPM: ${anchor.bpm.toInt()} | Key: ${anchor.musicalKey} | DurationMs: ${anchor.durationMs}")
            appendLine("Lyrics excerpt: ${anchor.lyrics.take(360)}")
            appendLine()
            appendLine("CANDIDATE TRACK:")
            appendLine("Title: ${candidate.title} | RawFile/Notes: ${candidate.notes.take(120)}")
            appendLine("Artist: ${candidate.artist} | Album: ${candidate.album} | Genre: ${candidate.genre}")
            appendLine("BPM: ${candidate.bpm.toInt()} | Key: ${candidate.musicalKey} | DurationMs: ${candidate.durationMs}")
            appendLine("Lyrics excerpt: ${candidate.lyrics.take(360)}")
            appendLine()
            appendLine("SIGNAL SCORES: AcousticSimilarity=$acousticSimPercent%, LyricOverlap=$lyricSimPercent%, DurationDiff=${durationDiffSec}s")
            appendLine("Return confidencePercent (0..100), familyRole (RECORDINGS/LIVE/EXPORTS/REFERENCES), versionType, concise evolutionStage (e.g. 'Demo V1', 'Band Demo', 'Live Performance', 'Slowed Cut', 'Master Candidate'), canonicalTitle, and a short 1-sentence rationale.")
        }

        return try {
            val response = withTimeout(45_000L) {
                model.generateContent(prompt)
            }
            val raw = response.text?.trim().orEmpty()
            if (raw.isEmpty()) {
                return Result.failure(IllegalStateException("Gemini returned an empty classification response."))
            }
            val json = JSONObject(raw)
            val layerStr = json.optString("identityLayer", "DIFFERENT_SONG")
            val layer = when (layerStr) {
                "SAME_RECORDING" -> IdentityLayer.SAME_RECORDING
                "SAME_SONG_DIFFERENT_RECORDING" -> IdentityLayer.SAME_SONG_DIFFERENT_RECORDING
                "SIMILAR_SONG" -> IdentityLayer.SIMILAR_SONG
                else -> IdentityLayer.UNLINKED
            }
            val vType = VersionType.fromRaw(json.optString("versionType", VersionType.ALTERNATE_RECORDING.name))
            val fRole = FamilyRole.fromRaw(json.optString("familyRole", FamilyRole.RECORDINGS.name))
            val canon = json.optString("canonicalTitle", anchor.title).ifBlank { anchor.title }
            val stage = json.optString("evolutionStage", vType.label).ifBlank { vType.label }
            val conf = json.optInt("confidencePercent", 0).coerceIn(0, 100)
            val rationale = json.optString("rationale", "").ifBlank { "Classified via Firebase AI Logic" }

            Result.success(
                AiVersionClassification(
                    identityLayer = layer,
                    versionType = vType,
                    familyRole = fRole,
                    canonicalTitle = canon,
                    evolutionStage = stage,
                    confidencePercent = conf,
                    rationale = rationale,
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

package com.example.audio

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.data.model.IntraverseSeedData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

data class BundledStemSpec(
    val id: String,
    val fileName: String,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val universeId: String,
    val guitarTuning: String,
    val timeSignature: String,
    val characteristicTags: List<String>,
    val lyrics: String,
    val notes: String,
    val bpmTarget: Int,
    val rootFreqHz: Double,
    val isMinor: Boolean,
    val heavyGain: Boolean,
    val assetPath: String? = null,
    val durationMs: Long = 12000L,
)

object BundledStemGenerator {

    private const val SILENCE_SPEAK_LYRICS =
        "[Verse 1]\nI don't know when I stopped asking\nMaybe I got tired of the answer\nMaybe I finally understood\nYou can't make somebody stay by needing them to\n\n" +
            "[Pre-Chorus]\nI can make up the reasons\nI can make myself the victim\nI can tell the whole thing differently\nAnd nobody would know the difference\n\n" +
            "[Chorus]\nBut I don't wanna do that anymore\nI don't need to win this goodbye\nIf you meant what you said then I believe you\nEven if I don't like why\nSome things survive by holding on\nSome things survive by letting go\nI don't have to hate you just because I couldn't make it work\nStay close enough to tell the truth\nDon't dress it up for me\nIf there's nothing left to say\nLet the silence speak"

    private const val GATEKEEPERS_LYRICS =
        "[Intro / Verse]\nI know where this is going\nI've heard this shit before\nYou change a couple words\nThen swear you changed the whole damn song\n\n" +
            "[Chorus]\nSay something I wouldn't say\nSay something I can't predict\nGive me one line that sounds so wrong\nI know you meant that shit\nDon't make it clean for me\nDon't make it fit too nice\nI'd rather hear you break your stride\nThan hear the same thought twice"

    val MY_SONG_IDS: List<String> = listOf(
        "my_song_silence_melodic",
        "my_song_silence_rise",
        "my_song_silence_live",
        "my_song_silence_alt2",
        "my_song_silence_slow_live",
        "my_song_gatekeepers_nightmare",
    )

    val STEM_SPECS: List<BundledStemSpec> = listOf(
        BundledStemSpec(
            id = "my_song_silence_melodic",
            fileName = "Genre___Era_Early-2010s_melodic_post-hardcore_p_553c2d58.mp3",
            title = "Let The Silence Speak (Melodic Mix)",
            artist = "My Songs",
            album = "Early-2010s Post-Hardcore Sessions",
            genre = "Melodic Post-Hardcore",
            universeId = IntraverseSeedData.UNIVERSE_POST_MODERNCORE,
            guitarTuning = "Drop C",
            timeSignature = "4/4",
            characteristicTags = listOf("Chorus Construction", "Melodic Contrast", "Breakdown Construction", "Vocal Character"),
            lyrics = SILENCE_SPEAK_LYRICS,
            notes = "Uploaded original mix — Early-2010s melodic post-hardcore arrangement. Ideal for Sound Lab A/B chorus & vocal grit study.",
            bpmTarget = 140,
            rootFreqHz = 65.41,
            isMinor = true,
            heavyGain = true,
            assetPath = "my_songs/Genre___Era_Early-2010s_melodic_post-hardcore_p_553c2d58.mp3",
            durationMs = 318000L,
        ),
        BundledStemSpec(
            id = "my_song_silence_rise",
            fileName = "Genre___Era_Early-2010s_Rise_Records_post-hardcor__1__fd364d5a.mp3",
            title = "Let The Silence Speak (Rise Mix)",
            artist = "My Songs",
            album = "Early-2010s Post-Hardcore Sessions",
            genre = "Post-Hardcore",
            universeId = IntraverseSeedData.UNIVERSE_POST_MODERNCORE,
            guitarTuning = "Drop C",
            timeSignature = "4/4",
            characteristicTags = listOf("Breakdown Construction", "Vocal Delivery", "Guitar Tone", "Dynamics"),
            lyrics = SILENCE_SPEAK_LYRICS,
            notes = "Uploaded Rise-era post-hardcore take — compare guitar punch, snare snap & breakdown transitions against Melodic Mix.",
            bpmTarget = 140,
            rootFreqHz = 65.41,
            isMinor = true,
            heavyGain = true,
            assetPath = "my_songs/Genre___Era_Early-2010s_Rise_Records_post-hardcor__1__fd364d5a.mp3",
            durationMs = 319000L,
        ),
        BundledStemSpec(
            id = "my_song_silence_live",
            fileName = "Genre___Era_Early-2010s_melodic_post-hardcore_p-1_live__68e43edf.mp3",
            title = "Let The Silence Speak (Live Cut)",
            artist = "My Songs",
            album = "Live & Alternate Cuts",
            genre = "Melodic Post-Hardcore",
            universeId = IntraverseSeedData.UNIVERSE_POST_MODERNCORE,
            guitarTuning = "Drop C",
            timeSignature = "4/4",
            characteristicTags = listOf("Vocal Delivery", "Dynamics", "Production"),
            lyrics = SILENCE_SPEAK_LYRICS,
            notes = "Uploaded live-feel alternate cut with room energy and crowd dynamics.",
            bpmTarget = 140,
            rootFreqHz = 65.41,
            isMinor = true,
            heavyGain = true,
            assetPath = "my_songs/Genre___Era_Early-2010s_melodic_post-hardcore_p-1_live__68e43edf.mp3",
            durationMs = 320000L,
        ),
        BundledStemSpec(
            id = "my_song_silence_alt2",
            fileName = "Genre___Era_Early-2010s_melodic_post-hardcore__2_bb0c8203.mp3",
            title = "Let The Silence Speak (Alt Mix v2)",
            artist = "My Songs",
            album = "Live & Alternate Cuts",
            genre = "Melodic Post-Hardcore",
            universeId = IntraverseSeedData.UNIVERSE_POST_MODERNCORE,
            guitarTuning = "Drop C",
            timeSignature = "4/4",
            characteristicTags = listOf("Chorus Construction", "Arrangement", "Guitar Construction"),
            lyrics = SILENCE_SPEAK_LYRICS,
            notes = "Uploaded alternate bounce #2 for arrangement & vocal blend comparison.",
            bpmTarget = 140,
            rootFreqHz = 65.41,
            isMinor = true,
            heavyGain = true,
            assetPath = "my_songs/Genre___Era_Early-2010s_melodic_post-hardcore__2_bb0c8203.mp3",
            durationMs = 320000L,
        ),
        BundledStemSpec(
            id = "my_song_silence_slow_live",
            fileName = "Genre___Era_Early-2010s_melodic_post-hardcore__live__slow_-1_92d6bba8.mp3",
            title = "Let The Silence Speak (Live Slow Cut)",
            artist = "My Songs",
            album = "Live & Alternate Cuts",
            genre = "Melodic Post-Hardcore",
            universeId = IntraverseSeedData.UNIVERSE_POST_MODERNCORE,
            guitarTuning = "Drop C",
            timeSignature = "4/4",
            characteristicTags = listOf("Emotional Character", "Dynamics", "Vocal Delivery"),
            lyrics = SILENCE_SPEAK_LYRICS,
            notes = "Uploaded live slowed-feel cut — inspect pocket breath and chorus impact.",
            bpmTarget = 132,
            rootFreqHz = 65.41,
            isMinor = true,
            heavyGain = true,
            assetPath = "my_songs/Genre___Era_Early-2010s_melodic_post-hardcore__live__slow_-1_92d6bba8.mp3",
            durationMs = 320000L,
        ),
        BundledStemSpec(
            id = "my_song_gatekeepers_nightmare",
            fileName = "Gatekeepers_Nightmare__1___1___1__94387f53.mp3",
            title = "Gatekeeper's Nightmare",
            artist = "My Songs",
            album = "Gatekeeper's Nightmare",
            genre = "Post-Hardcore",
            universeId = IntraverseSeedData.UNIVERSE_POST_MODERNCORE,
            guitarTuning = "Drop C",
            timeSignature = "4/4",
            characteristicTags = listOf("Lyrics", "Conversational Phrasing", "Breakdown Construction", "Riff Movement"),
            lyrics = GATEKEEPERS_LYRICS,
            notes = "Uploaded original song — sharp conversational verses breaking into heavy chorus & crushing bridge breakdown.",
            bpmTarget = 146,
            rootFreqHz = 65.41,
            isMinor = true,
            heavyGain = true,
            assetPath = "my_songs/Gatekeepers_Nightmare__1___1___1__94387f53.mp3",
            durationMs = 309000L,
        ),
        BundledStemSpec(
            id = "bundled_writeous_riff",
            fileName = "writeous_static_sketch.wav",
            title = "Static Between Us (Drop C Sketch)",
            artist = "Writeous",
            album = "Post-Moderncore Sessions",
            genre = "Post-Moderncore",
            universeId = IntraverseSeedData.UNIVERSE_POST_MODERNCORE,
            guitarTuning = "Drop C",
            timeSignature = "4/4",
            characteristicTags = listOf("Low-Tuned", "Riff Movement", "Breakdown Construction", "Melodic Contrast"),
            lyrics = "There's static between us & nowhere to hide\nI'm biting my tongue till the wires collide",
            notes = "Synthesized local studio reference sketch (138 BPM / C Minor) for playback, EQ & Sound Lab looping.",
            bpmTarget = 138,
            rootFreqHz = 65.41, // C2
            isMinor = true,
            heavyGain = true,
        ),
        BundledStemSpec(
            id = "bundled_hebrew_posthc",
            fileName = "hebrew_posthc_sketch.wav",
            title = "Tel Aviv Midnight (Ref Sketch)",
            artist = "Intraverse Reference",
            album = "Protected Universe A",
            genre = "Hebrew Metal / Post-Hardcore",
            universeId = IntraverseSeedData.UNIVERSE_HEBREW_METAL,
            guitarTuning = "Drop D",
            timeSignature = "4/4",
            characteristicTags = listOf("Guitar Construction", "Dynamics", "Emotional Character"),
            lyrics = "",
            notes = "Protected Universe A reference sketch (146 BPM / D Minor).",
            bpmTarget = 146,
            rootFreqHz = 73.42, // D2
            isMinor = true,
            heavyGain = true,
        ),
        BundledStemSpec(
            id = "bundled_alt_acoustic",
            fileName = "alt_porchlight_sketch.wav",
            title = "Porchlight Receipt (Clean Sketch)",
            artist = "Spilled Ink",
            album = "Modern Rock Sketches",
            genre = "Alternative / Modern Rock",
            universeId = IntraverseSeedData.UNIVERSE_ALT_ROCK,
            guitarTuning = "Standard E",
            timeSignature = "4/4",
            characteristicTags = listOf("Melody", "Lyrics", "Dynamics"),
            lyrics = "Left the receipt on the counter, ink fading under the mug",
            notes = "Clean arpeggiated modern rock sketch (92 BPM / G Major).",
            bpmTarget = 92,
            rootFreqHz = 98.00, // G2
            isMinor = false,
            heavyGain = false,
        ),
        BundledStemSpec(
            id = "bundled_hiphop_pocket",
            fileName = "hiphop_pocket_sketch.wav",
            title = "Late Night Pocket (Cadence Loop)",
            artist = "Intraverse Rhythm Lab",
            album = "Cadence & Flow Study",
            genre = "Hip-Hop / Rhythm",
            universeId = IntraverseSeedData.UNIVERSE_HIP_HOP,
            guitarTuning = "N/A",
            timeSignature = "4/4",
            characteristicTags = listOf("Groove", "Drum Patterns", "Bass Weight"),
            lyrics = "",
            notes = "96 BPM F Minor pocket loop for vocal cadence practice.",
            bpmTarget = 96,
            rootFreqHz = 87.31, // F2
            isMinor = true,
            heavyGain = false,
        ),
    )

    suspend fun ensureBundledStems(context: Context): Map<BundledStemSpec, Uri> = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "bundled_stems").apply { mkdirs() }
        STEM_SPECS.associateWith { spec ->
            val file = File(dir, spec.fileName)
            if (spec.assetPath != null) {
                if (!file.exists() || file.length() < 1024L) {
                    runCatching {
                        context.assets.open(spec.assetPath).use { input ->
                            FileOutputStream(file).use { output ->
                                input.copyTo(output)
                            }
                        }
                    }
                }
            } else if (!file.exists() || file.length() < 1024L) {
                writeSynthesizedStemWav(file, spec)
            }
            Uri.fromFile(file)
        }
    }

    fun readDurationMs(uri: Uri, fallbackMs: Long): Long {
        val path = uri.path ?: return fallbackMs
        return runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(path)
                val raw = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                if (raw != null && raw > 0L) raw else fallbackMs
            } finally {
                retriever.release()
            }
        }.getOrDefault(fallbackMs)
    }

    private fun writeSynthesizedStemWav(file: File, spec: BundledStemSpec) {
        val sampleRate = 22050
        val durationSec = 12
        val totalSamples = sampleRate * durationSec
        val pcm = ShortArray(totalSamples)

        val beatDurationSec = 60.0 / spec.bpmTarget
        val thirdRatio = if (spec.isMinor) 1.189207 else 1.259921 // minor vs major 3rd
        val fifthRatio = 1.498307

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            val beatIndex = (t / beatDurationSec).toInt()
            val beatPhase = (t % beatDurationSec) / beatDurationSec
            val barBeat = beatIndex % 4

            // Chord root movement every 2 bars
            val progressionSemitones = when ((beatIndex / 8) % 4) {
                0 -> 0.0
                1 -> if (spec.isMinor) 3.0 else 7.0
                2 -> 5.0
                else -> if (spec.isMinor) -2.0 else 9.0
            }
            val chordFactor = Math.pow(2.0, progressionSemitones / 12.0)
            val root = spec.rootFreqHz * chordFactor
            val fifth = root * fifthRatio
            val upper = root * 2.0 * thirdRatio

            // Rhythmic drum transient + sub pulse
            val kickEnv = exp(-beatPhase * 18.0)
            val kick = sin(2.0 * PI * (55.0 + 90.0 * exp(-beatPhase * 35.0)) * (beatPhase * beatDurationSec)) * kickEnv * 0.45

            val snareActive = (barBeat == 1 || barBeat == 3)
            val snareEnv = if (snareActive) exp(-beatPhase * 24.0) else 0.0
            val snareSnap = sin(2.0 * PI * 210.0 * t) * snareEnv * 0.25

            // Harmonic tone
            val sustainEnv = if (spec.heavyGain) {
                // Palm-mute / chug-accented rhythmic envelope
                val eighthPhase = ((t * 2.0) % beatDurationSec) / beatDurationSec
                0.35 + 0.55 * exp(-eighthPhase * 5.0)
            } else {
                0.3 + 0.45 * exp(-beatPhase * 3.0)
            }

            var tonal = sin(2.0 * PI * root * t) * 0.35 +
                sin(2.0 * PI * fifth * t) * 0.25 +
                sin(2.0 * PI * upper * t) * 0.18

            if (spec.heavyGain) {
                // Soft saturation harmonics for muscular guitar-like timbre
                tonal = kotlin.math.tanh(tonal * 2.2) * 0.55
            }

            val mixed = (tonal * sustainEnv + kick + snareSnap).coerceIn(-0.95, 0.95)
            pcm[i] = (mixed * Short.MAX_VALUE).toInt().toShort()
        }

        writeWavFile(file, pcm, sampleRate)
    }

    private fun writeWavFile(file: File, samples: ShortArray, sampleRate: Int) {
        val dataSize = samples.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + dataSize)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16) // PCM chunk size
            putShort(1) // AudioFormat = PCM
            putShort(1) // Mono
            putInt(sampleRate)
            putInt(sampleRate * 2) // ByteRate
            putShort(2) // BlockAlign
            putShort(16) // BitsPerSample
            put("data".toByteArray())
            putInt(dataSize)
        }
        FileOutputStream(file).use { out ->
            out.write(header.array())
            val byteBuf = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
            for (s in samples) {
                byteBuf.putShort(s)
            }
            out.write(byteBuf.array())
        }
    }
}

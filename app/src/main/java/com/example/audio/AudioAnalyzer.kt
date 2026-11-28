package com.example.audio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import com.example.data.model.EnergyLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sqrt

data class AudioAnalysisResult(
    val bpm: Double,
    val musicalKey: String,
    val energyScore: Double,
    val energyLevel: EnergyLevel,
    val success: Boolean,
    val audioFingerprintHex: String = "",
    val chromaSignature: String = "",
)

/**
 * Real on-device PCM audio analyzer using MediaExtractor + MediaCodec.
 * Computes BPM via onset energy flux autocorrelation, Musical Key via
 * Goertzel chromagram + Krumhansl-Schmuckler pitch profile correlation,
 * and Sonic Energy via normalized RMS loudness & dynamic crest factor.
 */
object AudioAnalyzer {

    private val PITCH_NAMES = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")

    // Krumhansl-Schmuckler tonal profiles
    private val MAJOR_PROFILE = doubleArrayOf(6.35, 2.23, 3.48, 2.33, 4.38, 4.09, 2.52, 5.19, 2.39, 3.66, 2.29, 2.88)
    private val MINOR_PROFILE = doubleArrayOf(6.33, 2.68, 3.52, 5.38, 2.60, 3.53, 2.54, 4.75, 3.98, 2.69, 3.34, 3.17)

    suspend fun analyzeUri(context: Context, uriString: String): AudioAnalysisResult = withContext(Dispatchers.Default) {
        if (uriString.isBlank()) {
            return@withContext AudioAnalysisResult(0.0, "", 0.0, EnergyLevel.UNANALYZED, false)
        }
        try {
            val uri = Uri.parse(uriString)
            val decoded = decodeToMonoPcm(context, uri, maxDurationSec = 45)
                ?: return@withContext AudioAnalysisResult(0.0, "", 0.0, EnergyLevel.UNANALYZED, false)
            if (decoded.samples.size < decoded.sampleRate) {
                return@withContext AudioAnalysisResult(0.0, "", 0.0, EnergyLevel.UNANALYZED, false)
            }
            analyzePcmSamples(decoded.samples, decoded.sampleRate)
        } catch (_: Exception) {
            AudioAnalysisResult(0.0, "", 0.0, EnergyLevel.UNANALYZED, false)
        }
    }

    fun analyzePcmSamples(samples: FloatArray, sampleRate: Int): AudioAnalysisResult {
        if (samples.isEmpty() || sampleRate <= 0) {
            return AudioAnalysisResult(0.0, "", 0.0, EnergyLevel.UNANALYZED, false)
        }
        val energy = computeEnergy(samples)
        val bpm = estimateBpm(samples, sampleRate)
        val chroma = computeNormalizedChroma(samples, sampleRate)
        val key = if (chroma.isEmpty()) "" else keyFromChroma(chroma)
        val chromaSig = chroma.joinToString(",") { String.format(java.util.Locale.US, "%.3f", it) }
        val fpHex = computeAcousticFingerprintHex(samples, sampleRate, chroma)

        val level = when {
            energy < 0.34 -> EnergyLevel.LOW
            energy < 0.66 -> EnergyLevel.MID
            else -> EnergyLevel.HIGH
        }
        return AudioAnalysisResult(
            bpm = bpm,
            musicalKey = key,
            energyScore = energy,
            energyLevel = level,
            success = bpm > 0.0 || key.isNotEmpty(),
            audioFingerprintHex = fpHex,
            chromaSignature = chromaSig,
        )
    }

    /**
     * Exact-audio / Layer-1 vs harmonic similarity helpers.
     * Combines 12-bin chromagram cosine similarity (including cyclic semitone transposition tolerance
     * for pitch-shifted / slowed-and-reverb cuts) and quantized spectral/energy bitstring Hamming similarity.
     */
    fun computeAcousticSimilarity(
        fpA: String,
        fpB: String,
        chromaSigA: String,
        chromaSigB: String,
    ): AcousticMatchScores {
        val fpSim = if (fpA.isNotBlank() && fpB.isNotBlank()) hexHammingSimilarity(fpA, fpB) else 0.0
        val (unshiftedChroma, bestTransposedChroma) = chromaCosineSimilarity(chromaSigA, chromaSigB)
        return AcousticMatchScores(
            fingerprintSimilarity = fpSim,
            chromaSimilarity = unshiftedChroma,
            transposedChromaSimilarity = bestTransposedChroma,
        )
    }

    data class AcousticMatchScores(
        val fingerprintSimilarity: Double,
        val chromaSimilarity: Double,
        val transposedChromaSimilarity: Double,
    )

    private fun computeAcousticFingerprintHex(samples: FloatArray, sampleRate: Int, chroma: DoubleArray): String {
        val sb = StringBuilder()
        // 16 temporal onset/energy chunks across decoded audio + 12 pitch-class quantized nibbles -> 28 hex chars
        val chunks = 16
        val chunkLen = (samples.size / chunks).coerceAtLeast(1)
        val rmsList = DoubleArray(chunks)
        for (c in 0 until chunks) {
            val start = c * chunkLen
            val end = ((c + 1) * chunkLen).coerceAtMost(samples.size)
            var sum = 0.0
            for (i in start until end) {
                val v = samples[i].toDouble()
                sum += v * v
            }
            rmsList[c] = sqrt(sum / (end - start).coerceAtLeast(1))
        }
        val maxRms = rmsList.maxOrNull()?.coerceAtLeast(1e-6) ?: 1.0
        for (c in 0 until chunks) {
            val nibble = ((rmsList[c] / maxRms) * 15.0).toInt().coerceIn(0, 15)
            sb.append(nibble.toString(16))
        }
        val maxC = chroma.maxOrNull()?.coerceAtLeast(1e-6) ?: 1.0
        for (p in chroma.indices) {
            val nibble = ((chroma[p] / maxC) * 15.0).toInt().coerceIn(0, 15)
            sb.append(nibble.toString(16))
        }
        // Zero-crossing density nibble
        var zcr = 0
        for (i in 1 until samples.size) {
            if ((samples[i] >= 0f) != (samples[i - 1] >= 0f)) zcr++
        }
        val zcrNorm = ((zcr.toDouble() / samples.size) * 15.0 * 4.0).toInt().coerceIn(0, 15)
        sb.append(zcrNorm.toString(16))
        return sb.toString()
    }

    private fun hexHammingSimilarity(a: String, b: String): Double {
        val len = minOf(a.length, b.length)
        if (len == 0) return 0.0
        var totalDiff = 0.0
        for (i in 0 until len) {
            val va = a[i].digitToIntOrNull(16) ?: 0
            val vb = b[i].digitToIntOrNull(16) ?: 0
            totalDiff += kotlin.math.abs(va - vb) / 15.0
        }
        return (1.0 - totalDiff / len).coerceIn(0.0, 1.0)
    }

    private fun chromaCosineSimilarity(sigA: String, sigB: String): Pair<Double, Double> {
        val vecA = sigA.split(",").mapNotNull { it.trim().toDoubleOrNull() }
        val vecB = sigB.split(",").mapNotNull { it.trim().toDoubleOrNull() }
        if (vecA.size != 12 || vecB.size != 12) return 0.0 to 0.0
        var unshifted = 0.0
        var best = 0.0
        for (shift in 0 until 12) {
            var dot = 0.0
            var na = 0.0
            var nb = 0.0
            for (i in 0 until 12) {
                val a = vecA[i]
                val b = vecB[(i + shift) % 12]
                dot += a * b
                na += a * a
                nb += b * b
            }
            val sim = if (na > 1e-12 && nb > 1e-12) (dot / sqrt(na * nb)).coerceIn(0.0, 1.0) else 0.0
            if (shift == 0) unshifted = sim
            if (sim > best) best = sim
        }
        return unshifted to best
    }

    internal fun computeEnergy(samples: FloatArray): Double {
        var sumSq = 0.0
        var peak = 0.0
        for (s in samples) {
            val v = s.toDouble()
            sumSq += v * v
            val absV = kotlin.math.abs(v)
            if (absV > peak) peak = absV
        }
        val rms = sqrt(sumSq / samples.size)
        // Combine RMS loudness (0..0.45 typical music range) with peak presence
        val rmsNorm = (rms / 0.35).coerceIn(0.0, 1.0)
        val peakNorm = peak.coerceIn(0.0, 1.0)
        return (rmsNorm * 0.78 + peakNorm * 0.22).coerceIn(0.0, 1.0)
    }

    internal fun estimateBpm(samples: FloatArray, sampleRate: Int): Double {
        val hopSize = (sampleRate * 0.01).toInt().coerceAtLeast(128) // 10ms frames
        val frameRate = sampleRate.toDouble() / hopSize
        val numFrames = samples.size / hopSize
        if (numFrames < 200) return 0.0

        val frameEnergy = DoubleArray(numFrames)
        for (f in 0 until numFrames) {
            val start = f * hopSize
            var sum = 0.0
            for (j in 0 until hopSize) {
                val v = samples[start + j].toDouble()
                sum += v * v
            }
            frameEnergy[f] = sqrt(sum / hopSize)
        }

        // Half-wave rectified onset flux
        val onset = DoubleArray(numFrames)
        var meanOnset = 0.0
        for (f in 1 until numFrames) {
            val diff = (frameEnergy[f] - frameEnergy[f - 1]).coerceAtLeast(0.0)
            onset[f] = diff
            meanOnset += diff
        }
        meanOnset /= numFrames
        for (f in 0 until numFrames) {
            onset[f] = (onset[f] - meanOnset * 0.5).coerceAtLeast(0.0)
        }

        val minBpm = 62
        val maxBpm = 185
        var bestBpm = 0.0
        var bestScore = -1.0

        for (bpm in minBpm..maxBpm) {
            val lag = (60.0 * frameRate / bpm).toInt().coerceAtLeast(1)
            if (lag >= numFrames - 10) continue
            var corr = 0.0
            val count = numFrames - lag
            for (i in 0 until count) {
                corr += onset[i] * onset[i + lag]
            }
            val normCorr = corr / count
            // Gentle perceptual tempo preference centered around ~120 BPM to reduce half/double ambiguity
            val tempoWeight = 1.0 - 0.12 * kotlin.math.abs(bpm - 122.0) / 65.0
            val score = normCorr * tempoWeight
            if (score > bestScore) {
                bestScore = score
                bestBpm = bpm.toDouble()
            }
        }
        return if (bestScore > 0.0) bestBpm else 0.0
    }

    internal fun estimateKey(samples: FloatArray, sampleRate: Int): String {
        val chroma = computeNormalizedChroma(samples, sampleRate)
        if (chroma.isEmpty()) return ""
        return keyFromChroma(chroma)
    }

    private fun computeNormalizedChroma(samples: FloatArray, sampleRate: Int): DoubleArray {
        val chroma = DoubleArray(12)
        val blockSize = (sampleRate * 0.25).toInt().coerceIn(2048, 8192)
        val numBlocks = (samples.size / blockSize).coerceAtMost(64)
        if (numBlocks <= 0) return DoubleArray(0)

        for (b in 0 until numBlocks) {
            val offset = b * blockSize
            for (midi in 36..83) {
                val freq = 440.0 * 2.0.pow((midi - 69) / 12.0)
                if (freq >= sampleRate * 0.45) continue
                val mag = goertzelPower(samples, offset, blockSize, freq, sampleRate)
                chroma[midi % 12] += mag
            }
        }

        val totalChroma = chroma.sum()
        if (totalChroma <= 1e-9) return DoubleArray(0)
        for (i in 0 until 12) chroma[i] /= totalChroma
        return chroma
    }

    private fun keyFromChroma(chroma: DoubleArray): String {
        var bestKey = ""
        var bestCorr = Double.NEGATIVE_INFINITY
        for (root in 0 until 12) {
            val majCorr = pearsonRotate(chroma, MAJOR_PROFILE, root)
            if (majCorr > bestCorr) {
                bestCorr = majCorr
                bestKey = "${PITCH_NAMES[root]} Major"
            }
            val minCorr = pearsonRotate(chroma, MINOR_PROFILE, root)
            if (minCorr > bestCorr) {
                bestCorr = minCorr
                bestKey = "${PITCH_NAMES[root]} Minor"
            }
        }
        return bestKey
    }

    private fun goertzelPower(
        samples: FloatArray,
        offset: Int,
        length: Int,
        targetFreq: Double,
        sampleRate: Int,
    ): Double {
        val k = (0.5 + (length * targetFreq) / sampleRate).toInt()
        val omega = (2.0 * PI * k) / length
        val coeff = 2.0 * cos(omega)
        var q0: Double
        var q1 = 0.0
        var q2 = 0.0
        for (i in 0 until length) {
            q0 = coeff * q1 - q2 + samples[offset + i]
            q2 = q1
            q1 = q0
        }
        return (q1 * q1 + q2 * q2 - q1 * q2 * coeff).coerceAtLeast(0.0)
    }

    private fun pearsonRotate(chroma: DoubleArray, profile: DoubleArray, shift: Int): Double {
        val meanC = chroma.average()
        val meanP = profile.average()
        var num = 0.0
        var denC = 0.0
        var denP = 0.0
        for (i in 0 until 12) {
            val dc = chroma[(i + shift) % 12] - meanC
            val dp = profile[i] - meanP
            num += dc * dp
            denC += dc * dc
            denP += dp * dp
        }
        val denom = sqrt(denC * denP)
        return if (denom > 1e-12) num / denom else 0.0
    }

    private data class DecodedAudio(val samples: FloatArray, val sampleRate: Int)

    private fun decodeToMonoPcm(context: Context, uri: Uri, maxDurationSec: Int): DecodedAudio? {
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(context, uri, null)
            var audioTrackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val trackFormat = extractor.getTrackFormat(i)
                val mime = trackFormat.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    format = trackFormat
                    break
                }
            }
            if (audioTrackIndex < 0 || format == null) return null

            extractor.selectTrack(audioTrackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            val sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else 44100
            val channels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else 1

            val maxMonoSamples = sampleRate * maxDurationSec
            val output = ArrayList<Float>(sampleRate * 15)

            val codec = MediaCodec.createDecoderByType(mime)
            try {
                codec.configure(format, null, null, 0)
                codec.start()

                val bufferInfo = MediaCodec.BufferInfo()
                var sawInputEos = false
                var sawOutputEos = false
                var currentChannels = channels

                while (!sawOutputEos && output.size < maxMonoSamples) {
                    if (!sawInputEos) {
                        val inIdx = codec.dequeueInputBuffer(10_000)
                        if (inIdx >= 0) {
                            val inBuf = codec.getInputBuffer(inIdx)
                            if (inBuf != null) {
                                val sampleSize = extractor.readSampleData(inBuf, 0)
                                if (sampleSize < 0) {
                                    codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                    sawInputEos = true
                                } else {
                                    codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                                    extractor.advance()
                                }
                            }
                        }
                    }

                    val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000)
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            val newFmt = codec.outputFormat
                            if (newFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                                currentChannels = newFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                            }
                        }
                        outIdx >= 0 -> {
                            val outBuf = codec.getOutputBuffer(outIdx)
                            if (outBuf != null && bufferInfo.size > 0) {
                                outBuf.position(bufferInfo.offset)
                                outBuf.limit(bufferInfo.offset + bufferInfo.size)
                                val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                                val count = shortBuf.remaining()
                                val ch = currentChannels.coerceAtLeast(1)
                                var idx = 0
                                while (idx + ch <= count && output.size < maxMonoSamples) {
                                    var mono = 0f
                                    for (c in 0 until ch) {
                                        mono += shortBuf.get(idx + c) / 32768f
                                    }
                                    output.add(mono / ch)
                                    idx += ch
                                }
                            }
                            codec.releaseOutputBuffer(outIdx, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                sawOutputEos = true
                            }
                        }
                    }
                }
            } finally {
                codec.stop()
                codec.release()
            }

            return DecodedAudio(output.toFloatArray(), sampleRate)
        } finally {
            extractor.release()
        }
    }
}

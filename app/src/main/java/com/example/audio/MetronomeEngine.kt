package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.data.model.MetronomeUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class MetronomeEngine(private val scope: CoroutineScope) {

    private val _state = MutableStateFlow(MetronomeUiState())
    val state: StateFlow<MetronomeUiState> = _state.asStateFlow()

    private val tapTimestamps = ArrayDeque<Long>(6)
    private var clickJob: Job? = null

    private val sampleRate = 22050
    private val accentClickPcm = buildClickBuffer(freqHz = 1320.0, gain = 0.9)
    private val regularClickPcm = buildClickBuffer(freqHz = 880.0, gain = 0.6)

    fun toggle() {
        if (_state.value.isRunning) stop() else start()
    }

    fun start() {
        if (_state.value.isRunning) return
        _state.update { it.copy(isRunning = true, currentBeat = 0) }
        clickJob?.cancel()
        clickJob = scope.launch(Dispatchers.Default) {
            var beatIndex = 0
            while (isActive && _state.value.isRunning) {
                val snapshot = _state.value
                val beatsPerBar = snapshot.beatsPerMeasure.coerceIn(2, 12)
                val beatNumber = (beatIndex % beatsPerBar) + 1
                _state.update { it.copy(currentBeat = beatNumber) }

                val isAccent = snapshot.accentFirstBeat && beatNumber == 1
                playClickSample(isAccent)

                val intervalMs = (60_000.0 / snapshot.bpm.coerceIn(40, 240)).toLong().coerceAtLeast(150L)
                beatIndex++
                delay(intervalMs)
            }
        }
    }

    fun stop() {
        clickJob?.cancel()
        clickJob = null
        _state.update { it.copy(isRunning = false, currentBeat = 0) }
    }

    fun setBpm(bpm: Int) {
        _state.update { it.copy(bpm = bpm.coerceIn(40, 240)) }
    }

    fun adjustBpm(delta: Int) {
        setBpm(_state.value.bpm + delta)
    }

    fun setTimeSignature(beats: Int, subdivision: Int = 4) {
        _state.update { it.copy(beatsPerMeasure = beats.coerceIn(2, 12), beatSubdivision = subdivision) }
    }

    fun registerTap(nowMs: Long = System.currentTimeMillis()): Int {
        if (tapTimestamps.isNotEmpty() && nowMs - tapTimestamps.last() > 2200L) {
            tapTimestamps.clear()
        }
        tapTimestamps.addLast(nowMs)
        while (tapTimestamps.size > 5) tapTimestamps.removeFirst()

        if (tapTimestamps.size >= 2) {
            val intervals = tapTimestamps.zipWithNext { a, b -> b - a }.filter { it in 200L..2000L }
            if (intervals.isNotEmpty()) {
                val avgMs = intervals.average()
                val detectedBpm = (60_000.0 / avgMs).toInt().coerceIn(40, 240)
                setBpm(detectedBpm)
                return detectedBpm
            }
        }
        return _state.value.bpm
    }

    private fun playClickSample(accent: Boolean) {
        val buffer = if (accent) accentClickPcm else regularClickPcm
        try {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(buffer.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(buffer, 0, buffer.size)
            track.play()
            scope.launch(Dispatchers.Default) {
                delay(60L)
                runCatching {
                    track.stop()
                    track.release()
                }
            }
        } catch (_: Exception) {
            // AudioTrack fallback silent in headless test environments
        }
    }

    private fun buildClickBuffer(freqHz: Double, gain: Double): ShortArray {
        val count = (sampleRate * 0.032).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 140.0)
            val sample = (sin(2.0 * PI * freqHz * t) * env * gain).coerceIn(-1.0, 1.0)
            (sample * Short.MAX_VALUE).toInt().toShort()
        }
    }

    fun release() {
        stop()
    }
}

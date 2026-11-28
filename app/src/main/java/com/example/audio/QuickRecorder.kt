package com.example.audio

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import com.example.data.model.QuickRecordUiState
import com.example.data.model.TakeType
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
import java.io.File

data class RecordedTakeResult(
    val filePath: String,
    val durationMs: Long,
    val takeType: TakeType,
)

class QuickRecorder(
    private val context: Context,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow(QuickRecordUiState())
    val state: StateFlow<QuickRecordUiState> = _state.asStateFlow()

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startedAtMs: Long = 0L
    private var meterJob: Job? = null

    fun setTakeType(type: TakeType) {
        _state.update { it.copy(selectedTakeType = type) }
    }

    fun startRecording(projectId: String): Boolean {
        if (_state.value.isRecording) return false
        return try {
            val dir = File(context.filesDir, "demos/${projectId.ifBlank { "scratch" }}").apply { mkdirs() }
            val file = File(dir, "take_${System.currentTimeMillis()}.m4a")
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioSamplingRate(44100)
            mr.setAudioEncodingBitRate(128000)
            mr.setOutputFile(file.absolutePath)
            mr.prepare()
            mr.start()

            recorder = mr
            outputFile = file
            startedAtMs = System.currentTimeMillis()
            _state.update {
                it.copy(isRecording = true, elapsedMs = 0L, amplitudeNormalized = 0f, errorMessage = null)
            }

            meterJob?.cancel()
            meterJob = scope.launch(Dispatchers.Default) {
                while (isActive && _state.value.isRecording) {
                    val elapsed = System.currentTimeMillis() - startedAtMs
                    val amp = runCatching { (recorder?.maxAmplitude ?: 0) / 32767f }.getOrDefault(0f)
                    _state.update { it.copy(elapsedMs = elapsed, amplitudeNormalized = amp.coerceIn(0f, 1f)) }
                    delay(80L)
                }
            }
            true
        } catch (e: Exception) {
            cleanupRecorder()
            _state.update {
                it.copy(isRecording = false, errorMessage = e.localizedMessage ?: "Microphone unavailable")
            }
            false
        }
    }

    fun stopRecording(): RecordedTakeResult? {
        if (!_state.value.isRecording) return null
        val elapsed = (System.currentTimeMillis() - startedAtMs).coerceAtLeast(400L)
        val file = outputFile
        val takeType = _state.value.selectedTakeType
        meterJob?.cancel()
        meterJob = null
        return try {
            recorder?.stop()
            cleanupRecorder()
            _state.update {
                it.copy(
                    isRecording = false,
                    elapsedMs = 0L,
                    amplitudeNormalized = 0f,
                    lastSavedPath = file?.absolutePath,
                )
            }
            if (file != null && file.exists()) {
                RecordedTakeResult(file.absolutePath, elapsed, takeType)
            } else null
        } catch (e: Exception) {
            cleanupRecorder()
            _state.update {
                it.copy(isRecording = false, errorMessage = e.localizedMessage ?: "Recording stopped unexpectedly")
            }
            null
        }
    }

    private fun cleanupRecorder() {
        runCatching { recorder?.reset() }
        runCatching { recorder?.release() }
        recorder = null
    }

    fun release() {
        meterJob?.cancel()
        cleanupRecorder()
    }
}

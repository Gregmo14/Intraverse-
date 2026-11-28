package com.example.audio

import android.content.ComponentName
import android.content.Context
import android.media.audiofx.Equalizer
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.model.IntraverseSeedData
import com.example.data.model.PlaybackUiState
import com.example.data.model.RepeatModeState
import com.example.data.model.TrackMetadata
import com.google.common.util.concurrent.MoreExecutors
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

@OptIn(UnstableApi::class)
class PlaybackController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onTrackPlayed: (TrackMetadata) -> Unit,
) {
    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private var player: Player? = null
    private var localFallbackPlayer: ExoPlayer? = null
    private var equalizer: Equalizer? = null
    private var progressJob: Job? = null
    private var attachedAudioSessionId: Int = 0

    init {
        connectToMediaService()
    }

    private fun connectToMediaService() {
        try {
            val token = SessionToken(context, ComponentName(context, IntraverseMediaService::class.java))
            val controllerFuture = MediaController.Builder(context, token).buildAsync()
            controllerFuture.addListener(
                {
                    runCatching {
                        val controller = controllerFuture.get()
                        attachPlayer(controller)
                    }.onFailure {
                        ensureFallbackPlayer()
                    }
                },
                MoreExecutors.directExecutor(),
            )
        } catch (_: Exception) {
            ensureFallbackPlayer()
        }
    }

    private fun ensureFallbackPlayer(): Player {
        player?.let { return it }
        val exo = ExoPlayer.Builder(context)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true,
            )
            .build()
        localFallbackPlayer = exo
        attachPlayer(exo)
        return exo
    }

    private fun attachPlayer(p: Player) {
        if (player === p) return
        player = p
        p.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.update { it.copy(isPlaying = isPlaying) }
                refreshEqualizerSession()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                refreshEqualizerSession()
                if (playbackState == Player.STATE_READY) {
                    _state.update { it.copy(durationMs = p.duration.coerceAtLeast(0L)) }
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val idx = p.currentMediaItemIndex
                val q = _state.value.queue
                if (idx in q.indices) {
                    val track = q[idx]
                    _state.update {
                        it.copy(
                            currentTrack = track,
                            currentIndex = idx,
                            durationMs = p.duration.coerceAtLeast(track.durationMs),
                        )
                    }
                    onTrackPlayed(track)
                }
            }
        })
        startProgressLoop()
    }

    private fun refreshEqualizerSession() {
        val exo = PlayerSessionBridge.servicePlayer ?: (player as? ExoPlayer) ?: localFallbackPlayer ?: return
        val sessionId = exo.audioSessionId
        if (sessionId != 0 && sessionId != attachedAudioSessionId) {
            attachedAudioSessionId = sessionId
            initEqualizer(sessionId)
        }
    }

    private fun initEqualizer(sessionId: Int) {
        runCatching {
            equalizer?.release()
            val eq = Equalizer(0, sessionId).apply { enabled = true }
            equalizer = eq
            val bands = eq.numberOfBands.toInt().coerceIn(1, 10)
            val range = eq.bandLevelRange
            val minMb = range[0].toInt()
            val maxMb = range[1].toInt()
            val freqs = (0 until bands).map { (eq.getCenterFreq(it.toShort()) / 1000).coerceAtLeast(30) }
            val currentLevels = _state.value.eqBandLevelsMb
            val normalized = List(bands) { i -> currentLevels.getOrElse(i) { 0 }.coerceIn(minMb, maxMb) }
            normalized.forEachIndexed { idx, level ->
                eq.setBandLevel(idx.toShort(), level.toShort())
            }
            _state.update {
                it.copy(
                    audioSessionId = sessionId,
                    eqBandCount = bands,
                    eqBandFrequenciesHz = freqs,
                    eqBandLevelsMb = normalized,
                    eqMinMb = minMb,
                    eqMaxMb = maxMb,
                )
            }
        }
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch(Dispatchers.Main.immediate) {
            while (isActive) {
                val p = player
                if (p != null) {
                    val pos = p.currentPosition.coerceAtLeast(0L)
                    val dur = p.duration.coerceAtLeast(0L)
                    val snap = _state.value

                    // Sound Lab A-B Section Loop enforcement
                    if (snap.loopEnabled && snap.loopEndMs > snap.loopStartMs + 250L && pos >= snap.loopEndMs) {
                        p.seekTo(snap.loopStartMs)
                    }

                    // Crossfade volume envelope near end of track (when enabled and not looping section)
                    if (snap.crossfadeSeconds > 0 && !snap.loopEnabled && dur > 0L) {
                        val fadeWindowMs = snap.crossfadeSeconds * 1000L
                        val remaining = dur - pos
                        if (remaining in 1L..fadeWindowMs) {
                            p.volume = (remaining.toFloat() / fadeWindowMs).coerceIn(0.15f, 1f)
                        } else if (pos < 1200L) {
                            p.volume = (pos.toFloat() / 1200f).coerceIn(0.25f, 1f)
                        } else if (p.volume < 0.99f) {
                            p.volume = 1f
                        }
                    } else if (p.volume < 0.99f) {
                        p.volume = 1f
                    }

                    _state.update {
                        it.copy(
                            positionMs = pos,
                            durationMs = if (dur > 0) dur else it.durationMs,
                            isPlaying = p.isPlaying,
                        )
                    }
                }
                delay(150L)
            }
        }
    }

    fun playTrack(track: TrackMetadata, queue: List<TrackMetadata> = listOf(track)) {
        if (track.localUri.isBlank()) return
        val p = player ?: ensureFallbackPlayer()
        val effectiveQueue = if (queue.any { it.id == track.id }) queue else listOf(track) + queue
        val startIndex = effectiveQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        val items = effectiveQueue.filter { it.localUri.isNotBlank() }.map { toMediaItem(it) }
        if (items.isEmpty()) return

        val resolvedQueue = effectiveQueue.filter { it.localUri.isNotBlank() }
        val resolvedIdx = resolvedQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)

        p.setMediaItems(items, resolvedIdx, 0L)
        p.prepare()
        p.play()
        _state.update {
            it.copy(
                currentTrack = resolvedQueue[resolvedIdx],
                queue = resolvedQueue,
                currentIndex = resolvedIdx,
                durationMs = resolvedQueue[resolvedIdx].durationMs,
                isPlaying = true,
            )
        }
        onTrackPlayed(resolvedQueue[resolvedIdx])
    }

    fun playLocalFile(filePath: String, title: String, artist: String = "Studio Demo") {
        val uri = Uri.fromFile(java.io.File(filePath)).toString()
        val tempTrack = TrackMetadata(
            id = "demo_${filePath.hashCode()}",
            title = title,
            artist = artist,
            album = "Songwriting Demo",
            localUri = uri,
        )
        playTrack(tempTrack, listOf(tempTrack))
    }

    fun togglePlayPause() {
        val p = player ?: return
        if (p.isPlaying) p.pause() else p.play()
        _state.update { it.copy(isPlaying = p.isPlaying) }
    }

    fun seekTo(ms: Long) {
        val p = player ?: return
        p.seekTo(ms.coerceAtLeast(0L))
        _state.update { it.copy(positionMs = ms.coerceAtLeast(0L)) }
    }

    fun skipNext() {
        val p = player ?: return
        if (p.hasNextMediaItem()) p.seekToNextMediaItem()
    }

    fun skipPrevious() {
        val p = player ?: return
        if (p.currentPosition > 3000L) {
            p.seekTo(0L)
        } else if (p.hasPreviousMediaItem()) {
            p.seekToPreviousMediaItem()
        }
    }

    fun toggleShuffle() {
        val p = player ?: return
        val next = !p.shuffleModeEnabled
        p.shuffleModeEnabled = next
        _state.update { it.copy(shuffleEnabled = next) }
    }

    fun cycleRepeatMode() {
        val p = player ?: return
        val next = when (_state.value.repeatMode) {
            RepeatModeState.OFF -> RepeatModeState.ALL
            RepeatModeState.ALL -> RepeatModeState.ONE
            RepeatModeState.ONE -> RepeatModeState.OFF
        }
        p.repeatMode = when (next) {
            RepeatModeState.OFF -> Player.REPEAT_MODE_OFF
            RepeatModeState.ALL -> Player.REPEAT_MODE_ALL
            RepeatModeState.ONE -> Player.REPEAT_MODE_ONE
        }
        _state.update { it.copy(repeatMode = next) }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        player?.setPlaybackSpeed(clamped)
        _state.update { it.copy(playbackSpeed = clamped) }
    }

    fun setCrossfadeSeconds(seconds: Int) {
        _state.update { it.copy(crossfadeSeconds = seconds.coerceIn(0, 12)) }
    }

    fun setGaplessEnabled(enabled: Boolean) {
        _state.update { it.copy(gaplessEnabled = enabled) }
    }

    fun applyEqPreset(presetName: String) {
        val preset = IntraverseSeedData.EQ_PRESETS.firstOrNull { it.name == presetName } ?: return
        setEqBands(preset.bandLevelsMb, presetName)
    }

    fun setEqBandLevel(bandIndex: Int, levelMb: Int) {
        val current = _state.value.eqBandLevelsMb.toMutableList()
        if (bandIndex in current.indices) {
            current[bandIndex] = levelMb.coerceIn(_state.value.eqMinMb, _state.value.eqMaxMb)
            setEqBands(current, "Custom")
        }
    }

    fun setEqBands(levelsMb: List<Int>, presetName: String) {
        val minMb = _state.value.eqMinMb
        val maxMb = _state.value.eqMaxMb
        val eq = equalizer
        val count = eq?.numberOfBands?.toInt() ?: _state.value.eqBandCount
        val clamped = List(count) { i -> levelsMb.getOrElse(i) { 0 }.coerceIn(minMb, maxMb) }
        clamped.forEachIndexed { idx, lvl ->
            runCatching { eq?.setBandLevel(idx.toShort(), lvl.toShort()) }
        }
        _state.update { it.copy(eqBandLevelsMb = clamped, activeEqPreset = presetName) }
    }

    fun addToQueue(track: TrackMetadata) {
        if (track.localUri.isBlank()) return
        val p = player ?: ensureFallbackPlayer()
        p.addMediaItem(toMediaItem(track))
        _state.update { it.copy(queue = it.queue + track) }
    }

    fun jumpToQueueIndex(index: Int) {
        val p = player ?: return
        if (index in _state.value.queue.indices) {
            p.seekTo(index, 0L)
            p.play()
        }
    }

    fun removeFromQueue(index: Int) {
        val p = player ?: return
        val q = _state.value.queue.toMutableList()
        if (index in q.indices && index != _state.value.currentIndex) {
            p.removeMediaItem(index)
            q.removeAt(index)
            _state.update { it.copy(queue = q, currentIndex = p.currentMediaItemIndex) }
        }
    }

    // --- Sound Lab A/B Deck & Section Loop Controls ---

    fun assignSoundLabDecks(deckA: TrackMetadata?, deckB: TrackMetadata?) {
        _state.update { it.copy(deckATrack = deckA, deckBTrack = deckB) }
    }

    fun switchSoundLabDeck(targetDeck: String, syncTimestamp: Boolean = false) {
        val snap = _state.value
        val currentPos = snap.positionMs
        val updatedPosA = if (snap.activeDeck == "A") currentPos else snap.deckAPositionMs
        val updatedPosB = if (snap.activeDeck == "B") currentPos else snap.deckBPositionMs

        val nextTrack = if (targetDeck == "A") snap.deckATrack else snap.deckBTrack
        val seekPos = if (syncTimestamp) {
            currentPos
        } else {
            if (targetDeck == "A") updatedPosA else updatedPosB
        }

        _state.update {
            it.copy(
                activeDeck = targetDeck,
                deckAPositionMs = updatedPosA,
                deckBPositionMs = updatedPosB,
            )
        }

        if (nextTrack != null && nextTrack.localUri.isNotBlank()) {
            val p = player ?: ensureFallbackPlayer()
            p.setMediaItem(toMediaItem(nextTrack), seekPos.coerceAtLeast(0L))
            p.prepare()
            p.play()
            _state.update {
                it.copy(
                    currentTrack = nextTrack,
                    queue = listOf(nextTrack),
                    currentIndex = 0,
                    positionMs = seekPos,
                    durationMs = nextTrack.durationMs,
                    isPlaying = true,
                )
            }
        }
    }

    fun setLoopPoints(startMs: Long, endMs: Long, enabled: Boolean) {
        _state.update {
            it.copy(
                loopStartMs = startMs.coerceAtLeast(0L),
                loopEndMs = endMs.coerceAtLeast(0L),
                loopEnabled = enabled && endMs > startMs + 250L,
            )
        }
    }

    fun toggleLoop(enabled: Boolean) {
        val snap = _state.value
        _state.update {
            it.copy(loopEnabled = enabled && snap.loopEndMs > snap.loopStartMs + 250L)
        }
    }

    private fun toMediaItem(track: TrackMetadata): MediaItem {
        val meta = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setAlbumTitle(track.album)
            .build()
        return MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(Uri.parse(track.localUri))
            .setMediaMetadata(meta)
            .build()
    }

    fun release() {
        progressJob?.cancel()
        runCatching { equalizer?.release() }
        runCatching { localFallbackPlayer?.release() }
        if (player is MediaController) {
            runCatching { (player as MediaController).release() }
        }
    }
}

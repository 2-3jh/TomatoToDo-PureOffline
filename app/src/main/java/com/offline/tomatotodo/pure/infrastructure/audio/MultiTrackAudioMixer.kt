package com.offline.tomatotodo.pure.infrastructure.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import java.io.File
import com.offline.tomatotodo.pure.R
import com.offline.tomatotodo.pure.domain.model.AudioTrack
import com.offline.tomatotodo.pure.domain.model.MixerChannel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Pure offline multi-track white noise mixer supporting up to [MAX_ACTIVE_TRACKS]
 * simultaneous looping MediaPlayers with independent per-track volume sliders,
 * AudioFocus handling, and completion chime playback.
 */
class MultiTrackAudioMixer(private val context: Context) {

    companion object {
        const val MAX_ACTIVE_TRACKS = 3
    }

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val players = linkedMapOf<String, MediaPlayer>()

    private val _activeChannels = MutableStateFlow<List<MixerChannel>>(emptyList())
    val activeChannels: StateFlow<List<MixerChannel>> = _activeChannels.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private var pausedByFocusLoss = false
    private var focusRequest: AudioFocusRequest? = null

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                if (players.values.any { runCatching { it.isPlaying }.getOrDefault(false) }) {
                    pausedByFocusLoss = true
                    pauseAll()
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                players.forEach { (id, player) ->
                    val vol = _activeChannels.value.firstOrNull { it.track.id == id }?.volume ?: 0.7f
                    runCatching { player.setVolume(vol * 0.25f, vol * 0.25f) }
                }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                if (pausedByFocusLoss) {
                    pausedByFocusLoss = false
                    resumeAll()
                }
                applyVolumes()
            }
        }
    }

    fun toggleTrack(track: AudioTrack) {
        val current = _activeChannels.value
        val existing = current.firstOrNull { it.track.id == track.id }
        if (existing != null) {
            removeTrack(track.id)
            return
        }

        val mutable = current.toMutableList()
        if (mutable.size >= MAX_ACTIVE_TRACKS) {
            val evicted = mutable.removeAt(0)
            releasePlayer(evicted.track.id)
        }

        val newChannel = MixerChannel(track = track, volume = 0.7f)
        if (startPlayer(newChannel)) {
            mutable.add(newChannel)
            _activeChannels.value = mutable
        }
    }

    fun removeTrack(trackId: String) {
        releasePlayer(trackId)
        _activeChannels.value = _activeChannels.value.filterNot { it.track.id == trackId }
        if (_activeChannels.value.isEmpty()) {
            abandonAudioFocus()
        }
    }

    fun setVolume(trackId: String, volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        _activeChannels.value = _activeChannels.value.map {
            if (it.track.id == trackId) it.copy(volume = clamped) else it
        }
        val effective = if (_isMuted.value) 0f else clamped
        players[trackId]?.let { runCatching { it.setVolume(effective, effective) } }
    }

    fun toggleMute() {
        _isMuted.value = !_isMuted.value
        applyVolumes()
    }

    fun pauseAll() {
        players.values.forEach { player ->
            runCatching { if (player.isPlaying) player.pause() }
        }
    }

    fun resumeAll() {
        if (_activeChannels.value.isNotEmpty()) {
            requestAudioFocus()
        }
        players.values.forEach { player ->
            runCatching { if (!player.isPlaying) player.start() }
        }
        applyVolumes()
    }

    fun stopAll() {
        players.keys.toList().forEach(::releasePlayer)
        _activeChannels.value = emptyList()
        pausedByFocusLoss = false
        abandonAudioFocus()
    }

    fun applyPreset(tracksWithVolume: List<Pair<AudioTrack, Float>>) {
        stopAll()
        val limited = tracksWithVolume.take(MAX_ACTIVE_TRACKS)
        val started = mutableListOf<MixerChannel>()
        limited.forEach { (track, vol) ->
            val ch = MixerChannel(track = track, volume = vol.coerceIn(0f, 1f))
            if (startPlayer(ch)) {
                started.add(ch)
            }
        }
        _activeChannels.value = started
    }

    fun playCompletionChime() {
        runCatching {
            val mp = MediaPlayer.create(context, R.raw.ring_complete) ?: return
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            mp.setOnCompletionListener { it.release() }
            mp.setOnErrorListener { player, _, _ ->
                player.release()
                true
            }
            mp.start()
        }
    }

    private fun startPlayer(channel: MixerChannel): Boolean {
        requestAudioFocus()
        return runCatching {
            val mp = if (channel.track.rawResName.startsWith("file://")) {
                val path = channel.track.rawResName.removePrefix("file://")
                MediaPlayer.create(context, Uri.fromFile(File(path))) ?: return false
            } else {
                val resId = BuiltInAudioCatalog.resolveRawResId(channel.track.rawResName) ?: return false
                MediaPlayer.create(context, resId) ?: return false
            }
            mp.isLooping = true
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            mp.setOnErrorListener { _, _, _ ->
                removeTrack(channel.track.id)
                true
            }
            val effective = if (_isMuted.value) 0f else channel.volume
            mp.setVolume(effective, effective)
            mp.start()
            players[channel.track.id] = mp
            true
        }.getOrDefault(false)
    }

    private fun applyVolumes() {
        val muted = _isMuted.value
        _activeChannels.value.forEach { channel ->
            val vol = if (muted) 0f else channel.volume
            players[channel.track.id]?.let { runCatching { it.setVolume(vol, vol) } }
        }
    }

    private fun releasePlayer(trackId: String) {
        players.remove(trackId)?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
    }

    private fun requestAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setOnAudioFocusChangeListener(focusChangeListener)
                .build()
                .also { focusRequest = it }
            audioManager.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                focusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            )
        }
    }

    private fun abandonAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(focusChangeListener)
        }
    }
}

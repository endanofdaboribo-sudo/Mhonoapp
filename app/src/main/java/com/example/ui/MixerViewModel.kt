package com.example.ui

import android.app.Application
import android.net.Uri
import android.view.KeyEvent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AnalogMixerEngine
import com.example.audio.ChannelEqState
import com.example.audio.ChannelState
import com.example.audio.ConsoleTab
import com.example.audio.EqPreset
import com.example.audio.ExternalMediaController
import com.example.audio.ExternalMediaState
import com.example.audio.MasterState
import com.example.audio.MeterLevels
import com.example.audio.MixerUiState
import com.example.audio.SavedScene
import com.example.audio.ToneWaveType
import com.example.audio.defaultChannels
import com.example.data.ScenePreferences
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class MixerViewModel(application: Application) : AndroidViewModel(application) {
    private val engine = AnalogMixerEngine()
    private val externalMediaController = ExternalMediaController(application.applicationContext)
    private val scenePrefs = ScenePreferences(application.applicationContext)

    private val _uiState = MutableStateFlow(MixerUiState())
    val uiState: StateFlow<MixerUiState> = _uiState.asStateFlow()

    val meterLevels: StateFlow<MeterLevels> = engine.meterLevels

    init {
        syncEngine()
        viewModelScope.launch {
            scenePrefs.savedScenes.collect { scenes ->
                _uiState.update { it.copy(savedScenes = scenes) }
            }
        }
        // Poll external playback status (e.g. YouTube active), device volume, and local player position
        viewModelScope.launch {
            while (true) {
                val active = externalMediaController.isExternalMusicActive()
                val vol = externalMediaController.getMediaVolumeFraction()
                val pos = externalMediaController.getLocalPositionMs()
                val playing = externalMediaController.isLocalPlaying()
                _uiState.update { current ->
                    current.copy(
                        externalMedia = current.externalMedia.copy(
                            externalAudioActive = active,
                            mediaVolume = vol,
                            localPositionMs = if (current.externalMedia.localTrackName != null) pos else 0,
                            localTrackPlaying = playing,
                        )
                    )
                }
                delay(400L)
            }
        }
    }

    private fun syncEngine() {
        val state = _uiState.value
        engine.updateState(state.channels, state.master, state.micPermissionGranted)
    }

    private inline fun updateChannel(channelId: Int, crossinline transform: (ChannelState) -> ChannelState) {
        _uiState.update { current ->
            val updated = current.channels.map { ch ->
                if (ch.id == channelId) transform(ch) else ch
            }
            current.copy(channels = updated)
        }
        syncEngine()
    }

    fun togglePlayback() {
        val next = !_uiState.value.isPlaying
        _uiState.update { it.copy(isPlaying = next) }
        syncEngine()
        if (next) {
            engine.start()
        } else {
            engine.stop()
        }
    }

    fun stopPlaybackIfRunning() {
        if (_uiState.value.isPlaying) {
            _uiState.update { it.copy(isPlaying = false) }
            engine.stop()
        }
    }

    fun selectTab(tab: ConsoleTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectChannel(channelId: Int, openEqFocus: Boolean = false) {
        _uiState.update {
            it.copy(
                selectedChannelId = channelId.coerceIn(0, it.channels.lastIndex),
                activeTab = if (openEqFocus) ConsoleTab.EQ_FOCUS else it.activeTab,
            )
        }
    }

    fun setChannelGain(channelId: Int, gainDb: Float) {
        updateChannel(channelId) {
            it.copy(gainDb = gainDb.coerceIn(ChannelState.MIN_GAIN_DB, ChannelState.MAX_GAIN_DB))
        }
    }

    fun setChannelEqHigh(channelId: Int, db: Float) {
        updateChannel(channelId) {
            it.copy(eq = it.eq.copy(highDb = db.coerceIn(ChannelEqState.MIN_DB, ChannelEqState.MAX_DB)))
        }
    }

    fun setChannelEqMid(channelId: Int, db: Float) {
        updateChannel(channelId) {
            it.copy(eq = it.eq.copy(midDb = db.coerceIn(ChannelEqState.MIN_DB, ChannelEqState.MAX_DB)))
        }
    }

    fun setChannelEqLow(channelId: Int, db: Float) {
        updateChannel(channelId) {
            it.copy(eq = it.eq.copy(lowDb = db.coerceIn(ChannelEqState.MIN_DB, ChannelEqState.MAX_DB)))
        }
    }

    fun toggleChannelEqBypass(channelId: Int) {
        updateChannel(channelId) {
            it.copy(eq = it.eq.copy(bypassed = !it.eq.bypassed))
        }
    }

    fun resetChannelEq(channelId: Int) {
        updateChannel(channelId) {
            it.copy(eq = ChannelEqState(highDb = 0f, midDb = 0f, lowDb = 0f, bypassed = false))
        }
    }

    fun applyEqPreset(channelId: Int, preset: EqPreset) {
        updateChannel(channelId) {
            it.copy(
                eq = ChannelEqState(
                    highDb = preset.highDb,
                    midDb = preset.midDb,
                    lowDb = preset.lowDb,
                    bypassed = false,
                )
            )
        }
    }

    fun setChannelPan(channelId: Int, pan: Float) {
        updateChannel(channelId) { it.copy(pan = pan.coerceIn(-1f, 1f)) }
    }

    fun setChannelAuxSend(channelId: Int, aux: Float) {
        updateChannel(channelId) { it.copy(auxSend = aux.coerceIn(0f, 1f)) }
    }

    fun setChannelFader(channelId: Int, fader: Float) {
        updateChannel(channelId) { it.copy(fader = fader.coerceIn(0f, 1f)) }
    }

    fun toggleChannelMute(channelId: Int) {
        updateChannel(channelId) { it.copy(muted = !it.muted) }
    }

    fun toggleChannelSolo(channelId: Int) {
        updateChannel(channelId) { it.copy(solo = !it.solo) }
    }

    fun setMasterFader(fader: Float) {
        _uiState.update { it.copy(master = it.master.copy(fader = fader.coerceIn(0f, 1f))) }
        syncEngine()
    }

    fun toggleMasterSaturation() {
        _uiState.update {
            it.copy(master = it.master.copy(saturationEnabled = !it.master.saturationEnabled))
        }
        syncEngine()
    }

    fun setMasterSaturationDrive(drive: Float) {
        _uiState.update {
            it.copy(master = it.master.copy(saturationDrive = drive.coerceIn(0f, 1f)))
        }
        syncEngine()
    }

    fun setMasterReverbReturn(amount: Float) {
        _uiState.update {
            it.copy(master = it.master.copy(reverbReturn = amount.coerceIn(0f, 1f)))
        }
        syncEngine()
    }

    fun setBpm(bpm: Int) {
        _uiState.update { it.copy(master = it.master.copy(bpm = bpm.coerceIn(60, 180))) }
        syncEngine()
    }

    fun setToneWaveType(toneType: ToneWaveType) {
        _uiState.update { it.copy(master = it.master.copy(toneType = toneType)) }
        syncEngine()
    }

    fun onMicPermissionResult(granted: Boolean) {
        _uiState.update {
            it.copy(
                micPermissionGranted = granted,
                micStatusMessage = if (granted) {
                    "Mikrofon aktif. Gunakan headphone untuk menghindari umpan balik."
                } else {
                    "Izin mikrofon ditolak. Kanal 6 (MIC) tetap bisu."
                },
            )
        }
        if (granted) {
            updateChannel(5) { it.copy(muted = false) }
        } else {
            updateChannel(5) { it.copy(muted = true) }
        }
    }

    fun dismissMicMessage() {
        _uiState.update { it.copy(micStatusMessage = null) }
    }

    fun clearAllSolo() {
        _uiState.update { current ->
            current.copy(channels = current.channels.map { it.copy(solo = false) })
        }
        syncEngine()
    }

    fun resetConsoleToDefaults() {
        _uiState.update { current ->
            current.copy(
                channels = defaultChannels(),
                master = MasterState(),
            )
        }
        syncEngine()
    }

    fun saveCurrentScene(name: String) {
        val trimmed = name.trim().ifEmpty { "Adegan ${_uiState.value.savedScenes.size + 1}" }
        val state = _uiState.value
        val newScene = SavedScene(
            id = UUID.randomUUID().toString(),
            name = trimmed,
            channels = state.channels,
            master = state.master,
        )
        val updated = listOf(newScene) + state.savedScenes
        _uiState.update { it.copy(savedScenes = updated) }
        viewModelScope.launch {
            scenePrefs.saveScenes(updated)
        }
    }

    fun loadScene(scene: SavedScene) {
        _uiState.update { current ->
            current.copy(
                channels = scene.channels,
                master = scene.master,
            )
        }
        syncEngine()
    }

    fun deleteScene(sceneId: String) {
        val updated = _uiState.value.savedScenes.filterNot { it.id == sceneId }
        _uiState.update { it.copy(savedScenes = updated) }
        viewModelScope.launch {
            scenePrefs.saveScenes(updated)
        }
    }

    // --- External Music (YouTube / Spotify) & Local File Player Actions ---

    fun openYouTube() {
        val ok = externalMediaController.openYouTube()
        setMediaMessage(if (ok) "Membuka YouTube — audio NadaDesk tetap dapat dicampur." else "Tidak dapat membuka YouTube.")
    }

    fun openYouTubeMusic() {
        val ok = externalMediaController.openYouTubeMusic()
        setMediaMessage(if (ok) "Membuka YouTube Music." else "Tidak dapat membuka YouTube Music.")
    }

    fun openOtherMusicApp() {
        val ok = externalMediaController.openSystemMusicApp()
        setMediaMessage(if (ok) "Membuka aplikasi musik perangkat." else "Tidak ada aplikasi musik bawaan yang ditemukan.")
    }

    fun sendMediaPrevious() {
        externalMediaController.sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
    }

    fun sendMediaPlayPause() {
        externalMediaController.sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
    }

    fun sendMediaNext() {
        externalMediaController.sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
    }

    fun setExternalMediaVolume(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        externalMediaController.setMediaVolumeFraction(clamped)
        _uiState.update { it.copy(externalMedia = it.externalMedia.copy(mediaVolume = clamped)) }
    }

    fun toggleGlobalEq() {
        val currentMedia = _uiState.value.externalMedia
        val nextEnabled = !currentMedia.globalEqEnabled
        val (supported, msg) = externalMediaController.setGlobalEqEnabled(nextEnabled, currentMedia.globalEq)
        _uiState.update {
            it.copy(
                externalMedia = it.externalMedia.copy(
                    globalEqEnabled = if (nextEnabled && supported) true else false,
                    globalEqSupported = supported,
                    globalEqStatus = msg,
                )
            )
        }
    }

    fun setGlobalEqLow(db: Float) = updateGlobalEq { it.copy(lowDb = db.coerceIn(ChannelEqState.MIN_DB, ChannelEqState.MAX_DB)) }
    fun setGlobalEqMid(db: Float) = updateGlobalEq { it.copy(midDb = db.coerceIn(ChannelEqState.MIN_DB, ChannelEqState.MAX_DB)) }
    fun setGlobalEqHigh(db: Float) = updateGlobalEq { it.copy(highDb = db.coerceIn(ChannelEqState.MIN_DB, ChannelEqState.MAX_DB)) }

    private inline fun updateGlobalEq(crossinline transform: (ChannelEqState) -> ChannelEqState) {
        val nextEq = transform(_uiState.value.externalMedia.globalEq)
        externalMediaController.updateGlobalEq(nextEq)
        _uiState.update { it.copy(externalMedia = it.externalMedia.copy(globalEq = nextEq)) }
    }

    fun loadLocalAudioUri(uri: Uri) {
        val eq = _uiState.value.externalMedia.localEq
        externalMediaController.loadLocalTrack(
            uri = uri,
            initialEq = eq,
            onPrepared = { title, durationMs, eqSupported ->
                _uiState.update {
                    it.copy(
                        externalMedia = it.externalMedia.copy(
                            localTrackUri = uri.toString(),
                            localTrackName = title,
                            localDurationMs = durationMs,
                            localPositionMs = 0,
                            localTrackPlaying = true,
                            localEqSupported = eqSupported,
                            lastActionMessage = if (eqSupported) {
                                "Memutar \"$title\" dengan EQ 3-band aktif."
                            } else {
                                "Memutar \"$title\" (EQ perangkat tidak tersedia)."
                            },
                        )
                    )
                }
            },
            onCompleted = {
                _uiState.update {
                    it.copy(externalMedia = it.externalMedia.copy(localTrackPlaying = false, localPositionMs = 0))
                }
            },
            onError = { msg -> setMediaMessage(msg) },
        )
    }

    fun toggleLocalTrackPlayPause() {
        val playing = externalMediaController.toggleLocalPlayPause()
        _uiState.update { it.copy(externalMedia = it.externalMedia.copy(localTrackPlaying = playing)) }
    }

    fun seekLocalTrack(positionMs: Int) {
        externalMediaController.seekLocalTo(positionMs)
        _uiState.update { it.copy(externalMedia = it.externalMedia.copy(localPositionMs = positionMs)) }
    }

    fun setLocalEqLow(db: Float) = updateLocalEq { it.copy(lowDb = db.coerceIn(ChannelEqState.MIN_DB, ChannelEqState.MAX_DB)) }
    fun setLocalEqMid(db: Float) = updateLocalEq { it.copy(midDb = db.coerceIn(ChannelEqState.MIN_DB, ChannelEqState.MAX_DB)) }
    fun setLocalEqHigh(db: Float) = updateLocalEq { it.copy(highDb = db.coerceIn(ChannelEqState.MIN_DB, ChannelEqState.MAX_DB)) }
    fun toggleLocalEqBypass() = updateLocalEq { it.copy(bypassed = !it.bypassed) }

    private inline fun updateLocalEq(crossinline transform: (ChannelEqState) -> ChannelEqState) {
        val nextEq = transform(_uiState.value.externalMedia.localEq)
        externalMediaController.updateLocalEq(nextEq)
        _uiState.update { it.copy(externalMedia = it.externalMedia.copy(localEq = nextEq)) }
    }

    private fun setMediaMessage(msg: String) {
        _uiState.update { it.copy(externalMedia = it.externalMedia.copy(lastActionMessage = msg)) }
    }

    override fun onCleared() {
        super.onCleared()
        engine.release()
        externalMediaController.release()
    }
}

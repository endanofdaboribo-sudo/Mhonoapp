package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.ConsoleTab
import com.example.ui.MixerViewModel
import com.example.ui.screens.MixerConsoleScreen
import com.example.ui.theme.NadaDeskTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NadaDeskTheme {
                val context = LocalContext.current
                val viewModel: MixerViewModel = viewModel()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val meters by viewModel.meterLevels.collectAsStateWithLifecycle()

                // Check initial RECORD_AUDIO permission status for Channel 6 (Live Mic)
                LaunchedEffect(Unit) {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO,
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        viewModel.onMicPermissionResult(true)
                        viewModel.dismissMicMessage()
                    }
                }

                val micPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission(),
                ) { granted ->
                    viewModel.onMicPermissionResult(granted)
                }

                val audioPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument(),
                ) { uri ->
                    if (uri != null) {
                        viewModel.loadLocalAudioUri(uri)
                    }
                }

                // Back press from secondary tabs returns to main Mixer console
                BackHandler(enabled = uiState.activeTab != ConsoleTab.MIXER) {
                    viewModel.selectTab(ConsoleTab.MIXER)
                }

                MixerConsoleScreen(
                    uiState = uiState,
                    meters = meters,
                    onTogglePlayback = viewModel::togglePlayback,
                    onSelectTab = viewModel::selectTab,
                    onSelectChannel = viewModel::selectChannel,
                    onGainChange = viewModel::setChannelGain,
                    onEqLowChange = viewModel::setChannelEqLow,
                    onEqMidChange = viewModel::setChannelEqMid,
                    onEqHighChange = viewModel::setChannelEqHigh,
                    onToggleEqBypass = viewModel::toggleChannelEqBypass,
                    onResetEq = viewModel::resetChannelEq,
                    onApplyPreset = viewModel::applyEqPreset,
                    onPanChange = viewModel::setChannelPan,
                    onAuxChange = viewModel::setChannelAuxSend,
                    onToggleMute = { chId ->
                        // Prompt runtime RECORD_AUDIO permission when unmuting CH 6 (MIC)
                        if (chId == 5) {
                            val ch6 = uiState.channels.getOrNull(5)
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (ch6 != null && ch6.muted && !granted) {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                return@MixerConsoleScreen
                            }
                        }
                        viewModel.toggleChannelMute(chId)
                    },
                    onToggleSolo = viewModel::toggleChannelSolo,
                    onFaderChange = viewModel::setChannelFader,
                    onClearSolo = viewModel::clearAllSolo,
                    onMasterFaderChange = viewModel::setMasterFader,
                    onToggleSaturation = viewModel::toggleMasterSaturation,
                    onSaturationDriveChange = viewModel::setMasterSaturationDrive,
                    onReverbReturnChange = viewModel::setMasterReverbReturn,
                    onBpmChange = viewModel::setBpm,
                    onToneTypeChange = viewModel::setToneWaveType,
                    onSaveScene = viewModel::saveCurrentScene,
                    onLoadScene = viewModel::loadScene,
                    onDeleteScene = viewModel::deleteScene,
                    onResetConsole = viewModel::resetConsoleToDefaults,
                    onDismissMicMessage = viewModel::dismissMicMessage,
                    onOpenYouTube = viewModel::openYouTube,
                    onOpenYouTubeMusic = viewModel::openYouTubeMusic,
                    onOpenOtherMusic = viewModel::openOtherMusicApp,
                    onPrevMedia = viewModel::sendMediaPrevious,
                    onPlayPauseMedia = viewModel::sendMediaPlayPause,
                    onNextMedia = viewModel::sendMediaNext,
                    onMediaVolumeChange = viewModel::setExternalMediaVolume,
                    onToggleGlobalEq = viewModel::toggleGlobalEq,
                    onGlobalEqLowChange = viewModel::setGlobalEqLow,
                    onGlobalEqMidChange = viewModel::setGlobalEqMid,
                    onGlobalEqHighChange = viewModel::setGlobalEqHigh,
                    onPickLocalAudio = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                    onToggleLocalPlayPause = viewModel::toggleLocalTrackPlayPause,
                    onSeekLocal = viewModel::seekLocalTrack,
                    onLocalEqLowChange = viewModel::setLocalEqLow,
                    onLocalEqMidChange = viewModel::setLocalEqMid,
                    onLocalEqHighChange = viewModel::setLocalEqHigh,
                    onToggleLocalEqBypass = viewModel::toggleLocalEqBypass,
                )
            }
        }
    }
}

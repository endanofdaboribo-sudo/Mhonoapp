package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.ConsoleTab
import com.example.audio.EqPreset
import com.example.audio.MeterLevels
import com.example.audio.MixerUiState
import com.example.audio.SavedScene
import com.example.audio.ToneWaveType
import com.example.ui.components.AnalogVuMeter
import com.example.ui.components.ChannelStrip
import com.example.ui.components.EqCurveCanvas
import com.example.ui.theme.BarlowCondensed
import com.example.ui.theme.ConsoleBgDeep
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.ConsoleChassis
import com.example.ui.theme.ConsoleHairline
import com.example.ui.theme.ConsolePanelInset
import com.example.ui.theme.ConsoleStripSurface
import com.example.ui.theme.ConsoleWalnutDark
import com.example.ui.theme.ConsoleWalnutLight
import com.example.ui.theme.EqHighCyan
import com.example.ui.theme.EqLowCoral
import com.example.ui.theme.EqMidAmber
import com.example.ui.theme.InterFont
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LedSignalGreen
import com.example.ui.theme.SilkscreenMuted
import com.example.ui.theme.SilkscreenPrimary
import com.example.ui.theme.SilkscreenSecondary
import com.example.ui.theme.SoloActiveBg

@Composable
fun MixerConsoleScreen(
    uiState: MixerUiState,
    meters: MeterLevels,
    onTogglePlayback: () -> Unit,
    onSelectTab: (ConsoleTab) -> Unit,
    onSelectChannel: (Int, Boolean) -> Unit,
    onGainChange: (Int, Float) -> Unit,
    onEqLowChange: (Int, Float) -> Unit,
    onEqMidChange: (Int, Float) -> Unit,
    onEqHighChange: (Int, Float) -> Unit,
    onToggleEqBypass: (Int) -> Unit,
    onResetEq: (Int) -> Unit,
    onApplyPreset: (Int, EqPreset) -> Unit,
    onPanChange: (Int, Float) -> Unit,
    onAuxChange: (Int, Float) -> Unit,
    onToggleMute: (Int) -> Unit,
    onToggleSolo: (Int) -> Unit,
    onFaderChange: (Int, Float) -> Unit,
    onClearSolo: () -> Unit,
    onMasterFaderChange: (Float) -> Unit,
    onToggleSaturation: () -> Unit,
    onSaturationDriveChange: (Float) -> Unit,
    onReverbReturnChange: (Float) -> Unit,
    onBpmChange: (Int) -> Unit,
    onToneTypeChange: (ToneWaveType) -> Unit,
    onSaveScene: (String) -> Unit,
    onLoadScene: (SavedScene) -> Unit,
    onDeleteScene: (String) -> Unit,
    onResetConsole: () -> Unit,
    onDismissMicMessage: () -> Unit,
    onOpenYouTube: () -> Unit,
    onOpenYouTubeMusic: () -> Unit,
    onOpenOtherMusic: () -> Unit,
    onPrevMedia: () -> Unit,
    onPlayPauseMedia: () -> Unit,
    onNextMedia: () -> Unit,
    onMediaVolumeChange: (Float) -> Unit,
    onToggleGlobalEq: () -> Unit,
    onGlobalEqLowChange: (Float) -> Unit,
    onGlobalEqMidChange: (Float) -> Unit,
    onGlobalEqHighChange: (Float) -> Unit,
    onPickLocalAudio: () -> Unit,
    onToggleLocalPlayPause: () -> Unit,
    onSeekLocal: (Int) -> Unit,
    onLocalEqLowChange: (Float) -> Unit,
    onLocalEqMidChange: (Float) -> Unit,
    onLocalEqHighChange: (Float) -> Unit,
    onToggleLocalEqBypass: () -> Unit,
) {
    val anySolo = uiState.channels.any { it.solo }

    Scaffold(
        containerColor = ConsoleBgDeep,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            ConsoleTopBar(
                isPlaying = uiState.isPlaying,
                bpm = uiState.master.bpm,
                anySolo = anySolo,
                onTogglePlayback = onTogglePlayback,
                onClearSolo = onClearSolo,
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = ConsoleChassis,
                contentColor = SilkscreenPrimary,
                tonalElevation = 0.dp,
            ) {
                ConsoleTab.entries.forEach { tab ->
                    val selected = uiState.activeTab == tab
                    val icon = when (tab) {
                        ConsoleTab.MIXER -> Icons.Rounded.Tune
                        ConsoleTab.EQ_FOCUS -> Icons.Rounded.GraphicEq
                        ConsoleTab.MEDIA -> Icons.Rounded.LibraryMusic
                        ConsoleTab.MASTER -> Icons.Rounded.Speed
                    }
                    NavigationBarItem(
                        selected = selected,
                        onClick = { onSelectTab(tab) },
                        icon = { Icon(icon, contentDescription = tab.label) },
                        label = {
                            Text(
                                text = tab.label,
                                fontFamily = BarlowCondensed,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                letterSpacing = 0.8.sp,
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = ConsoleBgDeep,
                            selectedTextColor = EqMidAmber,
                            indicatorColor = EqMidAmber,
                            unselectedIconColor = SilkscreenSecondary,
                            unselectedTextColor = SilkscreenSecondary,
                        ),
                        modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                    )
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Optional dismissible mic status banner
            val micMsg = uiState.micStatusMessage
            if (micMsg != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(EqMidAmber.copy(alpha = 0.14f))
                        .border(0.5.dp, EqMidAmber.copy(alpha = 0.4f))
                        .padding(start = 12.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = micMsg,
                        fontFamily = InterFont,
                        fontSize = 12.sp,
                        color = SilkscreenPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismissMicMessage) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Tutup pesan",
                            tint = SilkscreenSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWide = maxWidth >= 700.dp

                when (uiState.activeTab) {
                    ConsoleTab.MIXER -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Compact VU Meter Bridge Header
                            VuMeterBridgeMini(
                                meters = meters,
                                isPlaying = uiState.isPlaying,
                                onOpenMaster = { onSelectTab(ConsoleTab.MASTER) },
                            )

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                            ) {
                                // Decorative vintage walnut cheek trim on left edge
                                Box(
                                    modifier = Modifier
                                        .width(6.dp)
                                        .fillMaxHeight()
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(ConsoleWalnutDark, ConsoleWalnutLight, ConsoleWalnutDark)
                                            )
                                        )
                                )

                                // Horizontally scrollable analog channel strips
                                LazyRow(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                ) {
                                    items(uiState.channels, key = { it.id }) { ch ->
                                        ChannelStrip(
                                            channel = ch,
                                            peakLevel = meters.channelPeaks.getOrNull(ch.id) ?: 0f,
                                            isSelected = ch.id == uiState.selectedChannelId,
                                            anySoloActive = anySolo,
                                            micPermissionGranted = uiState.micPermissionGranted,
                                            onSelectForEq = { onSelectChannel(ch.id, true) },
                                            onGainChange = { onGainChange(ch.id, it) },
                                            onEqLowChange = { onEqLowChange(ch.id, it) },
                                            onEqMidChange = { onEqMidChange(ch.id, it) },
                                            onEqHighChange = { onEqHighChange(ch.id, it) },
                                            onToggleEqBypass = { onToggleEqBypass(ch.id) },
                                            onPanChange = { onPanChange(ch.id, it) },
                                            onAuxChange = { onAuxChange(ch.id, it) },
                                            onToggleMute = { onToggleMute(ch.id) },
                                            onToggleSolo = { onToggleSolo(ch.id) },
                                            onFaderChange = { onFaderChange(ch.id, it) },
                                        )
                                    }
                                }

                                // On tablets/wide screens, show docked live EQ curve inspector side-panel!
                                if (isWide) {
                                    val selectedCh = uiState.channels.find { it.id == uiState.selectedChannelId }
                                        ?: uiState.channels.first()
                                    Column(
                                        modifier = Modifier
                                            .width(280.dp)
                                            .fillMaxHeight()
                                            .background(ConsoleChassis)
                                            .border(1.dp, ConsoleBorder)
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Text(
                                            text = "KURVA EQ · CH ${selectedCh.number} ${selectedCh.name}",
                                            fontFamily = BarlowCondensed,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            letterSpacing = 1.sp,
                                            color = SilkscreenPrimary,
                                        )
                                        EqCurveCanvas(
                                            eq = selectedCh.eq,
                                            height = 190.dp,
                                            onLowChange = { onEqLowChange(selectedCh.id, it) },
                                            onMidChange = { onEqMidChange(selectedCh.id, it) },
                                            onHighChange = { onEqHighChange(selectedCh.id, it) },
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text("LOW: ${String.format("%+.1f", selectedCh.eq.lowDb)} dB", fontFamily = JetBrainsMono, fontSize = 10.sp, color = EqLowCoral)
                                            Text("MID: ${String.format("%+.1f", selectedCh.eq.midDb)} dB", fontFamily = JetBrainsMono, fontSize = 10.sp, color = EqMidAmber)
                                            Text("HIGH: ${String.format("%+.1f", selectedCh.eq.highDb)} dB", fontFamily = JetBrainsMono, fontSize = 10.sp, color = EqHighCyan)
                                        }
                                    }
                                }

                                // Decorative vintage walnut cheek trim on right edge
                                Box(
                                    modifier = Modifier
                                        .width(6.dp)
                                        .fillMaxHeight()
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(ConsoleWalnutDark, ConsoleWalnutLight, ConsoleWalnutDark)
                                            )
                                        )
                                )
                            }
                        }
                    }

                    ConsoleTab.EQ_FOCUS -> {
                        EqFocusScreen(
                            channels = uiState.channels,
                            selectedChannelId = uiState.selectedChannelId,
                            channelPeaks = meters.channelPeaks,
                            onSelectChannel = { onSelectChannel(it, false) },
                            onLowChange = onEqLowChange,
                            onMidChange = onEqMidChange,
                            onHighChange = onEqHighChange,
                            onToggleBypass = onToggleEqBypass,
                            onResetEq = onResetEq,
                            onApplyPreset = onApplyPreset,
                        )
                    }

                    ConsoleTab.MEDIA -> {
                        MediaDeckScreen(
                            media = uiState.externalMedia,
                            onOpenYouTube = onOpenYouTube,
                            onOpenYouTubeMusic = onOpenYouTubeMusic,
                            onOpenOtherMusic = onOpenOtherMusic,
                            onPrevMedia = onPrevMedia,
                            onPlayPauseMedia = onPlayPauseMedia,
                            onNextMedia = onNextMedia,
                            onMediaVolumeChange = onMediaVolumeChange,
                            onToggleGlobalEq = onToggleGlobalEq,
                            onGlobalEqLowChange = onGlobalEqLowChange,
                            onGlobalEqMidChange = onGlobalEqMidChange,
                            onGlobalEqHighChange = onGlobalEqHighChange,
                            onPickLocalAudio = onPickLocalAudio,
                            onToggleLocalPlayPause = onToggleLocalPlayPause,
                            onSeekLocal = onSeekLocal,
                            onLocalEqLowChange = onLocalEqLowChange,
                            onLocalEqMidChange = onLocalEqMidChange,
                            onLocalEqHighChange = onLocalEqHighChange,
                            onToggleLocalEqBypass = onToggleLocalEqBypass,
                        )
                    }

                    ConsoleTab.MASTER -> {
                        MasterBusScreen(
                            master = uiState.master,
                            meters = meters,
                            savedScenes = uiState.savedScenes,
                            onMasterFaderChange = onMasterFaderChange,
                            onToggleSaturation = onToggleSaturation,
                            onSaturationDriveChange = onSaturationDriveChange,
                            onReverbReturnChange = onReverbReturnChange,
                            onBpmChange = onBpmChange,
                            onToneTypeChange = onToneTypeChange,
                            onSaveScene = onSaveScene,
                            onLoadScene = onLoadScene,
                            onDeleteScene = onDeleteScene,
                            onResetConsole = onResetConsole,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsoleTopBar(
    isPlaying: Boolean,
    bpm: Int,
    anySolo: Boolean,
    onTogglePlayback: () -> Unit,
    onClearSolo: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .background(ConsoleChassis)
            .border(0.5.dp, ConsoleHairline)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Brand Badge
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (isPlaying) LedSignalGreen else SilkscreenMuted)
                )
                Text(
                    text = "NADADESK",
                    fontFamily = BarlowCondensed,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    letterSpacing = 1.8.sp,
                    color = SilkscreenPrimary,
                )
                Text(
                    text = "ANALOG 6CH",
                    fontFamily = JetBrainsMono,
                    fontSize = 9.sp,
                    color = EqMidAmber,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(EqMidAmber.copy(alpha = 0.14f))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                )
            }
            Text(
                text = if (isPlaying) "MESIN AUDIO AKTIF  ·  $bpm BPM" else "SIAGA  ·  KETUK PUTAR UNTUK AUDIO",
                fontFamily = JetBrainsMono,
                fontSize = 9.sp,
                color = SilkscreenMuted,
            )
        }

        if (anySolo) {
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(SoloActiveBg.copy(alpha = 0.25f))
                    .border(1.dp, EqMidAmber, RoundedCornerShape(6.dp))
                    .clickable { onClearSolo() }
                    .padding(horizontal = 10.dp)
                    .testTag("clear_solo_button"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "HAPUS SOLO",
                    fontFamily = BarlowCondensed,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = EqMidAmber,
                )
            }
        }

        // Real-time audio engine Play / Pause button
        Row(
            modifier = Modifier
                .height(48.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (isPlaying) LedSignalGreen else EqMidAmber)
                .clickable {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onTogglePlayback()
                }
                .padding(horizontal = 14.dp)
                .testTag("transport_play_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Hentikan audio" else "Putar audio",
                tint = ConsoleBgDeep,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = if (isPlaying) "STOP" else "PUTAR",
                fontFamily = BarlowCondensed,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                letterSpacing = 1.sp,
                color = ConsoleBgDeep,
            )
        }
    }
}

@Composable
private fun VuMeterBridgeMini(
    meters: MeterLevels,
    isPlaying: Boolean,
    onOpenMaster: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ConsolePanelInset)
            .border(0.5.dp, ConsoleBorder)
            .clickable { onOpenMaster() }
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("mini_vu_bridge"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnalogVuMeter(
            levelRms = if (isPlaying) meters.masterLeftRms else 0f,
            channelLabel = "L",
            clipping = meters.clippingLeft,
            height = 66.dp,
            modifier = Modifier.weight(1f),
        )
        AnalogVuMeter(
            levelRms = if (isPlaying) meters.masterRightRms else 0f,
            channelLabel = "R",
            clipping = meters.clippingRight,
            height = 66.dp,
            modifier = Modifier.weight(1f),
        )
    }
}

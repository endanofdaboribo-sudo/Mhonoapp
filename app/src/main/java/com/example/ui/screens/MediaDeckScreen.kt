package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.ChannelEqState
import com.example.audio.ExternalMediaState
import com.example.audio.formatDb
import com.example.ui.components.EqCurveCanvas
import com.example.ui.components.RotaryKnob
import com.example.ui.theme.BarlowCondensed
import com.example.ui.theme.ConsoleBgDeep
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.ConsoleHairline
import com.example.ui.theme.ConsolePanelInset
import com.example.ui.theme.ConsoleStripSurface
import com.example.ui.theme.EqHighCyan
import com.example.ui.theme.EqLowCoral
import com.example.ui.theme.EqMidAmber
import com.example.ui.theme.InterFont
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LedClipRed
import com.example.ui.theme.LedSignalGreen
import com.example.ui.theme.SilkscreenMuted
import com.example.ui.theme.SilkscreenPrimary
import com.example.ui.theme.SilkscreenSecondary

/**
 * External Music & YouTube Coexistence Deck:
 * - Runs non-exclusively alongside YouTube, YouTube Music, Spotify, etc.
 * - Real hardware media transport keys (Prev / Play-Pause / Next)
 * - Real STREAM_MUSIC volume balance slider
 * - Optional Global System Output 3-Band EQ (session 0) when supported by the device
 * - Built-in zero-permission Local Audio File Player with real-time 3-Band EQ
 */
@Composable
fun MediaDeckScreen(
    media: ExternalMediaState,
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
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Status Banner: Non-exclusive coexistence with YouTube & music apps
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(LedSignalGreen.copy(alpha = 0.12f))
                .border(1.dp, LedSignalGreen.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (media.externalAudioActive) LedSignalGreen else EqMidAmber)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (media.externalAudioActive) {
                        "MUSIK EKSTERNAL SEDANG BERPUTAR"
                    } else {
                        "MODE CAMPUR YOUTUBE AKTIF"
                    },
                    fontFamily = BarlowCondensed,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    letterSpacing = 1.sp,
                    color = SilkscreenPrimary,
                )
                Text(
                    text = "NadaDesk tidak menghentikan audio YouTube/Spotify. Keduanya dapat diputar bersamaan.",
                    fontFamily = InterFont,
                    fontSize = 12.sp,
                    color = SilkscreenSecondary,
                )
            }
        }

        // YouTube & External Music Apps Control Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ConsoleStripSurface)
                .border(1.dp, ConsoleBorder, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "KONTROL YOUTUBE & APLIKASI MUSIK",
                fontFamily = BarlowCondensed,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                letterSpacing = 1.sp,
                color = SilkscreenPrimary,
            )

            // Quick-launch app buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AppLaunchButton(
                    label = "YouTube",
                    accentColor = LedClipRed,
                    onClick = onOpenYouTube,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("launch_youtube_button"),
                )
                AppLaunchButton(
                    label = "YT Music",
                    accentColor = EqLowCoral,
                    onClick = onOpenYouTubeMusic,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("launch_ytmusic_button"),
                )
                AppLaunchButton(
                    label = "Lainnya",
                    accentColor = EqHighCyan,
                    onClick = onOpenOtherMusic,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("launch_music_app_button"),
                )
            }

            // Hardware media transport deck (Prev / Play-Pause / Next)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ConsolePanelInset)
                    .border(1.dp, ConsoleHairline, RoundedCornerShape(10.dp))
                    .padding(vertical = 8.dp, horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPrevMedia()
                    },
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("media_prev_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Trek sebelumnya",
                        tint = SilkscreenPrimary,
                        modifier = Modifier.size(30.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(EqMidAmber)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPlayPauseMedia()
                        }
                        .testTag("media_play_pause_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (media.externalAudioActive) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Putar atau jeda musik eksternal",
                        tint = ConsoleBgDeep,
                        modifier = Modifier.size(32.dp),
                    )
                }

                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNextMedia()
                    },
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("media_next_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Trek berikutnya",
                        tint = SilkscreenPrimary,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }

            // Device Media Volume Balance Slider (STREAM_MUSIC)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = EqHighCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "VOLUME MEDIA PERANGKAT",
                            fontFamily = BarlowCondensed,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            letterSpacing = 1.sp,
                            color = SilkscreenSecondary,
                        )
                    }
                    Text(
                        text = "${(media.mediaVolume * 100).toInt()}%",
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = EqHighCyan,
                    )
                }
                Slider(
                    value = media.mediaVolume,
                    onValueChange = onMediaVolumeChange,
                    colors = SliderDefaults.colors(
                        thumbColor = EqHighCyan,
                        activeTrackColor = EqHighCyan,
                        inactiveTrackColor = ConsoleBgDeep,
                    ),
                    modifier = Modifier.testTag("external_media_volume_slider"),
                )
            }

            // Optional Global 3-Band EQ for YouTube/Spotify Output
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ConsolePanelInset)
                    .border(1.dp, ConsoleBorder, RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "EQ 3-BAND OUTPUT GLOBAL (BETA)",
                            fontFamily = BarlowCondensed,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            letterSpacing = 0.8.sp,
                            color = SilkscreenPrimary,
                        )
                        Text(
                            text = media.globalEqStatus
                                ?: "Terapkan EQ pada audio YouTube/Spotify jika didukung OS",
                            fontFamily = InterFont,
                            fontSize = 11.sp,
                            color = if (media.globalEqSupported) SilkscreenMuted else EqMidAmber,
                        )
                    }
                    Switch(
                        checked = media.globalEqEnabled,
                        onCheckedChange = { onToggleGlobalEq() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ConsoleBgDeep,
                            checkedTrackColor = LedSignalGreen,
                        ),
                        modifier = Modifier.testTag("global_eq_switch"),
                    )
                }

                if (media.globalEqEnabled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        RotaryKnob(
                            value = media.globalEq.lowDb,
                            valueRange = ChannelEqState.MIN_DB..ChannelEqState.MAX_DB,
                            onValueChange = onGlobalEqLowChange,
                            label = "LOW 100Hz",
                            valueText = "${formatDb(media.globalEq.lowDb)} dB",
                            accentColor = EqLowCoral,
                            knobSize = 54.dp,
                            defaultValue = 0f,
                            testTag = "global_eq_low",
                        )
                        RotaryKnob(
                            value = media.globalEq.midDb,
                            valueRange = ChannelEqState.MIN_DB..ChannelEqState.MAX_DB,
                            onValueChange = onGlobalEqMidChange,
                            label = "MID 1.2k",
                            valueText = "${formatDb(media.globalEq.midDb)} dB",
                            accentColor = EqMidAmber,
                            knobSize = 54.dp,
                            defaultValue = 0f,
                            testTag = "global_eq_mid",
                        )
                        RotaryKnob(
                            value = media.globalEq.highDb,
                            valueRange = ChannelEqState.MIN_DB..ChannelEqState.MAX_DB,
                            onValueChange = onGlobalEqHighChange,
                            label = "HIGH 10k",
                            valueText = "${formatDb(media.globalEq.highDb)} dB",
                            accentColor = EqHighCyan,
                            knobSize = 54.dp,
                            defaultValue = 0f,
                            testTag = "global_eq_high",
                        )
                    }
                }
            }
        }

        // Built-in Local Audio File Player with Real-Time 3-Band EQ
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ConsoleStripSurface)
                .border(1.dp, ConsoleBorder, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LibraryMusic,
                        contentDescription = null,
                        tint = EqMidAmber,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "PEMUTAR FILE AUDIO LOKAL + EQ",
                        fontFamily = BarlowCondensed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        letterSpacing = 1.sp,
                        color = SilkscreenPrimary,
                    )
                }
                Button(
                    onClick = onPickLocalAudio,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EqMidAmber,
                        contentColor = ConsoleBgDeep,
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("pick_local_audio_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AudioFile,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Pilih Lagu",
                        fontFamily = BarlowCondensed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                    )
                }
            }

            if (media.localTrackName == null) {
                Text(
                    text = "Pilih file MP3, WAV, M4A, atau OGG dari perangkat tanpa izin penyimpanan penuh untuk memutar langsung dengan Equalizer 3-band.",
                    fontFamily = InterFont,
                    fontSize = 12.sp,
                    color = SilkscreenMuted,
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(ConsolePanelInset)
                        .border(1.dp, ConsoleHairline, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (media.localTrackPlaying) LedSignalGreen else EqMidAmber)
                            .clickable { onToggleLocalPlayPause() }
                            .testTag("local_track_play_pause"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (media.localTrackPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (media.localTrackPlaying) "Jeda lagu lokal" else "Putar lagu lokal",
                            tint = ConsoleBgDeep,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = media.localTrackName,
                            fontFamily = BarlowCondensed,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = SilkscreenPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${formatTimeMs(media.localPositionMs)} / ${formatTimeMs(media.localDurationMs)}",
                            fontFamily = JetBrainsMono,
                            fontSize = 11.sp,
                            color = SilkscreenSecondary,
                        )
                    }
                }

                if (media.localDurationMs > 0) {
                    Slider(
                        value = (media.localPositionMs.toFloat() / media.localDurationMs.toFloat()).coerceIn(0f, 1f),
                        onValueChange = { frac ->
                            onSeekLocal((frac * media.localDurationMs).toInt())
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = EqMidAmber,
                            activeTrackColor = EqMidAmber,
                            inactiveTrackColor = ConsoleBgDeep,
                        ),
                        modifier = Modifier.testTag("local_track_seek_slider"),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "EQ 3-BAND LAGU LOKAL",
                        fontFamily = BarlowCondensed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        letterSpacing = 1.sp,
                        color = SilkscreenSecondary,
                    )
                    OutlinedButton(
                        onClick = onToggleLocalEqBypass,
                        modifier = Modifier.testTag("local_eq_bypass_button"),
                    ) {
                        Text(
                            text = if (media.localEq.bypassed) "BYPASS" else "EQ AKTIF",
                            fontFamily = JetBrainsMono,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (media.localEq.bypassed) SilkscreenMuted else LedSignalGreen,
                        )
                    }
                }

                EqCurveCanvas(
                    eq = media.localEq,
                    height = 128.dp,
                    onLowChange = onLocalEqLowChange,
                    onMidChange = onLocalEqMidChange,
                    onHighChange = onLocalEqHighChange,
                    testTag = "local_eq_curve_canvas",
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    RotaryKnob(
                        value = media.localEq.lowDb,
                        valueRange = ChannelEqState.MIN_DB..ChannelEqState.MAX_DB,
                        onValueChange = onLocalEqLowChange,
                        label = "LOW",
                        valueText = "${formatDb(media.localEq.lowDb)} dB",
                        accentColor = EqLowCoral,
                        knobSize = 54.dp,
                        defaultValue = 0f,
                        dimmed = media.localEq.bypassed,
                        testTag = "local_eq_low",
                    )
                    RotaryKnob(
                        value = media.localEq.midDb,
                        valueRange = ChannelEqState.MIN_DB..ChannelEqState.MAX_DB,
                        onValueChange = onLocalEqMidChange,
                        label = "MID",
                        valueText = "${formatDb(media.localEq.midDb)} dB",
                        accentColor = EqMidAmber,
                        knobSize = 54.dp,
                        defaultValue = 0f,
                        dimmed = media.localEq.bypassed,
                        testTag = "local_eq_mid",
                    )
                    RotaryKnob(
                        value = media.localEq.highDb,
                        valueRange = ChannelEqState.MIN_DB..ChannelEqState.MAX_DB,
                        onValueChange = onLocalEqHighChange,
                        label = "HIGH",
                        valueText = "${formatDb(media.localEq.highDb)} dB",
                        accentColor = EqHighCyan,
                        knobSize = 54.dp,
                        defaultValue = 0f,
                        dimmed = media.localEq.bypassed,
                        testTag = "local_eq_high",
                    )
                }
            }
        }

        if (media.lastActionMessage != null) {
            Text(
                text = media.lastActionMessage,
                fontFamily = InterFont,
                fontSize = 12.sp,
                color = EqMidAmber,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun AppLaunchButton(
    label: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(accentColor.copy(alpha = 0.14f))
            .border(1.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            fontFamily = BarlowCondensed,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = SilkscreenPrimary,
            maxLines = 1,
        )
        Spacer(Modifier.width(2.dp))
        Icon(
            imageVector = Icons.Rounded.OpenInNew,
            contentDescription = null,
            tint = SilkscreenMuted,
            modifier = Modifier.size(12.dp),
        )
    }
}

private fun formatTimeMs(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val min = totalSec / 60
    val sec = totalSec % 60
    return String.format("%02d:%02d", min, sec)
}

package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.ChannelEqState
import com.example.audio.ChannelSourceType
import com.example.audio.ChannelState
import com.example.audio.formatDb
import com.example.audio.formatPan
import com.example.ui.theme.BarlowCondensed
import com.example.ui.theme.ChAccentBass
import com.example.ui.theme.ChAccentDrum
import com.example.ui.theme.ChAccentKeys
import com.example.ui.theme.ChAccentLead
import com.example.ui.theme.ChAccentMic
import com.example.ui.theme.ChAccentTone
import com.example.ui.theme.ConsoleBgDeep
import com.example.ui.theme.ConsoleBorder
import com.example.ui.theme.ConsoleHairline
import com.example.ui.theme.ConsolePanelInset
import com.example.ui.theme.ConsoleStripAlt
import com.example.ui.theme.ConsoleStripSurface
import com.example.ui.theme.EqHighCyan
import com.example.ui.theme.EqLowCoral
import com.example.ui.theme.EqMidAmber
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.KnobAuxViolet
import com.example.ui.theme.KnobGainRed
import com.example.ui.theme.KnobPanSilver
import com.example.ui.theme.LedSignalGreen
import com.example.ui.theme.MuteActiveBg
import com.example.ui.theme.MuteActiveBorder
import com.example.ui.theme.SilkscreenMuted
import com.example.ui.theme.SilkscreenPrimary
import com.example.ui.theme.SilkscreenSecondary
import com.example.ui.theme.SoloActiveBg
import com.example.ui.theme.SoloActiveBorder

fun channelAccentColor(source: ChannelSourceType): Color = when (source) {
    ChannelSourceType.DRUM -> ChAccentDrum
    ChannelSourceType.BASS -> ChAccentBass
    ChannelSourceType.KEYS -> ChAccentKeys
    ChannelSourceType.LEAD -> ChAccentLead
    ChannelSourceType.TONE -> ChAccentTone
    ChannelSourceType.MIC -> ChAccentMic
}

/**
 * Full-height authentic analog mixer channel strip (168.dp wide).
 * Fits cleanly with ZERO vertical scrolling so vertical drags on knobs/faders
 * never fight a scroll container.
 */
@Composable
fun ChannelStrip(
    channel: ChannelState,
    peakLevel: Float,
    isSelected: Boolean,
    anySoloActive: Boolean,
    micPermissionGranted: Boolean,
    onSelectForEq: () -> Unit,
    onGainChange: (Float) -> Unit,
    onEqLowChange: (Float) -> Unit,
    onEqMidChange: (Float) -> Unit,
    onEqHighChange: (Float) -> Unit,
    onToggleEqBypass: () -> Unit,
    onPanChange: (Float) -> Unit,
    onAuxChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onToggleSolo: () -> Unit,
    onFaderChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val accent = channelAccentColor(channel.source)
    val isAudible = !channel.muted && (!anySoloActive || channel.solo)
    val stripBg = if (channel.number % 2 == 0) ConsoleStripAlt else ConsoleStripSurface

    Column(
        modifier = modifier
            .width(168.dp)
            .fillMaxHeight()
            .background(stripBg)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) accent.copy(alpha = 0.7f) else ConsoleHairline,
            )
            .testTag("channel_strip_${channel.number}"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Top color stripe identifier
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .background(if (isAudible) accent else accent.copy(alpha = 0.25f))
        )

        // Channel Header (clickable to open 3-Band EQ curve view)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(ConsolePanelInset.copy(alpha = 0.55f))
                .clickable { onSelectForEq() }
                .padding(start = 8.dp, end = 2.dp)
                .testTag("channel_header_${channel.number}"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(accent.copy(alpha = 0.18f))
                    .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "${channel.number}",
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = accent,
                )
            }
            Spacer(Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = channel.name,
                    fontFamily = BarlowCondensed,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    letterSpacing = 1.sp,
                    color = if (isAudible) SilkscreenPrimary else SilkscreenMuted,
                    maxLines = 1,
                )
                Text(
                    text = channel.source.shortLabel,
                    fontFamily = JetBrainsMono,
                    fontSize = 9.sp,
                    color = SilkscreenMuted,
                    maxLines = 1,
                )
            }
            if (channel.source == ChannelSourceType.MIC) {
                Icon(
                    imageVector = if (micPermissionGranted && !channel.muted) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                    contentDescription = if (micPermissionGranted) "Mikrofon siap" else "Izin mikrofon diperlukan",
                    tint = if (micPermissionGranted && !channel.muted) LedSignalGreen else SilkscreenMuted,
                    modifier = Modifier.size(16.dp),
                )
            }
            IconButton(
                onClick = onSelectForEq,
                modifier = Modifier.testTag("channel_eq_open_${channel.number}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = "Buka kurva EQ channel ${channel.number}",
                    tint = if (channel.eq.bypassed) SilkscreenMuted else EqHighCyan,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        // Dedicated 3-Band Equalizer Module (LOW 100Hz / MID 1.2kHz / HIGH 10kHz)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 5.dp, vertical = 5.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(ConsolePanelInset)
                .border(
                    width = 1.dp,
                    color = if (channel.eq.bypassed) ConsoleHairline else ConsoleBorder,
                    shape = RoundedCornerShape(8.dp),
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleEqBypass()
                    }
                    .padding(horizontal = 8.dp)
                    .testTag("channel_eq_bypass_${channel.number}")
                    .semantics {
                        contentDescription = if (channel.eq.bypassed) {
                            "EQ channel ${channel.number} nonaktif, ketuk untuk mengaktifkan"
                        } else {
                            "EQ channel ${channel.number} aktif, ketuk untuk bypass"
                        }
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "EQ 3-BAND",
                    fontFamily = BarlowCondensed,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.1.sp,
                    color = if (channel.eq.bypassed) SilkscreenMuted else SilkscreenPrimary,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            if (channel.eq.bypassed) ConsoleStripSurface else LedSignalGreen.copy(alpha = 0.16f)
                        )
                        .border(
                            1.dp,
                            if (channel.eq.bypassed) ConsoleBorder else LedSignalGreen.copy(alpha = 0.7f),
                            RoundedCornerShape(4.dp),
                        )
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (channel.eq.bypassed) SilkscreenMuted else LedSignalGreen)
                    )
                    Text(
                        text = if (channel.eq.bypassed) "BYP" else "ON",
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        color = if (channel.eq.bypassed) SilkscreenMuted else LedSignalGreen,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 2.dp, end = 2.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RotaryKnob(
                    value = channel.eq.lowDb,
                    valueRange = ChannelEqState.MIN_DB..ChannelEqState.MAX_DB,
                    onValueChange = onEqLowChange,
                    label = "LOW",
                    valueText = formatDb(channel.eq.lowDb),
                    accentColor = EqLowCoral,
                    knobSize = 42.dp,
                    defaultValue = 0f,
                    bipolar = true,
                    dimmed = channel.eq.bypassed,
                    testTag = "ch${channel.number}_eq_low",
                )
                RotaryKnob(
                    value = channel.eq.midDb,
                    valueRange = ChannelEqState.MIN_DB..ChannelEqState.MAX_DB,
                    onValueChange = onEqMidChange,
                    label = "MID",
                    valueText = formatDb(channel.eq.midDb),
                    accentColor = EqMidAmber,
                    knobSize = 42.dp,
                    defaultValue = 0f,
                    bipolar = true,
                    dimmed = channel.eq.bypassed,
                    testTag = "ch${channel.number}_eq_mid",
                )
                RotaryKnob(
                    value = channel.eq.highDb,
                    valueRange = ChannelEqState.MIN_DB..ChannelEqState.MAX_DB,
                    onValueChange = onEqHighChange,
                    label = "HIGH",
                    valueText = formatDb(channel.eq.highDb),
                    accentColor = EqHighCyan,
                    knobSize = 42.dp,
                    defaultValue = 0f,
                    bipolar = true,
                    dimmed = channel.eq.bypassed,
                    testTag = "ch${channel.number}_eq_high",
                )
            }
        }

        // Preamp Gain, Stereo Pan, and Aux Reverb Send
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RotaryKnob(
                value = channel.gainDb,
                valueRange = ChannelState.MIN_GAIN_DB..ChannelState.MAX_GAIN_DB,
                onValueChange = onGainChange,
                label = "GAIN",
                valueText = formatDb(channel.gainDb),
                accentColor = KnobGainRed,
                knobSize = 40.dp,
                defaultValue = 0f,
                bipolar = true,
                testTag = "ch${channel.number}_gain",
            )
            RotaryKnob(
                value = channel.pan,
                valueRange = -1f..1f,
                onValueChange = onPanChange,
                label = "PAN",
                valueText = formatPan(channel.pan),
                accentColor = KnobPanSilver,
                knobSize = 40.dp,
                defaultValue = 0f,
                bipolar = true,
                testTag = "ch${channel.number}_pan",
            )
            RotaryKnob(
                value = channel.auxSend,
                valueRange = 0f..1f,
                onValueChange = onAuxChange,
                label = "AUX",
                valueText = "${(channel.auxSend * 100).toInt()}%",
                accentColor = KnobAuxViolet,
                knobSize = 40.dp,
                defaultValue = 0f,
                bipolar = false,
                testTag = "ch${channel.number}_aux",
            )
        }

        // Tactile Backlit MUTE & SOLO Buttons (>= 48.dp touch height)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BacklitConsoleButton(
                label = "MUTE",
                active = channel.muted,
                activeBg = MuteActiveBg,
                activeBorder = MuteActiveBorder,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleMute()
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("ch${channel.number}_mute"),
            )
            BacklitConsoleButton(
                label = "SOLO",
                active = channel.solo,
                activeBg = SoloActiveBg,
                activeBorder = SoloActiveBorder,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleSolo()
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("ch${channel.number}_solo"),
            )
        }

        // Fader & LED Peak Ladder Meter Well (expands to fill remaining height!)
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LedLevelMeter(
                level = if (isAudible) peakLevel else 0f,
                segments = 14,
                width = 12.dp,
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(vertical = 10.dp),
            )
            VerticalFader(
                value = channel.fader,
                onValueChange = onFaderChange,
                accentColor = accent,
                contentDescriptionText = "Fader volume channel ${channel.number} ${channel.name} ${formatDb(channel.faderDb)} dB",
                width = 76.dp,
                testTag = "ch${channel.number}_fader",
            )
        }

        // Channel Fader Digital dB Readout
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(ConsoleBgDeep)
                .border(0.5.dp, ConsoleHairline)
                .padding(vertical = 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "${formatDb(channel.faderDb)} dB",
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                color = if (isAudible) SilkscreenPrimary else SilkscreenMuted,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun BacklitConsoleButton(
    label: String,
    active: Boolean,
    activeBg: Color,
    activeBorder: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) activeBg else ConsolePanelInset)
            .border(
                width = 1.dp,
                color = if (active) activeBorder else ConsoleBorder,
                shape = RoundedCornerShape(6.dp),
            )
            .clickable { onClick() }
            .semantics {
                contentDescription = "$label ${if (active) "aktif" else "nonaktif"}"
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontFamily = BarlowCondensed,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            letterSpacing = 1.2.sp,
            color = if (active) Color.White else SilkscreenSecondary,
        )
    }
}

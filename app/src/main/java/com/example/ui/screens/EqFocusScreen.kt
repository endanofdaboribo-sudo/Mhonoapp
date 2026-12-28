package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.ChannelEqState
import com.example.audio.ChannelState
import com.example.audio.EqPreset
import com.example.audio.formatDb
import com.example.ui.components.EqCurveCanvas
import com.example.ui.components.LedLevelMeter
import com.example.ui.components.RotaryKnob
import com.example.ui.components.channelAccentColor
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
import com.example.ui.theme.LedSignalGreen
import com.example.ui.theme.SilkscreenMuted
import com.example.ui.theme.SilkscreenPrimary
import com.example.ui.theme.SilkscreenSecondary

/**
 * Dedicated precision 3-Band EQ Inspector screen showing:
 * - Horizontal channel selector strip
 * - Large interactive RBJ Biquad frequency response graph (drag LOW/MID/HIGH nodes directly!)
 * - Big tactile rotary knobs for LOW (100 Hz Shelf), MID (1.2 kHz Bell), and HIGH (10 kHz Shelf)
 * - EQ Bypass A/B toggle & Reset Flat button
 * - Quick Indonesian EQ presets
 */
@Composable
fun EqFocusScreen(
    channels: List<ChannelState>,
    selectedChannelId: Int,
    channelPeaks: FloatArray,
    onSelectChannel: (Int) -> Unit,
    onLowChange: (Int, Float) -> Unit,
    onMidChange: (Int, Float) -> Unit,
    onHighChange: (Int, Float) -> Unit,
    onToggleBypass: (Int) -> Unit,
    onResetEq: (Int) -> Unit,
    onApplyPreset: (Int, EqPreset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val channel = channels.find { it.id == selectedChannelId } ?: channels.first()
    val accent = channelAccentColor(channel.source)
    val peak = channelPeaks.getOrNull(channel.id) ?: 0f

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Channel selector pills
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
        ) {
            items(channels, key = { it.id }) { ch ->
                val chAccent = channelAccentColor(ch.source)
                val selected = ch.id == channel.id
                val eqModified = !ch.eq.isFlat() && !ch.eq.bypassed
                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) chAccent.copy(alpha = 0.22f) else ConsoleStripSurface)
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) chAccent else ConsoleBorder,
                            shape = RoundedCornerShape(8.dp),
                        )
                        .clickable { onSelectChannel(ch.id) }
                        .padding(horizontal = 12.dp)
                        .testTag("eq_select_ch_${ch.number}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "CH ${ch.number}",
                        fontFamily = JetBrainsMono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) chAccent else SilkscreenMuted,
                    )
                    Text(
                        text = ch.name,
                        fontFamily = BarlowCondensed,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = if (selected) SilkscreenPrimary else SilkscreenSecondary,
                    )
                    if (eqModified) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(EqMidAmber)
                        )
                    }
                }
            }
        }

        // Main EQ Response Graph Card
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "EQUALIZER 3-BAND  ·  CH ${channel.number} ${channel.name}",
                        fontFamily = BarlowCondensed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        letterSpacing = 1.sp,
                        color = accent,
                    )
                    Text(
                        text = "Geser titik kurva atau putar kenop di bawah",
                        fontFamily = InterFont,
                        fontSize = 12.sp,
                        color = SilkscreenSecondary,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (channel.eq.bypassed) ConsolePanelInset else LedSignalGreen.copy(alpha = 0.16f)
                        )
                        .border(
                            1.dp,
                            if (channel.eq.bypassed) ConsoleBorder else LedSignalGreen,
                            RoundedCornerShape(8.dp),
                        )
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleBypass(channel.id)
                        }
                        .padding(horizontal = 12.dp)
                        .testTag("eq_focus_bypass_toggle"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (channel.eq.bypassed) SilkscreenMuted else LedSignalGreen)
                    )
                    Text(
                        text = if (channel.eq.bypassed) "BYPASS" else "EQ AKTIF",
                        fontFamily = BarlowCondensed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        letterSpacing = 1.sp,
                        color = if (channel.eq.bypassed) SilkscreenSecondary else LedSignalGreen,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                EqCurveCanvas(
                    eq = channel.eq,
                    height = 196.dp,
                    interactive = true,
                    onLowChange = { onLowChange(channel.id, it) },
                    onMidChange = { onMidChange(channel.id, it) },
                    onHighChange = { onHighChange(channel.id, it) },
                    modifier = Modifier.weight(1f),
                    testTag = "eq_focus_curve_canvas",
                )
                LedLevelMeter(
                    level = if (channel.muted) 0f else peak,
                    segments = 16,
                    width = 12.dp,
                    modifier = Modifier.height(190.dp),
                )
            }
        }

        // Large Tactile 3-Band EQ Knobs Panel
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ConsolePanelInset)
                .border(1.dp, ConsoleBorder, RoundedCornerShape(12.dp))
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EqBandBigControl(
                title = "LOW",
                subtitle = "100 Hz Shelf",
                valueDb = channel.eq.lowDb,
                accentColor = EqLowCoral,
                bypassed = channel.eq.bypassed,
                onValueChange = { onLowChange(channel.id, it) },
                testTag = "eq_focus_low_knob",
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(104.dp)
                    .background(ConsoleHairline)
            )
            EqBandBigControl(
                title = "MID",
                subtitle = "1.2 kHz Bell",
                valueDb = channel.eq.midDb,
                accentColor = EqMidAmber,
                bypassed = channel.eq.bypassed,
                onValueChange = { onMidChange(channel.id, it) },
                testTag = "eq_focus_mid_knob",
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(104.dp)
                    .background(ConsoleHairline)
            )
            EqBandBigControl(
                title = "HIGH",
                subtitle = "10 kHz Shelf",
                valueDb = channel.eq.highDb,
                accentColor = EqHighCyan,
                bypassed = channel.eq.bypassed,
                onValueChange = { onHighChange(channel.id, it) },
                testTag = "eq_focus_high_knob",
            )
        }

        // Quick Presets + Flat Reset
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
                Text(
                    text = "PRESET EQ CEPAT",
                    fontFamily = BarlowCondensed,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    letterSpacing = 1.sp,
                    color = SilkscreenPrimary,
                )
                OutlinedButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onResetEq(channel.id)
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SilkscreenSecondary),
                    modifier = Modifier.testTag("eq_focus_reset_flat"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Reset Flat",
                        fontFamily = BarlowCondensed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    )
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(EqPreset.BUILT_IN, key = { it.id }) { preset ->
                    val matches = !channel.eq.bypassed &&
                        kotlin.math.abs(channel.eq.highDb - preset.highDb) < 0.2f &&
                        kotlin.math.abs(channel.eq.midDb - preset.midDb) < 0.2f &&
                        kotlin.math.abs(channel.eq.lowDb - preset.lowDb) < 0.2f
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (matches) EqMidAmber.copy(alpha = 0.2f) else ConsoleBgDeep)
                            .border(
                                width = 1.dp,
                                color = if (matches) EqMidAmber else ConsoleBorder,
                                shape = RoundedCornerShape(8.dp),
                            )
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onApplyPreset(channel.id, preset)
                            }
                            .padding(horizontal = 14.dp)
                            .testTag("eq_preset_${preset.id}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = preset.name,
                            fontFamily = BarlowCondensed,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            letterSpacing = 0.8.sp,
                            color = if (matches) EqMidAmber else SilkscreenPrimary,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun EqBandBigControl(
    title: String,
    subtitle: String,
    valueDb: Float,
    accentColor: Color,
    bypassed: Boolean,
    onValueChange: (Float) -> Unit,
    testTag: String,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = title,
            fontFamily = BarlowCondensed,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            letterSpacing = 1.2.sp,
            color = if (bypassed) SilkscreenMuted else accentColor,
        )
        RotaryKnob(
            value = valueDb,
            valueRange = ChannelEqState.MIN_DB..ChannelEqState.MAX_DB,
            onValueChange = onValueChange,
            label = "",
            valueText = "${formatDb(valueDb)} dB",
            accentColor = accentColor,
            knobSize = 74.dp,
            defaultValue = 0f,
            bipolar = true,
            dimmed = bypassed,
            testTag = testTag,
        )
        Text(
            text = subtitle,
            fontFamily = JetBrainsMono,
            fontSize = 10.sp,
            color = SilkscreenMuted,
        )
    }
}

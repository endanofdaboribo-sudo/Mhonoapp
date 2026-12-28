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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.MasterState
import com.example.audio.MeterLevels
import com.example.audio.SavedScene
import com.example.audio.ToneWaveType
import com.example.audio.formatDb
import com.example.ui.components.AnalogVuMeter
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
import com.example.ui.theme.KnobAuxViolet
import com.example.ui.theme.LedClipRed
import com.example.ui.theme.SilkscreenMuted
import com.example.ui.theme.SilkscreenPrimary
import com.example.ui.theme.SilkscreenSecondary

/**
 * Master Bus, Analog Tape Saturation, Spring Reverb, Test Tone Generator (CH 5),
 * dual backlit Analog VU Needle Meters, and local Scene Preset manager.
 */
@Composable
fun MasterBusScreen(
    master: MasterState,
    meters: MeterLevels,
    savedScenes: List<SavedScene>,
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
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var sceneNameInput by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Dual Vintage Backlit Analog VU Needle Meters
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ConsoleStripSurface)
                .border(1.dp, ConsoleBorder, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "METER VU OUTPUT MASTER (STEREO)",
                fontFamily = BarlowCondensed,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                letterSpacing = 1.2.sp,
                color = SilkscreenPrimary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AnalogVuMeter(
                    levelRms = meters.masterLeftRms,
                    channelLabel = "L",
                    clipping = meters.clippingLeft,
                    height = 114.dp,
                    modifier = Modifier.weight(1f),
                )
                AnalogVuMeter(
                    levelRms = meters.masterRightRms,
                    channelLabel = "R",
                    clipping = meters.clippingRight,
                    height = 114.dp,
                    modifier = Modifier.weight(1f),
                )
            }

            // Master Volume Fader Slider
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "VOLUME MASTER",
                        fontFamily = BarlowCondensed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        letterSpacing = 1.sp,
                        color = SilkscreenSecondary,
                    )
                    Text(
                        text = "${formatDb(master.faderDb)} dB",
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = EqMidAmber,
                    )
                }
                Slider(
                    value = master.fader,
                    onValueChange = onMasterFaderChange,
                    colors = SliderDefaults.colors(
                        thumbColor = EqMidAmber,
                        activeTrackColor = EqMidAmber,
                        inactiveTrackColor = ConsoleBgDeep,
                    ),
                    modifier = Modifier.testTag("master_volume_slider"),
                )
            }
        }

        // Analog Bus Processing (Tape Saturation + Reverb Return + BPM)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ConsolePanelInset)
                .border(1.dp, ConsoleBorder, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SATURASI PITA ANALOG",
                        fontFamily = BarlowCondensed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        letterSpacing = 1.sp,
                        color = SilkscreenPrimary,
                    )
                    Text(
                        text = "Kompresi lembut hangat (soft-clip tanh) di bus utama",
                        fontFamily = InterFont,
                        fontSize = 12.sp,
                        color = SilkscreenMuted,
                    )
                }
                Switch(
                    checked = master.saturationEnabled,
                    onCheckedChange = { onToggleSaturation() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ConsoleBgDeep,
                        checkedTrackColor = EqLowCoral,
                    ),
                    modifier = Modifier.testTag("master_saturation_switch"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RotaryKnob(
                    value = master.saturationDrive,
                    valueRange = 0f..1f,
                    onValueChange = onSaturationDriveChange,
                    label = "DRIVE PITA",
                    valueText = "${(master.saturationDrive * 100).toInt()}%",
                    accentColor = EqLowCoral,
                    knobSize = 60.dp,
                    defaultValue = 0.3f,
                    bipolar = false,
                    dimmed = !master.saturationEnabled,
                    testTag = "master_drive_knob",
                )
                RotaryKnob(
                    value = master.reverbReturn,
                    valueRange = 0f..1f,
                    onValueChange = onReverbReturnChange,
                    label = "REVERB RETURN",
                    valueText = "${(master.reverbReturn * 100).toInt()}%",
                    accentColor = KnobAuxViolet,
                    knobSize = 60.dp,
                    defaultValue = 0.4f,
                    bipolar = false,
                    testTag = "master_reverb_knob",
                )
                RotaryKnob(
                    value = master.bpm.toFloat(),
                    valueRange = 60f..180f,
                    onValueChange = { onBpmChange(it.toInt()) },
                    label = "TEMPO BPM",
                    valueText = "${master.bpm}",
                    accentColor = EqHighCyan,
                    knobSize = 60.dp,
                    defaultValue = 112f,
                    bipolar = false,
                    testTag = "master_bpm_knob",
                )
            }
        }

        // Generator Nada (CH 5) selector
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ConsoleStripSurface)
                .border(1.dp, ConsoleBorder, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "GENERATOR NADA UJI (CHANNEL 5)",
                fontFamily = BarlowCondensed,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                letterSpacing = 1.sp,
                color = SilkscreenPrimary,
            )
            Text(
                text = "Aktifkan CH 5 (unmute) untuk menguji respons EQ 3-band dengan noise/nada murni.",
                fontFamily = InterFont,
                fontSize = 12.sp,
                color = SilkscreenSecondary,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ToneWaveType.entries) { wave ->
                    val selected = master.toneType == wave
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) EqHighCyan.copy(alpha = 0.2f) else ConsoleBgDeep)
                            .border(
                                1.dp,
                                if (selected) EqHighCyan else ConsoleBorder,
                                RoundedCornerShape(8.dp),
                            )
                            .clickable { onToneTypeChange(wave) }
                            .padding(horizontal = 14.dp)
                            .testTag("tone_wave_${wave.name}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = wave.label,
                            fontFamily = BarlowCondensed,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = if (selected) EqHighCyan else SilkscreenPrimary,
                        )
                    }
                }
            }
        }

        // Local Scene Snapshots (DataStore persistence)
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
                    text = "ADEGAN & SNAPSHOT LOKAL",
                    fontFamily = BarlowCondensed,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    letterSpacing = 1.sp,
                    color = SilkscreenPrimary,
                )
                OutlinedButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onResetConsole()
                    },
                    modifier = Modifier.testTag("master_reset_console"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Restore,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Reset",
                        fontFamily = BarlowCondensed,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = sceneNameInput,
                    onValueChange = { sceneNameInput = it },
                    placeholder = {
                        Text("Nama adegan mixer...", fontFamily = InterFont, fontSize = 13.sp)
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EqMidAmber,
                        unfocusedBorderColor = ConsoleBorder,
                        focusedTextColor = SilkscreenPrimary,
                        unfocusedTextColor = SilkscreenPrimary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("scene_name_input"),
                )
                Button(
                    onClick = {
                        onSaveScene(sceneNameInput)
                        sceneNameInput = ""
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EqMidAmber,
                        contentColor = ConsoleBgDeep,
                    ),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("save_scene_button"),
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Simpan", fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }

            if (savedScenes.isEmpty()) {
                Text(
                    text = "Belum ada adegan tersimpan. Simpan posisi fader & EQ 3-band Anda saat ini agar mudah dipanggil kembali.",
                    fontFamily = InterFont,
                    fontSize = 12.sp,
                    color = SilkscreenMuted,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            } else {
                savedScenes.forEach { scene ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(ConsolePanelInset)
                            .border(1.dp, ConsoleHairline, RoundedCornerShape(8.dp))
                            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = scene.name,
                                fontFamily = BarlowCondensed,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = SilkscreenPrimary,
                            )
                            Text(
                                text = "${scene.master.bpm} BPM  ·  Master ${formatDb(scene.master.faderDb)} dB",
                                fontFamily = JetBrainsMono,
                                fontSize = 10.sp,
                                color = SilkscreenMuted,
                            )
                        }
                        IconButton(
                            onClick = { onLoadScene(scene) },
                            modifier = Modifier.testTag("load_scene_${scene.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Muat adegan ${scene.name}",
                                tint = EqMidAmber,
                            )
                        }
                        IconButton(
                            onClick = { onDeleteScene(scene.id) },
                            modifier = Modifier.testTag("delete_scene_${scene.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Hapus adegan ${scene.name}",
                                tint = LedClipRed.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

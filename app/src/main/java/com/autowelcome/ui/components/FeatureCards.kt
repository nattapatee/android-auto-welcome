package com.autowelcome.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.autowelcome.audio.BuiltInSounds
import com.autowelcome.audio.SoundCategory
import com.autowelcome.audio.SoundResolver
import com.autowelcome.audio.WelcomeSequence
import com.autowelcome.car.PairedBluetoothDevice
import com.autowelcome.data.AppSettings
import com.autowelcome.data.CarProfile
import com.autowelcome.data.SoundItem
import com.autowelcome.data.TimeSlot
import com.autowelcome.ui.AppActions
import com.autowelcome.ui.PickerRequest
import com.autowelcome.ui.PlaybackState
import com.autowelcome.ui.theme.HudAmber
import com.autowelcome.ui.theme.HudBorder
import com.autowelcome.ui.theme.HudCyan
import com.autowelcome.ui.theme.HudGreen
import com.autowelcome.ui.theme.HudGreenDeep
import com.autowelcome.ui.theme.HudRed
import com.autowelcome.ui.theme.HudSurface
import com.autowelcome.ui.theme.HudSurfaceElevated
import com.autowelcome.ui.theme.HudTextPrimary
import com.autowelcome.ui.theme.HudTextSecondary
import kotlin.math.roundToInt

@Composable
fun TimeOfDayCard(
    settings: AppSettings,
    playback: PlaybackState,
    actions: AppActions,
    onOpenPicker: (PickerRequest) -> Unit,
) {
    HudCard(
        title = "เสียงตามช่วงเวลา",
        subtitle = "เช้า / บ่าย / กลางคืน ใช้เสียงต่างกันได้",
        icon = Icons.Rounded.Schedule,
        accent = HudCyan,
        trailing = {
            HudSwitch(
                checked = settings.timeOfDayEnabled,
                onCheckedChange = actions::setTimeOfDayEnabled,
                accent = HudCyan,
            )
        },
    ) {
        if (!settings.timeOfDayEnabled) {
            Text(
                text = "ปิดอยู่: ทุกช่วงเวลาจะใช้เสียงต้อนรับหลัก",
                style = MaterialTheme.typography.bodySmall,
                color = HudTextSecondary,
            )
        } else {
            TimeSlotRows(settings, playback, actions, onOpenPicker)
        }
    }
}

@Composable
private fun TimeSlotRows(
    settings: AppSettings,
    playback: PlaybackState,
    actions: AppActions,
    onOpenPicker: (PickerRequest) -> Unit,
) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TimeSlot.entries.forEach { slot ->
                val slotUri = WelcomeSequence.slotUri(settings, slot)
                val icon = when (slot) {
                    TimeSlot.MORNING -> Icons.Rounded.WbSunny
                    TimeSlot.AFTERNOON -> Icons.Rounded.WbTwilight
                    TimeSlot.NIGHT -> Icons.Rounded.NightsStay
                }
                val thaiName = slot.thaiLabel()
                val previewUri = slotUri ?: settings.selectedSoundUri ?: BuiltInSounds.DefaultWelcome.uri
                SoundSlotRow(
                    icon = icon,
                    label = "$thaiName · ${slot.hoursLabel}",
                    soundName = SoundResolver.name(slotUri, settings.sounds) ?: "ใช้เสียงต้อนรับหลัก",
                    accent = HudCyan,
                    isPlaying = playback.previewingUri == previewUri,
                    onOpenPicker = {
                        onOpenPicker(
                            PickerRequest(
                                title = "เสียงช่วง$thaiName (${slot.hoursLabel})",
                                category = SoundCategory.WELCOME,
                                currentUri = slotUri,
                                defaultSound = null,
                                noneOptionLabel = "ใช้เสียงต้อนรับหลัก",
                                onSelect = { uri -> actions.setTimeSlotSound(slot, uri) },
                            ),
                        )
                    },
                    onPreview = {
                        actions.togglePreview(
                            previewUri,
                            SoundResolver.nameOr(previewUri, settings.sounds, BuiltInSounds.DefaultWelcome),
                        )
                    },
                )
            }
        }
}

fun TimeSlot.thaiLabel(): String = when (this) {
    TimeSlot.MORNING -> "เช้า"
    TimeSlot.AFTERNOON -> "บ่าย"
    TimeSlot.NIGHT -> "กลางคืน"
}

@Composable
fun TtsBriefingCard(
    settings: AppSettings,
    actions: AppActions,
) {
    HudCard(
        title = "เสียงพูดสรุปสถานะ (TTS)",
        subtitle = "อ่านแบต/เวลาต่อท้ายเสียงต้อนรับ",
        icon = Icons.Rounded.RecordVoiceOver,
        accent = HudGreen,
        trailing = {
            HudSwitch(checked = settings.ttsBriefingEnabled, onCheckedChange = actions::setTtsEnabled)
        },
    ) {
        if (!settings.ttsBriefingEnabled) {
            Text(
                text = "เปิดเพื่อให้แอปพูด เช่น \"Battery at 80 percent. All systems green.\"",
                style = MaterialTheme.typography.bodySmall,
                color = HudTextSecondary,
            )
        } else {
            TtsControls(settings, actions)
        }
    }
}

@Composable
private fun TtsControls(
    settings: AppSettings,
    actions: AppActions,
) {
        // Keep typing local so the cursor doesn't jump while preferences save.
        var text by remember { mutableStateOf(settings.ttsTemplate) }
        var focused by remember { mutableStateOf(false) }
        LaunchedEffect(settings.ttsTemplate) {
            if (!focused && text != settings.ttsTemplate) text = settings.ttsTemplate
        }

        OutlinedTextField(
            value = text,
            onValueChange = {
                text = it
                actions.setTtsTemplate(it)
            },
            label = { Text("ข้อความที่จะพูด") },
            supportingText = { Text("ใช้ {battery} {time} {period} แทนค่าจริงได้") },
            singleLine = false,
            maxLines = 3,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = HudGreen,
                unfocusedBorderColor = HudBorder,
                focusedTextColor = HudTextPrimary,
                unfocusedTextColor = HudTextPrimary,
                focusedLabelColor = HudGreen,
                unfocusedLabelColor = HudTextSecondary,
                focusedSupportingTextColor = HudTextSecondary,
                unfocusedSupportingTextColor = HudTextSecondary,
                cursorColor = HudGreen,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focused = it.isFocused },
        )

        Spacer(modifier = Modifier.height(8.dp))
        HudSlider(
            title = "โทนเสียง",
            valueText = "${"%.2f".format(settings.ttsPitch)}x",
            value = settings.ttsPitch,
            onValueChange = actions::setTtsPitch,
            valueRange = 0.5f..1.5f,
        )
        HudSlider(
            title = "ความเร็ว",
            valueText = "${"%.2f".format(settings.ttsSpeechRate)}x",
            value = settings.ttsSpeechRate,
            onValueChange = actions::setTtsSpeed,
            valueRange = 0.6f..1.5f,
            accent = HudCyan,
        )
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedButton(
            onClick = actions::testTts,
            border = BorderStroke(1.dp, HudGreen.copy(alpha = 0.6f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = HudGreen),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("ลองฟังเสียงพูด")
        }
}

@Composable
fun SmartCarRulesCard(
    settings: AppSettings,
    actions: AppActions,
) {
    var pairedDevicesForDialog by remember { mutableStateOf<List<PairedBluetoothDevice>?>(null) }

    HudCard(
        title = "กฎอัจฉริยะ",
        subtitle = "ให้แอปรู้จังหวะ ไม่ดังผิดเวลา",
        icon = Icons.Rounded.PhoneInTalk,
        accent = HudCyan,
    ) {
        ToggleRow(
            title = "ไม่เล่นเสียงตอนคุยโทรศัพท์",
            subtitle = "ข้ามเสียงอัตโนมัติถ้ากำลังโทรอยู่",
            checked = settings.skipDuringCall,
            onCheckedChange = actions::setSkipDuringCall,
            icon = Icons.Rounded.PhoneInTalk,
        )
        Spacer(modifier = Modifier.height(12.dp))
        ToggleRow(
            title = "เล่นเพลงต่ออัตโนมัติ",
            subtitle = "ส่งคำสั่ง Play หลังเสียงต้อนรับจบ",
            checked = settings.autoResumeMedia,
            onCheckedChange = actions::setAutoResumeMedia,
            icon = Icons.Rounded.SkipNext,
        )
        Spacer(modifier = Modifier.height(12.dp))
        ToggleRow(
            title = "เตือนเมื่อแบตมือถือต่ำ",
            subtitle = "เล่นเสียงเตือนแทนเสียงต้อนรับ ถ้าแบตต่ำและไม่ได้ชาร์จ",
            checked = settings.lowBatteryWarningEnabled,
            onCheckedChange = actions::setLowBatteryEnabled,
            icon = Icons.Rounded.BatteryAlert,
            accent = HudAmber,
        )
        if (settings.lowBatteryWarningEnabled) {
            Spacer(modifier = Modifier.height(6.dp))
            HudSlider(
                title = "เตือนเมื่อแบตต่ำกว่า",
                valueText = "${settings.lowBatteryThreshold}%",
                value = settings.lowBatteryThreshold.toFloat(),
                onValueChange = { actions.setLowBatteryThreshold((it / 5f).roundToInt() * 5) },
                valueRange = 10f..35f,
                steps = 4,
                accent = HudAmber,
                hint = "เลือกเสียงเตือนได้ที่แท็บ \"เสียง\"",
            )
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    HudCard(
        title = "เสียงแยกตามรถ",
        subtitle = "จับคู่ Bluetooth ของรถแต่ละคันกับเสียงเฉพาะ",
        icon = Icons.Rounded.DirectionsCar,
        accent = HudCyan,
        trailing = {
            FilledTonalButton(
                onClick = {
                    val devices = actions.requestPairedCars()
                    if (devices != null) pairedDevicesForDialog = devices
                },
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = HudCyan.copy(alpha = 0.16f),
                    contentColor = HudCyan,
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("เพิ่มรถ", fontSize = 13.sp)
            }
        },
    ) {
        if (settings.carProfiles.isEmpty()) {
            Text(
                text = "ยังไม่มีรถที่ผูกไว้ เมื่อมือถือต่อ Bluetooth กับรถคันที่ผูกไว้ แอปจะเล่นเสียงของคันนั้นแทนเสียงหลัก",
                style = MaterialTheme.typography.bodySmall,
                color = HudTextSecondary,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                settings.carProfiles.forEach { profile ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = HudSurfaceElevated,
                        border = BorderStroke(1.dp, HudBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bluetooth,
                                contentDescription = null,
                                tint = HudCyan,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.deviceName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = HudTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = SoundResolver.name(profile.soundUri, settings.sounds) ?: "ไม่พบไฟล์เสียง",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = HudTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(onClick = { actions.removeCarProfile(profile.deviceAddress) }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "ลบโปรไฟล์รถ",
                                    tint = HudRed.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pairedDevicesForDialog?.let { devices ->
        BindCarProfileDialog(
            devices = devices,
            sounds = settings.sounds + BuiltInSounds.inCategory(SoundCategory.WELCOME)
                .map { SoundItem(uri = it.uri, name = it.name) },
            onSave = { profile ->
                actions.saveCarProfile(profile)
                pairedDevicesForDialog = null
            },
            onDismiss = { pairedDevicesForDialog = null },
        )
    }
}

@Composable
private fun BindCarProfileDialog(
    devices: List<PairedBluetoothDevice>,
    sounds: List<SoundItem>,
    onSave: (CarProfile) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedDevice by remember { mutableStateOf(devices.firstOrNull()) }
    var selectedSound by remember { mutableStateOf(sounds.firstOrNull()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HudSurface,
        title = {
            Text(
                text = "ผูกรถกับเสียง",
                style = MaterialTheme.typography.titleMedium,
                color = HudTextPrimary,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (devices.isEmpty()) {
                    Text(
                        text = "ไม่พบอุปกรณ์ Bluetooth ที่จับคู่ไว้ กรุณาจับคู่มือถือกับรถก่อน",
                        style = MaterialTheme.typography.bodySmall,
                        color = HudTextSecondary,
                    )
                } else {
                    Text(
                        text = "1. เลือก Bluetooth ของรถ",
                        style = MaterialTheme.typography.labelLarge,
                        color = HudCyan,
                    )
                    devices.forEach { dev ->
                        ChoiceRow(
                            text = dev.name,
                            selected = selectedDevice?.address == dev.address,
                            accentIsCyan = true,
                            onClick = { selectedDevice = dev },
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "2. เลือกเสียงสำหรับรถคันนี้",
                        style = MaterialTheme.typography.labelLarge,
                        color = HudGreen,
                    )
                    sounds.forEach { sound ->
                        ChoiceRow(
                            text = sound.name,
                            selected = selectedSound?.uri == sound.uri,
                            accentIsCyan = false,
                            onClick = { selectedSound = sound },
                        )
                    }
                }
            }
        },
        confirmButton = {
            val device = selectedDevice
            val sound = selectedSound
            if (device != null && sound != null) {
                Button(
                    onClick = {
                        onSave(
                            CarProfile(
                                deviceAddress = device.address,
                                deviceName = device.name,
                                soundUri = sound.uri,
                            ),
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HudGreen,
                        contentColor = HudGreenDeep,
                    ),
                ) {
                    Text("บันทึก")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("ยกเลิก", color = HudTextSecondary)
            }
        },
    )
}

@Composable
private fun ChoiceRow(
    text: String,
    selected: Boolean,
    accentIsCyan: Boolean,
    onClick: () -> Unit,
) {
    val accent = if (accentIsCyan) HudCyan else HudGreen
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accent.copy(alpha = 0.14f) else HudSurfaceElevated,
        border = BorderStroke(1.dp, if (selected) accent else HudBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = HudTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        )
    }
}

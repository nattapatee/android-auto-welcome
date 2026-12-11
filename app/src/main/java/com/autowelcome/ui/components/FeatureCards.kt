package com.autowelcome.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.autowelcome.car.PairedBluetoothDevice
import com.autowelcome.data.AppSettings
import com.autowelcome.data.CarProfile
import com.autowelcome.data.SoundItem
import com.autowelcome.data.TimeSlot
import com.autowelcome.ui.theme.HudBorder
import com.autowelcome.ui.theme.HudCyan
import com.autowelcome.ui.theme.HudGreen
import com.autowelcome.ui.theme.HudRed
import com.autowelcome.ui.theme.HudSurface
import com.autowelcome.ui.theme.HudSurfaceElevated
import com.autowelcome.ui.theme.HudTextPrimary
import com.autowelcome.ui.theme.HudTextSecondary
import kotlin.math.roundToInt

@Composable
fun SoundSequenceCard(
    settings: AppSettings,
    onBootSfxToggle: (Boolean) -> Unit,
    onBootSfxPick: (String?) -> Unit,
    onTestBootSfx: () -> Unit,
    onShutdownToggle: (Boolean) -> Unit,
    onShutdownPick: (String?) -> Unit,
    onTestShutdown: () -> Unit,
) {
    var pickingTarget by remember { mutableStateOf<String?>(null) }

    HudCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.PowerSettingsNew,
                contentDescription = null,
                tint = HudGreen,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = "BOOT SFX & SHUTDOWN",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = HudTextPrimary,
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        ToggleRow(
            title = "Boot SFX ก่อนเสียงพูด",
            subtitle = "เล่นเอฟเฟกต์เปิดเครื่องก่อน แล้วค่อยเล่นเสียงหลัก",
            checked = settings.bootSfxEnabled,
            onCheckedChange = onBootSfxToggle,
        )
        if (settings.bootSfxEnabled) {
            Spacer(modifier = Modifier.height(8.dp))
            SoundPickerRow(
                label = "ไฟล์ Boot SFX",
                selectedName = resolveSoundLabel(
                    sounds = settings.sounds,
                    uri = settings.bootSfxUri,
                    fallback = "Default Sci-Fi Chime (Built-in)",
                ),
                onPick = { pickingTarget = "boot" },
                onTestPlay = onTestBootSfx,
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = HudBorder)
        Spacer(modifier = Modifier.height(10.dp))

        ToggleRow(
            title = "Shutdown Sound ตอนตัดการเชื่อมต่อ",
            subtitle = "เล่นเสียงปิดระบบเมื่อถอดสายหรือดับรถ",
            checked = settings.shutdownSoundEnabled,
            onCheckedChange = onShutdownToggle,
        )
        if (settings.shutdownSoundEnabled) {
            Spacer(modifier = Modifier.height(8.dp))
            SoundPickerRow(
                label = "ไฟล์ Shutdown Sound",
                selectedName = resolveSoundLabel(
                    sounds = settings.sounds,
                    uri = settings.shutdownSoundUri,
                    fallback = "Default Power-Down Chime (Built-in)",
                ),
                onPick = { pickingTarget = "shutdown" },
                onTestPlay = onTestShutdown,
            )
        }
    }

    if (pickingTarget != null) {
        val isBoot = pickingTarget == "boot"
        SoundSelectionDialog(
            title = if (isBoot) "เลือก Boot SFX" else "เลือก Shutdown Sound",
            defaultLabel = if (isBoot) {
                "Default Sci-Fi Chime (Built-in)"
            } else {
                "Default Power-Down Chime (Built-in)"
            },
            sounds = settings.sounds,
            currentUri = if (isBoot) settings.bootSfxUri else settings.shutdownSoundUri,
            onSelect = { uri ->
                if (isBoot) onBootSfxPick(uri) else onShutdownPick(uri)
            },
            onDismiss = { pickingTarget = null },
        )
    }
}

@Composable
fun TimeOfDayCard(
    settings: AppSettings,
    onToggle: (Boolean) -> Unit,
    onPickSlotSound: (TimeSlot, String?) -> Unit,
) {
    var editingSlot by remember { mutableStateOf<TimeSlot?>(null) }

    HudCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = HudCyan,
                    modifier = Modifier.size(18.dp),
                )
                Column {
                    Text(
                        text = "TIME-OF-DAY PROFILES",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = HudTextPrimary,
                    )
                    Text(
                        text = "เปลี่ยนเสียงอัตโนมัติตามช่วงเวลา เช้า/บ่าย/กลางคืน",
                        style = MaterialTheme.typography.bodySmall,
                        color = HudTextSecondary,
                    )
                }
            }
            Switch(
                checked = settings.timeOfDayEnabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF001E2B),
                    checkedTrackColor = HudCyan,
                ),
            )
        }

        if (settings.timeOfDayEnabled) {
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TimeSlot.entries.forEach { slot ->
                    val slotUri = when (slot) {
                        TimeSlot.MORNING -> settings.morningSoundUri
                        TimeSlot.AFTERNOON -> settings.afternoonSoundUri
                        TimeSlot.NIGHT -> settings.nightSoundUri
                    }
                    val slotIcon = when (slot) {
                        TimeSlot.MORNING -> Icons.Rounded.WbSunny
                        TimeSlot.AFTERNOON -> Icons.Rounded.Schedule
                        TimeSlot.NIGHT -> Icons.Rounded.NightsStay
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = HudSurfaceElevated,
                        border = BorderStroke(1.dp, HudBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { editingSlot = slot },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = slotIcon,
                                contentDescription = null,
                                tint = HudCyan,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${slot.label} (${slot.hoursLabel})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HudTextSecondary,
                                )
                                Text(
                                    text = resolveSoundLabel(
                                        sounds = settings.sounds,
                                        uri = slotUri,
                                        fallback = "ใช้เสียงหลัก (Default)",
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = HudTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = "ตั้งค่า",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = HudGreen,
                            )
                        }
                    }
                }
            }
        }
    }

    editingSlot?.let { slot ->
        val currentUri = when (slot) {
            TimeSlot.MORNING -> settings.morningSoundUri
            TimeSlot.AFTERNOON -> settings.afternoonSoundUri
            TimeSlot.NIGHT -> settings.nightSoundUri
        }
        SoundSelectionDialog(
            title = "เสียงช่วง ${slot.label} (${slot.hoursLabel})",
            defaultLabel = "ใช้เสียงหลัก (Default)",
            sounds = settings.sounds,
            currentUri = currentUri,
            onSelect = { uri -> onPickSlotSound(slot, uri) },
            onDismiss = { editingSlot = null },
        )
    }
}

@Composable
fun TtsBriefingCard(
    settings: AppSettings,
    onToggle: (Boolean) -> Unit,
    onTemplateChange: (String) -> Unit,
    onPitchChange: (Float) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onTestTts: () -> Unit,
) {
    HudCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Rounded.RecordVoiceOver,
                    contentDescription = null,
                    tint = HudGreen,
                    modifier = Modifier.size(18.dp),
                )
                Column {
                    Text(
                        text = "AI VOICE BRIEFING (TTS)",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = HudTextPrimary,
                    )
                    Text(
                        text = "อ่านสถานะแบต/เวลาต่อท้ายด้วยเสียงสังเคราะห์",
                        style = MaterialTheme.typography.bodySmall,
                        color = HudTextSecondary,
                    )
                }
            }
            Switch(
                checked = settings.ttsBriefingEnabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF00210E),
                    checkedTrackColor = HudGreen,
                ),
            )
        }

        if (settings.ttsBriefingEnabled) {
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = settings.ttsTemplate,
                onValueChange = onTemplateChange,
                label = { Text("ข้อความสคริปต์ (รองรับ {battery}, {time}, {period})") },
                singleLine = false,
                maxLines = 3,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = HudGreen,
                    unfocusedBorderColor = HudBorder,
                    focusedTextColor = HudTextPrimary,
                    unfocusedTextColor = HudTextPrimary,
                    focusedLabelColor = HudGreen,
                    unfocusedLabelColor = HudTextSecondary,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(10.dp))
            SettingSliderLabel(
                title = "โทนเสียง (Pitch)",
                valueText = "${"%.2f".format(settings.ttsPitch)}x",
            )
            Slider(
                value = settings.ttsPitch,
                onValueChange = onPitchChange,
                valueRange = 0.5f..1.5f,
                colors = SliderDefaults.colors(thumbColor = HudGreen, activeTrackColor = HudGreen),
            )

            SettingSliderLabel(
                title = "ความเร็ว (Speed)",
                valueText = "${"%.2f".format(settings.ttsSpeechRate)}x",
            )
            Slider(
                value = settings.ttsSpeechRate,
                onValueChange = onSpeedChange,
                valueRange = 0.6f..1.5f,
                colors = SliderDefaults.colors(thumbColor = HudCyan, activeTrackColor = HudCyan),
            )

            OutlinedButton(
                onClick = onTestTts,
                border = BorderStroke(1.dp, HudGreen),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = HudGreen),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Test Voice Briefing")
            }
        }
    }
}

@Composable
fun SmartCarRulesCard(
    settings: AppSettings,
    onSkipDuringCallChange: (Boolean) -> Unit,
    onAutoResumeMediaChange: (Boolean) -> Unit,
    onLowBatteryToggle: (Boolean) -> Unit,
    onLowBatteryThresholdChange: (Int) -> Unit,
    onLowBatteryPickSound: (String?) -> Unit,
    onTestWarningSound: () -> Unit,
    onRequestBindCar: () -> List<PairedBluetoothDevice>?,
    onUpsertCarProfile: (CarProfile) -> Unit,
    onRemoveCarProfile: (String) -> Unit,
) {
    var pickingWarningSound by remember { mutableStateOf(false) }
    var pairedDevicesForDialog by remember { mutableStateOf<List<PairedBluetoothDevice>?>(null) }

    HudCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.PhoneInTalk,
                contentDescription = null,
                tint = HudCyan,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = "SMART CAR RULES & PROFILES",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = HudTextPrimary,
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        ToggleRow(
            title = "กันเสียงแทรกตอนคุยโทรศัพท์ (Call-Aware)",
            subtitle = "ข้ามการเล่นเสียงอัตโนมัติถ้ากำลังโทรอยู่",
            checked = settings.skipDuringCall,
            onCheckedChange = onSkipDuringCallChange,
        )

        Spacer(modifier = Modifier.height(8.dp))

        ToggleRow(
            title = "Auto-Resume Media หลังเสียงจบ",
            subtitle = "ส่งคำสั่ง Play เพลงต่อให้หลังพูดจบ",
            checked = settings.autoResumeMedia,
            onCheckedChange = onAutoResumeMediaChange,
        )

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = HudBorder)
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.BatteryAlert,
                contentDescription = null,
                tint = HudRed,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = "แจ้งเตือนแบตมือถือต่ำ",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = HudTextPrimary,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        ToggleRow(
            title = "สลับไปเล่นเสียงเตือนเมื่อแบตต่ำ",
            subtitle = "ทำงานเมื่อแบต ≤ เกณฑ์ที่ตั้งไว้และไม่ได้ชาร์จ",
            checked = settings.lowBatteryWarningEnabled,
            onCheckedChange = onLowBatteryToggle,
        )
        if (settings.lowBatteryWarningEnabled) {
            Spacer(modifier = Modifier.height(6.dp))
            SettingSliderLabel(
                title = "เกณฑ์แบตต่ำ",
                valueText = "${settings.lowBatteryThreshold}%",
            )
            Slider(
                value = settings.lowBatteryThreshold.toFloat(),
                onValueChange = { onLowBatteryThresholdChange((it / 5f).roundToInt() * 5) },
                valueRange = 10f..35f,
                steps = 4,
                colors = SliderDefaults.colors(thumbColor = HudRed, activeTrackColor = HudRed),
            )
            SoundPickerRow(
                label = "ไฟล์เสียงเตือนแบตต่ำ",
                selectedName = resolveSoundLabel(
                    sounds = settings.sounds,
                    uri = settings.lowBatterySoundUri,
                    fallback = "Default Warning Chime (Built-in)",
                ),
                onPick = { pickingWarningSound = true },
                onTestPlay = onTestWarningSound,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = HudBorder)
        Spacer(modifier = Modifier.height(10.dp))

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
                    imageVector = Icons.Rounded.Bluetooth,
                    contentDescription = null,
                    tint = HudCyan,
                    modifier = Modifier.size(18.dp),
                )
                Column {
                    Text(
                        text = "โปรไฟล์แยกตามรถ (Bluetooth)",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = HudTextPrimary,
                    )
                    Text(
                        text = "จับคู่รถแต่ละคันกับเสียง MP3 เฉพาะคัน",
                        style = MaterialTheme.typography.labelSmall,
                        color = HudTextSecondary,
                    )
                }
            }
            FilledTonalButton(
                onClick = {
                    val devices = onRequestBindCar()
                    if (devices != null) {
                        pairedDevicesForDialog = devices
                    }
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
                Text("Bind Car", fontSize = 12.sp)
            }
        }

        if (settings.carProfiles.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                settings.carProfiles.forEach { profile ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = HudSurfaceElevated,
                        border = BorderStroke(1.dp, HudBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.deviceName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = HudCyan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = resolveSoundLabel(
                                        sounds = settings.sounds,
                                        uri = profile.soundUri,
                                        fallback = "Unknown MP3",
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HudTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = { onRemoveCarProfile(profile.deviceAddress) },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Remove profile",
                                    tint = HudRed.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (pickingWarningSound) {
        SoundSelectionDialog(
            title = "เลือกเสียงเตือนแบตต่ำ",
            defaultLabel = "Default Warning Chime (Built-in)",
            sounds = settings.sounds,
            currentUri = settings.lowBatterySoundUri,
            onSelect = onLowBatteryPickSound,
            onDismiss = { pickingWarningSound = false },
        )
    }

    pairedDevicesForDialog?.let { devices ->
        BindCarProfileDialog(
            devices = devices,
            sounds = settings.sounds,
            onSave = { profile ->
                onUpsertCarProfile(profile)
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
                text = "ผูก Bluetooth รถกับเสียง MP3",
                style = MaterialTheme.typography.titleMedium,
                color = HudTextPrimary,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (devices.isEmpty()) {
                    Text(
                        text = "ไม่พบอุปกรณ์ Bluetooth ที่ Pair ไว้ กรุณาจับคู่กับรถก่อน",
                        style = MaterialTheme.typography.bodySmall,
                        color = HudTextSecondary,
                    )
                } else if (sounds.isEmpty()) {
                    Text(
                        text = "กรุณาเพิ่มไฟล์ MP3 อย่างน้อย 1 ไฟล์ก่อนผูกโปรไฟล์รถ",
                        style = MaterialTheme.typography.bodySmall,
                        color = HudTextSecondary,
                    )
                } else {
                    Text(
                        text = "1. เลือก Bluetooth ของรถ",
                        style = MaterialTheme.typography.labelMedium,
                        color = HudCyan,
                    )
                    devices.forEach { dev ->
                        val isChosen = selectedDevice?.address == dev.address
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isChosen) HudCyan.copy(alpha = 0.14f) else HudSurfaceElevated,
                            border = BorderStroke(1.dp, if (isChosen) HudCyan else HudBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedDevice = dev },
                        ) {
                            Text(
                                text = dev.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = HudTextPrimary,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "2. เลือกไฟล์ MP3 สำหรับรถคันนี้",
                        style = MaterialTheme.typography.labelMedium,
                        color = HudGreen,
                    )
                    sounds.forEach { sound ->
                        val isChosen = selectedSound?.uri == sound.uri
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isChosen) HudGreen.copy(alpha = 0.14f) else HudSurfaceElevated,
                            border = BorderStroke(1.dp, if (isChosen) HudGreen else HudBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedSound = sound },
                        ) {
                            Text(
                                text = sound.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = HudTextPrimary,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (selectedDevice != null && selectedSound != null) {
                Button(
                    onClick = {
                        onSave(
                            CarProfile(
                                deviceAddress = selectedDevice!!.address,
                                deviceName = selectedDevice!!.name,
                                soundUri = selectedSound!!.uri,
                            ),
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HudGreen,
                        contentColor = Color(0xFF00210E),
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
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = HudTextPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = HudTextSecondary,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF00210E),
                checkedTrackColor = HudGreen,
            ),
        )
    }
}

private fun resolveSoundLabel(
    sounds: List<SoundItem>,
    uri: String?,
    fallback: String,
): String {
    if (uri == null) return fallback
    return sounds.firstOrNull { it.uri == uri }?.name ?: fallback
}

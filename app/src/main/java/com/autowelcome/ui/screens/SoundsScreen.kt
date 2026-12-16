package com.autowelcome.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.autowelcome.audio.BuiltInSound
import com.autowelcome.audio.BuiltInSounds
import com.autowelcome.audio.SoundCategory
import com.autowelcome.audio.SoundResolver
import com.autowelcome.data.AppSettings
import com.autowelcome.ui.AppActions
import com.autowelcome.ui.PickerRequest
import com.autowelcome.ui.PlaybackState
import com.autowelcome.ui.components.HudCard
import com.autowelcome.ui.components.HudTag
import com.autowelcome.ui.components.SoundOptionRow
import com.autowelcome.ui.components.SoundSlotRow
import com.autowelcome.ui.components.ToggleRow
import com.autowelcome.ui.components.accent
import com.autowelcome.ui.theme.HudAmber
import com.autowelcome.ui.theme.HudCyan
import com.autowelcome.ui.theme.HudGreen
import com.autowelcome.ui.theme.HudTextSecondary

@Composable
fun SoundsScreen(
    settings: AppSettings,
    playback: PlaybackState,
    actions: AppActions,
    onOpenPicker: (PickerRequest) -> Unit,
) {
    SoundSlotsCard(settings, playback, actions, onOpenPicker)
    MyFilesCard(settings, playback, actions)
    BuiltInLibraryCard(playback, actions)
}

@Composable
private fun SoundSlotsCard(
    settings: AppSettings,
    playback: PlaybackState,
    actions: AppActions,
    onOpenPicker: (PickerRequest) -> Unit,
) {
    HudCard(
        title = "เสียงแต่ละจังหวะ",
        subtitle = "แตะเพื่อเปลี่ยนเสียง · ปุ่ม ▶ เพื่อฟังตัวอย่าง",
        icon = Icons.Rounded.Waves,
        accent = HudGreen,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SlotRow(
                icon = Icons.Rounded.Bolt,
                label = "เสียงบูต (ก่อนเสียงต้อนรับ)",
                uri = settings.bootSfxUri,
                fallback = BuiltInSounds.DefaultWelcome,
                category = SoundCategory.WELCOME,
                enabled = settings.bootSfxEnabled,
                onEnabledChange = actions::setBootSfxEnabled,
                settings = settings,
                playback = playback,
                actions = actions,
                onOpenPicker = onOpenPicker,
                onSelect = actions::setBootSfx,
            )
            val randomOn = settings.randomMode && settings.sounds.size >= 2
            SlotRow(
                icon = if (randomOn) Icons.Rounded.Shuffle else Icons.Rounded.LibraryMusic,
                label = "เสียงต้อนรับหลัก",
                uri = settings.selectedSoundUri,
                fallback = BuiltInSounds.DefaultWelcome,
                category = SoundCategory.WELCOME,
                enabled = true,
                onEnabledChange = null,
                settings = settings,
                playback = playback,
                actions = actions,
                onOpenPicker = onOpenPicker,
                onSelect = { uri ->
                    // Choosing one sound means the user no longer wants random.
                    if (randomOn) actions.setRandomMode(false)
                    actions.setWelcomeSound(uri)
                },
                displayName = if (randomOn) "สุ่มจากไฟล์ของฉัน ${settings.sounds.size} ไฟล์" else null,
            )
            SlotRow(
                icon = Icons.Rounded.BatteryAlert,
                label = "เตือนแบตต่ำ (ต่ำกว่า ${settings.lowBatteryThreshold}%)",
                uri = settings.lowBatterySoundUri,
                fallback = BuiltInSounds.DefaultWarning,
                category = SoundCategory.ALERT,
                enabled = settings.lowBatteryWarningEnabled,
                onEnabledChange = actions::setLowBatteryEnabled,
                settings = settings,
                playback = playback,
                actions = actions,
                onOpenPicker = onOpenPicker,
                onSelect = actions::setLowBatterySound,
            )
            SlotRow(
                icon = Icons.Rounded.PowerSettingsNew,
                label = "ตอนถอดสาย / ปิดระบบ",
                uri = settings.shutdownSoundUri,
                fallback = BuiltInSounds.DefaultShutdown,
                category = SoundCategory.SHUTDOWN,
                enabled = settings.shutdownSoundEnabled,
                onEnabledChange = actions::setShutdownEnabled,
                settings = settings,
                playback = playback,
                actions = actions,
                onOpenPicker = onOpenPicker,
                onSelect = actions::setShutdownSound,
            )
        }
    }
}

@Composable
private fun SlotRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    uri: String?,
    fallback: BuiltInSound,
    category: SoundCategory,
    enabled: Boolean,
    onEnabledChange: ((Boolean) -> Unit)?,
    settings: AppSettings,
    playback: PlaybackState,
    actions: AppActions,
    onOpenPicker: (PickerRequest) -> Unit,
    onSelect: (String?) -> Unit,
    displayName: String? = null,
) {
    val name = SoundResolver.nameOr(uri, settings.sounds, fallback)
    val previewUri = uri ?: fallback.uri
    SoundSlotRow(
        icon = icon,
        label = label,
        soundName = displayName ?: name,
        accent = category.accent(),
        isPlaying = playback.previewingUri == previewUri,
        enabled = enabled,
        onEnabledChange = onEnabledChange,
        onOpenPicker = {
            onOpenPicker(
                PickerRequest(
                    title = label,
                    category = category,
                    currentUri = uri,
                    defaultSound = fallback,
                    onSelect = onSelect,
                ),
            )
        },
        onPreview = { actions.togglePreview(previewUri, name) },
    )
}

@Composable
private fun MyFilesCard(
    settings: AppSettings,
    playback: PlaybackState,
    actions: AppActions,
) {
    HudCard(
        title = "ไฟล์ของฉัน",
        subtitle = "MP3 / WAV / OGG จากเครื่อง",
        icon = Icons.Rounded.AudioFile,
        accent = HudCyan,
        trailing = { HudTag(text = "${settings.sounds.size} ไฟล์", color = HudCyan) },
    ) {
        if (settings.sounds.isEmpty()) {
            Text(
                text = "ยังไม่มีไฟล์ของคุณ ใช้เสียงในตัวได้เลย หรือเพิ่มไฟล์เสียงของคุณเอง",
                style = MaterialTheme.typography.bodySmall,
                color = HudTextSecondary,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                settings.sounds.forEach { item ->
                    SoundOptionRow(
                        title = item.name,
                        subtitle = null,
                        tag = null,
                        tagColor = HudCyan,
                        selected = item.uri == settings.selectedSoundUri && !settings.randomMode,
                        isPlaying = playback.previewingUri == item.uri,
                        onSelect = { actions.setWelcomeSound(item.uri) },
                        onPreview = { actions.togglePreview(item.uri, item.name) },
                        onDelete = { actions.removeSound(item.uri) },
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            ToggleRow(
                title = "สุ่มเสียงต้อนรับ",
                subtitle = if (settings.sounds.size >= 2) {
                    "สุ่มจากไฟล์ของฉันทุกครั้งที่ต่อรถ"
                } else {
                    "ต้องมีไฟล์ของฉันอย่างน้อย 2 ไฟล์"
                },
                checked = settings.randomMode,
                onCheckedChange = actions::setRandomMode,
                icon = Icons.Rounded.Shuffle,
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
            onClick = actions::addSoundFiles,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, HudCyan.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, tint = HudCyan, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("เพิ่มไฟล์เสียง", color = HudCyan)
        }
    }
}

@Composable
private fun BuiltInLibraryCard(
    playback: PlaybackState,
    actions: AppActions,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    HudCard(
        title = "คลังเสียงในตัว",
        subtitle = "${BuiltInSounds.all.size} เสียง ฟังได้ก่อนเลือก",
        icon = Icons.Rounded.LibraryMusic,
        accent = HudAmber,
        trailing = {
            TextButton(onClick = { expanded = !expanded }) {
                Text(if (expanded) "ซ่อน" else "ดูทั้งหมด", color = HudAmber)
            }
        },
    ) {
        if (!expanded) {
            Text(
                text = BuiltInSounds.all.joinToString(" · ") { it.name },
                style = MaterialTheme.typography.bodySmall,
                color = HudTextSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SoundCategory.entries.forEach { category ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        HudTag(text = category.title, color = category.accent())
                        BuiltInSounds.inCategory(category).forEach { sound ->
                            BuiltInPreviewRow(sound, playback, actions)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BuiltInPreviewRow(
    sound: BuiltInSound,
    playback: PlaybackState,
    actions: AppActions,
) {
    val playing = playback.previewingUri == sound.uri
    SoundOptionRow(
        title = sound.name,
        subtitle = sound.description,
        tag = null,
        tagColor = sound.category.accent(),
        selected = false,
        isPlaying = playing,
        onSelect = { actions.togglePreview(sound.uri, sound.name) },
        onPreview = { actions.togglePreview(sound.uri, sound.name) },
        leadingIcon = Icons.Rounded.LibraryMusic,
    )
}

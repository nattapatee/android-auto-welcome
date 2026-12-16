package com.autowelcome.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.autowelcome.audio.BuiltInSound
import com.autowelcome.audio.BuiltInSounds
import com.autowelcome.audio.SoundCategory
import com.autowelcome.data.SoundItem
import com.autowelcome.ui.theme.HudAmber
import com.autowelcome.ui.theme.HudBackground
import com.autowelcome.ui.theme.HudBorder
import com.autowelcome.ui.theme.HudCyan
import com.autowelcome.ui.theme.HudGreen
import com.autowelcome.ui.theme.HudRed
import com.autowelcome.ui.theme.HudSurface
import com.autowelcome.ui.theme.HudSurfaceElevated
import com.autowelcome.ui.theme.HudTextMuted
import com.autowelcome.ui.theme.HudTextPrimary
import com.autowelcome.ui.theme.HudTextSecondary

fun SoundCategory.accent(): Color = when (this) {
    SoundCategory.WELCOME -> HudGreen
    SoundCategory.ALERT -> HudAmber
    SoundCategory.SHUTDOWN -> HudCyan
}

/** Round play/stop button used everywhere a sound can be previewed. */
@Composable
fun PreviewButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = HudCyan,
) {
    Surface(
        shape = CircleShape,
        color = if (isPlaying) tint.copy(alpha = 0.22f) else tint.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, tint.copy(alpha = if (isPlaying) 0.8f else 0.35f)),
        modifier = modifier.size(38.dp),
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "หยุด" else "ฟังตัวอย่าง",
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/**
 * One "slot" in the sound sequence (welcome, boot SFX, shutdown, alert...).
 * Tapping opens the picker; the play button previews the current choice.
 */
@Composable
fun SoundSlotRow(
    icon: ImageVector,
    label: String,
    soundName: String,
    accent: Color,
    isPlaying: Boolean,
    onOpenPicker: () -> Unit,
    onPreview: () -> Unit,
    enabled: Boolean = true,
    onEnabledChange: ((Boolean) -> Unit)? = null,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = HudSurfaceElevated,
        border = BorderStroke(1.dp, if (enabled) accent.copy(alpha = 0.35f) else HudBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = enabled, onClick = onOpenPicker)
                    .padding(start = 12.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = (if (enabled) accent else HudTextMuted).copy(alpha = 0.15f),
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (enabled) accent else HudTextMuted,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = HudTextSecondary,
                    )
                    Text(
                        text = if (enabled) soundName else "ปิดอยู่",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = if (enabled) HudTextPrimary else HudTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (enabled) {
                    PreviewButton(isPlaying = isPlaying, onClick = onPreview, tint = accent)
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "เปลี่ยนเสียง",
                        tint = HudTextSecondary,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
                if (onEnabledChange != null) {
                    Spacer(modifier = Modifier.width(6.dp))
                    HudSwitch(checked = enabled, onCheckedChange = onEnabledChange, accent = accent)
                }
            }
        }
    }
}

private enum class PickerFilter(val label: String) {
    ALL("ทั้งหมด"),
    WELCOME("ต้อนรับ"),
    ALERT("เตือน"),
    SHUTDOWN("ปิดระบบ"),
    MINE("ไฟล์ของฉัน"),
}

private fun SoundCategory.toFilter(): PickerFilter = when (this) {
    SoundCategory.WELCOME -> PickerFilter.WELCOME
    SoundCategory.ALERT -> PickerFilter.ALERT
    SoundCategory.SHUTDOWN -> PickerFilter.SHUTDOWN
}

/**
 * Bottom sheet listing built-in sounds (filterable by category) and the
 * user's own files. ▶ previews, tapping a row selects it.
 *
 * @param currentUri the slot's stored value; null means "slot default".
 * @param defaultSound built-in that plays when the slot is left at null.
 * @param noneOptionLabel when set, an extra first row stores null with this
 *   label (used by time-of-day slots: "use the main welcome sound").
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundPickerSheet(
    title: String,
    category: SoundCategory,
    currentUri: String?,
    defaultSound: BuiltInSound?,
    userSounds: List<SoundItem>,
    previewingUri: String?,
    onPreview: (uri: String, label: String) -> Unit,
    onSelect: (String?) -> Unit,
    onAddFiles: () -> Unit,
    onDismiss: () -> Unit,
    noneOptionLabel: String? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var filter by remember { mutableStateOf(category.toFilter()) }
    val effectiveUri = currentUri ?: if (noneOptionLabel == null) defaultSound?.uri else null

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = HudSurface,
        contentColor = HudTextPrimary,
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = HudTextPrimary,
            )
            Text(
                text = "กด ▶ เพื่อฟังก่อน แล้วแตะที่ชื่อเพื่อเลือก",
                style = MaterialTheme.typography.bodySmall,
                color = HudTextSecondary,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PickerFilter.entries.forEach { f ->
                    val count = when (f) {
                        PickerFilter.ALL -> BuiltInSounds.all.size + userSounds.size
                        PickerFilter.MINE -> userSounds.size
                        PickerFilter.WELCOME -> BuiltInSounds.inCategory(SoundCategory.WELCOME).size
                        PickerFilter.ALERT -> BuiltInSounds.inCategory(SoundCategory.ALERT).size
                        PickerFilter.SHUTDOWN -> BuiltInSounds.inCategory(SoundCategory.SHUTDOWN).size
                    }
                    FilterChip(
                        selected = filter == f,
                        onClick = { filter = f },
                        label = { Text("${f.label} $count") },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = HudBackground,
                            labelColor = HudTextSecondary,
                            selectedContainerColor = HudGreen.copy(alpha = 0.16f),
                            selectedLabelColor = HudGreen,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = filter == f,
                            borderColor = HudBorder,
                            selectedBorderColor = HudGreen.copy(alpha = 0.6f),
                        ),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        val builtIns = when (filter) {
            PickerFilter.ALL -> BuiltInSounds.all.sortedBy { if (it.category == category) 0 else 1 }
            PickerFilter.WELCOME -> BuiltInSounds.inCategory(SoundCategory.WELCOME)
            PickerFilter.ALERT -> BuiltInSounds.inCategory(SoundCategory.ALERT)
            PickerFilter.SHUTDOWN -> BuiltInSounds.inCategory(SoundCategory.SHUTDOWN)
            PickerFilter.MINE -> emptyList()
        }
        val showMine = filter == PickerFilter.ALL || filter == PickerFilter.MINE

        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                bottom = 32.dp,
            ),
        ) {
            if (noneOptionLabel != null) {
                item(key = "none") {
                    SoundOptionRow(
                        title = noneOptionLabel,
                        subtitle = "ไม่ใช้เสียงแยกสำหรับช่องนี้",
                        tag = null,
                        tagColor = HudTextSecondary,
                        selected = currentUri == null,
                        isPlaying = false,
                        onSelect = {
                            onSelect(null)
                            onDismiss()
                        },
                        onPreview = null,
                    )
                }
            }

            items(builtIns, key = { it.id }) { sound ->
                SoundOptionRow(
                    title = sound.name,
                    subtitle = sound.description,
                    tag = if (sound == defaultSound) "ค่าเริ่มต้น" else sound.category.tag,
                    tagColor = sound.category.accent(),
                    selected = effectiveUri == sound.uri,
                    isPlaying = previewingUri == sound.uri,
                    onSelect = {
                        // Picking the slot's own default is stored as "default" (null)
                        // so the slot keeps following the built-in default.
                        onSelect(if (sound == defaultSound && noneOptionLabel == null) null else sound.uri)
                        onDismiss()
                    },
                    onPreview = { onPreview(sound.uri, sound.name) },
                )
            }

            if (showMine) {
                item(key = "mine_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "ไฟล์ของฉัน",
                            style = MaterialTheme.typography.titleSmall,
                            color = HudTextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onAddFiles) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = HudGreen,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("เพิ่มไฟล์เสียง", color = HudGreen)
                        }
                    }
                }
                if (userSounds.isEmpty()) {
                    item(key = "mine_empty") {
                        Text(
                            text = "ยังไม่มีไฟล์ของคุณ เพิ่ม MP3 หรือไฟล์เสียงอื่นจากเครื่องได้",
                            style = MaterialTheme.typography.bodySmall,
                            color = HudTextSecondary,
                        )
                    }
                }
                items(userSounds, key = { "user_" + it.uri }) { item ->
                    SoundOptionRow(
                        title = item.name,
                        subtitle = null,
                        tag = "MY FILE",
                        tagColor = HudTextSecondary,
                        selected = effectiveUri == item.uri,
                        isPlaying = previewingUri == item.uri,
                        onSelect = {
                            onSelect(item.uri)
                            onDismiss()
                        },
                        onPreview = { onPreview(item.uri, item.name) },
                        leadingIcon = Icons.Rounded.AudioFile,
                    )
                }
            }
        }
    }
}

@Composable
fun SoundOptionRow(
    title: String,
    subtitle: String?,
    tag: String?,
    tagColor: Color,
    selected: Boolean,
    isPlaying: Boolean,
    onSelect: () -> Unit,
    onPreview: (() -> Unit)?,
    leadingIcon: ImageVector? = null,
    onDelete: (() -> Unit)? = null,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) HudGreen.copy(alpha = 0.10f) else HudSurfaceElevated,
        border = BorderStroke(1.dp, if (selected) HudGreen.copy(alpha = 0.7f) else HudBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onSelect)
                .padding(start = 12.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = when {
                    selected -> Icons.Rounded.CheckCircle
                    leadingIcon != null -> leadingIcon
                    else -> Icons.Rounded.RadioButtonUnchecked
                },
                contentDescription = if (selected) "เลือกอยู่" else null,
                tint = if (selected) HudGreen else HudTextSecondary,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = HudTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (tag != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        HudTag(text = tag, color = tagColor)
                    }
                }
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = HudTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                AnimatedVisibility(visible = isPlaying) {
                    WaveBars(
                        isActive = true,
                        bars = 12,
                        maxHeight = 10f,
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .width(90.dp)
                            .height(12.dp),
                    )
                }
            }
            if (onPreview != null) {
                Spacer(modifier = Modifier.width(8.dp))
                PreviewButton(isPlaying = isPlaying, onClick = onPreview)
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "ลบ",
                        tint = HudRed.copy(alpha = 0.85f),
                    )
                }
            }
        }
    }
}

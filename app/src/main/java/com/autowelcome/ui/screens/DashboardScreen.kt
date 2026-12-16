package com.autowelcome.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.autowelcome.audio.BuiltInSounds
import com.autowelcome.audio.SoundResolver
import com.autowelcome.data.AppSettings
import com.autowelcome.ui.AppActions
import com.autowelcome.ui.LinkState
import com.autowelcome.ui.PlaybackState
import com.autowelcome.ui.StatusState
import com.autowelcome.ui.components.CockpitTelemetryCard
import com.autowelcome.ui.components.HudCard
import com.autowelcome.ui.theme.HudAmber
import com.autowelcome.ui.theme.HudBackground
import com.autowelcome.ui.theme.HudBorder
import com.autowelcome.ui.theme.HudCyan
import com.autowelcome.ui.theme.HudGreen
import com.autowelcome.ui.theme.HudGreenDeep
import com.autowelcome.ui.theme.HudSurfaceElevated
import com.autowelcome.ui.theme.HudTextMuted
import com.autowelcome.ui.theme.HudTextPrimary
import com.autowelcome.ui.theme.HudTextSecondary

@Composable
fun DashboardScreen(
    settings: AppSettings,
    status: StatusState,
    playback: PlaybackState,
    actions: AppActions,
    onEditSounds: () -> Unit,
) {
    PowerHeroCard(status = status, onToggle = actions::toggleMonitoring)

    if (!status.isBatteryExempt) {
        BatteryOptimizationBanner(onFix = actions::requestBatteryExemption)
    }

    TestDriveCard(
        isBusy = playback.isBusy,
        onConnect = actions::simulateConnect,
        onDisconnect = actions::simulateDisconnect,
    )

    CockpitTelemetryCard(
        isActive = playback.isWaveActive,
        bootLogLines = status.bootLogLines,
    )

    SequenceSummaryCard(settings = settings, onEdit = onEditSounds)
}

@Composable
private fun PowerHeroCard(
    status: StatusState,
    onToggle: (Boolean) -> Unit,
) {
    val online = status.isOnline
    val accent by animateColorAsState(
        targetValue = if (online) HudGreen else HudTextMuted,
        label = "powerAccent",
    )

    HudCard(borderColor = if (online) HudGreen.copy(alpha = 0.45f) else HudBorder) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                onClick = { onToggle(!status.monitoringEnabled) },
                shape = CircleShape,
                color = accent.copy(alpha = if (online) 0.18f else 0.08f),
                border = BorderStroke(2.dp, accent),
                modifier = Modifier.size(84.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = if (online) "ปิดระบบ" else "เปิดระบบ",
                        tint = accent,
                        modifier = Modifier.size(40.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (online) "SYSTEM ONLINE" else "STANDBY",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    letterSpacing = 1.sp,
                    color = accent,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (online) {
                        "พร้อมเล่นเสียงทันทีที่ต่อ Android Auto"
                    } else {
                        "แตะปุ่มเพื่อเริ่มดักจับการเชื่อมต่อ"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = HudTextSecondary,
                )
                Spacer(modifier = Modifier.height(8.dp))
                LinkChip(link = status.link)
            }
        }

        status.lastEvent?.let { event ->
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = HudBackground,
                border = BorderStroke(1.dp, HudBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "ล่าสุด",
                        style = MaterialTheme.typography.labelSmall,
                        color = HudTextMuted,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = event,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = HudTextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun LinkChip(link: LinkState) {
    val (text, color, icon) = when (link) {
        LinkState.PROJECTION -> Triple("Android Auto เชื่อมต่ออยู่", HudGreen, Icons.Rounded.DirectionsCar)
        LinkState.NATIVE -> Triple("Android Automotive", HudCyan, Icons.Rounded.DirectionsCar)
        LinkState.DISCONNECTED -> Triple("ยังไม่ได้ต่อรถ", HudTextSecondary, Icons.Rounded.LinkOff)
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = text, style = MaterialTheme.typography.labelMedium, color = color)
        }
    }
}

@Composable
private fun BatteryOptimizationBanner(onFix: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = HudAmber.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, HudAmber.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.BatteryAlert,
                contentDescription = null,
                tint = HudAmber,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ระบบประหยัดแบตอาจปิดแอป",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = HudTextPrimary,
                )
                Text(
                    text = "อนุญาตให้ทำงานเบื้องหลัง เพื่อให้เสียงดังทุกครั้ง",
                    style = MaterialTheme.typography.bodySmall,
                    color = HudTextSecondary,
                )
            }
            TextButton(onClick = onFix) {
                Text("แก้ไข", color = HudAmber, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun TestDriveCard(
    isBusy: Boolean,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
) {
    HudCard(
        title = "ทดสอบโดยไม่ต้องขึ้นรถ",
        subtitle = "จำลองการเสียบ / ถอด Android Auto",
        icon = Icons.Rounded.PlayArrow,
        accent = HudGreen,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onConnect,
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = HudGreen,
                    contentColor = HudGreenDeep,
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("จำลองต่อรถ", fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(
                onClick = onDisconnect,
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, HudCyan.copy(alpha = 0.6f)),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
            ) {
                Icon(
                    Icons.Rounded.PowerSettingsNew,
                    contentDescription = null,
                    tint = HudCyan,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("จำลองถอดสาย", color = HudCyan)
            }
        }
    }
}

@Composable
private fun SequenceSummaryCard(
    settings: AppSettings,
    onEdit: () -> Unit,
) {
    HudCard(
        title = "ลำดับเสียงตอนนี้",
        subtitle = "สิ่งที่จะเกิดขึ้นเมื่อเสียบสายเข้ารถ",
        icon = Icons.AutoMirrored.Rounded.QueueMusic,
        accent = HudCyan,
        trailing = {
            TextButton(onClick = onEdit) { Text("แก้ไข", color = HudCyan) }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            var step = 1
            if (settings.bootSfxEnabled) {
                SummaryStep(
                    number = step++,
                    title = "เสียงบูต",
                    value = SoundResolver.nameOr(settings.bootSfxUri, settings.sounds, BuiltInSounds.DefaultWelcome),
                    color = HudGreen,
                )
            }
            val mainValue = when {
                settings.randomMode && settings.sounds.size >= 2 -> "สุ่มจากไฟล์ของฉัน ${settings.sounds.size} ไฟล์"
                else -> SoundResolver.nameOr(settings.selectedSoundUri, settings.sounds, BuiltInSounds.DefaultWelcome)
            }
            SummaryStep(
                number = step++,
                title = if (settings.timeOfDayEnabled) "เสียงต้อนรับ (หรือเสียงตามช่วงเวลา)" else "เสียงต้อนรับ",
                value = mainValue,
                color = HudGreen,
            )
            if (settings.ttsBriefingEnabled) {
                SummaryStep(
                    number = step++,
                    title = "เสียงพูดรายงาน",
                    value = settings.ttsTemplate,
                    color = HudCyan,
                    icon = Icons.Rounded.RecordVoiceOver,
                )
            }
            if (settings.lowBatteryWarningEnabled) {
                SummaryNote(
                    icon = Icons.Rounded.BatteryAlert,
                    text = "ถ้าแบตต่ำกว่า ${settings.lowBatteryThreshold}%: " +
                        SoundResolver.nameOr(settings.lowBatterySoundUri, settings.sounds, BuiltInSounds.DefaultWarning),
                    color = HudAmber,
                )
            }
            if (settings.shutdownSoundEnabled) {
                SummaryNote(
                    icon = Icons.Rounded.PowerSettingsNew,
                    text = "ตอนถอดสาย: " +
                        SoundResolver.nameOr(settings.shutdownSoundUri, settings.sounds, BuiltInSounds.DefaultShutdown),
                    color = HudCyan,
                )
            }
            if (settings.carProfiles.isNotEmpty()) {
                SummaryNote(
                    icon = Icons.Rounded.DirectionsCar,
                    text = "มีเสียงแยกตามรถ ${settings.carProfiles.size} คัน",
                    color = HudTextSecondary,
                )
            }
            if (settings.timeOfDayEnabled) {
                SummaryNote(
                    icon = Icons.Rounded.Schedule,
                    text = "เปิดเสียงตามช่วงเวลาอยู่",
                    color = HudTextSecondary,
                )
            }
        }
    }
}

@Composable
private fun SummaryStep(
    number: Int,
    title: String,
    value: String,
    color: Color,
    icon: ImageVector? = null,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = HudSurfaceElevated,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = color.copy(alpha = 0.15f),
                modifier = Modifier.size(28.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (icon != null) {
                        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
                    } else {
                        Text(
                            text = number.toString(),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = color,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.labelMedium, color = HudTextSecondary)
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = HudTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SummaryNote(icon: ImageVector, text: String, color: Color) {
    Row(
        modifier = Modifier.padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = HudTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}


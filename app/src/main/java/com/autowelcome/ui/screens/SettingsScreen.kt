package com.autowelcome.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.autowelcome.audio.BuiltInSounds
import com.autowelcome.data.AppSettings
import com.autowelcome.data.AudioStreamMode
import com.autowelcome.ui.AppActions
import com.autowelcome.ui.StatusState
import com.autowelcome.ui.components.HudCard
import com.autowelcome.ui.components.HudSlider
import com.autowelcome.ui.components.ToggleRow
import com.autowelcome.ui.theme.HudAmber
import com.autowelcome.ui.theme.HudBorder
import com.autowelcome.ui.theme.HudCyan
import com.autowelcome.ui.theme.HudGreen
import com.autowelcome.ui.theme.HudSurfaceElevated
import com.autowelcome.ui.theme.HudTextPrimary
import com.autowelcome.ui.theme.HudTextSecondary
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: AppSettings,
    status: StatusState,
    actions: AppActions,
) {
    HudCard(
        title = "จังหวะการเล่น",
        subtitle = "รอให้รถพร้อมก่อน และกันเสียงดังซ้ำ",
        icon = Icons.Rounded.Timer,
        accent = HudGreen,
    ) {
        HudSlider(
            title = "รอหลังเชื่อมต่อ",
            valueText = "${"%.1f".format(settings.delaySeconds)} วินาที",
            value = settings.delaySeconds,
            onValueChange = { raw -> actions.setDelay((raw * 2f).roundToInt() / 2f) },
            valueRange = 0f..8f,
            steps = 15,
            hint = "แนะนำ 2–3 วินาที ให้รถสลับเสียงมาที่ Android Auto ทัน",
        )
        Spacer(modifier = Modifier.height(14.dp))
        HudSlider(
            title = "กันเสียงดังซ้ำ",
            valueText = if (settings.cooldownSeconds == 0) "ปิด" else "${settings.cooldownSeconds} วินาที",
            value = settings.cooldownSeconds.toFloat(),
            onValueChange = { actions.setCooldown((it / 5f).roundToInt() * 5) },
            valueRange = 0f..120f,
            steps = 23,
            hint = "ถ้าสายหลุดแล้วต่อใหม่ภายในเวลานี้ จะไม่เล่นเสียงซ้ำ",
        )
    }

    HudCard(
        title = "เสียงออก",
        subtitle = "ความดังและช่องทางเสียงในรถ",
        icon = Icons.Rounded.Speaker,
        accent = HudCyan,
    ) {
        HudSlider(
            title = "ระดับเสียง",
            valueText = "${(settings.volume * 100).roundToInt()}%",
            value = settings.volume,
            onValueChange = actions::setVolume,
            valueRange = 0.1f..1.0f,
            accent = HudCyan,
        )
        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = HudBorder)
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "ช่องทางเสียง",
            style = MaterialTheme.typography.bodyMedium,
            color = HudTextPrimary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AudioStreamMode.entries.forEach { mode ->
                AudioModeOption(
                    mode = mode,
                    selected = settings.audioMode == mode,
                    onClick = { actions.setAudioMode(mode) },
                )
            }
        }
    }

    HudCard(
        title = "ระบบ",
        subtitle = "ให้แอปทำงานได้เองทุกครั้ง",
        icon = Icons.Rounded.RestartAlt,
        accent = HudGreen,
    ) {
        ToggleRow(
            title = "เปิดเองหลังรีสตาร์ทมือถือ",
            subtitle = "เริ่มดักจับ Android Auto ให้อัตโนมัติ",
            checked = settings.autoStartOnBoot,
            onCheckedChange = actions::setAutoStartOnBoot,
            icon = Icons.Rounded.RestartAlt,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (status.isBatteryExempt) Icons.Rounded.CheckCircle else Icons.Rounded.BatteryChargingFull,
                contentDescription = null,
                tint = if (status.isBatteryExempt) HudGreen else HudAmber,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ทำงานเบื้องหลังได้ตลอด",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HudTextPrimary,
                )
                Text(
                    text = if (status.isBatteryExempt) "อนุญาตแล้ว" else "ยังไม่อนุญาต ระบบอาจปิดแอปเพื่อประหยัดแบต",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (status.isBatteryExempt) HudTextSecondary else HudAmber,
                )
            }
            if (!status.isBatteryExempt) {
                TextButton(onClick = actions::requestBatteryExemption) {
                    Text("อนุญาต", color = HudAmber, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    HudCard(
        title = "เกี่ยวกับ",
        icon = Icons.Rounded.Info,
        accent = HudTextSecondary,
    ) {
        Text(
            text = "AutoWelcome มีเสียงในตัว ${BuiltInSounds.all.size} เสียง สร้างจากโค้ดทั้งหมด " +
                "ใช้ได้ไม่ติดลิขสิทธิ์ และเพิ่มไฟล์เสียงของคุณเองได้ในแท็บเสียง",
            style = MaterialTheme.typography.bodySmall,
            color = HudTextSecondary,
        )
    }
}

@Composable
private fun AudioModeOption(
    mode: AudioStreamMode,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) HudCyan.copy(alpha = 0.12f) else HudSurfaceElevated,
        border = BorderStroke(1.dp, if (selected) HudCyan else HudBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (mode == AudioStreamMode.NAVIGATION_GUIDANCE) "หรี่เพลงแล้วเล่นแทรก" else "เล่นแบบเพลงปกติ",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) HudCyan else HudTextPrimary,
                )
                Text(
                    text = mode.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = HudTextSecondary,
                )
            }
            if (selected) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = HudCyan, modifier = Modifier.size(20.dp))
            }
        }
    }
}

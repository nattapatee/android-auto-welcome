package com.autowelcome.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.autowelcome.data.SoundItem
import com.autowelcome.ui.theme.HudBackground
import com.autowelcome.ui.theme.HudBorder
import com.autowelcome.ui.theme.HudCyan
import com.autowelcome.ui.theme.HudGreen
import com.autowelcome.ui.theme.HudRed
import com.autowelcome.ui.theme.HudSurface
import com.autowelcome.ui.theme.HudSurfaceElevated
import com.autowelcome.ui.theme.HudTextPrimary
import com.autowelcome.ui.theme.HudTextSecondary
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun HudCard(
    borderColor: Color = HudBorder,
    content: @Composable () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = HudSurface),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

@Composable
fun SettingSliderLabel(
    title: String,
    valueText: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = HudTextPrimary,
        )
        Text(
            text = valueText,
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = HudGreen,
        )
    }
}

@Composable
fun CockpitTelemetryCard(
    isActive: Boolean,
    bootLogLines: List<String>,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "cockpit_wave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave_phase",
    )

    HudCard(borderColor = if (isActive) HudCyan.copy(alpha = 0.65f) else HudBorder) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "COCKPIT TELEMETRY",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = HudTextPrimary,
            )
            Text(
                text = if (isActive) "TRANSMITTING" else "IDLE",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isActive) HudGreen else HudTextSecondary,
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 16-bar equalizer / soundwave
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(HudBackground)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (i in 0 until 16) {
                val factor = if (isActive) {
                    val raw = abs(sin(phase + i * 0.55f))
                    0.25f + 0.75f * raw
                } else {
                    0.16f + 0.08f * abs(sin(phase * 0.5f + i * 0.4f))
                }
                val barColor = when {
                    !isActive -> HudBorder
                    i % 3 == 0 -> HudCyan
                    else -> HudGreen
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height((22f * factor).dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(barColor),
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Monospace terminal log (latest 5 lines)
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = HudBackground,
            border = BorderStroke(1.dp, HudBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val visibleLines = if (bootLogLines.isEmpty()) {
                    listOf("[READY] Awaiting Android Auto link or Simulate...")
                } else {
                    bootLogLines.takeLast(5)
                }
                visibleLines.forEach { line ->
                    val lineColor = when {
                        line.startsWith("[WARN]") -> HudRed
                        line.startsWith("[SKIP]") -> HudCyan
                        line.startsWith("[OK]") -> HudGreen
                        else -> HudTextSecondary
                    }
                    Text(
                        text = line,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = lineColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun SoundPickerRow(
    label: String,
    selectedName: String,
    onPick: () -> Unit,
    onTestPlay: (() -> Unit)? = null,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = HudSurfaceElevated,
        border = BorderStroke(1.dp, HudBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = HudTextSecondary,
                )
                Text(
                    text = selectedName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = HudTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (onTestPlay != null) {
                IconButton(onClick = onTestPlay, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Test sound",
                        tint = HudCyan,
                    )
                }
            }
            Text(
                text = "เปลี่ยน",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = HudGreen,
                modifier = Modifier.padding(start = 4.dp),
            )
        }
    }
}

@Composable
fun SoundSelectionDialog(
    title: String,
    defaultLabel: String,
    sounds: List<SoundItem>,
    currentUri: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HudSurface,
        title = {
            Text(
                text = title,
                color = HudTextPrimary,
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DialogSoundOption(
                    label = defaultLabel,
                    selected = currentUri == null,
                    onClick = {
                        onSelect(null)
                        onDismiss()
                    },
                )
                sounds.forEach { item ->
                    DialogSoundOption(
                        label = item.name,
                        selected = currentUri == item.uri,
                        onClick = {
                            onSelect(item.uri)
                            onDismiss()
                        },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("ปิด", color = HudCyan)
            }
        },
    )
}

@Composable
private fun DialogSoundOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) HudGreen.copy(alpha = 0.12f) else HudSurfaceElevated,
        border = BorderStroke(1.dp, if (selected) HudGreen else HudBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (selected) {
                    Icons.Rounded.CheckCircle
                } else {
                    Icons.Rounded.RadioButtonUnchecked
                },
                contentDescription = null,
                tint = if (selected) HudGreen else HudTextSecondary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = HudTextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

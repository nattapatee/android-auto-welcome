package com.autowelcome.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.autowelcome.ui.theme.HudAmber
import com.autowelcome.ui.theme.HudBackground
import com.autowelcome.ui.theme.HudBorder
import com.autowelcome.ui.theme.HudCyan
import com.autowelcome.ui.theme.HudGreen
import com.autowelcome.ui.theme.HudGreenDeep
import com.autowelcome.ui.theme.HudLabelStyle
import com.autowelcome.ui.theme.HudRed
import com.autowelcome.ui.theme.HudSurface
import com.autowelcome.ui.theme.HudTextPrimary
import com.autowelcome.ui.theme.HudTextSecondary
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** Standard card. When [title] is given, a header row is drawn first. */
@Composable
fun HudCard(
    modifier: Modifier = Modifier,
    borderColor: Color = HudBorder,
    title: String? = null,
    subtitle: String? = null,
    icon: ImageVector? = null,
    accent: Color = HudCyan,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = HudSurface),
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (title != null) {
                SectionHeader(
                    title = title,
                    subtitle = subtitle,
                    icon = icon,
                    accent = accent,
                    trailing = trailing,
                )
                Spacer(modifier = Modifier.height(14.dp))
            }
            content()
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    accent: Color = HudCyan,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accent.copy(alpha = 0.14f),
                modifier = Modifier.size(34.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = HudTextPrimary,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = HudTextSecondary,
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

/** Small rounded tag, e.g. "ONLINE" or "WELCOME". */
@Composable
fun HudTag(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.13f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = HudLabelStyle.copy(fontSize = 10.sp, letterSpacing = 0.8.sp),
            color = color,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
        )
    }
}

@Composable
fun HudSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    accent: Color = HudGreen,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = HudGreenDeep,
            checkedTrackColor = accent,
            checkedBorderColor = accent,
            uncheckedThumbColor = HudTextSecondary,
            uncheckedTrackColor = HudBackground,
            uncheckedBorderColor = HudBorder,
        ),
    )
}

@Composable
fun ToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector? = null,
    accent: Color = HudGreen,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) accent else HudTextSecondary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = HudTextPrimary,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = HudTextSecondary,
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        HudSwitch(checked = checked, onCheckedChange = onCheckedChange, accent = accent)
    }
}

@Composable
fun SettingSliderLabel(
    title: String,
    valueText: String,
    accent: Color = HudGreen,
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
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = accent,
        )
    }
}

/** A labelled slider with an optional hint line underneath. */
@Composable
fun HudSlider(
    title: String,
    valueText: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    accent: Color = HudGreen,
    hint: String? = null,
) {
    SettingSliderLabel(title = title, valueText = valueText, accent = accent)
    Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        steps = steps,
        colors = SliderDefaults.colors(
            thumbColor = accent,
            activeTrackColor = accent,
            inactiveTrackColor = HudBorder,
            activeTickColor = HudGreenDeep.copy(alpha = 0.6f),
            inactiveTickColor = HudTextSecondary.copy(alpha = 0.4f),
        ),
    )
    if (hint != null) {
        Text(
            text = hint,
            style = MaterialTheme.typography.bodySmall,
            color = HudTextSecondary,
        )
    }
}

/** Animated equalizer bars used in the telemetry card and the now-playing bar. */
@Composable
fun WaveBars(
    isActive: Boolean,
    modifier: Modifier = Modifier,
    bars: Int = 16,
    maxHeight: Float = 22f,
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
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in 0 until bars) {
            val factor = if (isActive) {
                0.25f + 0.75f * abs(sin(phase + i * 0.55f))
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
                    .height((maxHeight * factor).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(barColor),
            )
        }
    }
}

@Composable
fun CockpitTelemetryCard(
    isActive: Boolean,
    bootLogLines: List<String>,
) {
    HudCard(
        borderColor = if (isActive) HudCyan.copy(alpha = 0.6f) else HudBorder,
        title = "Cockpit Telemetry",
        subtitle = "ลำดับการทำงานล่าสุด",
        icon = Icons.Rounded.GraphicEq,
        accent = HudCyan,
        trailing = {
            HudTag(
                text = if (isActive) "TRANSMITTING" else "IDLE",
                color = if (isActive) HudGreen else HudTextSecondary,
            )
        },
    ) {
        WaveBars(
            isActive = isActive,
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(HudBackground)
                .padding(horizontal = 10.dp, vertical = 6.dp),
        )

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = HudBackground,
            border = BorderStroke(1.dp, HudBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val visibleLines = if (bootLogLines.isEmpty()) {
                    listOf("[READY] รอการเชื่อมต่อ Android Auto หรือกดทดสอบ")
                } else {
                    bootLogLines.takeLast(6)
                }
                visibleLines.forEach { line ->
                    val lineColor = when {
                        line.startsWith("[WARN]") -> HudRed
                        line.startsWith("[SKIP]") -> HudAmber
                        line.startsWith("[OK]") -> HudGreen
                        else -> HudTextSecondary
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(lineColor),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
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
}

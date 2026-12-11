package com.autowelcome

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.car.app.connection.CarConnection
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.autowelcome.audio.AudioSource
import com.autowelcome.audio.WelcomeAudioPlayer
import com.autowelcome.audio.WelcomeTtsSpeaker
import com.autowelcome.car.CarContextHelper
import com.autowelcome.data.AppPreferences
import com.autowelcome.data.AppSettings
import com.autowelcome.data.AudioStreamMode
import com.autowelcome.data.SoundItem
import com.autowelcome.data.TimeSlot
import com.autowelcome.service.AutoWelcomeService
import com.autowelcome.ui.components.CockpitTelemetryCard
import com.autowelcome.ui.components.HudCard
import com.autowelcome.ui.components.SettingSliderLabel
import com.autowelcome.ui.components.SmartCarRulesCard
import com.autowelcome.ui.components.SoundSequenceCard
import com.autowelcome.ui.components.TimeOfDayCard
import com.autowelcome.ui.components.TtsBriefingCard
import com.autowelcome.ui.theme.AutoWelcomeTheme
import com.autowelcome.ui.theme.HudBorder
import com.autowelcome.ui.theme.HudCyan
import com.autowelcome.ui.theme.HudGreen
import com.autowelcome.ui.theme.HudRed
import com.autowelcome.ui.theme.HudSurfaceElevated
import com.autowelcome.ui.theme.HudTextPrimary
import com.autowelcome.ui.theme.HudTextSecondary
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AutoWelcomeTheme {
                AutoWelcomeScreen()
            }
        }
    }
}

@Composable
private fun AutoWelcomeScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferences = remember { AppPreferences(context.applicationContext) }
    val previewPlayer = remember { WelcomeAudioPlayer(context.applicationContext) }
    val previewTts = remember { WelcomeTtsSpeaker(context.applicationContext) }

    val settings by preferences.settingsFlow.collectAsStateWithLifecycle(initialValue = AppSettings())
    val isServiceRunning by AutoWelcomeService.isRunning.collectAsStateWithLifecycle()
    val connectionType by AutoWelcomeService.connectionType.collectAsStateWithLifecycle()
    val lastEvent by AutoWelcomeService.lastEventText.collectAsStateWithLifecycle()
    val serviceAudioPlaying by AutoWelcomeService.isAudioPlaying.collectAsStateWithLifecycle()
    val serviceBootLogs by AutoWelcomeService.bootLogLines.collectAsStateWithLifecycle()

    var simulationJob by remember { mutableStateOf<Job?>(null) }
    var simulationStatus by remember { mutableStateOf<String?>(null) }
    var simBootLogs by remember { mutableStateOf<List<String>>(emptyList()) }
    var isPreviewPlaying by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            simulationJob?.cancel()
            previewPlayer.stop()
            previewTts.shutdown()
        }
    }

    LaunchedEffect(settings.monitoringEnabled) {
        if (settings.monitoringEnabled && !AutoWelcomeService.isRunning.value) {
            val hasNotifPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
            if (hasNotifPerm) {
                AutoWelcomeService.start(context)
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        scope.launch {
            if (granted) {
                preferences.setMonitoringEnabled(true)
                AutoWelcomeService.start(context)
            } else {
                preferences.setMonitoringEnabled(false)
            }
        }
    }

    val bluetoothPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        simulationStatus = if (granted) {
            "Bluetooth permission granted — tap Bind Car again"
        } else {
            "Bluetooth permission denied (cannot list paired cars)"
        }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            val items = uris.map { uri ->
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                } catch (_: SecurityException) {
                    // Some providers do not support persistable permissions; still keep URI.
                }
                SoundItem(
                    uri = uri.toString(),
                    name = resolveDisplayName(context, uri),
                )
            }
            scope.launch {
                preferences.addSounds(items)
            }
        }
    }

    fun toggleMonitoring(enable: Boolean) {
        if (enable) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
            scope.launch {
                preferences.setMonitoringEnabled(true)
                AutoWelcomeService.start(context)
            }
        } else {
            scope.launch {
                preferences.setMonitoringEnabled(false)
                AutoWelcomeService.stop(context)
            }
        }
    }

    fun stopPreviewAndSimulation() {
        simulationJob?.cancel()
        simulationJob = null
        simulationStatus = null
        previewPlayer.stop()
        previewTts.stop()
        isPreviewPlaying = false
    }

    fun playSinglePreview(source: AudioSource, label: String) {
        stopPreviewAndSimulation()
        simulationStatus = "Playing: $label"
        isPreviewPlaying = true
        previewPlayer.playSequence(
            sources = listOf(source),
            volume = settings.volume,
            audioMode = settings.audioMode,
            onComplete = {
                isPreviewPlaying = false
                simulationStatus = "Finished: $label"
            },
            onError = { err ->
                isPreviewPlaying = false
                simulationStatus = "Error: $err"
            },
        )
    }

    fun testTtsBriefing() {
        stopPreviewAndSimulation()
        val battery = CarContextHelper.getBatteryStatus(context)
        val text = CarContextHelper.formatTtsTemplate(settings.ttsTemplate, battery.levelPercent)
        simulationJob = scope.launch {
            isPreviewPlaying = true
            simulationStatus = "TTS > $text"
            simBootLogs = listOf("[OK] TTS ENGINE ONLINE", "[OK] SPEAKING BRIEFING")
            val ok = previewTts.speakAndAwait(
                text = text,
                pitch = settings.ttsPitch,
                speechRate = settings.ttsSpeechRate,
                audioMode = settings.audioMode,
            )
            isPreviewPlaying = false
            simulationStatus = if (ok) "TTS complete" else "TTS unavailable on device"
        }
    }

    fun runConnectSimulation() {
        stopPreviewAndSimulation()
        simulationJob = scope.launch {
            simBootLogs = listOf("[OK] PROJECTION LINKED")
            val steps = ((settings.delaySeconds * 10f).roundToInt()).coerceAtLeast(0)
            if (steps > 0) {
                for (remainingTenths in steps downTo 1) {
                    simulationStatus = "Simulating Android Auto... ${"%.1f".format(remainingTenths / 10f)}s"
                    delay(100L)
                }
            }

            if (settings.skipDuringCall && CarContextHelper.isCallActive(context)) {
                simBootLogs = simBootLogs + "[SKIP] Active call detected"
                simulationStatus = "Skipped (call in progress)"
                return@launch
            }

            val battery = CarContextHelper.getBatteryStatus(context)
            val isLowBattery = settings.lowBatteryWarningEnabled &&
                battery.levelPercent <= settings.lowBatteryThreshold &&
                !battery.isCharging

            simBootLogs = simBootLogs + if (isLowBattery) {
                "[WARN] POWER CRITICAL: ${battery.levelPercent}%"
            } else {
                "[OK] POWER LEVEL: ${battery.levelPercent}%"
            }

            isPreviewPlaying = true
            try {
                if (isLowBattery) {
                    val warningSource = settings.lowBatterySoundUri?.let { AudioSource.ContentUri(it) }
                        ?: AudioSource.RawRes(R.raw.default_warning_chime)
                    simBootLogs = simBootLogs + "[WARN] PLAYING LOW BATTERY ALERT"
                    simulationStatus = "Warning! Power critical (${battery.levelPercent}%)"
                    previewPlayer.playSequenceAndAwait(
                        sources = listOf(warningSource),
                        volume = settings.volume,
                        audioMode = settings.audioMode,
                    )
                    if (settings.ttsBriefingEnabled) {
                        previewTts.speakAndAwait(
                            text = "Warning! Power critical. Battery at ${battery.levelPercent} percent.",
                            pitch = settings.ttsPitch,
                            speechRate = settings.ttsSpeechRate,
                            audioMode = settings.audioMode,
                        )
                    }
                } else {
                    val sources = mutableListOf<AudioSource>()
                    var bootSource: AudioSource? = null
                    if (settings.bootSfxEnabled) {
                        bootSource = settings.bootSfxUri?.let { AudioSource.ContentUri(it) }
                            ?: AudioSource.RawRes(R.raw.default_scifi_chime)
                        sources.add(bootSource)
                        simBootLogs = simBootLogs + "[OK] BOOT SFX ARMED"
                    }

                    val timeSlotUri = if (settings.timeOfDayEnabled) {
                        when (CarContextHelper.currentTimeSlot()) {
                            TimeSlot.MORNING -> settings.morningSoundUri
                            TimeSlot.AFTERNOON -> settings.afternoonSoundUri
                            TimeSlot.NIGHT -> settings.nightSoundUri
                        }
                    } else {
                        null
                    }

                    val mainUri: String?
                    val mainLabel: String
                    if (timeSlotUri != null) {
                        mainUri = timeSlotUri
                        val slot = CarContextHelper.currentTimeSlot()
                        mainLabel = settings.sounds.firstOrNull { it.uri == timeSlotUri }?.name ?: slot.label
                        simBootLogs = simBootLogs + "[OK] TIME SLOT: ${slot.label.uppercase(Locale.US)}"
                    } else if (settings.sounds.isNotEmpty()) {
                        val item = if (settings.randomMode) {
                            settings.sounds.random()
                        } else {
                            settings.sounds.firstOrNull { it.uri == settings.selectedSoundUri }
                                ?: settings.sounds.first()
                        }
                        mainUri = item.uri
                        mainLabel = item.name
                    } else {
                        mainUri = null
                        mainLabel = "Default Sci-Fi Chime"
                    }

                    val mainSource = mainUri?.let { AudioSource.ContentUri(it) }
                        ?: AudioSource.RawRes(R.raw.default_scifi_chime)
                    val duplicateDefault = bootSource is AudioSource.RawRes &&
                        mainSource is AudioSource.RawRes &&
                        bootSource.resId == mainSource.resId
                    if (!duplicateDefault) {
                        sources.add(mainSource)
                    }

                    simBootLogs = simBootLogs + "[OK] AUDIO ROUTING READY" + "[OK] SYSTEM ALL GREEN"
                    simulationStatus = "System all green — Playing: $mainLabel"
                    previewPlayer.playSequenceAndAwait(
                        sources = sources,
                        volume = settings.volume,
                        audioMode = settings.audioMode,
                    )

                    if (settings.ttsBriefingEnabled && settings.ttsTemplate.isNotBlank()) {
                        val spoken = CarContextHelper.formatTtsTemplate(
                            settings.ttsTemplate,
                            battery.levelPercent,
                        )
                        simBootLogs = simBootLogs + "[OK] TTS BRIEFING"
                        simulationStatus = "TTS > $spoken"
                        previewTts.speakAndAwait(
                            text = spoken,
                            pitch = settings.ttsPitch,
                            speechRate = settings.ttsSpeechRate,
                            audioMode = settings.audioMode,
                        )
                    }
                }

                if (settings.autoResumeMedia) {
                    simBootLogs = simBootLogs + "[OK] MEDIA RESUME READY (AUTO ON CAR)"
                }
                simulationStatus = "Simulation complete"
            } finally {
                isPreviewPlaying = false
            }
        }
    }

    fun runDisconnectSimulation() {
        stopPreviewAndSimulation()
        simulationJob = scope.launch {
            simBootLogs = listOf("[OK] LINK TERMINATED", "[OK] SYSTEM SHUTTING DOWN")
            val source = settings.shutdownSoundUri?.let { AudioSource.ContentUri(it) }
                ?: AudioSource.RawRes(R.raw.default_shutdown_chime)
            val label = settings.sounds.firstOrNull { it.uri == settings.shutdownSoundUri }?.name
                ?: "Default Shutdown Chime"
            simulationStatus = "Shutdown: $label"
            isPreviewPlaying = true
            try {
                previewPlayer.playSequenceAndAwait(
                    sources = listOf(source),
                    volume = settings.volume,
                    audioMode = settings.audioMode,
                )
                simulationStatus = "Shutdown simulation complete"
            } finally {
                isPreviewPlaying = false
            }
        }
    }

    val powerManager = remember { context.getSystemService(Context.POWER_SERVICE) as PowerManager }
    val isBatteryExempt = powerManager.isIgnoringBatteryOptimizations(context.packageName)
    val displayedLogs = if (simBootLogs.isNotEmpty()) simBootLogs else serviceBootLogs
    val isWaveActive = serviceAudioPlaying || isPreviewPlaying || simulationJob?.isActive == true

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            HeaderBar()

            SystemStatusCard(
                isServiceRunning = isServiceRunning,
                monitoringEnabled = settings.monitoringEnabled,
                connectionType = connectionType,
                lastEvent = lastEvent,
                onToggleMonitoring = ::toggleMonitoring,
            )

            CockpitTelemetryCard(
                isActive = isWaveActive,
                bootLogLines = displayedLogs,
            )

            AudioLibraryCard(
                sounds = settings.sounds,
                selectedUri = settings.selectedSoundUri,
                randomMode = settings.randomMode,
                onAddMp3 = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                onToggleRandom = { enabled ->
                    scope.launch { preferences.setRandomMode(enabled) }
                },
                onSelectSound = { uri ->
                    scope.launch { preferences.selectSound(uri) }
                },
                onPlaySound = { uri, name ->
                    val source = uri?.let { AudioSource.ContentUri(it) }
                        ?: AudioSource.RawRes(R.raw.default_scifi_chime)
                    playSinglePreview(source, name)
                },
                onDeleteSound = { uri ->
                    scope.launch { preferences.removeSound(uri) }
                },
            )

            SoundSequenceCard(
                settings = settings,
                onBootSfxToggle = { enabled ->
                    scope.launch { preferences.setBootSfxEnabled(enabled) }
                },
                onBootSfxPick = { uri ->
                    scope.launch { preferences.setBootSfxUri(uri) }
                },
                onTestBootSfx = {
                    val src = settings.bootSfxUri?.let { AudioSource.ContentUri(it) }
                        ?: AudioSource.RawRes(R.raw.default_scifi_chime)
                    playSinglePreview(src, "Boot SFX")
                },
                onShutdownToggle = { enabled ->
                    scope.launch { preferences.setShutdownSoundEnabled(enabled) }
                },
                onShutdownPick = { uri ->
                    scope.launch { preferences.setShutdownSoundUri(uri) }
                },
                onTestShutdown = {
                    val src = settings.shutdownSoundUri?.let { AudioSource.ContentUri(it) }
                        ?: AudioSource.RawRes(R.raw.default_shutdown_chime)
                    playSinglePreview(src, "Shutdown Sound")
                },
            )

            TimeOfDayCard(
                settings = settings,
                onToggle = { enabled ->
                    scope.launch { preferences.setTimeOfDayEnabled(enabled) }
                },
                onPickSlotSound = { slot, uri ->
                    scope.launch { preferences.setTimeSlotSound(slot, uri) }
                },
            )

            TtsBriefingCard(
                settings = settings,
                onToggle = { enabled ->
                    scope.launch { preferences.setTtsBriefingEnabled(enabled) }
                },
                onTemplateChange = { template ->
                    scope.launch { preferences.setTtsTemplate(template) }
                },
                onPitchChange = { pitch ->
                    scope.launch { preferences.setTtsPitch(pitch) }
                },
                onSpeedChange = { speed ->
                    scope.launch { preferences.setTtsSpeechRate(speed) }
                },
                onTestTts = ::testTtsBriefing,
            )

            SmartCarRulesCard(
                settings = settings,
                onSkipDuringCallChange = { enabled ->
                    scope.launch { preferences.setSkipDuringCall(enabled) }
                },
                onAutoResumeMediaChange = { enabled ->
                    scope.launch { preferences.setAutoResumeMedia(enabled) }
                },
                onLowBatteryToggle = { enabled ->
                    scope.launch { preferences.setLowBatteryWarningEnabled(enabled) }
                },
                onLowBatteryThresholdChange = { threshold ->
                    scope.launch { preferences.setLowBatteryThreshold(threshold) }
                },
                onLowBatteryPickSound = { uri ->
                    scope.launch { preferences.setLowBatterySoundUri(uri) }
                },
                onTestWarningSound = {
                    val src = settings.lowBatterySoundUri?.let { AudioSource.ContentUri(it) }
                        ?: AudioSource.RawRes(R.raw.default_warning_chime)
                    playSinglePreview(src, "Low Battery Alert")
                },
                onRequestBindCar = {
                    if (CarContextHelper.hasBluetoothConnectPermission(context)) {
                        CarContextHelper.getPairedBluetoothDevices(context)
                    } else {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            bluetoothPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                        }
                        null
                    }
                },
                onUpsertCarProfile = { profile ->
                    scope.launch { preferences.upsertCarProfile(profile) }
                },
                onRemoveCarProfile = { address ->
                    scope.launch { preferences.removeCarProfile(address) }
                },
            )

            TriggerSettingsCard(
                settings = settings,
                onDelayChange = { value ->
                    scope.launch { preferences.setDelaySeconds(value) }
                },
                onVolumeChange = { value ->
                    scope.launch { preferences.setVolume(value) }
                },
                onCooldownChange = { value ->
                    scope.launch { preferences.setCooldownSeconds(value) }
                },
                onAudioModeChange = { mode ->
                    scope.launch { preferences.setAudioMode(mode) }
                },
                onAutoBootChange = { enabled ->
                    scope.launch { preferences.setAutoStartOnBoot(enabled) }
                },
            )

            TestAndSystemCard(
                simulationStatus = simulationStatus,
                isBusy = isPreviewPlaying || simulationJob?.isActive == true,
                isBatteryExempt = isBatteryExempt,
                onSimulateConnect = ::runConnectSimulation,
                onSimulateDisconnect = ::runDisconnectSimulation,
                onStop = ::stopPreviewAndSimulation,
                onRequestBatteryExemption = { openBatteryOptimizationSettings(context) },
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun HeaderBar() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = HudGreen.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, HudGreen.copy(alpha = 0.5f)),
            modifier = Modifier.size(44.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = HudGreen,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Column {
            Text(
                text = "AUTOWELCOME // HUD",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = HudTextPrimary,
                letterSpacing = 1.2.sp,
            )
            Text(
                text = "Android Auto Sci-Fi Audio & Telemetry",
                style = MaterialTheme.typography.bodySmall,
                color = HudTextSecondary,
            )
        }
    }
}

@Composable
private fun SystemStatusCard(
    isServiceRunning: Boolean,
    monitoringEnabled: Boolean,
    connectionType: Int,
    lastEvent: String?,
    onToggleMonitoring: (Boolean) -> Unit,
) {
    val active = isServiceRunning && monitoringEnabled
    val statusColor = if (active) HudGreen else HudTextSecondary
    val statusTitle = if (active) "SYSTEM ONLINE" else "STANDBY"

    val (connLabel, connColor) = when (connectionType) {
        CarConnection.CONNECTION_TYPE_PROJECTION -> "PROJECTION ACTIVE" to HudGreen
        CarConnection.CONNECTION_TYPE_NATIVE -> "NATIVE AUTOMOTIVE" to HudCyan
        else -> "DISCONNECTED" to HudTextSecondary
    }

    HudCard(borderColor = if (active) HudGreen.copy(alpha = 0.45f) else HudBorder) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = statusColor,
                        modifier = Modifier.size(10.dp),
                    ) {}
                    Text(
                        text = statusTitle,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = statusColor,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (active) {
                        "กำลังดักจับการเชื่อมต่อ Android Auto เบื้องหลัง"
                    } else {
                        "เปิดสวิตช์เพื่อให้แอปทำงานอัตโนมัติเมื่อต่อรถ"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = HudTextSecondary,
                )
            }
            Switch(
                checked = active,
                onCheckedChange = onToggleMonitoring,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF00210E),
                    checkedTrackColor = HudGreen,
                ),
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
            ) {
                Icon(
                    imageVector = Icons.Rounded.DirectionsCar,
                    contentDescription = null,
                    tint = connColor,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Android Auto",
                    style = MaterialTheme.typography.labelMedium,
                    color = HudTextSecondary,
                )
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = connColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, connColor.copy(alpha = 0.4f)),
            ) {
                Text(
                    text = connLabel,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = connColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }

        if (!lastEvent.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "LOG > $lastEvent",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = HudCyan,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AudioLibraryCard(
    sounds: List<SoundItem>,
    selectedUri: String?,
    randomMode: Boolean,
    onAddMp3: () -> Unit,
    onToggleRandom: (Boolean) -> Unit,
    onSelectSound: (String?) -> Unit,
    onPlaySound: (String?, String) -> Unit,
    onDeleteSound: (String) -> Unit,
) {
    HudCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "WELCOME AUDIO (MP3)",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = HudTextPrimary,
                )
                Text(
                    text = if (sounds.isEmpty()) {
                        "ยังไม่มี MP3 (ใช้เสียง Sci-Fi Chime เริ่มต้น)"
                    } else {
                        "เลือกไฟล์เสียงที่จะเล่นเมื่อต่อ Android Auto"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = HudTextSecondary,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            FilledTonalButton(
                onClick = onAddMp3,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = HudGreen.copy(alpha = 0.16f),
                    contentColor = HudGreen,
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add MP3", fontSize = 13.sp)
            }
        }

        if (sounds.size >= 2) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = HudSurfaceElevated,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = null,
                            tint = HudCyan,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "สุ่มเล่นเมื่อเชื่อมต่อ",
                            style = MaterialTheme.typography.bodyMedium,
                            color = HudTextPrimary,
                        )
                    }
                    Switch(
                        checked = randomMode,
                        onCheckedChange = onToggleRandom,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF001E2B),
                            checkedTrackColor = HudCyan,
                        ),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (sounds.isEmpty()) {
            SoundRow(
                name = "Default Sci-Fi Chime (Built-in)",
                selected = true,
                canDelete = false,
                onSelect = { onSelectSound(null) },
                onPlay = { onPlaySound(null, "Default Sci-Fi Chime") },
                onDelete = {},
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                sounds.forEach { item ->
                    val isSelected = item.uri == selectedUri
                    SoundRow(
                        name = item.name,
                        selected = isSelected,
                        canDelete = true,
                        onSelect = { onSelectSound(item.uri) },
                        onPlay = { onPlaySound(item.uri, item.name) },
                        onDelete = { onDeleteSound(item.uri) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SoundRow(
    name: String,
    selected: Boolean,
    canDelete: Boolean,
    onSelect: () -> Unit,
    onPlay: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) HudGreen.copy(alpha = 0.10f) else HudSurfaceElevated,
        border = BorderStroke(1.dp, if (selected) HudGreen.copy(alpha = 0.55f) else HudBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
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
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = name,
                style = MaterialTheme.typography.bodyMedium,
                color = HudTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onPlay, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Test play",
                    tint = HudCyan,
                )
            }
            if (canDelete) {
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Remove",
                        tint = HudRed.copy(alpha = 0.85f),
                    )
                }
            }
        }
    }
}

@Composable
private fun TriggerSettingsCard(
    settings: AppSettings,
    onDelayChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onCooldownChange: (Int) -> Unit,
    onAudioModeChange: (AudioStreamMode) -> Unit,
    onAutoBootChange: (Boolean) -> Unit,
) {
    HudCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = null,
                tint = HudCyan,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = "TRIGGER & AUDIO SETTINGS",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = HudTextPrimary,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        SettingSliderLabel(
            title = "Delay หลังเชื่อมต่อ",
            valueText = "${"%.1f".format(settings.delaySeconds)} วินาที",
        )
        Slider(
            value = settings.delaySeconds,
            onValueChange = { raw ->
                val snapped = (raw * 2f).roundToInt() / 2f
                onDelayChange(snapped)
            },
            valueRange = 0f..8f,
            steps = 15,
            colors = SliderDefaults.colors(
                thumbColor = HudGreen,
                activeTrackColor = HudGreen,
            ),
        )
        Text(
            text = "แนะนำ 2.0–3.0 วินาที เพื่อให้รถสลับเสียงมาที่ Android Auto ทัน",
            style = MaterialTheme.typography.labelSmall,
            color = HudTextSecondary,
        )

        Spacer(modifier = Modifier.height(12.dp))

        SettingSliderLabel(
            title = "ระดับเสียง",
            valueText = "${(settings.volume * 100).roundToInt()}%",
        )
        Slider(
            value = settings.volume,
            onValueChange = onVolumeChange,
            valueRange = 0.1f..1.0f,
            colors = SliderDefaults.colors(
                thumbColor = HudCyan,
                activeTrackColor = HudCyan,
            ),
        )

        Spacer(modifier = Modifier.height(12.dp))

        SettingSliderLabel(
            title = "Cooldown กันดังซ้ำ",
            valueText = "${settings.cooldownSeconds} วินาที",
        )
        Slider(
            value = settings.cooldownSeconds.toFloat(),
            onValueChange = { onCooldownChange((it / 5f).roundToInt() * 5) },
            valueRange = 0f..120f,
            steps = 23,
            colors = SliderDefaults.colors(
                thumbColor = HudGreen,
                activeTrackColor = HudGreen,
            ),
        )

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = HudBorder)
        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "ช่องทางเสียง (Audio Stream)",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = HudTextPrimary,
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AudioStreamMode.entries.forEach { mode ->
                val selected = settings.audioMode == mode
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) HudCyan.copy(alpha = 0.14f) else HudSurfaceElevated,
                    border = BorderStroke(
                        1.dp,
                        if (selected) HudCyan else HudBorder,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onAudioModeChange(mode) },
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = if (mode == AudioStreamMode.NAVIGATION_GUIDANCE) {
                                "Duck Music"
                            } else {
                                "Media"
                            },
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = if (selected) HudCyan else HudTextPrimary,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (mode == AudioStreamMode.NAVIGATION_GUIDANCE) {
                                "หรี่เพลงแล้วพูดแทรก"
                            } else {
                                "เล่นช่องทางเพลงปกติ"
                            },
                            fontSize = 11.sp,
                            color = HudTextSecondary,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "เปิดอัตโนมัติหลังรีสตาร์ทเครื่อง",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HudTextPrimary,
                )
                Text(
                    text = "BootReceiver จะเริ่มมอนิเตอร์ให้อัตโนมัติ",
                    style = MaterialTheme.typography.labelSmall,
                    color = HudTextSecondary,
                )
            }
            Switch(
                checked = settings.autoStartOnBoot,
                onCheckedChange = onAutoBootChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF00210E),
                    checkedTrackColor = HudGreen,
                ),
            )
        }
    }
}

@Composable
private fun TestAndSystemCard(
    simulationStatus: String?,
    isBusy: Boolean,
    isBatteryExempt: Boolean,
    onSimulateConnect: () -> Unit,
    onSimulateDisconnect: () -> Unit,
    onStop: () -> Unit,
    onRequestBatteryExemption: () -> Unit,
) {
    HudCard {
        Text(
            text = "DIAGNOSTICS & SYSTEM",
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = HudTextPrimary,
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onSimulateConnect,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = HudGreen,
                    contentColor = Color(0xFF00210E),
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Sim Connect",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                )
            }

            OutlinedButton(
                onClick = onSimulateDisconnect,
                modifier = Modifier.weight(1f),
                border = BorderStroke(1.dp, HudCyan),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = HudCyan),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Sim Shutdown",
                    fontSize = 13.sp,
                )
            }
        }

        if (isBusy) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onStop,
                border = BorderStroke(1.dp, HudRed),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = HudRed),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Stop,
                    contentDescription = "Stop",
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Stop Audio / Simulation")
            }
        }

        if (!simulationStatus.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "SIM > $simulationStatus",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = HudGreen,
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isBatteryExempt) {
                        "Battery Optimization: ยกเว้นแล้ว"
                    } else {
                        "Battery Optimization: ยังไม่ได้ยกเว้น"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isBatteryExempt) HudGreen else HudTextPrimary,
                )
                Text(
                    text = "ช่วยไม่ให้ระบบปิด Service เบื้องหลังทิ้ง",
                    style = MaterialTheme.typography.labelSmall,
                    color = HudTextSecondary,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(
                onClick = onRequestBatteryExemption,
                border = BorderStroke(1.dp, if (isBatteryExempt) HudBorder else HudCyan),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = if (isBatteryExempt) HudTextSecondary else HudCyan,
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.BatteryChargingFull,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (isBatteryExempt) "Check" else "Allow", fontSize = 12.sp)
            }
        }
    }
}

private fun resolveDisplayName(context: Context, uri: Uri): String {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) {
                    val name = cursor.getString(index)
                    if (!name.isNullOrBlank()) return name
                }
            }
        }
    return uri.lastPathSegment?.substringAfterLast('/') ?: "audio_clip.mp3"
}

private fun openBatteryOptimizationSettings(context: Context) {
    val requestIntent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
        data = Uri.parse("package:${context.packageName}")
    }
    try {
        context.startActivity(requestIntent)
    } catch (_: Exception) {
        val fallbackIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        context.startActivity(fallbackIntent)
    }
}

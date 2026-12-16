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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.autowelcome.audio.BuiltInSounds
import com.autowelcome.audio.SoundResolver
import com.autowelcome.audio.WelcomeAudioPlayer
import com.autowelcome.audio.WelcomeSequence
import com.autowelcome.audio.WelcomeTtsSpeaker
import com.autowelcome.car.CarContextHelper
import com.autowelcome.car.PairedBluetoothDevice
import com.autowelcome.data.AppPreferences
import com.autowelcome.data.AppSettings
import com.autowelcome.data.AudioStreamMode
import com.autowelcome.data.CarProfile
import com.autowelcome.data.SoundItem
import com.autowelcome.data.TimeSlot
import com.autowelcome.service.AutoWelcomeService
import com.autowelcome.ui.AppActions
import com.autowelcome.ui.AutoWelcomeApp
import com.autowelcome.ui.LinkState
import com.autowelcome.ui.PlaybackState
import com.autowelcome.ui.StatusState
import com.autowelcome.ui.theme.AutoWelcomeTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AutoWelcomeTheme {
                AutoWelcomeRoot()
            }
        }
    }
}

@Composable
private fun AutoWelcomeRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferences = remember { AppPreferences(context.applicationContext) }
    val previewPlayer = remember { WelcomeAudioPlayer(context.applicationContext) }
    val previewTts = remember { WelcomeTtsSpeaker(context.applicationContext) }
    val powerManager = remember { context.getSystemService(Context.POWER_SERVICE) as PowerManager }

    val settings by preferences.settingsFlow.collectAsStateWithLifecycle(initialValue = AppSettings())
    val currentSettings by rememberUpdatedState(settings)
    val isServiceRunning by AutoWelcomeService.isRunning.collectAsStateWithLifecycle()
    val connectionType by AutoWelcomeService.connectionType.collectAsStateWithLifecycle()
    val lastEvent by AutoWelcomeService.lastEventText.collectAsStateWithLifecycle()
    val serviceAudioPlaying by AutoWelcomeService.isAudioPlaying.collectAsStateWithLifecycle()
    val serviceBootLogs by AutoWelcomeService.bootLogLines.collectAsStateWithLifecycle()

    var simulationJob by remember { mutableStateOf<Job?>(null) }
    var playbackStatus by remember { mutableStateOf<String?>(null) }
    var simBootLogs by remember { mutableStateOf<List<String>>(emptyList()) }
    var isPreviewPlaying by remember { mutableStateOf(false) }
    var previewingUri by remember { mutableStateOf<String?>(null) }
    var isBatteryExempt by remember {
        mutableStateOf(powerManager.isIgnoringBatteryOptimizations(context.packageName))
    }

    // Re-check when the user comes back from the system battery screen.
    LifecycleResumeEffect(Unit) {
        isBatteryExempt = powerManager.isIgnoringBatteryOptimizations(context.packageName)
        onPauseOrDispose { }
    }

    DisposableEffect(Unit) {
        onDispose {
            simulationJob?.cancel()
            previewPlayer.stop()
            previewTts.shutdown()
        }
    }

    LaunchedEffect(settings.monitoringEnabled) {
        if (settings.monitoringEnabled && !AutoWelcomeService.isRunning.value && hasNotificationPermission(context)) {
            AutoWelcomeService.start(context)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        scope.launch {
            preferences.setMonitoringEnabled(granted)
            if (granted) AutoWelcomeService.start(context)
        }
    }

    val bluetoothPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        playbackStatus = if (granted) {
            "อนุญาต Bluetooth แล้ว แตะผูกรถอีกครั้ง"
        } else {
            "ไม่ได้อนุญาต Bluetooth จึงดูรายชื่อรถที่จับคู่ไม่ได้"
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
                SoundItem(uri = uri.toString(), name = resolveDisplayName(context, uri))
            }
            scope.launch { preferences.addSounds(items) }
        }
    }

    val actions = remember {
        object : AppActions {
            fun stopAll() {
                simulationJob?.cancel()
                simulationJob = null
                previewPlayer.stop()
                previewTts.stop()
                isPreviewPlaying = false
                previewingUri = null
            }

            override fun toggleMonitoring(enable: Boolean) {
                if (enable && !hasNotificationPermission(context)) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    return
                }
                scope.launch {
                    preferences.setMonitoringEnabled(enable)
                    if (enable) AutoWelcomeService.start(context) else AutoWelcomeService.stop(context)
                }
            }

            override fun stopPlayback() {
                stopAll()
                playbackStatus = null
            }

            override fun requestBatteryExemption() = openBatteryOptimizationSettings(context)

            override fun togglePreview(uri: String, label: String) {
                val wasPlaying = previewingUri == uri
                stopAll()
                if (wasPlaying) {
                    playbackStatus = null
                    return
                }
                val s = currentSettings
                previewingUri = uri
                isPreviewPlaying = true
                playbackStatus = "กำลังฟัง: $label"
                previewPlayer.playSequence(
                    sources = listOf(SoundResolver.source(uri, BuiltInSounds.DefaultWelcome)),
                    volume = s.volume,
                    audioMode = s.audioMode,
                    onComplete = {
                        if (previewingUri == uri) {
                            isPreviewPlaying = false
                            previewingUri = null
                            playbackStatus = null
                        }
                    },
                    onError = { err ->
                        isPreviewPlaying = false
                        previewingUri = null
                        playbackStatus = "เล่นไม่ได้: $err"
                    },
                )
            }

            override fun simulateConnect() {
                stopAll()
                simulationJob = scope.launch { runConnectSimulation() }
            }

            private suspend fun runConnectSimulation() {
                val s = currentSettings
                simBootLogs = listOf("[OK] PROJECTION LINKED (SIM)")
                val steps = (s.delaySeconds * 10f).roundToInt().coerceAtLeast(0)
                for (remaining in steps downTo 1) {
                    playbackStatus = "จำลองต่อรถ… รอ ${"%.1f".format(remaining / 10f)} วินาที"
                    delay(100L)
                }

                if (s.skipDuringCall && CarContextHelper.isCallActive(context)) {
                    simBootLogs = simBootLogs + "[SKIP] Active call detected"
                    playbackStatus = "ข้าม เพราะกำลังคุยโทรศัพท์"
                    return
                }

                val battery = CarContextHelper.getBatteryStatus(context)
                val isLowBattery = s.lowBatteryWarningEnabled &&
                    battery.levelPercent <= s.lowBatteryThreshold &&
                    !battery.isCharging
                simBootLogs = simBootLogs + if (isLowBattery) {
                    "[WARN] POWER CRITICAL: ${battery.levelPercent}%"
                } else {
                    "[OK] POWER LEVEL: ${battery.levelPercent}%"
                }

                isPreviewPlaying = true
                try {
                    if (isLowBattery) {
                        val warning = WelcomeSequence.lowBattery(s)
                        simBootLogs = simBootLogs + "[WARN] ALERT: ${warning.label}"
                        playbackStatus = "แบตต่ำ ${battery.levelPercent}% · ${warning.label}"
                        previewPlayer.playSequenceAndAwait(warning.sources, s.volume, s.audioMode)
                        if (s.ttsBriefingEnabled) {
                            previewTts.speakAndAwait(
                                text = "Warning! Power critical. Battery at ${battery.levelPercent} percent.",
                                pitch = s.ttsPitch,
                                speechRate = s.ttsSpeechRate,
                                audioMode = s.audioMode,
                            )
                        }
                    } else {
                        val connected = CarContextHelper.getConnectedAudioBluetoothAddresses(context)
                        val matchedCar = s.carProfiles.firstOrNull { it.deviceAddress in connected }
                        val plan = WelcomeSequence.welcome(s, CarContextHelper.currentTimeSlot(), matchedCar)
                        simBootLogs = simBootLogs + plan.logLines + "[OK] AUDIO ROUTING READY" + "[OK] SYSTEM ALL GREEN"
                        playbackStatus = "กำลังเล่น: ${plan.label}"
                        previewPlayer.playSequenceAndAwait(plan.sources, s.volume, s.audioMode)

                        if (s.ttsBriefingEnabled && s.ttsTemplate.isNotBlank()) {
                            val spoken = CarContextHelper.formatTtsTemplate(s.ttsTemplate, battery.levelPercent)
                            simBootLogs = simBootLogs + "[OK] TTS BRIEFING"
                            playbackStatus = "พูด: $spoken"
                            previewTts.speakAndAwait(
                                text = spoken,
                                pitch = s.ttsPitch,
                                speechRate = s.ttsSpeechRate,
                                audioMode = s.audioMode,
                            )
                        }
                    }
                    if (s.autoResumeMedia) {
                        simBootLogs = simBootLogs + "[OK] MEDIA RESUME READY (AUTO ON CAR)"
                    }
                    playbackStatus = null
                } finally {
                    isPreviewPlaying = false
                }
            }

            override fun simulateDisconnect() {
                stopAll()
                simulationJob = scope.launch {
                    val s = currentSettings
                    val plan = WelcomeSequence.shutdown(s)
                    simBootLogs = listOf("[OK] LINK TERMINATED (SIM)", "[OK] SYSTEM SHUTTING DOWN")
                    if (!s.shutdownSoundEnabled) {
                        simBootLogs = simBootLogs + "[SKIP] Shutdown sound is off"
                    }
                    playbackStatus = "ปิดระบบ: ${plan.label}"
                    isPreviewPlaying = true
                    try {
                        previewPlayer.playSequenceAndAwait(plan.sources, s.volume, s.audioMode)
                        playbackStatus = null
                    } finally {
                        isPreviewPlaying = false
                    }
                }
            }

            override fun testTts() {
                stopAll()
                simulationJob = scope.launch {
                    val s = currentSettings
                    val battery = CarContextHelper.getBatteryStatus(context)
                    val text = CarContextHelper.formatTtsTemplate(s.ttsTemplate, battery.levelPercent)
                    isPreviewPlaying = true
                    playbackStatus = "พูด: $text"
                    simBootLogs = listOf("[OK] TTS ENGINE ONLINE", "[OK] SPEAKING BRIEFING")
                    try {
                        val ok = previewTts.speakAndAwait(
                            text = text,
                            pitch = s.ttsPitch,
                            speechRate = s.ttsSpeechRate,
                            audioMode = s.audioMode,
                        )
                        playbackStatus = if (ok) null else "เครื่องนี้ไม่มีเสียงพูด (TTS)"
                    } finally {
                        isPreviewPlaying = false
                    }
                }
            }

            override fun addSoundFiles() = audioPickerLauncher.launch(arrayOf("audio/*"))

            override fun removeSound(uri: String) {
                if (previewingUri == uri) stopPlayback()
                scope.launch { preferences.removeSound(uri) }
            }

            override fun setWelcomeSound(uri: String?) {
                scope.launch { preferences.selectSound(uri) }
            }

            override fun setRandomMode(enabled: Boolean) {
                scope.launch { preferences.setRandomMode(enabled) }
            }

            override fun setBootSfxEnabled(enabled: Boolean) {
                scope.launch { preferences.setBootSfxEnabled(enabled) }
            }

            override fun setBootSfx(uri: String?) {
                scope.launch { preferences.setBootSfxUri(uri) }
            }

            override fun setShutdownEnabled(enabled: Boolean) {
                scope.launch { preferences.setShutdownSoundEnabled(enabled) }
            }

            override fun setShutdownSound(uri: String?) {
                scope.launch { preferences.setShutdownSoundUri(uri) }
            }

            override fun setLowBatteryEnabled(enabled: Boolean) {
                scope.launch { preferences.setLowBatteryWarningEnabled(enabled) }
            }

            override fun setLowBatterySound(uri: String?) {
                scope.launch { preferences.setLowBatterySoundUri(uri) }
            }

            override fun setLowBatteryThreshold(percent: Int) {
                scope.launch { preferences.setLowBatteryThreshold(percent) }
            }

            override fun setTimeOfDayEnabled(enabled: Boolean) {
                scope.launch { preferences.setTimeOfDayEnabled(enabled) }
            }

            override fun setTimeSlotSound(slot: TimeSlot, uri: String?) {
                scope.launch { preferences.setTimeSlotSound(slot, uri) }
            }

            override fun setTtsEnabled(enabled: Boolean) {
                scope.launch { preferences.setTtsBriefingEnabled(enabled) }
            }

            override fun setTtsTemplate(template: String) {
                scope.launch { preferences.setTtsTemplate(template) }
            }

            override fun setTtsPitch(pitch: Float) {
                scope.launch { preferences.setTtsPitch(pitch) }
            }

            override fun setTtsSpeed(speed: Float) {
                scope.launch { preferences.setTtsSpeechRate(speed) }
            }

            override fun setSkipDuringCall(enabled: Boolean) {
                scope.launch { preferences.setSkipDuringCall(enabled) }
            }

            override fun setAutoResumeMedia(enabled: Boolean) {
                scope.launch { preferences.setAutoResumeMedia(enabled) }
            }

            override fun requestPairedCars(): List<PairedBluetoothDevice>? {
                if (CarContextHelper.hasBluetoothConnectPermission(context)) {
                    return CarContextHelper.getPairedBluetoothDevices(context)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    bluetoothPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                }
                return null
            }

            override fun saveCarProfile(profile: CarProfile) {
                scope.launch { preferences.upsertCarProfile(profile) }
            }

            override fun removeCarProfile(address: String) {
                scope.launch { preferences.removeCarProfile(address) }
            }

            override fun setDelay(seconds: Float) {
                scope.launch { preferences.setDelaySeconds(seconds) }
            }

            override fun setVolume(volume: Float) {
                scope.launch { preferences.setVolume(volume) }
            }

            override fun setCooldown(seconds: Int) {
                scope.launch { preferences.setCooldownSeconds(seconds) }
            }

            override fun setAudioMode(mode: AudioStreamMode) {
                scope.launch { preferences.setAudioMode(mode) }
            }

            override fun setAutoStartOnBoot(enabled: Boolean) {
                scope.launch { preferences.setAutoStartOnBoot(enabled) }
            }
        }
    }

    val isBusy = isPreviewPlaying || simulationJob?.isActive == true
    val status = StatusState(
        isServiceRunning = isServiceRunning,
        monitoringEnabled = settings.monitoringEnabled,
        link = when (connectionType) {
            CarConnection.CONNECTION_TYPE_PROJECTION -> LinkState.PROJECTION
            CarConnection.CONNECTION_TYPE_NATIVE -> LinkState.NATIVE
            else -> LinkState.DISCONNECTED
        },
        lastEvent = lastEvent,
        bootLogLines = simBootLogs.ifEmpty { serviceBootLogs },
        isBatteryExempt = isBatteryExempt,
    )
    val playback = PlaybackState(
        status = playbackStatus ?: if (serviceAudioPlaying) "กำลังเล่นเสียงในรถ" else null,
        isBusy = isBusy || serviceAudioPlaying,
        isWaveActive = isBusy || serviceAudioPlaying,
        previewingUri = previewingUri,
    )

    AutoWelcomeApp(
        settings = settings,
        status = status,
        playback = playback,
        actions = actions,
    )
}

private fun hasNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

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
        context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    }
}

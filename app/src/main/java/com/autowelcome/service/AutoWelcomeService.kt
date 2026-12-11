package com.autowelcome.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.SystemClock
import androidx.car.app.connection.CarConnection
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.autowelcome.MainActivity
import com.autowelcome.R
import com.autowelcome.audio.AudioSource
import com.autowelcome.audio.WelcomeAudioPlayer
import com.autowelcome.audio.WelcomeTtsSpeaker
import com.autowelcome.car.CarContextHelper
import com.autowelcome.data.AppPreferences
import com.autowelcome.data.AppSettings
import com.autowelcome.data.TimeSlot
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

class AutoWelcomeService : LifecycleService() {

    private lateinit var preferences: AppPreferences
    private lateinit var audioPlayer: WelcomeAudioPlayer
    private lateinit var ttsSpeaker: WelcomeTtsSpeaker

    private var previousConnectionType: Int? = null
    private var pendingPlayJob: Job? = null
    private var shutdownJob: Job? = null
    private var lastPlayedElapsedMs: Long = 0L

    private val connectedAclAddresses = ConcurrentHashMap.newKeySet<String>()

    private val bluetoothReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(context: Context, intent: Intent) {
            val device = IntentCompat.getParcelableExtra(
                intent,
                BluetoothDevice.EXTRA_DEVICE,
                BluetoothDevice::class.java,
            ) ?: return
            val address = device.address ?: return
            when (intent.action) {
                BluetoothDevice.ACTION_ACL_CONNECTED -> connectedAclAddresses.add(address)
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> connectedAclAddresses.remove(address)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        preferences = AppPreferences(applicationContext)
        audioPlayer = WelcomeAudioPlayer(applicationContext)
        ttsSpeaker = WelcomeTtsSpeaker(applicationContext)

        registerBluetoothMonitor()
        createNotificationChannel()
        startAsForeground(CarConnection.CONNECTION_TYPE_NOT_CONNECTED)
        _isRunning.value = true

        CarConnection(this).type.observe(this) { connectionType ->
            handleConnectionChange(connectionType)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        if (intent?.action == ACTION_STOP) {
            lifecycleScope.launch {
                preferences.setMonitoringEnabled(false)
                stopSelf()
            }
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        pendingPlayJob?.cancel()
        shutdownJob?.cancel()
        audioPlayer.stop()
        ttsSpeaker.shutdown()
        try {
            unregisterReceiver(bluetoothReceiver)
        } catch (_: IllegalArgumentException) {
            // Receiver was not registered.
        }
        _isAudioPlaying.value = false
        _isRunning.value = false
        _connectionType.value = CarConnection.CONNECTION_TYPE_NOT_CONNECTED
        super.onDestroy()
    }

    private fun registerBluetoothMonitor() {
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        }
        ContextCompat.registerReceiver(
            this,
            bluetoothReceiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED,
        )
    }

    private fun handleConnectionChange(type: Int) {
        val prev = previousConnectionType
        previousConnectionType = type
        _connectionType.value = type
        updateNotification(type)

        if (type == CarConnection.CONNECTION_TYPE_PROJECTION) {
            if (prev != CarConnection.CONNECTION_TYPE_PROJECTION) {
                shutdownJob?.cancel()
                onAndroidAutoConnected()
            }
        } else {
            pendingPlayJob?.cancel()
            pendingPlayJob = null
            if (prev == CarConnection.CONNECTION_TYPE_PROJECTION) {
                onAndroidAutoDisconnected()
            }
        }
    }

    private fun onAndroidAutoConnected() {
        pendingPlayJob?.cancel()
        pendingPlayJob = lifecycleScope.launch {
            val settings = preferences.settingsFlow.first()

            if (settings.skipDuringCall && CarContextHelper.isCallActive(this@AutoWelcomeService)) {
                appendBootLog("[SKIP] Active call detected")
                _lastEventText.value = "${timestamp()} Skipped (call in progress)"
                return@launch
            }

            val now = SystemClock.elapsedRealtime()
            val cooldownMs = settings.cooldownSeconds * 1000L
            if (lastPlayedElapsedMs != 0L && (now - lastPlayedElapsedMs) < cooldownMs) {
                val remainingSec = ((cooldownMs - (now - lastPlayedElapsedMs)) / 1000L).coerceAtLeast(1L)
                appendBootLog("[SKIP] Cooldown active (${remainingSec}s)")
                _lastEventText.value = "${timestamp()} Cooldown active (${remainingSec}s left)"
                return@launch
            }

            _bootLogLines.value = emptyList()
            appendBootLog("[OK] PROJECTION LINKED")

            val delayMs = (settings.delaySeconds * 1000f).toLong().coerceAtLeast(0L)
            _lastEventText.value = "${timestamp()} Connected — waiting ${"%.1f".format(settings.delaySeconds)}s"
            delay(delayMs)

            if (_connectionType.value != CarConnection.CONNECTION_TYPE_PROJECTION) {
                return@launch
            }
            if (settings.skipDuringCall && CarContextHelper.isCallActive(this@AutoWelcomeService)) {
                appendBootLog("[SKIP] Active call detected")
                _lastEventText.value = "${timestamp()} Skipped (call in progress)"
                return@launch
            }

            val battery = CarContextHelper.getBatteryStatus(this@AutoWelcomeService)
            val isLowBattery = settings.lowBatteryWarningEnabled &&
                battery.levelPercent <= settings.lowBatteryThreshold &&
                !battery.isCharging

            if (isLowBattery) {
                appendBootLog("[WARN] POWER CRITICAL: ${battery.levelPercent}%")
            } else {
                appendBootLog("[OK] POWER LEVEL: ${battery.levelPercent}%")
            }

            lastPlayedElapsedMs = SystemClock.elapsedRealtime()

            try {
                _isAudioPlaying.value = true

                if (isLowBattery) {
                    val warningSource = settings.lowBatterySoundUri?.let { AudioSource.ContentUri(it) }
                        ?: AudioSource.RawRes(R.raw.default_warning_chime)
                    val warningName = findSoundName(settings, settings.lowBatterySoundUri)
                        ?: "Default Warning Chime"
                    appendBootLog("[WARN] ALERT: $warningName")
                    _lastEventText.value = "${timestamp()} Low battery alert (${battery.levelPercent}%)"

                    val result = audioPlayer.playSequenceAndAwait(
                        sources = listOf(warningSource),
                        volume = settings.volume,
                        audioMode = settings.audioMode,
                    )
                    if (result.isFailure) {
                        appendBootLog("[WARN] Audio error: ${result.exceptionOrNull()?.message}")
                    }

                    if (settings.ttsBriefingEnabled) {
                        val warningSpeech = "Warning! Power critical. Battery at ${battery.levelPercent} percent."
                        ttsSpeaker.speakAndAwait(
                            text = warningSpeech,
                            pitch = settings.ttsPitch,
                            speechRate = settings.ttsSpeechRate,
                            audioMode = settings.audioMode,
                        )
                    }
                } else {
                    val (sources, label) = resolveNormalSequence(settings)
                    appendBootLog("[OK] AUDIO ROUTING READY")
                    appendBootLog("[OK] SYSTEM ALL GREEN")
                    _lastEventText.value = "${timestamp()} Playing: $label"

                    val result = audioPlayer.playSequenceAndAwait(
                        sources = sources,
                        volume = settings.volume,
                        audioMode = settings.audioMode,
                    )
                    if (result.isFailure) {
                        val err = result.exceptionOrNull()?.message ?: "Playback failed"
                        appendBootLog("[WARN] $err")
                        _lastEventText.value = "${timestamp()} Error: $err"
                    } else {
                        _lastEventText.value = "${timestamp()} Played: $label"
                    }

                    if (settings.ttsBriefingEnabled && settings.ttsTemplate.isNotBlank()) {
                        val spoken = CarContextHelper.formatTtsTemplate(
                            template = settings.ttsTemplate,
                            batteryPercent = battery.levelPercent,
                        )
                        appendBootLog("[OK] TTS BRIEFING")
                        ttsSpeaker.speakAndAwait(
                            text = spoken,
                            pitch = settings.ttsPitch,
                            speechRate = settings.ttsSpeechRate,
                            audioMode = settings.audioMode,
                        )
                    }
                }

                if (settings.autoResumeMedia) {
                    delay(350L)
                    CarContextHelper.dispatchMediaPlay(this@AutoWelcomeService)
                    appendBootLog("[OK] MEDIA RESUME SENT")
                }
            } finally {
                _isAudioPlaying.value = false
            }
        }
    }

    private fun onAndroidAutoDisconnected() {
        _lastEventText.value = "${timestamp()} Android Auto disconnected"
        shutdownJob?.cancel()
        shutdownJob = lifecycleScope.launch {
            val settings = preferences.settingsFlow.first()
            if (!settings.shutdownSoundEnabled) return@launch
            if (settings.skipDuringCall && CarContextHelper.isCallActive(this@AutoWelcomeService)) {
                appendBootLog("[SKIP] Shutdown sound skipped (in call)")
                return@launch
            }

            appendBootLog("[OK] LINK TERMINATED")
            appendBootLog("[OK] SYSTEM SHUTTING DOWN")

            val source = settings.shutdownSoundUri?.let { AudioSource.ContentUri(it) }
                ?: AudioSource.RawRes(R.raw.default_shutdown_chime)
            val label = findSoundName(settings, settings.shutdownSoundUri) ?: "Default Shutdown Chime"
            _lastEventText.value = "${timestamp()} Shutdown: $label"

            try {
                _isAudioPlaying.value = true
                audioPlayer.playSequenceAndAwait(
                    sources = listOf(source),
                    volume = settings.volume,
                    audioMode = settings.audioMode,
                )
            } finally {
                _isAudioPlaying.value = false
            }
        }
    }

    private suspend fun resolveNormalSequence(settings: AppSettings): Pair<List<AudioSource>, String> {
        val sources = mutableListOf<AudioSource>()
        var bootSource: AudioSource? = null

        if (settings.bootSfxEnabled) {
            bootSource = settings.bootSfxUri?.let { AudioSource.ContentUri(it) }
                ?: AudioSource.RawRes(R.raw.default_scifi_chime)
            sources.add(bootSource)
            appendBootLog("[OK] BOOT SFX ARMED")
        }

        val connectedBt = connectedAclAddresses.toSet() +
            CarContextHelper.getConnectedAudioBluetoothAddresses(this@AutoWelcomeService)
        val matchedCar = settings.carProfiles.firstOrNull { it.deviceAddress in connectedBt }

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

        when {
            matchedCar != null -> {
                mainUri = matchedCar.soundUri
                mainLabel = findSoundName(settings, matchedCar.soundUri) ?: matchedCar.deviceName
                appendBootLog("[OK] CAR PROFILE: ${matchedCar.deviceName}")
            }

            timeSlotUri != null -> {
                mainUri = timeSlotUri
                val slot = CarContextHelper.currentTimeSlot()
                mainLabel = findSoundName(settings, timeSlotUri) ?: slot.label
                appendBootLog("[OK] TIME SLOT: ${slot.label.uppercase(Locale.US)}")
            }

            settings.sounds.isNotEmpty() -> {
                val item = if (settings.randomMode) {
                    settings.sounds.random()
                } else {
                    settings.sounds.firstOrNull { it.uri == settings.selectedSoundUri }
                        ?: settings.sounds.first()
                }
                mainUri = item.uri
                mainLabel = item.name
            }

            else -> {
                mainUri = null
                mainLabel = "Default Sci-Fi Chime"
            }
        }

        val mainSource: AudioSource = mainUri?.let { AudioSource.ContentUri(it) }
            ?: AudioSource.RawRes(R.raw.default_scifi_chime)

        val duplicateDefault = bootSource is AudioSource.RawRes &&
            mainSource is AudioSource.RawRes &&
            bootSource.resId == mainSource.resId

        if (!duplicateDefault) {
            sources.add(mainSource)
        }

        return sources to mainLabel
    }

    private fun findSoundName(settings: AppSettings, uri: String?): String? {
        if (uri == null) return null
        return settings.sounds.firstOrNull { it.uri == uri }?.name
    }

    private fun appendBootLog(line: String) {
        _bootLogLines.value = (_bootLogLines.value + line).takeLast(12)
    }

    private fun startAsForeground(type: Int) {
        val notification = buildNotification(type)
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
    }

    private fun updateNotification(type: Int) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification(type))
    }

    private fun buildNotification(type: Int): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, AutoWelcomeService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val statusText = when (type) {
            CarConnection.CONNECTION_TYPE_PROJECTION -> "Android Auto connected (Projection)"
            CarConnection.CONNECTION_TYPE_NATIVE -> "Automotive OS detected"
            else -> "Standby — waiting for Android Auto"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("AutoWelcome Active")
            .setContentText(statusText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent)
            .addAction(0, "Stop", stopIntent)
            .build()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "AutoWelcome Background Monitor",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Keeps AutoWelcome ready to play your greeting when Android Auto connects."
            setShowBadge(false)
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    private fun timestamp(): String {
        return SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
    }

    companion object {
        private const val CHANNEL_ID = "auto_welcome_channel"
        private const val NOTIFICATION_ID = 1001
        private const val ACTION_STOP = "com.autowelcome.action.STOP"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        private val _connectionType = MutableStateFlow(CarConnection.CONNECTION_TYPE_NOT_CONNECTED)
        val connectionType: StateFlow<Int> = _connectionType.asStateFlow()

        private val _lastEventText = MutableStateFlow<String?>(null)
        val lastEventText: StateFlow<String?> = _lastEventText.asStateFlow()

        private val _isAudioPlaying = MutableStateFlow(false)
        val isAudioPlaying: StateFlow<Boolean> = _isAudioPlaying.asStateFlow()

        private val _bootLogLines = MutableStateFlow<List<String>>(emptyList())
        val bootLogLines: StateFlow<List<String>> = _bootLogLines.asStateFlow()

        fun start(context: Context) {
            val intent = Intent(context, AutoWelcomeService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, AutoWelcomeService::class.java))
        }
    }
}

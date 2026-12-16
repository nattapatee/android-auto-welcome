package com.autowelcome.ui

import com.autowelcome.audio.BuiltInSound
import com.autowelcome.audio.SoundCategory
import com.autowelcome.car.PairedBluetoothDevice
import com.autowelcome.data.AudioStreamMode
import com.autowelcome.data.CarProfile
import com.autowelcome.data.TimeSlot

/** Android Auto link as the UI sees it (keeps screens free of Android APIs). */
enum class LinkState { DISCONNECTED, PROJECTION, NATIVE }

data class StatusState(
    val isServiceRunning: Boolean = false,
    val monitoringEnabled: Boolean = false,
    val link: LinkState = LinkState.DISCONNECTED,
    val lastEvent: String? = null,
    val bootLogLines: List<String> = emptyList(),
    val isBatteryExempt: Boolean = true,
) {
    val isOnline: Boolean get() = isServiceRunning && monitoringEnabled
}

data class PlaybackState(
    val status: String? = null,
    val isBusy: Boolean = false,
    val isWaveActive: Boolean = false,
    /** URI of the sound being previewed from a list, so its row can show "stop". */
    val previewingUri: String? = null,
)

/** Everything the sound picker sheet needs to open for one slot. */
data class PickerRequest(
    val title: String,
    val category: SoundCategory,
    val currentUri: String?,
    val defaultSound: BuiltInSound?,
    val noneOptionLabel: String? = null,
    val onSelect: (String?) -> Unit,
)

/** User actions. MainActivity implements these against preferences and players. */
interface AppActions {
    fun toggleMonitoring(enable: Boolean)
    fun simulateConnect()
    fun simulateDisconnect()
    fun stopPlayback()
    fun requestBatteryExemption()

    /** Plays [uri] (built-in or user file); calling again for the same URI stops it. */
    fun togglePreview(uri: String, label: String)
    fun addSoundFiles()
    fun removeSound(uri: String)

    fun setWelcomeSound(uri: String?)
    fun setRandomMode(enabled: Boolean)
    fun setBootSfxEnabled(enabled: Boolean)
    fun setBootSfx(uri: String?)
    fun setShutdownEnabled(enabled: Boolean)
    fun setShutdownSound(uri: String?)
    fun setLowBatteryEnabled(enabled: Boolean)
    fun setLowBatterySound(uri: String?)
    fun setLowBatteryThreshold(percent: Int)

    fun setTimeOfDayEnabled(enabled: Boolean)
    fun setTimeSlotSound(slot: TimeSlot, uri: String?)

    fun setTtsEnabled(enabled: Boolean)
    fun setTtsTemplate(template: String)
    fun setTtsPitch(pitch: Float)
    fun setTtsSpeed(speed: Float)
    fun testTts()

    fun setSkipDuringCall(enabled: Boolean)
    fun setAutoResumeMedia(enabled: Boolean)
    /** Returns paired devices, or null when a permission prompt was shown instead. */
    fun requestPairedCars(): List<PairedBluetoothDevice>?
    fun saveCarProfile(profile: CarProfile)
    fun removeCarProfile(address: String)

    fun setDelay(seconds: Float)
    fun setVolume(volume: Float)
    fun setCooldown(seconds: Int)
    fun setAudioMode(mode: AudioStreamMode)
    fun setAutoStartOnBoot(enabled: Boolean)
}

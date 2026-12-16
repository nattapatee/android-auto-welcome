package com.autowelcome.audio

import com.autowelcome.data.AppSettings
import com.autowelcome.data.CarProfile
import com.autowelcome.data.TimeSlot
import java.util.Locale

/** What will play, and the log lines that explain why. */
data class PlannedAudio(
    val sources: List<AudioSource>,
    val label: String,
    val logLines: List<String> = emptyList(),
)

/**
 * Decides which sounds play for each event. Shared by the background service
 * and the in-app simulation so both always agree.
 */
object WelcomeSequence {

    fun welcome(
        settings: AppSettings,
        timeSlot: TimeSlot,
        matchedCar: CarProfile?,
    ): PlannedAudio {
        val sources = mutableListOf<AudioSource>()
        val log = mutableListOf<String>()

        var bootSource: AudioSource? = null
        if (settings.bootSfxEnabled) {
            bootSource = SoundResolver.source(settings.bootSfxUri, BuiltInSounds.DefaultWelcome)
            sources.add(bootSource)
            log.add("[OK] BOOT SFX ARMED")
        }

        val timeSlotUri = if (settings.timeOfDayEnabled) slotUri(settings, timeSlot) else null

        val mainUri: String?
        val mainLabel: String
        when {
            matchedCar != null -> {
                mainUri = matchedCar.soundUri
                mainLabel = SoundResolver.name(matchedCar.soundUri, settings.sounds) ?: matchedCar.deviceName
                log.add("[OK] CAR PROFILE: ${matchedCar.deviceName}")
            }

            timeSlotUri != null -> {
                mainUri = timeSlotUri
                mainLabel = SoundResolver.name(timeSlotUri, settings.sounds) ?: timeSlot.label
                log.add("[OK] TIME SLOT: ${timeSlot.label.uppercase(Locale.US)}")
            }

            settings.randomMode && settings.sounds.size >= 2 -> {
                val item = settings.sounds.random()
                mainUri = item.uri
                mainLabel = item.name
                log.add("[OK] RANDOM PICK")
            }

            else -> {
                mainUri = settings.selectedSoundUri
                mainLabel = SoundResolver.nameOr(mainUri, settings.sounds, BuiltInSounds.DefaultWelcome)
            }
        }

        val mainSource = SoundResolver.source(mainUri, BuiltInSounds.DefaultWelcome)
        // Don't play the very same built-in twice in a row.
        val duplicate = bootSource is AudioSource.RawRes &&
            mainSource is AudioSource.RawRes &&
            bootSource.resId == mainSource.resId
        if (!duplicate) sources.add(mainSource)

        return PlannedAudio(sources = sources, label = mainLabel, logLines = log)
    }

    fun lowBattery(settings: AppSettings): PlannedAudio {
        val uri = settings.lowBatterySoundUri
        return PlannedAudio(
            sources = listOf(SoundResolver.source(uri, BuiltInSounds.DefaultWarning)),
            label = SoundResolver.nameOr(uri, settings.sounds, BuiltInSounds.DefaultWarning),
        )
    }

    fun shutdown(settings: AppSettings): PlannedAudio {
        val uri = settings.shutdownSoundUri
        return PlannedAudio(
            sources = listOf(SoundResolver.source(uri, BuiltInSounds.DefaultShutdown)),
            label = SoundResolver.nameOr(uri, settings.sounds, BuiltInSounds.DefaultShutdown),
        )
    }

    fun slotUri(settings: AppSettings, slot: TimeSlot): String? = when (slot) {
        TimeSlot.MORNING -> settings.morningSoundUri
        TimeSlot.AFTERNOON -> settings.afternoonSoundUri
        TimeSlot.NIGHT -> settings.nightSoundUri
    }
}

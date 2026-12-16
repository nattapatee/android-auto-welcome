package com.autowelcome.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.autowelcome.audio.BuiltInSounds
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "auto_welcome_prefs")

data class SoundItem(
    val uri: String,
    val name: String,
)

enum class AudioStreamMode(val label: String, val description: String) {
    NAVIGATION_GUIDANCE(
        label = "Navigation / Duck Music",
        description = "หรี่เสียงเพลงในรถชั่วคราวแล้วพูดแทรก (แนะนำ)",
    ),
    MEDIA(
        label = "Media",
        description = "เล่นผ่านช่องทาง Media ปกติ",
    ),
}

enum class TimeSlot(val label: String, val hoursLabel: String) {
    MORNING("Morning", "05:00–11:59"),
    AFTERNOON("Afternoon", "12:00–17:59"),
    NIGHT("Night", "18:00–04:59"),
}

data class CarProfile(
    val deviceAddress: String,
    val deviceName: String,
    val soundUri: String,
)

data class AppSettings(
    val monitoringEnabled: Boolean = false,
    val autoStartOnBoot: Boolean = true,
    val delaySeconds: Float = 2.5f,
    val cooldownSeconds: Int = 30,
    val volume: Float = 1.0f,
    val randomMode: Boolean = false,
    val audioMode: AudioStreamMode = AudioStreamMode.NAVIGATION_GUIDANCE,
    val sounds: List<SoundItem> = emptyList(),
    val selectedSoundUri: String? = null,
    val bootSfxEnabled: Boolean = false,
    val bootSfxUri: String? = null,
    val shutdownSoundEnabled: Boolean = false,
    val shutdownSoundUri: String? = null,
    val timeOfDayEnabled: Boolean = false,
    val morningSoundUri: String? = null,
    val afternoonSoundUri: String? = null,
    val nightSoundUri: String? = null,
    val ttsBriefingEnabled: Boolean = false,
    val ttsTemplate: String = "Battery at {battery} percent. All systems green.",
    val ttsPitch: Float = 0.85f,
    val ttsSpeechRate: Float = 1.0f,
    val lowBatteryWarningEnabled: Boolean = true,
    val lowBatteryThreshold: Int = 20,
    val lowBatterySoundUri: String? = null,
    val skipDuringCall: Boolean = true,
    val autoResumeMedia: Boolean = false,
    val carProfiles: List<CarProfile> = emptyList(),
)

class AppPreferences(private val context: Context) {

    private object Keys {
        val MONITORING_ENABLED = booleanPreferencesKey("monitoring_enabled")
        val AUTO_START_ON_BOOT = booleanPreferencesKey("auto_start_on_boot")
        val DELAY_SECONDS = floatPreferencesKey("delay_seconds")
        val COOLDOWN_SECONDS = intPreferencesKey("cooldown_seconds")
        val VOLUME = floatPreferencesKey("volume")
        val RANDOM_MODE = booleanPreferencesKey("random_mode")
        val AUDIO_MODE = stringPreferencesKey("audio_mode")
        val SOUNDS_JSON = stringPreferencesKey("sounds_json")
        val SELECTED_SOUND_URI = stringPreferencesKey("selected_sound_uri")

        val BOOT_SFX_ENABLED = booleanPreferencesKey("boot_sfx_enabled")
        val BOOT_SFX_URI = stringPreferencesKey("boot_sfx_uri")
        val SHUTDOWN_SOUND_ENABLED = booleanPreferencesKey("shutdown_sound_enabled")
        val SHUTDOWN_SOUND_URI = stringPreferencesKey("shutdown_sound_uri")

        val TIME_OF_DAY_ENABLED = booleanPreferencesKey("time_of_day_enabled")
        val MORNING_SOUND_URI = stringPreferencesKey("morning_sound_uri")
        val AFTERNOON_SOUND_URI = stringPreferencesKey("afternoon_sound_uri")
        val NIGHT_SOUND_URI = stringPreferencesKey("night_sound_uri")

        val TTS_BRIEFING_ENABLED = booleanPreferencesKey("tts_briefing_enabled")
        val TTS_TEMPLATE = stringPreferencesKey("tts_template")
        val TTS_PITCH = floatPreferencesKey("tts_pitch")
        val TTS_SPEECH_RATE = floatPreferencesKey("tts_speech_rate")

        val LOW_BATTERY_WARNING_ENABLED = booleanPreferencesKey("low_battery_warning_enabled")
        val LOW_BATTERY_THRESHOLD = intPreferencesKey("low_battery_threshold")
        val LOW_BATTERY_SOUND_URI = stringPreferencesKey("low_battery_sound_uri")

        val SKIP_DURING_CALL = booleanPreferencesKey("skip_during_call")
        val AUTO_RESUME_MEDIA = booleanPreferencesKey("auto_resume_media")
        val CAR_PROFILES_JSON = stringPreferencesKey("car_profiles_json")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val sounds = decodeSounds(prefs[Keys.SOUNDS_JSON])
        val userUris = sounds.mapTo(HashSet()) { it.uri }
        // A stored URI is usable when it is one of the user's files or a built-in sound.
        val isValid: (String) -> Boolean = { it in userUris || BuiltInSounds.isBuiltIn(it) }
        val audioModeName = prefs[Keys.AUDIO_MODE]
        val audioMode = AudioStreamMode.entries.firstOrNull { it.name == audioModeName }
            ?: AudioStreamMode.NAVIGATION_GUIDANCE
        val selectedUri = prefs[Keys.SELECTED_SOUND_URI]?.takeIf(isValid)
            ?: sounds.firstOrNull()?.uri

        val carProfiles = decodeCarProfiles(prefs[Keys.CAR_PROFILES_JSON])
            .filter { isValid(it.soundUri) }

        AppSettings(
            monitoringEnabled = prefs[Keys.MONITORING_ENABLED] ?: false,
            autoStartOnBoot = prefs[Keys.AUTO_START_ON_BOOT] ?: true,
            delaySeconds = (prefs[Keys.DELAY_SECONDS] ?: 2.5f).coerceIn(0f, 8f),
            cooldownSeconds = (prefs[Keys.COOLDOWN_SECONDS] ?: 30).coerceIn(0, 120),
            volume = (prefs[Keys.VOLUME] ?: 1.0f).coerceIn(0.1f, 1.0f),
            randomMode = prefs[Keys.RANDOM_MODE] ?: false,
            audioMode = audioMode,
            sounds = sounds,
            selectedSoundUri = selectedUri,
            bootSfxEnabled = prefs[Keys.BOOT_SFX_ENABLED] ?: false,
            bootSfxUri = prefs[Keys.BOOT_SFX_URI]?.takeIf(isValid),
            shutdownSoundEnabled = prefs[Keys.SHUTDOWN_SOUND_ENABLED] ?: false,
            shutdownSoundUri = prefs[Keys.SHUTDOWN_SOUND_URI]?.takeIf(isValid),
            timeOfDayEnabled = prefs[Keys.TIME_OF_DAY_ENABLED] ?: false,
            morningSoundUri = prefs[Keys.MORNING_SOUND_URI]?.takeIf(isValid),
            afternoonSoundUri = prefs[Keys.AFTERNOON_SOUND_URI]?.takeIf(isValid),
            nightSoundUri = prefs[Keys.NIGHT_SOUND_URI]?.takeIf(isValid),
            ttsBriefingEnabled = prefs[Keys.TTS_BRIEFING_ENABLED] ?: false,
            ttsTemplate = prefs[Keys.TTS_TEMPLATE]
                ?: "Battery at {battery} percent. All systems green.",
            ttsPitch = (prefs[Keys.TTS_PITCH] ?: 0.85f).coerceIn(0.5f, 1.5f),
            ttsSpeechRate = (prefs[Keys.TTS_SPEECH_RATE] ?: 1.0f).coerceIn(0.6f, 1.5f),
            lowBatteryWarningEnabled = prefs[Keys.LOW_BATTERY_WARNING_ENABLED] ?: true,
            lowBatteryThreshold = (prefs[Keys.LOW_BATTERY_THRESHOLD] ?: 20).coerceIn(10, 35),
            lowBatterySoundUri = prefs[Keys.LOW_BATTERY_SOUND_URI]?.takeIf(isValid),
            skipDuringCall = prefs[Keys.SKIP_DURING_CALL] ?: true,
            autoResumeMedia = prefs[Keys.AUTO_RESUME_MEDIA] ?: false,
            carProfiles = carProfiles,
        )
    }

    suspend fun setMonitoringEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.MONITORING_ENABLED] = enabled }
    }

    suspend fun setAutoStartOnBoot(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_START_ON_BOOT] = enabled }
    }

    suspend fun setDelaySeconds(seconds: Float) {
        context.dataStore.edit { it[Keys.DELAY_SECONDS] = seconds.coerceIn(0f, 8f) }
    }

    suspend fun setCooldownSeconds(seconds: Int) {
        context.dataStore.edit { it[Keys.COOLDOWN_SECONDS] = seconds.coerceIn(0, 120) }
    }

    suspend fun setVolume(volume: Float) {
        context.dataStore.edit { it[Keys.VOLUME] = volume.coerceIn(0.1f, 1.0f) }
    }

    suspend fun setRandomMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.RANDOM_MODE] = enabled }
    }

    suspend fun setAudioMode(mode: AudioStreamMode) {
        context.dataStore.edit { it[Keys.AUDIO_MODE] = mode.name }
    }

    suspend fun setBootSfxEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BOOT_SFX_ENABLED] = enabled }
    }

    suspend fun setBootSfxUri(uri: String?) {
        setOptionalUri(Keys.BOOT_SFX_URI, uri)
    }

    suspend fun setShutdownSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHUTDOWN_SOUND_ENABLED] = enabled }
    }

    suspend fun setShutdownSoundUri(uri: String?) {
        setOptionalUri(Keys.SHUTDOWN_SOUND_URI, uri)
    }

    suspend fun setTimeOfDayEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TIME_OF_DAY_ENABLED] = enabled }
    }

    suspend fun setTimeSlotSound(slot: TimeSlot, uri: String?) {
        val key = when (slot) {
            TimeSlot.MORNING -> Keys.MORNING_SOUND_URI
            TimeSlot.AFTERNOON -> Keys.AFTERNOON_SOUND_URI
            TimeSlot.NIGHT -> Keys.NIGHT_SOUND_URI
        }
        setOptionalUri(key, uri)
    }

    suspend fun setTtsBriefingEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TTS_BRIEFING_ENABLED] = enabled }
    }

    suspend fun setTtsTemplate(template: String) {
        context.dataStore.edit { it[Keys.TTS_TEMPLATE] = template }
    }

    suspend fun setTtsPitch(pitch: Float) {
        context.dataStore.edit { it[Keys.TTS_PITCH] = pitch.coerceIn(0.5f, 1.5f) }
    }

    suspend fun setTtsSpeechRate(rate: Float) {
        context.dataStore.edit { it[Keys.TTS_SPEECH_RATE] = rate.coerceIn(0.6f, 1.5f) }
    }

    suspend fun setLowBatteryWarningEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LOW_BATTERY_WARNING_ENABLED] = enabled }
    }

    suspend fun setLowBatteryThreshold(percent: Int) {
        context.dataStore.edit { it[Keys.LOW_BATTERY_THRESHOLD] = percent.coerceIn(10, 35) }
    }

    suspend fun setLowBatterySoundUri(uri: String?) {
        setOptionalUri(Keys.LOW_BATTERY_SOUND_URI, uri)
    }

    suspend fun setSkipDuringCall(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SKIP_DURING_CALL] = enabled }
    }

    suspend fun setAutoResumeMedia(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_RESUME_MEDIA] = enabled }
    }

    suspend fun upsertCarProfile(profile: CarProfile) {
        context.dataStore.edit { prefs ->
            val current = decodeCarProfiles(prefs[Keys.CAR_PROFILES_JSON])
                .filterNot { it.deviceAddress == profile.deviceAddress }
                .toMutableList()
            current.add(profile)
            prefs[Keys.CAR_PROFILES_JSON] = encodeCarProfiles(current)
        }
    }

    suspend fun removeCarProfile(deviceAddress: String) {
        context.dataStore.edit { prefs ->
            val updated = decodeCarProfiles(prefs[Keys.CAR_PROFILES_JSON])
                .filterNot { it.deviceAddress == deviceAddress }
            prefs[Keys.CAR_PROFILES_JSON] = encodeCarProfiles(updated)
        }
    }

    suspend fun addSounds(newItems: List<SoundItem>) {
        if (newItems.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = decodeSounds(prefs[Keys.SOUNDS_JSON]).toMutableList()
            for (item in newItems) {
                if (current.none { it.uri == item.uri }) {
                    current.add(item)
                }
            }
            prefs[Keys.SOUNDS_JSON] = encodeSounds(current)
            val currentSelected = prefs[Keys.SELECTED_SOUND_URI]
            val keepCurrent = currentSelected != null &&
                (BuiltInSounds.isBuiltIn(currentSelected) || current.any { it.uri == currentSelected })
            if (!keepCurrent) {
                prefs[Keys.SELECTED_SOUND_URI] = current.first().uri
            }
        }
    }

    suspend fun removeSound(uri: String) {
        context.dataStore.edit { prefs ->
            val updated = decodeSounds(prefs[Keys.SOUNDS_JSON]).filterNot { it.uri == uri }
            prefs[Keys.SOUNDS_JSON] = encodeSounds(updated)
            if (prefs[Keys.SELECTED_SOUND_URI] == uri) {
                val nextUri = updated.firstOrNull()?.uri
                if (nextUri != null) {
                    prefs[Keys.SELECTED_SOUND_URI] = nextUri
                } else {
                    prefs.remove(Keys.SELECTED_SOUND_URI)
                }
            }
            val optionalUriKeys = listOf(
                Keys.BOOT_SFX_URI,
                Keys.SHUTDOWN_SOUND_URI,
                Keys.MORNING_SOUND_URI,
                Keys.AFTERNOON_SOUND_URI,
                Keys.NIGHT_SOUND_URI,
                Keys.LOW_BATTERY_SOUND_URI,
            )
            for (key in optionalUriKeys) {
                if (prefs[key] == uri) {
                    prefs.remove(key)
                }
            }
            val remainingProfiles = decodeCarProfiles(prefs[Keys.CAR_PROFILES_JSON])
                .filterNot { it.soundUri == uri }
            prefs[Keys.CAR_PROFILES_JSON] = encodeCarProfiles(remainingProfiles)
        }
    }

    suspend fun selectSound(uri: String?) {
        setOptionalUri(Keys.SELECTED_SOUND_URI, uri)
    }

    private suspend fun setOptionalUri(key: Preferences.Key<String>, uri: String?) {
        context.dataStore.edit { prefs ->
            if (uri == null) {
                prefs.remove(key)
            } else {
                prefs[key] = uri
            }
        }
    }

    private fun encodeSounds(sounds: List<SoundItem>): String {
        val array = JSONArray()
        for (item in sounds) {
            val obj = JSONObject()
            obj.put("uri", item.uri)
            obj.put("name", item.name)
            array.put(obj)
        }
        return array.toString()
    }

    private fun decodeSounds(raw: String?): List<SoundItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val uri = obj.optString("uri")
                    val name = obj.optString("name")
                    if (uri.isNotBlank() && name.isNotBlank()) {
                        add(SoundItem(uri = uri, name = name))
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeCarProfiles(profiles: List<CarProfile>): String {
        val array = JSONArray()
        for (profile in profiles) {
            val obj = JSONObject()
            obj.put("address", profile.deviceAddress)
            obj.put("name", profile.deviceName)
            obj.put("uri", profile.soundUri)
            array.put(obj)
        }
        return array.toString()
    }

    private fun decodeCarProfiles(raw: String?): List<CarProfile> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val address = obj.optString("address")
                    val name = obj.optString("name")
                    val uri = obj.optString("uri")
                    if (address.isNotBlank() && name.isNotBlank() && uri.isNotBlank()) {
                        add(CarProfile(deviceAddress = address, deviceName = name, soundUri = uri))
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

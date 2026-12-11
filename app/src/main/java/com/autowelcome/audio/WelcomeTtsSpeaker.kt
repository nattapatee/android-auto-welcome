package com.autowelcome.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.autowelcome.data.AudioStreamMode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume

class WelcomeTtsSpeaker(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var tts: TextToSpeech? = null
    private var initReady: Boolean = false
    private var focusRequest: AudioFocusRequest? = null

    suspend fun speakAndAwait(
        text: String,
        pitch: Float,
        speechRate: Float,
        audioMode: AudioStreamMode,
    ): Boolean {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return false

        val engine = ensureInitialized() ?: return false
        val attributes = buildAudioAttributes(audioMode)
        val newFocusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(attributes)
            .setAcceptsDelayedFocusGain(false)
            .build()

        audioManager.requestAudioFocus(newFocusRequest)
        focusRequest = newFocusRequest

        return try {
            withTimeoutOrNull(15_000L) {
                suspendCancellableCoroutine { cont ->
                    val utteranceId = "aw_${UUID.randomUUID()}"
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(id: String?) {}

                        override fun onDone(id: String?) {
                            if (id == utteranceId && cont.isActive) {
                                cont.resume(true)
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(id: String?) {
                            if (id == utteranceId && cont.isActive) {
                                cont.resume(false)
                            }
                        }

                        override fun onError(id: String?, errorCode: Int) {
                            if (id == utteranceId && cont.isActive) {
                                cont.resume(false)
                            }
                        }
                    })

                    cont.invokeOnCancellation {
                        engine.stop()
                    }

                    engine.setAudioAttributes(attributes)
                    engine.setPitch(pitch.coerceIn(0.5f, 1.5f))
                    engine.setSpeechRate(speechRate.coerceIn(0.6f, 1.5f))

                    val params = Bundle().apply {
                        putInt(
                            TextToSpeech.Engine.KEY_PARAM_STREAM,
                            if (audioMode == AudioStreamMode.NAVIGATION_GUIDANCE) {
                                AudioManager.STREAM_NOTIFICATION
                            } else {
                                AudioManager.STREAM_MUSIC
                            },
                        )
                    }
                    val result = engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
                    if (result != TextToSpeech.SUCCESS && cont.isActive) {
                        cont.resume(false)
                    }
                }
            } ?: false
        } finally {
            abandonFocus()
        }
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (_: Exception) {
            // Ignore stop errors.
        }
        abandonFocus()
    }

    fun shutdown() {
        stop()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
            // Ignore shutdown errors.
        }
        tts = null
        initReady = false
    }

    private suspend fun ensureInitialized(): TextToSpeech? {
        if (initReady && tts != null) return tts

        return withTimeoutOrNull(4_000L) {
            withContext(Dispatchers.Main) {
                if (initReady && tts != null) return@withContext tts

                val deferred = CompletableDeferred<Boolean>()
                lateinit var instance: TextToSpeech
                instance = TextToSpeech(context.applicationContext) { status ->
                    if (status == TextToSpeech.SUCCESS) {
                        val langResult = instance.setLanguage(Locale.US)
                        if (langResult == TextToSpeech.LANG_MISSING_DATA ||
                            langResult == TextToSpeech.LANG_NOT_SUPPORTED
                        ) {
                            instance.language = Locale.getDefault()
                        }
                        deferred.complete(true)
                    } else {
                        deferred.complete(false)
                    }
                }
                val ok = deferred.await()
                if (ok) {
                    tts = instance
                    initReady = true
                    instance
                } else {
                    try {
                        instance.shutdown()
                    } catch (_: Exception) {
                    }
                    null
                }
            }
        }
    }

    private fun abandonFocus() {
        focusRequest?.let { req ->
            try {
                audioManager.abandonAudioFocusRequest(req)
            } catch (_: Exception) {
                // Ignore audio focus errors.
            }
        }
        focusRequest = null
    }

    private fun buildAudioAttributes(audioMode: AudioStreamMode): AudioAttributes {
        return when (audioMode) {
            AudioStreamMode.NAVIGATION_GUIDANCE -> AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()

            AudioStreamMode.MEDIA -> AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        }
    }
}

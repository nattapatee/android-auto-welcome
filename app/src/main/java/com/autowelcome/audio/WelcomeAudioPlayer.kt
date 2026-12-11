package com.autowelcome.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import com.autowelcome.R
import com.autowelcome.data.AudioStreamMode
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

sealed class AudioSource {
    data class ContentUri(val uri: String) : AudioSource()
    data class RawRes(val resId: Int) : AudioSource()
}

class WelcomeAudioPlayer(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var mediaPlayer: MediaPlayer? = null
    private var focusRequest: AudioFocusRequest? = null
    private var sequenceToken: Long = 0L

    fun play(
        uriString: String?,
        volume: Float,
        audioMode: AudioStreamMode,
        onComplete: () -> Unit = {},
        onError: (String) -> Unit = {},
    ) {
        val source = if (uriString != null) {
            AudioSource.ContentUri(uriString)
        } else {
            AudioSource.RawRes(R.raw.default_scifi_chime)
        }
        playSequence(
            sources = listOf(source),
            volume = volume,
            audioMode = audioMode,
            onComplete = onComplete,
            onError = onError,
        )
    }

    @Synchronized
    fun playSequence(
        sources: List<AudioSource>,
        volume: Float,
        audioMode: AudioStreamMode,
        onComplete: () -> Unit = {},
        onError: (String) -> Unit = {},
    ) {
        stop()

        if (sources.isEmpty()) {
            onComplete()
            return
        }

        val token = ++sequenceToken
        val attributes = buildAudioAttributes(audioMode)
        val newFocusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(attributes)
            .setAcceptsDelayedFocusGain(false)
            .setOnAudioFocusChangeListener { change ->
                if (change == AudioManager.AUDIOFOCUS_LOSS ||
                    change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
                ) {
                    stop()
                }
            }
            .build()

        audioManager.requestAudioFocus(newFocusRequest)
        focusRequest = newFocusRequest

        playStep(
            sources = sources,
            index = 0,
            token = token,
            volume = volume.coerceIn(0.05f, 1.0f),
            attributes = attributes,
            onComplete = onComplete,
            onError = onError,
        )
    }

    suspend fun playSequenceAndAwait(
        sources: List<AudioSource>,
        volume: Float,
        audioMode: AudioStreamMode,
    ): Result<Unit> = suspendCancellableCoroutine { cont ->
        cont.invokeOnCancellation {
            stop()
        }
        playSequence(
            sources = sources,
            volume = volume,
            audioMode = audioMode,
            onComplete = {
                if (cont.isActive) {
                    cont.resume(Result.success(Unit))
                }
            },
            onError = { err ->
                if (cont.isActive) {
                    cont.resume(Result.failure(IllegalStateException(err)))
                }
            },
        )
    }

    @Synchronized
    private fun playStep(
        sources: List<AudioSource>,
        index: Int,
        token: Long,
        volume: Float,
        attributes: AudioAttributes,
        onComplete: () -> Unit,
        onError: (String) -> Unit,
    ) {
        if (token != sequenceToken) return
        if (index >= sources.size) {
            stop()
            onComplete()
            return
        }

        releaseMediaPlayerOnly()

        val source = sources[index]
        val player = MediaPlayer()
        mediaPlayer = player

        try {
            player.setAudioAttributes(attributes)
            when (source) {
                is AudioSource.ContentUri -> {
                    player.setDataSource(context, Uri.parse(source.uri))
                }

                is AudioSource.RawRes -> {
                    context.resources.openRawResourceFd(source.resId).use { afd ->
                        player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    }
                }
            }
            player.setVolume(volume, volume)
            player.setOnPreparedListener { mp ->
                if (token == sequenceToken) {
                    mp.start()
                }
            }
            player.setOnCompletionListener {
                playStep(
                    sources = sources,
                    index = index + 1,
                    token = token,
                    volume = volume,
                    attributes = attributes,
                    onComplete = onComplete,
                    onError = onError,
                )
            }
            player.setOnErrorListener { _, what, extra ->
                stop()
                onError("Playback error ($what/$extra)")
                true
            }
            player.prepareAsync()
        } catch (e: Exception) {
            stop()
            onError(e.message ?: "Unable to play audio")
        }
    }

    @Synchronized
    fun stop() {
        sequenceToken++
        releaseMediaPlayerOnly()

        focusRequest?.let { req ->
            try {
                audioManager.abandonAudioFocusRequest(req)
            } catch (_: Exception) {
                // Ignore audio focus errors.
            }
        }
        focusRequest = null
    }

    private fun releaseMediaPlayerOnly() {
        mediaPlayer?.let { player ->
            try {
                if (player.isPlaying) {
                    player.stop()
                }
            } catch (_: IllegalStateException) {
                // Ignore if player was not started yet.
            }
            try {
                player.release()
            } catch (_: Exception) {
                // Ignore release errors.
            }
        }
        mediaPlayer = null
    }

    private fun buildAudioAttributes(audioMode: AudioStreamMode): AudioAttributes {
        return when (audioMode) {
            AudioStreamMode.NAVIGATION_GUIDANCE -> AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()

            AudioStreamMode.MEDIA -> AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
        }
    }
}

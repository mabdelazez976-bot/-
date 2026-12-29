package com.example.audio

import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.ToneGenerator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AudioPlaybackState(
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val currentSurah: Int? = null,
    val currentAyah: Int? = null,
    val errorMessage: String? = null
)

class QuranAudioPlayer {
    private var mediaPlayer: MediaPlayer? = null
    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    fun playAyah(
        url: String,
        surahNumber: Int,
        ayahNumber: Int,
        onCompleted: (() -> Unit)? = null
    ) {
        stop()
        _state.value = AudioPlaybackState(
            isPlaying = false,
            isLoading = true,
            currentSurah = surahNumber,
            currentAyah = ayahNumber,
            errorMessage = null
        )

        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(url)
                setOnPreparedListener {
                    it.start()
                    _state.value = _state.value.copy(isLoading = false, isPlaying = true)
                }
                setOnCompletionListener {
                    _state.value = _state.value.copy(isPlaying = false, isLoading = false)
                    onCompleted?.invoke()
                }
                setOnErrorListener { _, _, _ ->
                    _state.value = AudioPlaybackState(
                        isPlaying = false,
                        isLoading = false,
                        errorMessage = "تعذر تشغيل التلاوة — تأكد من اتصال الإنترنت"
                    )
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (_: Exception) {
            _state.value = AudioPlaybackState(
                errorMessage = "تعذر تشغيل التلاوة حالياً"
            )
        }
    }

    fun playGentleAlertPreview() {
        runCatching {
            val toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 60)
            toneGen.startTone(ToneGenerator.TONE_PROP_BEEP2, 320)
        }
    }

    fun stop() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.reset()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        _state.value = AudioPlaybackState()
    }
}

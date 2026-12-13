package com.example.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.SeedData
import com.example.data.SfxType
import com.example.data.VoiceProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Handles real Android TextToSpeech playback (Bengali/English/Hindi),
 * uploaded audio file playback (MP3/WAV/M4A), and synthesized PCM SFX + BGM!
 */
class AudioEngine(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var mediaPlayer: MediaPlayer? = null
    private var bgmJob: Job? = null
    private var talkAnimJob: Job? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _talkAmplitude = MutableStateFlow(0f)
    val talkAmplitude: StateFlow<Float> = _talkAmplitude.asStateFlow()

    private val _bgmPlaying = MutableStateFlow(false)
    val bgmPlaying: StateFlow<Boolean> = _bgmPlaying.asStateFlow()

    private val _ttsAvailable = MutableStateFlow(true)
    val ttsAvailable: StateFlow<Boolean> = _ttsAvailable.asStateFlow()

    init {
        initTts()
    }

    private fun initTts() {
        runCatching {
            tts = TextToSpeech(appContext) { status ->
                ttsReady = status == TextToSpeech.SUCCESS
                _ttsAvailable.value = ttsReady
                if (ttsReady) {
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _isSpeaking.value = true
                            startLipSyncPulse()
                        }

                        override fun onDone(utteranceId: String?) {
                            _isSpeaking.value = false
                            stopLipSyncPulse()
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _isSpeaking.value = false
                            stopLipSyncPulse()
                        }
                    })
                }
            }
        }.onFailure {
            Log.w("AudioEngine", "TTS init failed", it)
            _ttsAvailable.value = false
        }
    }

    fun speakVoice(voice: VoiceProfile, text: String) {
        if (text.isBlank()) return
        stopSpeech()
        val engine = tts
        if (engine != null && ttsReady) {
            val locale = Locale.forLanguageTag(voice.language.localeTag)
            val availability = engine.isLanguageAvailable(locale)
            if (availability >= TextToSpeech.LANG_AVAILABLE) {
                engine.language = locale
            } else if (voice.language.code == "bn") {
                val bnIn = Locale.forLanguageTag("bn-IN")
                if (engine.isLanguageAvailable(bnIn) >= TextToSpeech.LANG_AVAILABLE) {
                    engine.language = bnIn
                }
            }
            engine.setPitch(voice.pitch.coerceIn(0.55f, 1.8f))
            engine.setSpeechRate(voice.rate.coerceIn(0.6f, 1.6f))
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
        } else {
            // Still animate lip sync cadence gently when TTS engine is missing on emulator
            _isSpeaking.value = true
            startLipSyncPulse()
            scope.launch {
                val estMs = (text.length * 65L).coerceIn(1800L, 6500L)
                delay(estMs)
                _isSpeaking.value = false
                stopLipSyncPulse()
            }
        }
    }

    fun speakSceneDialogue(voiceId: String, dialogue: String) {
        val voice = SeedData.voiceById(voiceId)
        speakVoice(voice, dialogue)
    }

    fun stopSpeech() {
        runCatching { tts?.stop() }
        _isSpeaking.value = false
        stopLipSyncPulse()
    }

    fun playUploadedAudio(uri: Uri, onComplete: () -> Unit = {}) {
        stopUploadedAudio()
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(appContext, uri)
                setOnCompletionListener {
                    _isSpeaking.value = false
                    stopLipSyncPulse()
                    onComplete()
                }
                prepare()
                start()
            }
            mediaPlayer = mp
            _isSpeaking.value = true
            startLipSyncPulse()
        }.onFailure {
            Log.w("AudioEngine", "Failed to play uploaded audio", it)
            onComplete()
        }
    }

    fun stopUploadedAudio() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }

    fun getUploadedAudioPositionMs(): Long = runCatching { mediaPlayer?.currentPosition?.toLong() ?: 0L }.getOrDefault(0L)

    fun toggleBgm(enable: Boolean, volume: Float = 0.25f) {
        _bgmPlaying.value = enable
        bgmJob?.cancel()
        if (!enable) return
        bgmJob = scope.launch {
            val melody = floatArrayOf(261.63f, 329.63f, 392.00f, 329.63f, 293.66f, 349.23f, 440.00f, 392.00f)
            var idx = 0
            while (isActive && _bgmPlaying.value) {
                playTonePcm(
                    freqStart = melody[idx % melody.size],
                    freqEnd = melody[idx % melody.size],
                    durationMs = 340,
                    volume = (volume * 0.35f).coerceIn(0.03f, 0.25f),
                )
                idx++
                delay(420)
            }
        }
    }

    fun playSfx(type: SfxType) {
        if (type == SfxType.NONE) return
        scope.launch {
            when (type) {
                SfxType.POP -> playTonePcm(340f, 820f, 180, 0.38f)
                SfxType.BOING -> {
                    playTonePcm(170f, 540f, 160, 0.40f)
                    playTonePcm(540f, 200f, 210, 0.34f)
                }
                SfxType.WIN -> {
                    listOf(523.25f, 659.25f, 783.99f, 1046.5f).forEach { freq ->
                        playTonePcm(freq, freq, 140, 0.32f)
                    }
                }
                SfxType.WHOOSH -> playTonePcm(120f, 620f, 240, 0.26f)
                SfxType.LAUGH -> {
                    listOf(440f, 520f, 470f, 550f).forEach { f ->
                        playTonePcm(f, f * 0.9f, 100, 0.25f)
                        delay(30)
                    }
                }
                SfxType.NONE -> Unit
            }
        }
    }

    private fun startLipSyncPulse() {
        talkAnimJob?.cancel()
        talkAnimJob = scope.launch {
            var phase = 0f
            while (isActive && _isSpeaking.value) {
                phase += 0.55f
                _talkAmplitude.value = (0.45f + 0.55f * kotlin.math.abs(sin(phase))).coerceIn(0f, 1f)
                delay(55)
            }
            _talkAmplitude.value = 0f
        }
    }

    private fun stopLipSyncPulse() {
        talkAnimJob?.cancel()
        _talkAmplitude.value = 0f
    }

    private fun playTonePcm(freqStart: Float, freqEnd: Float, durationMs: Int, volume: Float) {
        val sampleRate = 22050
        val count = (sampleRate * durationMs) / 1000
        if (count <= 0) return
        val samples = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = freqStart + (freqEnd - freqStart) * t
            val env = exp(-3.5 * t).toFloat()
            val sample = (sin(phase) * env * volume * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            samples[i] = sample.toShort()
            phase += 2.0 * PI * freq / sampleRate
        }
        runCatching {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(maxOf(minBuf, samples.size * 2))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep(durationMs.toLong() + 30L)
            track.release()
        }.onFailure {
            Log.w("AudioEngine", "Tone playback skipped", it)
        }
    }

    fun release() {
        stopSpeech()
        stopUploadedAudio()
        toggleBgm(false)
        runCatching { tts?.shutdown() }
        tts = null
    }
}

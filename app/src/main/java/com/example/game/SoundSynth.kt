package com.example.game

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

class SoundSynth(private val context: Context) {
    private var isSoundEnabled = true
    private var isMusicEnabled = true
    private var isVibrationEnabled = true

    private var bgmTrack: AudioTrack? = null
    private var isPlayingBgm = false
    private var bgmJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default)

    // Vibrator setup
    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    init {
        // Load settings from SharedPreferences
        val prefs = context.getSharedPreferences("SnakePrefs", Context.MODE_PRIVATE)
        isSoundEnabled = prefs.getBoolean("sound_enabled", true)
        isMusicEnabled = prefs.getBoolean("music_enabled", true)
        isVibrationEnabled = prefs.getBoolean("vibration_enabled", true)
    }

    fun updateSettings(sound: Boolean, music: Boolean, vibration: Boolean) {
        val prefs = context.getSharedPreferences("SnakePrefs", Context.MODE_PRIVATE)
        prefs.edit().apply {
            putBoolean("sound_enabled", sound)
            putBoolean("music_enabled", music)
            putBoolean("vibration_enabled", vibration)
            apply()
        }

        isSoundEnabled = sound
        isVibrationEnabled = vibration

        if (music != isMusicEnabled) {
            isMusicEnabled = music
            if (isMusicEnabled) {
                startBgm()
            } else {
                stopBgm()
            }
        }
    }

    fun isSoundOn(): Boolean = isSoundEnabled
    fun isMusicOn(): Boolean = isMusicEnabled
    fun isVibrationOn(): Boolean = isVibrationEnabled

    fun playClick() {
        if (!isSoundEnabled) return
        scope.launch {
            playToneSync(1000f, 60, 0.2f, waveType = WaveType.SQUARE)
        }
    }

    fun playEat() {
        if (!isSoundEnabled) return
        scope.launch {
            // Retro rising arpeggio
            playToneSync(523.25f, 50, 0.25f, waveType = WaveType.SQUARE) // C5
            playToneSync(659.25f, 50, 0.25f, waveType = WaveType.SQUARE) // E5
            playToneSync(783.99f, 80, 0.3f, waveType = WaveType.SQUARE)  // G5
        }
    }

    fun playGameOverSound() {
        if (!isSoundEnabled) return
        scope.launch {
            // Decending pitch dramatic slide
            val sampleRate = 22050
            val durationMs = 500
            val numSamples = durationMs * sampleRate / 1000
            val buffer = ShortArray(numSamples)
            for (i in 0 until numSamples) {
                val progress = i.toFloat() / numSamples
                val freq = 440f * (1f - progress * 0.75f) // slide from A4 down to ~110Hz
                val angle = 2.0 * Math.PI * freq * i / sampleRate
                // Mix square and triangle waves for richer retro crunch
                val sinVal = sin(angle)
                val square = if (sinVal > 0) 0.15f else -0.15f
                val triangle = (2f / Math.PI.toFloat()) * Math.asin(sinVal).toFloat() * 0.1f
                val amplitude = (1f - progress) * 0.35f // fade out
                buffer[i] = ((square + triangle) * amplitude * Short.MAX_VALUE).toInt().toShort()
            }
            try {
                val audioTrack = AudioTrack(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                    numSamples * 2,
                    AudioTrack.MODE_STATIC,
                    AudioManager.AUDIO_SESSION_ID_GENERATE
                )
                audioTrack.write(buffer, 0, numSamples)
                audioTrack.play()
                delay(durationMs.toLong() + 50)
                audioTrack.release()
            } catch (e: Exception) {
                Log.e("SoundSynth", "Error playing game over sound", e)
            }
        }
    }

    fun vibrate() {
        if (!isVibrationEnabled) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(150, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(150)
            }
        } catch (e: Exception) {
            Log.e("SoundSynth", "Error playing vibration", e)
        }
    }

    fun startBgm() {
        if (!isMusicEnabled || isPlayingBgm) return
        isPlayingBgm = true
        bgmJob = scope.launch {
            val sampleRate = 11025
            // Classic looped retro baseline + arpeggio loop (8 bars)
            val melody = floatArrayOf(
                261.63f, 329.63f, 392.00f, 329.63f, // C major arpeggio
                293.66f, 349.23f, 440.00f, 349.23f, // D minor arpeggio
                329.63f, 392.00f, 493.88f, 392.00f, // E minor arpeggio
                349.23f, 440.00f, 523.25f, 440.00f, // F major arpeggio
                392.00f, 493.88f, 587.33f, 493.88f, // G major arpeggio
                440.00f, 523.25f, 659.25f, 523.25f, // A minor arpeggio
                349.23f, 440.00f, 523.25f, 440.00f, // F major arpeggio
                392.00f, 493.88f, 587.33f, 493.88f  // G major arpeggio
            )
            val noteDurationMs = 220
            val samplesPerNote = noteDurationMs * sampleRate / 1000
            val totalSamples = samplesPerNote * melody.size
            val buffer = ShortArray(totalSamples)

            for (noteIdx in melody.indices) {
                val freq = melody[noteIdx]
                val offset = noteIdx * samplesPerNote
                for (i in 0 until samplesPerNote) {
                    val angle = 2.0 * Math.PI * freq * i / sampleRate
                    val sinVal = sin(angle)
                    // Soft pulse wave for melody, mixed with triangle wave
                    val pulse = if (sinVal > 0.3) 0.08f else -0.08f
                    val triVal = (2f / Math.PI.toFloat()) * Math.asin(sinVal).toFloat() * 0.04f
                    val sampleVal = pulse + triVal
                    buffer[offset + i] = (sampleVal * Short.MAX_VALUE).toInt().toShort()
                }
            }

            try {
                bgmTrack = AudioTrack(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                    totalSamples * 2,
                    AudioTrack.MODE_STATIC,
                    AudioManager.AUDIO_SESSION_ID_GENERATE
                )
                bgmTrack?.let { track ->
                    track.write(buffer, 0, totalSamples)
                    track.setLoopPoints(0, totalSamples, -1) // loop forever
                    track.play()
                }
            } catch (e: Exception) {
                Log.e("SoundSynth", "Error starting BGM", e)
                isPlayingBgm = false
            }
        }
    }

    fun stopBgm() {
        isPlayingBgm = false
        bgmJob?.cancel()
        bgmJob = null
        try {
            bgmTrack?.let { track ->
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.stop()
                }
                track.release()
            }
            bgmTrack = null
        } catch (e: Exception) {
            Log.e("SoundSynth", "Error stopping BGM", e)
        }
    }

    private fun playToneSync(freq: Float, durationMs: Int, volume: Float, waveType: WaveType) {
        try {
            val sampleRate = 22050
            val numSamples = durationMs * sampleRate / 1000
            val buffer = ShortArray(numSamples)
            for (i in 0 until numSamples) {
                val angle = 2.0 * Math.PI * freq * i / sampleRate
                val rawValue = sin(angle)
                val waveValue = when (waveType) {
                    WaveType.SINE -> rawValue.toFloat()
                    WaveType.SQUARE -> if (rawValue > 0) 0.8f else -0.8f
                    WaveType.TRIANGLE -> (2f / Math.PI.toFloat()) * Math.asin(rawValue).toFloat()
                }
                // Apply a simple linear volume decay to remove pops/clicks
                val decay = 1f - (i.toFloat() / numSamples)
                buffer[i] = (waveValue * volume * decay * Short.MAX_VALUE).toInt().toShort()
            }

            val audioTrack = AudioTrack(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
                numSamples * 2,
                AudioTrack.MODE_STATIC,
                AudioManager.AUDIO_SESSION_ID_GENERATE
            )
            audioTrack.write(buffer, 0, numSamples)
            audioTrack.play()
            Thread.sleep(durationMs.toLong() + 10)
            audioTrack.release()
        } catch (e: Exception) {
            Log.e("SoundSynth", "Error in playToneSync", e)
        }
    }

    enum class WaveType {
        SINE, SQUARE, TRIANGLE
    }
}

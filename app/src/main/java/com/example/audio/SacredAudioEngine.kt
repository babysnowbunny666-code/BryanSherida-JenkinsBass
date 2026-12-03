package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

private const val TAG = "SacredAudioEngine"
private const val SAMPLE_RATE = 22050
private const val BUFFER_FRAMES = 1024

/**
 * Procedural meditative audio synthesizer producing:
 * 1) A warm, organic frame-drum heartbeat pulse
 * 2) A soft cedar-flute inspired pentatonic harmonic drone
 * Synchronized without external MP3 assets so playback works reliably offline.
 */
class SacredAudioEngine(private val scope: CoroutineScope) {

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _drumEnabled = MutableStateFlow(true)
    val drumEnabled: StateFlow<Boolean> = _drumEnabled.asStateFlow()

    private val _droneEnabled = MutableStateFlow(true)
    val droneEnabled: StateFlow<Boolean> = _droneEnabled.asStateFlow()

    private val _beatPulse = MutableStateFlow(0L)
    val beatPulse: StateFlow<Long> = _beatPulse.asStateFlow()

    private var audioJob: Job? = null
    private var currentBpm: Int = 56
    private var currentDoubleBeat: Boolean = true
    private var currentDroneHz: Float = 146.83f

    fun setDrumEnabled(enabled: Boolean) {
        _drumEnabled.value = enabled
    }

    fun setDroneEnabled(enabled: Boolean) {
        _droneEnabled.value = enabled
    }

    fun start(bpm: Int, doubleHeartbeat: Boolean, droneHz: Float) {
        currentBpm = bpm.coerceIn(40, 90)
        currentDoubleBeat = doubleHeartbeat
        currentDroneHz = droneHz.coerceIn(90f, 360f)

        if (_isPlaying.value && audioJob?.isActive == true) {
            return
        }
        stop()
        _isPlaying.value = true

        audioJob = scope.launch(Dispatchers.Default) {
            var track: AudioTrack? = null
            try {
                val minBufBytes = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                ).coerceAtLeast(BUFFER_FRAMES * 2)

                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBufBytes * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                track.play()

                val pcm = ShortArray(BUFFER_FRAMES)
                val beatPeriodSamples = (SAMPLE_RATE * 60.0 / currentBpm).toInt().coerceAtLeast(1)
                val secondaryBeatOffset = (beatPeriodSamples * 0.28).toInt()
                var sampleIndex = 0L
                var dronePhase1 = 0.0
                var dronePhase2 = 0.0
                var dronePhase3 = 0.0
                var lfoPhase = 0.0

                while (isActive && _isPlaying.value) {
                    val useDrum = _drumEnabled.value
                    val useDrone = _droneEnabled.value
                    val baseHz = currentDroneHz.toDouble()
                    val fifthHz = baseHz * 1.5
                    val octaveHz = baseHz * 2.0

                    for (i in pcm.indices) {
                        val posInBeat = (sampleIndex % beatPeriodSamples).toInt()
                        if (posInBeat == 0 && useDrum) {
                            _beatPulse.value = _beatPulse.value + 1L
                        }

                        var sample = 0.0

                        // 1. Warm frame drum synthesis
                        if (useDrum) {
                            val tMain = posInBeat.toDouble() / SAMPLE_RATE
                            if (tMain < 0.42) {
                                val pitchDrop = 62.0 + 48.0 * exp(-tMain * 26.0)
                                val env = exp(-tMain * 9.5)
                                val skinHarmonic = sin(2.0 * PI * (pitchDrop * 1.95) * tMain) * 0.22 * exp(-tMain * 18.0)
                                sample += (sin(2.0 * PI * pitchDrop * tMain) * 0.72 + skinHarmonic) * env * 0.65
                            }
                            if (currentDoubleBeat && posInBeat >= secondaryBeatOffset) {
                                val tSec = (posInBeat - secondaryBeatOffset).toDouble() / SAMPLE_RATE
                                if (tSec < 0.30) {
                                    val pitchDrop2 = 58.0 + 36.0 * exp(-tSec * 28.0)
                                    val env2 = exp(-tSec * 12.5)
                                    sample += sin(2.0 * PI * pitchDrop2 * tSec) * env2 * 0.36
                                }
                            }
                        }

                        // 2. Gentle cedar flute harmonic drone (root + fifth + soft octave)
                        if (useDrone) {
                            lfoPhase += 2.0 * PI * 0.14 / SAMPLE_RATE
                            val breathSwell = 0.78 + 0.22 * sin(lfoPhase)
                            val vibrato = 1.0 + 0.0025 * sin(lfoPhase * 18.0)

                            dronePhase1 += 2.0 * PI * (baseHz * vibrato) / SAMPLE_RATE
                            dronePhase2 += 2.0 * PI * (fifthHz * vibrato) / SAMPLE_RATE
                            dronePhase3 += 2.0 * PI * (octaveHz * vibrato) / SAMPLE_RATE

                            if (dronePhase1 > 2.0 * PI) dronePhase1 -= 2.0 * PI
                            if (dronePhase2 > 2.0 * PI) dronePhase2 -= 2.0 * PI
                            if (dronePhase3 > 2.0 * PI) dronePhase3 -= 2.0 * PI
                            if (lfoPhase > 2.0 * PI) lfoPhase -= 2.0 * PI

                            val drone = (sin(dronePhase1) * 0.55 +
                                sin(dronePhase2) * 0.25 +
                                sin(dronePhase3) * 0.12) * breathSwell
                            sample += drone * 0.22
                        }

                        val clamped = (sample * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        pcm[i] = clamped.toShort()
                        sampleIndex++
                    }

                    val written = track.write(pcm, 0, pcm.size)
                    if (written < 0) {
                        delay(20)
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Audio playback stopped: ${e.message}")
            } finally {
                try {
                    track?.pause()
                    track?.flush()
                    track?.release()
                } catch (_: Exception) {
                }
                _isPlaying.value = false
            }
        }
    }

    fun stop() {
        _isPlaying.value = false
        audioJob?.cancel()
        audioJob = null
    }
}

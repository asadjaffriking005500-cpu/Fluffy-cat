package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object CandySoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val pcmCache = ConcurrentHashMap<String, Pair<ShortArray, Long>>()

    fun playPop(enabled: Boolean) {
        if (!enabled) return
        playCached("pop") {
            listOf(523.25 to 50, 659.25 to 55)
        }
    }

    fun playMatch(enabled: Boolean, comboWave: Int = 1) {
        if (!enabled) return
        val wave = comboWave.coerceIn(1, 5)
        playCached("match_$wave") {
            val pitchBoost = 1.0 + (wave - 1) * 0.12
            listOf(
                523.25 * pitchBoost to 60,
                659.25 * pitchBoost to 60,
                783.99 * pitchBoost to 85
            )
        }
    }

    fun playSpecial(enabled: Boolean) {
        if (!enabled) return
        playCached("special") {
            listOf(
                587.33 to 50,
                783.99 to 50,
                987.77 to 60,
                1174.66 to 105
            )
        }
    }

    fun playVictory(enabled: Boolean) {
        if (!enabled) return
        playCached("victory") {
            listOf(
                523.25 to 85,
                659.25 to 85,
                783.99 to 85,
                1046.50 to 190
            )
        }
    }

    fun playInvalid(enabled: Boolean) {
        if (!enabled) return
        playCached("invalid") {
            listOf(280.0 to 65, 220.0 to 80)
        }
    }

    private fun playCached(key: String, notesProvider: () -> List<Pair<Double, Int>>) {
        scope.launch {
            try {
                val (pcm, totalMs) = pcmCache.getOrPut(key) {
                    synthesize(notesProvider())
                }
                if (pcm.isEmpty()) return@launch
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(pcm.size * 2)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                delay(totalMs + 60L)
                track.stop()
                track.release()
            } catch (_: Throwable) {
                // Ignore audio errors on headless/muted environments
            }
        }
    }

    private fun synthesize(notes: List<Pair<Double, Int>>): Pair<ShortArray, Long> {
        val totalSamples = notes.sumOf { (SAMPLE_RATE * it.second) / 1000 }
        if (totalSamples <= 0) return ShortArray(0) to 0L
        val pcm = ShortArray(totalSamples)
        var offset = 0
        for ((freq, durationMs) in notes) {
            val count = (SAMPLE_RATE * durationMs) / 1000
            for (i in 0 until count) {
                val t = i.toDouble() / SAMPLE_RATE
                val env = exp(-t * 14.0)
                val wave = sin(2.0 * PI * freq * t) * 0.28 * env
                pcm[offset + i] = (wave * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            offset += count
        }
        val totalMs = notes.sumOf { it.second }.toLong()
        return pcm to totalMs
    }

    private const val SAMPLE_RATE = 22050
}

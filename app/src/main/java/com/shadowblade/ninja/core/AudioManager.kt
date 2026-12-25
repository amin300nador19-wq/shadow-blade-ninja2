package com.shadowblade.ninja.core

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Self-contained procedural sound synthesizer using AudioTrack.
 * Generates crisp ninja action SFX with zero external audio files required.
 */
class AudioManager(private val saveManager: SaveManager) {
    private val sampleRate = 22050
    private val executor = Executors.newFixedThreadPool(3)
    private val sounds = mutableMapOf<String, ShortArray>()

    var muted: Boolean
        get() = saveManager.muted
        set(value) {
            saveManager.muted = value
        }

    init {
        buildAllSounds()
    }

    private fun buildAllSounds() {
        sounds["jump"] = synthToneSweep(0.11f, 260f, 560f, 0.32f, wave = WaveType.TRIANGLE)
        sounds["double_jump"] = synthToneSweep(0.14f, 400f, 820f, 0.34f, wave = WaveType.SINE)
        sounds["slash"] = synthSlash()
        sounds["shuriken"] = synthShuriken()
        sounds["hit"] = synthImpact(0.16f, 170f, 55f, 0.55f)
        sounds["enemy_die"] = synthImpact(0.24f, 240f, 45f, 0.52f)
        sounds["player_hurt"] = synthImpact(0.22f, 140f, 65f, 0.58f)
        sounds["coin"] = synthChime(listOf(987f, 1318f), 0.14f, 0.25f)
        sounds["scroll"] = synthChime(listOf(587f, 880f, 1174f, 1568f), 0.38f, 0.32f)
        sounds["checkpoint"] = synthChime(listOf(392f, 523f, 659f, 784f), 0.42f, 0.30f)
        sounds["boulder"] = synthRumble(0.45f, 0.42f)
        sounds["stealth"] = synthNoiseBurst(0.18f, 0.24f, lowPass = 0.25f)
        sounds["boss_roar"] = synthRumble(0.65f, 0.55f, pitchHz = 72f)
        sounds["level_clear"] = synthChime(listOf(523f, 659f, 784f, 1046f, 1318f), 0.65f, 0.34f)
        sounds["ui_click"] = synthToneSweep(0.05f, 720f, 920f, 0.18f, wave = WaveType.SINE)
    }

    fun play(name: String) {
        if (muted) return
        val pcm = sounds[name] ?: return
        executor.execute {
            try {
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
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(pcm.size * 2)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                val durationMs = (pcm.size * 1000L / sampleRate) + 40L
                Thread.sleep(durationMs)
                track.stop()
                track.release()
            } catch (_: Exception) {
                // Ignore transient AudioTrack exhaustion on rapid hits
            }
        }
    }

    fun toggleMute(): Boolean {
        muted = !muted
        if (!muted) play("ui_click")
        return muted
    }

    fun release() {
        executor.shutdownNow()
    }

    private enum class WaveType { SINE, TRIANGLE, SQUARE }

    private fun synthToneSweep(
        duration: Float,
        startHz: Float,
        endHz: Float,
        volume: Float,
        wave: WaveType
    ): ShortArray {
        val count = (duration * sampleRate).toInt()
        val data = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = (1f - t) * (1f - t)
            val s = when (wave) {
                WaveType.SINE -> sin(phase)
                WaveType.TRIANGLE -> (2.0 / PI) * kotlin.math.asin(sin(phase))
                WaveType.SQUARE -> if (sin(phase) >= 0) 1.0 else -1.0
            }
            data[i] = (s * env * volume * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return data
    }

    private fun synthSlash(): ShortArray {
        val count = (0.18f * sampleRate).toInt()
        val data = ShortArray(count)
        var lp = 0f
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val noise = Random.nextFloat() * 2f - 1f
            lp += (0.55f - t * 0.42f) * (noise - lp)
            phase += 2.0 * PI * (1200f - t * 900f) / sampleRate
            val env = sin(t * PI).toFloat() * exp(-t * 4.5f)
            val sample = (lp * 0.78f + sin(phase).toFloat() * 0.25f) * env * 0.72f
            data[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return data
    }

    private fun synthShuriken(): ShortArray {
        val count = (0.09f * sampleRate).toInt()
        val data = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            phase += 2.0 * PI * (1800f - t * 700f) / sampleRate
            val noise = (Random.nextFloat() * 2f - 1f) * 0.22f
            val env = (1f - t) * (1f - t)
            val sample = (sin(phase).toFloat() * 0.5f + noise) * env * 0.45f
            data[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return data
    }

    private fun synthImpact(duration: Float, startHz: Float, endHz: Float, volume: Float): ShortArray {
        val count = (duration * sampleRate).toInt()
        val data = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / sampleRate
            val noise = (Random.nextFloat() * 2f - 1f) * exp(-t * 10f) * 0.45f
            val env = exp(-t * 6.5f)
            val sample = (sin(phase).toFloat() * env + noise) * volume
            data[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return data
    }

    private fun synthChime(notes: List<Float>, totalDuration: Float, volume: Float): ShortArray {
        val count = (totalDuration * sampleRate).toInt()
        val data = ShortArray(count)
        val seg = count / notes.size
        for (i in 0 until count) {
            val noteIdx = (i / seg).coerceAtMost(notes.lastIndex)
            val localT = (i - noteIdx * seg).toFloat() / seg
            val freq = notes[noteIdx]
            val env = exp(-localT * 3.8f) * (1f - (i.toFloat() / count) * 0.3f)
            val s = sin(2.0 * PI * freq * i / sampleRate) * 0.75 +
                    sin(4.0 * PI * freq * i / sampleRate) * 0.25
            data[i] = (s * env * volume * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return data
    }

    private fun synthNoiseBurst(duration: Float, volume: Float, lowPass: Float): ShortArray {
        val count = (duration * sampleRate).toInt()
        val data = ShortArray(count)
        var lp = 0f
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val n = Random.nextFloat() * 2f - 1f
            lp += lowPass * (n - lp)
            val env = sin(t * PI).toFloat()
            data[i] = (lp * env * volume * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return data
    }

    private fun synthRumble(duration: Float, volume: Float, pitchHz: Float = 52f): ShortArray {
        val count = (duration * sampleRate).toInt()
        val data = ShortArray(count)
        var lp = 0f
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val n = Random.nextFloat() * 2f - 1f
            lp += 0.08f * (n - lp)
            phase += 2.0 * PI * (pitchHz + sin(t * 25f) * 8f) / sampleRate
            val env = (1f - t * 0.7f) * sin(t.coerceAtMost(0.15f) / 0.15f * PI * 0.5f).toFloat()
            val sample = (lp * 0.75f + sin(phase).toFloat() * 0.45f) * env * volume
            data[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return data
    }
}

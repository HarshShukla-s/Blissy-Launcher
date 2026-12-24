package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.runtime.staticCompositionLocalOf
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Zero-asset, ultra-low-latency mechanical sound engine inspired by Braun / Blockit hardware.
 * Synthesizes crisp PCM clicks, dial ticks, and rocker snaps into tiny cached WAVs played via SoundPool.
 */
class SoundEngine(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var enabled: Boolean = true

    private var soundPool: SoundPool? = null

    @Volatile private var clickId: Int = 0
    @Volatile private var tickId: Int = 0
    @Volatile private var openId: Int = 0
    @Volatile private var backId: Int = 0
    @Volatile private var toggleOnId: Int = 0
    @Volatile private var toggleOffId: Int = 0

    init {
        runCatching {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val pool = SoundPool.Builder()
                .setMaxStreams(6)
                .setAudioAttributes(attrs)
                .build()
            soundPool = pool

            scope.launch {
                val dir = File(appContext.cacheDir, "still_sfx").apply { mkdirs() }
                clickId = loadSynth(pool, File(dir, "click.wav")) { synthKeyClick() }
                tickId = loadSynth(pool, File(dir, "tick.wav")) { synthDialTick() }
                openId = loadSynth(pool, File(dir, "open.wav")) { synthOpenPop() }
                backId = loadSynth(pool, File(dir, "back.wav")) { synthBackSoft() }
                toggleOnId = loadSynth(pool, File(dir, "toggle_on.wav")) { synthToggle(rising = true) }
                toggleOffId = loadSynth(pool, File(dir, "toggle_off.wav")) { synthToggle(rising = false) }
            }
        }
    }

    fun playClick() = play(clickId, volume = 0.55f, rate = 1.0f)

    fun playWheelTick() = play(tickId, volume = 0.38f, rate = 1.02f)

    fun playOpen() = play(openId, volume = 0.60f, rate = 1.0f)

    fun playBack() = play(backId, volume = 0.45f, rate = 1.0f)

    fun playToggle(on: Boolean) = play(if (on) toggleOnId else toggleOffId, volume = 0.50f, rate = 1.0f)

    fun release() {
        runCatching { soundPool?.release() }
        soundPool = null
    }

    private fun play(id: Int, volume: Float, rate: Float) {
        if (!enabled || id == 0) return
        soundPool?.play(id, volume, volume, 1, 0, rate)
    }

    private fun loadSynth(pool: SoundPool, target: File, generator: () -> ShortArray): Int {
        return runCatching {
            if (!target.exists() || target.length() < 64L) {
                writeWav(target, generator(), SAMPLE_RATE)
            }
            pool.load(target.absolutePath, 1)
        }.getOrDefault(0)
    }

    private fun synthKeyClick(): ShortArray {
        val count = (SAMPLE_RATE * 0.018).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val body = sin(2.0 * PI * 760.0 * t) * exp(-t * 210.0)
            val transient = sin(2.0 * PI * 2400.0 * t) * exp(-t * 950.0) * 0.55
            val sub = sin(2.0 * PI * 210.0 * t) * exp(-t * 170.0) * 0.45
            val sample = (body * 0.65 + transient + sub) * 0.78
            (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun synthDialTick(): ShortArray {
        val count = (SAMPLE_RATE * 0.0085).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val crisp = sin(2.0 * PI * 2850.0 * t) * exp(-t * 880.0)
            val wood = sin(2.0 * PI * 1150.0 * t) * exp(-t * 520.0) * 0.45
            val sample = (crisp * 0.7 + wood) * 0.72
            (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun synthOpenPop(): ShortArray {
        val count = (SAMPLE_RATE * 0.042).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val first = sin(2.0 * PI * 580.0 * t) * exp(-t * 140.0) * 0.65
            val second = if (t >= 0.014) {
                val t2 = t - 0.014
                sin(2.0 * PI * 980.0 * t2) * exp(-t2 * 130.0) * 0.70
            } else 0.0
            val sample = (first + second) * 0.72
            (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun synthBackSoft(): ShortArray {
        val count = (SAMPLE_RATE * 0.024).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val tone = sin(2.0 * PI * 460.0 * t) * exp(-t * 190.0)
            val tap = sin(2.0 * PI * 1500.0 * t) * exp(-t * 780.0) * 0.3
            val sample = (tone * 0.75 + tap) * 0.68
            (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun synthToggle(rising: Boolean): ShortArray {
        val count = (SAMPLE_RATE * 0.030).toInt()
        val startFreq = if (rising) 640.0 else 920.0
        val endFreq = if (rising) 1180.0 else 480.0
        return ShortArray(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val progress = (i.toDouble() / count).coerceIn(0.0, 1.0)
            val freq = startFreq + (endFreq - startFreq) * progress
            val body = sin(2.0 * PI * freq * t) * exp(-t * 135.0)
            val snap = sin(2.0 * PI * 2600.0 * t) * exp(-t * 880.0) * 0.35
            val sample = (body * 0.72 + snap) * 0.70
            (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun writeWav(file: File, pcm: ShortArray, sampleRate: Int) {
        val dataSize = pcm.size * 2
        val buffer = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN)
        buffer.put("RIFF".toByteArray(Charsets.US_ASCII))
        buffer.putInt(36 + dataSize)
        buffer.put("WAVE".toByteArray(Charsets.US_ASCII))
        buffer.put("fmt ".toByteArray(Charsets.US_ASCII))
        buffer.putInt(16)
        buffer.putShort(1) // PCM
        buffer.putShort(1) // Mono
        buffer.putInt(sampleRate)
        buffer.putInt(sampleRate * 2)
        buffer.putShort(2)
        buffer.putShort(16)
        buffer.put("data".toByteArray(Charsets.US_ASCII))
        buffer.putInt(dataSize)
        for (sample in pcm) {
            buffer.putShort(sample)
        }
        FileOutputStream(file).use { it.write(buffer.array()) }
    }

    companion object {
        private const val SAMPLE_RATE = 24000
    }
}

val LocalSoundEngine = staticCompositionLocalOf<SoundEngine?> { null }

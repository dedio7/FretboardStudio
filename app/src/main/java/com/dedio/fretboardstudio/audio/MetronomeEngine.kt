package com.dedio.fretboardstudio.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Collections
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.sin
import kotlin.time.Duration.Companion.milliseconds

/**
 * Synthesized PCM clicks driven by a single-threaded clock, fully decoupled from Compose.
 * Each click uses a short-lived MODE_STATIC AudioTrack: the whole sample is queued before play(),
 * so long gaps at low BPM cannot underrun the stream and swallow the next click.
 */
open class MetronomeEngine(
    var onBeat: (Int) -> Unit = {},
    private val sampleRate: Int = 44_100,
) {
    private val clockExecutor: ExecutorService =
        Executors.newSingleThreadExecutor { Thread(it, "metronome-clock") }
    private val clockDispatcher = clockExecutor.asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + clockDispatcher)

    private val normalClickBytes = clickBytes(accent = false)
    private val accentClickBytes = clickBytes(accent = true)
    private val activeClicks = Collections.synchronizedSet(mutableSetOf<AudioTrack>())

    @Volatile private var currentBpm = MetronomeUiState.DEFAULT_BPM
    @Volatile private var currentMeter = MetronomeMeter.FOUR_FOUR
    @Volatile private var currentAccentBeat: Int? = 0

    private var beatJob: Job? = null
    @Volatile private var running = false
    private var released = false

    /** Safe to call while the clock is running; the next beat picks up the new settings. */
    open fun update(bpm: Int, meter: MetronomeMeter, accentBeat: Int?) {
        currentBpm = bpm.coerceIn(MetronomeUiState.MIN_BPM, MetronomeUiState.MAX_BPM)
        currentMeter = meter
        currentAccentBeat = accentBeat
    }

    open fun start(bpm: Int, meter: MetronomeMeter, accentBeat: Int?) {
        if (released) return
        update(bpm, meter, accentBeat)
        if (beatJob?.isActive == true) return

        stop()
        running = true
        beatJob = scope.launch {
            var nextBeatNs = System.nanoTime()
            var beat = 0
            while (isActive) {
                val beatsInBar = currentMeter.beatsPerBar
                if (beat >= beatsInBar) beat = 0
                playClick(accent = currentAccentBeat == beat)
                
                val currentBeatCopy = beat
                scope.launch {
                    delay(40.milliseconds)
                    if (running && !released) {
                        onBeat(currentBeatCopy)
                    }
                }

                beat = (beat + 1) % beatsInBar
                val intervalNs = 60_000_000_000L / currentBpm
                nextBeatNs += intervalNs
                val remainingNs = nextBeatNs - System.nanoTime()
                if (remainingNs > 0) {
                    val delayMs = ((remainingNs + 999_999L) / 1_000_000L).coerceAtLeast(1L)
                    delay(delayMs.milliseconds)
                } else {
                    // Re-anchor after a stall instead of emitting a burst of catch-up clicks.
                    nextBeatNs = System.nanoTime() + intervalNs
                    delay((intervalNs / 1_000_000L).milliseconds)
                }
            }
        }
    }

    /** Cancels the clock and cuts off any click that is still sounding. */
    open fun stop() {
        running = false
        beatJob?.cancel()
        beatJob = null
        releaseAllClicks()
    }

    open fun release() {
        if (released) return
        stop()
        scope.cancel()
        ignoreFailure { clockDispatcher.close() }
        clockExecutor.shutdownNow()
        released = true
    }

    private fun playClick(accent: Boolean) {
        if (released || !running) return
        val rawBytes = if (accent) accentClickBytes else normalClickBytes

        val minBufferSize = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        val bufferSize = maxOf(rawBytes.size, if (minBufferSize > 0) minBufferSize else rawBytes.size)
        val bytes = if (bufferSize > rawBytes.size) {
            val padded = ByteArray(bufferSize)
            System.arraycopy(rawBytes, 0, padded, 0, rawBytes.size)
            padded
        } else {
            rawBytes
        }

        val click = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(bytes.size)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
        } catch (_: Exception) {
            return
        }

        val written = try {
            click.write(bytes, 0, bytes.size)
        } catch (_: Exception) {
            ignoreFailure { click.release() }
            return
        }
        if (written < bytes.size) {
            ignoreFailure { click.release() }
            return
        }

        if (!running || released) {
            ignoreFailure { click.release() }
            return
        }
        activeClicks.add(click)
        click.play()
        val releaseAfterMs = (((rawBytes.size / 2) * 1_000L) / sampleRate) + RELEASE_MARGIN_MS
        scope.launch {
            delay(releaseAfterMs.milliseconds)
            releaseClick(click)
        }
    }

    private fun releaseClick(click: AudioTrack) {
        if (activeClicks.remove(click)) {
            ignoreFailure { click.release() }
        }
    }

    private fun releaseAllClicks() {
        synchronized(activeClicks) {
            activeClicks.forEach { click -> ignoreFailure { click.release() } }
            activeClicks.clear()
        }
    }

    private inline fun ignoreFailure(action: () -> Unit) {
        try {
            action()
        } catch (_: Throwable) {
            // AudioTrack.release can throw while the device is tearing down; nothing useful to do here.
        }
    }

    /** Short sine blip with a squared fade so there is no click at the buffer edges. */
    private fun clickBytes(accent: Boolean): ByteArray {
        val durationSeconds = if (accent) 0.070 else 0.040
        val frequency = if (accent) 2_000.0 else 1_000.0
        val amplitude = if (accent) 0.80 else 0.50
        val sampleCount = (sampleRate * durationSeconds).toInt()
        val bytes = ByteArray(sampleCount * 2)
        for (index in 0 until sampleCount) {
            val progress = index.toDouble() / sampleCount
            val envelope = (1.0 - progress) * (1.0 - progress)
            val wave = sin(2.0 * PI * frequency * (index.toDouble() / sampleRate))
            val sample = (wave * envelope * Short.MAX_VALUE * amplitude).toInt().toShort()
            bytes[index * 2] = sample.toByte()
            bytes[(index * 2) + 1] = (sample.toInt() shr 8).toByte()
        }
        return bytes
    }

    private companion object {
        const val RELEASE_MARGIN_MS = 40L
    }
}

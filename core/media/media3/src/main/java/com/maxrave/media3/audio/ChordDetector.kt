package com.maxrave.media3.audio

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.audio.TeeAudioProcessor
import com.maxrave.domain.RvxChords
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Names the major or minor chord in the audio passing by: a chroma (energy per note name) compared
 * with 24 triads. An estimate, not a transcription. Does nothing while [RvxChords] is off.
 */
@OptIn(UnstableApi::class)
class ChordDetector : TeeAudioProcessor.AudioBufferSink {
    private var channels = 2
    private var encoding = C.ENCODING_PCM_16BIT
    private var step = 4
    private var rate = 12_000f

    private val window = FloatArray(SIZE)
    private var filled = 0
    private var sum = 0f
    private var summed = 0
    private val smooth = FloatArray(12)
    private var candidate: String? = null

    private val hann = FloatArray(SIZE) { (0.5 - 0.5 * cos(2 * PI * it / (SIZE - 1))).toFloat() }
    private val real = FloatArray(SIZE)
    private val imaginary = FloatArray(SIZE)

    override fun flush(
        sampleRateHz: Int,
        channelCount: Int,
        encoding: Int,
    ) {
        channels = channelCount.coerceAtLeast(1)
        this.encoding = encoding
        step = (sampleRateHz / 12_000).coerceAtLeast(1)
        rate = sampleRateHz.toFloat() / step
        reset()
        RvxChords.chord.value = null
    }

    override fun handleBuffer(buffer: ByteBuffer) {
        // Nobody can see the chords with the app in the background, so no work is done for them then.
        if (!RvxChords.enabled.value || System.getProperty("rvx.visible") == "0") {
            if (filled > 0) reset()
            return
        }
        val data = buffer.asReadOnlyBuffer().order(ByteOrder.nativeOrder())
        val width =
            when (encoding) {
                C.ENCODING_PCM_16BIT -> 2
                C.ENCODING_PCM_FLOAT -> 4
                else -> return
            }
        while (data.remaining() >= width * channels) {
            var mono = 0f
            repeat(channels) { mono += if (width == 2) data.short / 32768f else data.float }
            sum += mono / channels
            if (++summed < step) continue
            window[filled++] = sum / step
            sum = 0f
            summed = 0
            if (filled == SIZE) {
                analyse()
                // Half overlap: about six looks a second.
                window.copyInto(window, 0, SIZE / 2, SIZE)
                filled = SIZE / 2
            }
        }
    }

    private fun reset() {
        filled = 0
        sum = 0f
        summed = 0
        smooth.fill(0f)
        candidate = null
    }

    private fun analyse() {
        var energy = 0f
        for (i in 0 until SIZE) {
            energy += window[i] * window[i]
            real[i] = window[i] * hann[i]
            imaginary[i] = 0f
        }
        if (sqrt(energy / SIZE) < 0.01f) return
        transform()
        val chroma = FloatArray(12)
        for (bin in 1 until SIZE / 2) {
            val frequency = bin * rate / SIZE
            if (frequency < 65f || frequency > 2_000f) continue
            val note = (12 * ln(frequency / 440f) / ln(2f) + 69).roundToInt()
            chroma[note % 12] += sqrt(real[bin] * real[bin] + imaginary[bin] * imaginary[bin])
        }
        for (i in 0 until 12) smooth[i] = smooth[i] * 0.7f + chroma[i] * 0.3f

        val mean = smooth.sum() / 12
        var norm = 0f
        for (value in smooth) norm += (value - mean) * (value - mean)
        if (norm <= 0f) return
        var best = 0f
        var name: String? = null
        for (root in 0 until 12) {
            for (minor in listOf(false, true)) {
                val third = if (minor) 3 else 4
                var dot = 0f
                for (note in intArrayOf(0, third, 7)) dot += smooth[(root + note) % 12] - mean
                // A triad template with its mean removed has length 1.5.
                val score = dot / (sqrt(norm) * 1.5f)
                if (score > best) {
                    best = score
                    name = NOTES[root] + if (minor) "m" else ""
                }
            }
        }
        if (best < 0.55f) return
        // Shown only once it has been heard twice in a row, so it does not flicker.
        if (name == candidate) RvxChords.chord.value = name
        candidate = name
    }

    /** In-place radix-2 FFT. */
    private fun transform() {
        var j = 0
        for (i in 1 until SIZE) {
            var bit = SIZE shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                real[i] = real[j].also { real[j] = real[i] }
                imaginary[i] = imaginary[j].also { imaginary[j] = imaginary[i] }
            }
        }
        var length = 2
        while (length <= SIZE) {
            val angle = -2 * PI / length
            val stepReal = cos(angle).toFloat()
            val stepImaginary = sin(angle).toFloat()
            var start = 0
            while (start < SIZE) {
                var wr = 1f
                var wi = 0f
                for (k in 0 until length / 2) {
                    val a = start + k
                    val b = a + length / 2
                    val tr = real[b] * wr - imaginary[b] * wi
                    val ti = real[b] * wi + imaginary[b] * wr
                    real[b] = real[a] - tr
                    imaginary[b] = imaginary[a] - ti
                    real[a] += tr
                    imaginary[a] += ti
                    val next = wr * stepReal - wi * stepImaginary
                    wi = wr * stepImaginary + wi * stepReal
                    wr = next
                }
                start += length
            }
            length = length shl 1
        }
    }

    private companion object {
        const val SIZE = 4096
        val NOTES = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
    }
}

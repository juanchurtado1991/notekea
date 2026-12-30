package app.notekea.feature.meetings.data

import kotlin.math.abs
import kotlin.math.log10

/** How loud a piece of sound looks on screen, from 0 to 1: its peak, on the scale the ear uses. */
internal object SoundLevel {
    fun of(samples: ByteArray): Float {
        val peak = (1 until samples.size step 2).maxOfOrNull { abs(sampleAt(samples, it)) } ?: 0
        return if (peak == 0) 0f else (1 + log10(peak / LOUDEST) / SHOWN_DECADES).coerceIn(0f, 1f)
    }

    private fun sampleAt(samples: ByteArray, high: Int): Int =
        (samples[high].toInt() shl Byte.SIZE_BITS) or samples[high - 1].toUByte().toInt()

    private const val LOUDEST = 32_768f

    /** 60 decibels. */
    private const val SHOWN_DECADES = 3
}

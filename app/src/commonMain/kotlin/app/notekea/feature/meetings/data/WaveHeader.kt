package app.notekea.feature.meetings.data

import app.notekea.feature.meetings.domain.SoundFrames
import okio.Buffer

/** The 44 bytes that make a track a WAV file, which any player opens. */
internal object WaveHeader {
    private const val RIFF = "RIFF"
    private const val WAVE_FORMAT = "WAVEfmt "
    private const val DATA = "data"

    const val BYTES = 44L

    fun of(soundBytes: Long): Buffer {
        val size = soundBytes.coerceAtMost(MOST_BYTES)

        return Buffer()
            .writeUtf8(RIFF)
            .writeIntLe((size + BYTES - RIFF_BYTES).toInt())
            .writeUtf8(WAVE_FORMAT)
            .writeIntLe(FORMAT_BYTES)
            .writeShortLe(PCM)
            .writeShortLe(ONE_CHANNEL)
            .writeIntLe(SoundFrames.SAMPLES_PER_SECOND)
            .writeIntLe(SoundFrames.BYTES_PER_SECOND)
            .writeShortLe(SoundFrames.BYTES_PER_SAMPLE)
            .writeShortLe(SoundFrames.BYTES_PER_SAMPLE * BITS_PER_BYTE)
            .writeUtf8(DATA)
            .writeIntLe(size.toInt())
    }

    private const val RIFF_BYTES = 8
    private const val FORMAT_BYTES = 16
    private const val PCM = 1
    private const val ONE_CHANNEL = 1
    private const val BITS_PER_BYTE = 8
    private const val MOST_BYTES = 0xFFFFFFFFL - BYTES
}

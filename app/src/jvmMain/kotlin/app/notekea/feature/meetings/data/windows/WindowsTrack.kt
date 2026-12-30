package app.notekea.feature.meetings.data.windows

import app.notekea.feature.meetings.data.SoundTrack
import app.notekea.feature.meetings.domain.MeetingVoice
import app.notekea.feature.meetings.domain.SoundFrames
import com.sun.jna.Memory
import com.sun.jna.ptr.IntByReference
import com.sun.jna.ptr.PointerByReference
import java.io.IOException

/** Windows gives nothing while nothing sounds, not even silence. */
internal class WindowsTrack(device: ComObject, voice: MeetingVoice) : SoundTrack {
    private val client = ComObject(
        device.get(ACTIVATE, ComId.CLIENT.inMemory(), WindowsSoundSystem.ANY_CONTEXT, null)
    )
    private val capture: ComObject = try {
        val loopback = if (voice == MeetingVoice.OTHERS) LOOPBACK else 0
        client.ask(INITIALIZE, SHARED, CONVERTED or GOOD_QUALITY or loopback, BUFFER_TICKS, 0L, format(), null)
        val opened = ComObject(client.get(GET_SERVICE, ComId.CAPTURE.inMemory()))
        client.ask(START)
        opened
    } catch (exception: IOException) {
        client.close()
        throw exception
    }

    override var isOpen = true
        private set

    override fun next(): ByteArray {
        Thread.sleep(PAUSE_MILLIS)

        return try {
            generateSequence(::part).fold(ByteArray(0), ByteArray::plus)
        } catch (_: SoundFailure) {
            isOpen = false
            ByteArray(0)
        }
    }

    override fun close() {
        capture.close()
        client.close()
    }

    private fun part(): ByteArray? {
        val sound = PointerByReference()
        val samples = IntByReference()
        val flags = IntByReference()
        capture.ask(GET_BUFFER, sound, samples, flags, null, null)
        if (samples.value == 0) return null

        val size = samples.value * SoundFrames.BYTES_PER_SAMPLE
        val part = if (flags.value and SILENT != 0) ByteArray(size) else sound.value.getByteArray(0, size)
        capture.ask(RELEASE_BUFFER, samples.value)
        return part
    }

    /** A WAVEFORMATEX. */
    private fun format() = Memory(FORMAT_BYTES).apply {
        clear()
        setShort(0, 1)
        setShort(CHANNELS_OFFSET, 1)
        setInt(RATE_OFFSET, SoundFrames.SAMPLES_PER_SECOND)
        setInt(BYTES_PER_SECOND_OFFSET, SoundFrames.BYTES_PER_SECOND)
        setShort(BYTES_PER_SAMPLE_OFFSET, SoundFrames.BYTES_PER_SAMPLE.toShort())
        setShort(BITS_OFFSET, Short.SIZE_BITS.toShort())
    }

    private companion object {
        // Places in the tables of IMMDevice, IAudioClient and IAudioCaptureClient.
        const val ACTIVATE = 3
        const val INITIALIZE = 3
        const val START = 10
        const val GET_SERVICE = 14
        const val GET_BUFFER = 3
        const val RELEASE_BUFFER = 4

        const val SHARED = 0
        const val LOOPBACK = 0x00020000
        const val CONVERTED = 0x80000000.toInt()
        const val GOOD_QUALITY = 0x08000000
        const val SILENT = 2

        // A second, in the 100-nanosecond ticks Windows counts with.
        const val BUFFER_TICKS = 10_000_000L
        const val PAUSE_MILLIS = 100L

        const val FORMAT_BYTES = 18L
        const val CHANNELS_OFFSET = 2L
        const val RATE_OFFSET = 4L
        const val BYTES_PER_SECOND_OFFSET = 8L
        const val BYTES_PER_SAMPLE_OFFSET = 12L
        const val BITS_OFFSET = 14L
    }
}

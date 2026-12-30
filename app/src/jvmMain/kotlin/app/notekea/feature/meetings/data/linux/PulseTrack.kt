package app.notekea.feature.meetings.data.linux

import app.notekea.feature.meetings.data.SoundTrack
import app.notekea.feature.meetings.domain.SoundFrames
import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.ptr.PointerByReference
import java.io.IOException

/**
 * The sound of one device. The server answers a device it does not have with the microphone, so the track opens
 * stopped, and starts only once the server says it is the device that was asked for.
 */
internal class PulseTrack(private val connection: PulseConnection, name: String, device: String) : SoundTrack {
    private val stream: Pointer =
        PulseLibrary.pointer(STREAM_NEW, connection.context, name, format(), null) ?: throw IOException(NOT_OPEN)

    override val isOpen: Boolean get() = PulseLibrary.int(STREAM_GET_STATE, stream) == READY

    init {
        try {
            PulseLibrary.int(STREAM_CONNECT_RECORD, stream, device, smallParts(), STOPPED or STAYS or SMALL_PARTS)
            connection.waitFor { PulseLibrary.int(STREAM_GET_STATE, stream) >= READY }

            if (!isOpen || PulseLibrary.text(STREAM_GET_DEVICE_NAME, stream) != device) {
                throw IOException(NOT_OPEN)
            }

            PulseLibrary
                .pointer(STREAM_CORK, stream, 0, null, null)
                ?.let { PulseLibrary.call(OPERATION_UNREF, it) }
        } catch (exception: IOException) {
            close()
            throw exception
        }
    }

    override fun next(): ByteArray {
        connection.turn()
        var heard = parts()
        // After a stall the server sends the parts that wait one after another, much sooner than new ones come.
        while (connection.turn(PART_MICROS / 2)) heard += parts()
        return heard
    }

    override fun close() {
        PulseLibrary.int(STREAM_DISCONNECT, stream)
        PulseLibrary.call(STREAM_UNREF, stream)
    }

    private fun parts(): ByteArray = generateSequence(::part).fold(ByteArray(0), ByteArray::plus)

    private fun part(): ByteArray? {
        val part = PointerByReference()
        val size = Memory(Native.SIZE_T_SIZE.toLong())
        PulseLibrary.int(STREAM_PEEK, stream, part, size)
        val bytes = size.getInt(0)
        if (bytes == 0) return null

        // A size without sound is a gap: silence.
        val sound = part.value?.getByteArray(0, bytes) ?: ByteArray(bytes)
        PulseLibrary.int(STREAM_DROP, stream)
        return sound
    }

    private fun format() = Memory(FORMAT_BYTES).apply {
        setInt(0, SAMPLES_16_BITS)
        setInt(RATE_OFFSET, SoundFrames.SAMPLES_PER_SECOND)
        setByte(CHANNELS_OFFSET, 1)
    }

    private fun smallParts() = Memory(PARTS_BYTES).apply {
        setMemory(0, PARTS_BYTES, SERVER_DECIDES)
        setInt(PART_SIZE_OFFSET, SoundFrames.BYTES_PER_SECOND / PARTS_PER_SECOND)
    }

    private companion object {
        const val STREAM_NEW = "pa_stream_new"
        const val STREAM_GET_STATE = "pa_stream_get_state"
        const val STREAM_CONNECT_RECORD = "pa_stream_connect_record"
        const val STREAM_GET_DEVICE_NAME = "pa_stream_get_device_name"
        const val STREAM_CORK = "pa_stream_cork"
        const val OPERATION_UNREF = "pa_operation_unref"
        const val STREAM_DISCONNECT = "pa_stream_disconnect"
        const val STREAM_UNREF = "pa_stream_unref"
        const val STREAM_PEEK = "pa_stream_peek"
        const val STREAM_DROP = "pa_stream_drop"
        const val NOT_OPEN = "The device does not open"
        const val READY = 2
        const val STOPPED = 0x0001
        const val STAYS = 0x0200
        const val SMALL_PARTS = 0x2000
        const val PARTS_PER_SECOND = 10
        const val PART_MICROS = 1_000_000 / PARTS_PER_SECOND

        // pa_sample_spec
        const val FORMAT_BYTES = 12L
        const val RATE_OFFSET = 4L
        const val CHANNELS_OFFSET = 8L
        const val SAMPLES_16_BITS = 3

        // pa_buffer_attr
        const val PARTS_BYTES = 20L
        const val PART_SIZE_OFFSET = 16L
        const val SERVER_DECIDES: Byte = -1
    }
}

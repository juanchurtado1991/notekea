package app.notekea.feature.meetings.data.macos

import app.notekea.feature.meetings.data.SoundTrack
import app.notekea.feature.meetings.domain.SoundFrames
import java.io.IOException
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.LineUnavailableException
import javax.sound.sampled.TargetDataLine

/** The sound of the device named [name], or of the one in use, as Java gives it. */
internal class MacTrack(name: String?, private val onClose: () -> Unit = {}) : SoundTrack {
    private val line: TargetDataLine = open(name)
    private val part = ByteArray(PART_BYTES)

    override val isOpen: Boolean get() = line.isOpen

    override fun next(): List<ByteArray> {
        val read = line.read(part, 0, part.size)
        return if (read > 0) listOf(part.copyOf(read)) else emptyList()
    }

    override fun close() {
        line.close()
        onClose()
    }

    private fun open(name: String?): TargetDataLine = try {
        val device = name?.let { wanted ->
            AudioSystem.getMixerInfo().firstOrNull { it.name == wanted } ?: throw IOException(NOT_OPEN)
        }

        AudioSystem.getTargetDataLine(FORMAT, device).apply {
            open(FORMAT)
            start()
        }
    } catch (exception: LineUnavailableException) {
        throw IOException(NOT_OPEN, exception)
    } catch (exception: IllegalArgumentException) {
        throw IOException(NOT_OPEN, exception)
    }

    private companion object {
        const val NOT_OPEN = "The device does not open"
        const val PART_BYTES = SoundFrames.BYTES_PER_SECOND / 10
        val FORMAT = AudioFormat(SoundFrames.SAMPLES_PER_SECOND.toFloat(), Short.SIZE_BITS, 1, true, false)
    }
}

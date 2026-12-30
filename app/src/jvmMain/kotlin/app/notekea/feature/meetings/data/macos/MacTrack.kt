package app.notekea.feature.meetings.data.macos

import app.notekea.feature.meetings.data.SoundTrack
import app.notekea.feature.meetings.domain.SoundFrames
import java.io.IOException
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.LineUnavailableException
import javax.sound.sampled.TargetDataLine

/** The sound of a device, as Java gives it. */
internal class MacTrack(private val line: TargetDataLine, private val onClose: () -> Unit = {}) : SoundTrack {
    override val isOpen: Boolean get() = line.isOpen

    // Only what is there: a device that stops giving sound would keep a longer read waiting forever.
    override fun next(): ByteArray {
        Thread.sleep(PAUSE_MILLIS)
        val heard = ByteArray(line.available())
        return heard.copyOf(line.read(heard, 0, heard.size))
    }

    override fun close() {
        line.close()
        onClose()
    }

    companion object {
        private const val NOT_OPEN = "The device does not open"
        private const val PAUSE_MILLIS = 100L
        private val FORMAT = AudioFormat(SoundFrames.SAMPLES_PER_SECOND.toFloat(), Short.SIZE_BITS, 1, true, false)

        /** The device named [name], or the one in use. */
        fun lineOf(name: String?): TargetDataLine = try {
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
    }
}

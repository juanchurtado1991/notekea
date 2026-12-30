package app.notekea.feature.meetings.data

import app.notekea.feature.meetings.domain.MeetingVoice
import java.io.IOException

/** Has a [device] to give, and says what was opened and closed. */
internal class FakeSoundSystem(var device: String?, private val failure: IOException? = null) : SoundSystem {
    val calls = mutableListOf<String>()
    var isDeviceGone = false

    override fun deviceOf(voice: MeetingVoice): String? = device

    override fun open(voice: MeetingVoice, device: String): SoundTrack {
        failure?.let { throw it }
        calls += "open $device"

        return object : SoundTrack {
            override val isOpen get() = !isDeviceGone

            override fun next() = listOf(device.encodeToByteArray())

            override fun close() {
                calls += "close $device"
            }
        }
    }

    override fun close() {
        calls += "close"
    }
}

package app.notekea.feature.meetings.data.macos

import app.notekea.feature.meetings.data.SoundSystem
import app.notekea.feature.meetings.data.SoundTrack
import app.notekea.feature.meetings.domain.MeetingVoice
import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.ptr.IntByReference
import com.sun.jna.ptr.PointerByReference
import java.io.IOException

/** macOS: a tap on what every program plays, and the microphone. */
internal class MacSoundSystem : SoundSystem {
    override fun deviceOf(voice: MeetingVoice): String? {
        val device = IntByReference()
        val kind = if (voice == MeetingVoice.OTHERS) DEFAULT_OUTPUT else DEFAULT_INPUT
        ask(SYSTEM, kind, Int.SIZE_BYTES, device.pointer)
        if (device.value == NO_DEVICE) return null

        val name = PointerByReference()
        ask(device.value, DEVICE_UID, Native.POINTER_SIZE, name.pointer)
        return MacText.read(name.value).also { MacText.release(name.value) }
    }

    override fun open(voice: MeetingVoice, device: String): SoundTrack = when (voice) {
        MeetingVoice.YOU -> MacTrack(MacTrack.lineOf(null))

        MeetingVoice.OTHERS -> MacTap().let { tap ->
            try {
                MacTrack(MacTrack.lineOf(tap.name), tap::close)
            } catch (exception: IOException) {
                tap.close()
                throw exception
            }
        }
    }

    override fun close() = Unit

    private fun ask(owner: Int, property: String, size: Int, answer: Pointer) {
        val address = Memory(ADDRESS_BYTES).apply {
            setInt(0, MacCode.of(property))
            setInt(SCOPE_OFFSET, MacCode.of(EVERYWHERE))
            setInt(ELEMENT_OFFSET, 0)
        }

        MacLibrary.AUDIO.ask(AUDIO_OBJECT_GET_PROPERTY_DATA, owner, address, 0, null, IntByReference(size), answer)
    }

    private companion object {
        const val AUDIO_OBJECT_GET_PROPERTY_DATA = "AudioObjectGetPropertyData"
        const val SYSTEM = 1
        const val NO_DEVICE = 0
        const val DEFAULT_OUTPUT = "dOut"
        const val DEFAULT_INPUT = "dIn "
        const val DEVICE_UID = "uid "
        const val EVERYWHERE = "glob"

        // AudioObjectPropertyAddress
        const val ADDRESS_BYTES = 12L
        const val SCOPE_OFFSET = 4L
        const val ELEMENT_OFFSET = 8L
    }
}

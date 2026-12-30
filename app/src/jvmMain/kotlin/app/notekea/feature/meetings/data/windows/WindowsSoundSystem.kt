package app.notekea.feature.meetings.data.windows

import app.notekea.feature.meetings.data.SoundSystem
import app.notekea.feature.meetings.data.SoundTrack
import app.notekea.feature.meetings.domain.MeetingVoice
import com.sun.jna.Pointer
import com.sun.jna.ptr.PointerByReference

/** Windows: what the speakers play, which it gives to any program, and the microphone. */
internal class WindowsSoundSystem : SoundSystem {
    // Every thread can use the objects while this is held, and a coroutine changes threads.
    private val apartment: Pointer = PointerByReference().also { WindowsSoundLibrary.ask(ENTER, it) }.value

    private val devices: ComObject = try {
        openDevices()
    } catch (exception: SoundFailure) {
        leave()
        throw exception
    }

    override fun deviceOf(voice: MeetingVoice): String? = try {
        inUse(voice).use { device ->
            val name = device.get(GET_ID)
            name.getWideString(0).also { WindowsSoundLibrary.call(FREE, name) }
        }
    } catch (exception: SoundFailure) {
        if (exception.code == SoundFailure.NO_DEVICE) null else throw exception
    }

    override fun open(voice: MeetingVoice, device: String): SoundTrack = inUse(voice).use { WindowsTrack(it, voice) }

    override fun close() {
        devices.close()
        leave()
    }

    private fun inUse(voice: MeetingVoice): ComObject = ComObject(
        devices.get(DEFAULT_DEVICE, if (voice == MeetingVoice.OTHERS) SPEAKERS else MICROPHONES, EVERYDAY)
    )

    private fun openDevices(): ComObject {
        val answer = PointerByReference()
        val name = ComId.DEVICES_CLASS.inMemory()
        WindowsSoundLibrary.ask(CREATE, name, null, ANY_CONTEXT, ComId.DEVICES.inMemory(), answer)
        return ComObject(answer.value)
    }

    private fun leave() = WindowsSoundLibrary.call(LEAVE, apartment)

    companion object {
        const val ANY_CONTEXT = 23

        private const val ENTER = "CoIncrementMTAUsage"
        private const val LEAVE = "CoDecrementMTAUsage"
        private const val CREATE = "CoCreateInstance"
        private const val FREE = "CoTaskMemFree"

        // Places in the tables of IMMDeviceEnumerator and IMMDevice.
        private const val DEFAULT_DEVICE = 4
        private const val GET_ID = 5

        private const val SPEAKERS = 0
        private const val MICROPHONES = 1
        private const val EVERYDAY = 0
    }
}

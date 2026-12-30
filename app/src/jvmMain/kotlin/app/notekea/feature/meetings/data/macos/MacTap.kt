package app.notekea.feature.meetings.data.macos

import com.sun.jna.Pointer
import com.sun.jna.ptr.IntByReference
import java.io.IOException
import javax.sound.sampled.AudioSystem
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** What every program plays, as a microphone called [name] that only Notekea sees. macOS asks the person first. */
@OptIn(ExperimentalUuidApi::class)
internal class MacTap : AutoCloseable {
    val name = Uuid.random().toString()

    private val tap = IntByReference()
    private val deviceNumber = IntByReference()

    init {
        // On a macOS without taps this function does not exist, and nothing else has been done yet.
        val description = describe()

        try {
            MacLibrary.AUDIO.ask(AUDIO_HARDWARE_CREATE_PROCESS_TAP, description, tap)
            // Java lists the devices again only when their number changes: it must be counted without the new one.
            AudioSystem.getMixerInfo()
            makeDevice(tapUid(description))
        } catch (exception: IOException) {
            close()
            throw exception
        } finally {
            send(description, RELEASE)
        }
    }

    override fun close() {
        if (deviceNumber.value != 0) MacLibrary.AUDIO.int(AUDIO_HARDWARE_DESTROY_AGGREGATE_DEVICE, deviceNumber.value)
        if (tap.value != 0) MacLibrary.AUDIO.int(AUDIO_HARDWARE_DESTROY_PROCESS_TAP, tap.value)
    }

    private fun describe(): Pointer {
        val nothing = send(classOf(ARRAY_CLASS), ARRAY)
        val empty = send(classOf(TAP_CLASS), ALLOC)
        val description = send(empty, INIT_TAP, nothing)
        MacLibrary.OBJECTS.call(SEND, description, selector(SET_PRIVATE), 1.toByte())
        return description
    }

    private fun tapUid(description: Pointer): String = MacText.read(send(send(description, UUID), UUID_TEXT))

    private fun makeDevice(tapUid: String) {
        val properties = MacText.propertiesOf(
            """
            <plist version="1.0"><dict>
            <key>uid</key><string>$name</string>
            <key>name</key><string>$name</string>
            <key>private</key><true/>
            <key>tapautostart</key><true/>
            <key>taps</key><array><dict>
            <key>uid</key><string>$tapUid</string>
            <key>drift</key><true/>
            </dict></array>
            </dict></plist>
            """.trimIndent()
        )

        try {
            MacLibrary.AUDIO.ask(AUDIO_HARDWARE_CREATE_AGGREGATE_DEVICE, properties, deviceNumber)
        } finally {
            MacText.release(properties)
        }
    }

    private fun classOf(name: String): Pointer = MacLibrary.OBJECTS.pointer(OBJC_GET_CLASS, name)
        ?: throw UnsatisfiedLinkError(name)

    private fun selector(name: String): Pointer? = MacLibrary.OBJECTS.pointer(SEL_REGISTER_NAME, name)

    private fun send(receiver: Pointer, message: String, vararg arguments: Any?): Pointer =
        MacLibrary.OBJECTS.pointer(SEND, receiver, selector(message), *arguments)
            ?: throw IOException("$message gave nothing")

    private companion object {
        const val AUDIO_HARDWARE_CREATE_PROCESS_TAP = "AudioHardwareCreateProcessTap"
        const val RELEASE = "release"
        const val AUDIO_HARDWARE_DESTROY_AGGREGATE_DEVICE = "AudioHardwareDestroyAggregateDevice"
        const val AUDIO_HARDWARE_DESTROY_PROCESS_TAP = "AudioHardwareDestroyProcessTap"
        const val ARRAY_CLASS = "NSArray"
        const val ARRAY = "array"
        const val TAP_CLASS = "CATapDescription"
        const val ALLOC = "alloc"
        const val INIT_TAP = "initMonoGlobalTapButExcludeProcesses:"
        const val SET_PRIVATE = "setPrivate:"
        const val UUID = "UUID"
        const val UUID_TEXT = "UUIDString"
        const val AUDIO_HARDWARE_CREATE_AGGREGATE_DEVICE = "AudioHardwareCreateAggregateDevice"
        const val OBJC_GET_CLASS = "objc_getClass"
        const val SEL_REGISTER_NAME = "sel_registerName"
        const val SEND = "objc_msgSend"
    }
}

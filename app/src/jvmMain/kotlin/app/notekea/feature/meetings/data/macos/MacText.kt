package app.notekea.feature.meetings.data.macos

import com.sun.jna.Memory
import com.sun.jna.Pointer
import java.io.IOException

/** Text and lists as macOS has them. Whoever asks for one lets go of it with [release]. */
internal object MacText {
    private const val STRING_READ = "CFStringGetCString"
    private const val TOO_LONG = "A text too long"
    private const val DATA_CREATE = "CFDataCreate"
    private const val NO_DATA = "No data"
    private const val PROPERTY_LIST_CREATE_WITH_DATA = "CFPropertyListCreateWithData"
    private const val NO_PROPERTIES = "No properties"
    private const val RELEASE = "CFRelease"

    private const val UTF_8 = 0x08000100
    private const val MAX_BYTES = 1_024L

    fun read(text: Pointer): String {
        val bytes = Memory(MAX_BYTES)
        val isRead = MacLibrary.FOUNDATION.int(STRING_READ, text, bytes, MAX_BYTES, UTF_8).toByte()
        if (isRead == 0.toByte()) throw IOException(TOO_LONG)
        return bytes.getString(0, Charsets.UTF_8.name())
    }

    /** What a property list in XML says, as the dictionary it is. */
    fun propertiesOf(xml: String): Pointer {
        val bytes = xml.encodeToByteArray()
        val data = MacLibrary.FOUNDATION.pointer(DATA_CREATE, null, bytes, bytes.size.toLong())
            ?: throw IOException(NO_DATA)

        return try {
            MacLibrary.FOUNDATION.pointer(PROPERTY_LIST_CREATE_WITH_DATA, null, data, 0L, null, null)
                ?: throw IOException(NO_PROPERTIES)
        } finally {
            release(data)
        }
    }

    fun release(value: Pointer) = MacLibrary.FOUNDATION.call(RELEASE, value)
}

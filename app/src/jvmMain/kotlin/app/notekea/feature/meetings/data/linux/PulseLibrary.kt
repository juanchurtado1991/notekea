package app.notekea.feature.meetings.data.linux

import com.sun.jna.NativeLibrary
import com.sun.jna.Pointer

/** The library every program of a Linux desktop talks to the sound with, both with PulseAudio and with PipeWire. */
internal object PulseLibrary {
    private const val LIBRARY = "libpulse.so.0"

    fun int(name: String, vararg arguments: Any?): Int = library.getFunction(name).invokeInt(arrayOf(*arguments))

    fun pointer(name: String, vararg arguments: Any?): Pointer? =
        library.getFunction(name).invokePointer(arrayOf(*arguments))

    fun text(name: String, vararg arguments: Any?): String? = pointer(name, *arguments)?.getString(0)

    fun call(name: String, vararg arguments: Any?) = library.getFunction(name).invokeVoid(arrayOf(*arguments))

    private val library: NativeLibrary by lazy { NativeLibrary.getInstance(LIBRARY) }
}

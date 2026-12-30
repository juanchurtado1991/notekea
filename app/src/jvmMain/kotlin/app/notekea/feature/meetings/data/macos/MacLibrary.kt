package app.notekea.feature.meetings.data.macos

import com.sun.jna.NativeLibrary
import com.sun.jna.Pointer
import java.io.IOException

/** What the recording asks of macOS, from the framework each function is in. */
internal enum class MacLibrary(private val framework: String) {
    AUDIO("CoreAudio"),
    FOUNDATION("CoreFoundation"),
    OBJECTS("objc");

    private val library: NativeLibrary by lazy { NativeLibrary.getInstance(framework) }

    fun ask(name: String, vararg arguments: Any?) {
        val code = int(name, *arguments)
        if (code != 0) throw IOException("$name failed: $code")
    }

    fun int(name: String, vararg arguments: Any?): Int = library.getFunction(name).invokeInt(arrayOf(*arguments))

    fun pointer(name: String, vararg arguments: Any?): Pointer? =
        library.getFunction(name).invokePointer(arrayOf(*arguments))

    fun call(name: String, vararg arguments: Any?) = library.getFunction(name).invokeVoid(arrayOf(*arguments))
}

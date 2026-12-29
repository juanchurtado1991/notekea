package app.notekea.clips.data.browser

import com.sun.jna.Function
import com.sun.jna.NativeLibrary
import com.sun.jna.Pointer
import java.io.IOException

/** What Windows itself is asked for, by the names of its `kernel32`. */
internal object WindowsKernel {
    private const val LIBRARY = "kernel32"
    private const val CLOSE = "CloseHandle"

    /** Whether [name] did what it was asked with [arguments]. */
    fun isDone(name: String, vararg arguments: Any?): Boolean = function(name).invokeInt(arrayOf(*arguments)) != 0

    /** Asks [name], and throws when it does not do it. */
    fun ask(name: String, vararg arguments: Any?) {
        if (!isDone(name, *arguments)) throw IOException("$name failed")
    }

    /** The handle [name] gives, or null when it gives none. */
    fun handle(name: String, vararg arguments: Any?): Pointer? = function(name).invokePointer(arrayOf(*arguments))

    fun close(handle: Pointer) {
        isDone(CLOSE, handle)
    }

    private fun function(name: String): Function = NativeLibrary.getInstance(LIBRARY).getFunction(name)
}

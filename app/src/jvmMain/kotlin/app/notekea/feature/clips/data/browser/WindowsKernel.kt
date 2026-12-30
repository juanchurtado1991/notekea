package app.notekea.feature.clips.data.browser

import com.sun.jna.Function
import com.sun.jna.NativeLibrary
import com.sun.jna.Pointer
import java.io.IOException

internal object WindowsKernel {
    private const val LIBRARY = "kernel32"
    private const val CLOSE = "CloseHandle"

    fun isDone(name: String, vararg arguments: Any?): Boolean = function(name).invokeInt(arrayOf(*arguments)) != 0

    fun ask(name: String, vararg arguments: Any?) {
        if (!isDone(name, *arguments)) throw IOException("$name failed")
    }

    fun handle(name: String, vararg arguments: Any?): Pointer? = function(name).invokePointer(arrayOf(*arguments))

    fun close(handle: Pointer) {
        isDone(CLOSE, handle)
    }

    private fun function(name: String): Function = NativeLibrary.getInstance(LIBRARY).getFunction(name)
}

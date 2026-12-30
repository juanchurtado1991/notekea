package app.notekea.feature.meetings.data.windows

import com.sun.jna.NativeLibrary

internal object WindowsSoundLibrary {
    private const val LIBRARY = "ole32"
    private val library: NativeLibrary by lazy { NativeLibrary.getInstance(LIBRARY) }

    fun ask(name: String, vararg arguments: Any?) =
        SoundFailure.check(name, library.getFunction(name).invokeInt(arrayOf(*arguments)))

    fun call(name: String, vararg arguments: Any?) = library.getFunction(name).invokeVoid(arrayOf(*arguments))
}

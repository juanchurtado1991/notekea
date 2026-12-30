package app.notekea.feature.meetings.data.windows

import com.sun.jna.Function
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.ptr.PointerByReference

/** An object of Windows, whose functions are called by their place in its table. */
internal class ComObject(private val address: Pointer) : AutoCloseable {
    fun ask(place: Int, vararg arguments: Any?) =
        SoundFailure.check(place.toString(), function(place).invokeInt(arrayOf(address, *arguments)))

    fun get(place: Int, vararg arguments: Any?): Pointer {
        val answer = PointerByReference()
        ask(place, *arguments, answer)
        return answer.value
    }

    override fun close() {
        function(RELEASE).invokeInt(arrayOf(address))
    }

    private fun function(place: Int): Function =
        Function.getFunction(address.getPointer(0).getPointer(place.toLong() * Native.POINTER_SIZE))

    private companion object {
        const val RELEASE = 2
    }
}

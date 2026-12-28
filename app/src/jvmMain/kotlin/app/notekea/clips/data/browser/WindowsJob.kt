package app.notekea.clips.data.browser

import com.sun.jna.Memory
import com.sun.jna.NativeLibrary
import com.sun.jna.Pointer
import java.io.IOException

/**
 * A Windows job: every process in it ends when its handle is closed, which Windows does itself when Notekea ends in any
 * way.
 */
internal class WindowsJob : AutoCloseable {
    private val handle: Pointer = kernel("CreateJobObjectW").invokePointer(arrayOf<Any?>(null, null))
        ?: throw IOException("Windows made no job")

    init {
        val limits = Memory(LIMITS_BYTES).apply {
            clear()
            setInt(FLAGS_OFFSET, KILL_ON_CLOSE)
        }

        check("SetInformationJobObject", handle, EXTENDED_LIMITS, limits, LIMITS_BYTES.toInt())
    }

    /** Puts the process [pid] in the job, with those it starts from now on. */
    fun take(pid: Long) {
        val process = kernel("OpenProcess").invokePointer(arrayOf<Any?>(SET_QUOTA or TERMINATE, false, pid.toInt()))
            ?: throw IOException("The browser ended before its job took it")

        try {
            check("AssignProcessToJobObject", handle, process)
        } finally {
            kernel("CloseHandle").invokeInt(arrayOf<Any?>(process))
        }
    }

    override fun close() {
        kernel("CloseHandle").invokeInt(arrayOf<Any?>(handle))
    }

    private fun check(function: String, vararg arguments: Any?) {
        val isDone = kernel(function).invokeInt(arrayOf(*arguments)) != 0
        if (!isDone) throw IOException("$function failed")
    }

    private companion object {
        // JOBOBJECT_EXTENDED_LIMIT_INFORMATION on 64 bits: its size, and where its LimitFlags are.
        const val LIMITS_BYTES = 144L
        const val FLAGS_OFFSET = 16L
        const val EXTENDED_LIMITS = 9
        const val KILL_ON_CLOSE = 0x2000
        const val SET_QUOTA = 0x0100
        const val TERMINATE = 0x0001

        fun kernel(function: String) = NativeLibrary.getInstance("kernel32").getFunction(function)
    }
}

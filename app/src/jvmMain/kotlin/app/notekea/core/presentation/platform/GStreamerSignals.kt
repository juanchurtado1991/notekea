package app.notekea.core.presentation.platform

import com.sun.jna.NativeLibrary
import com.sun.jna.Platform
import java.util.concurrent.atomic.AtomicBoolean

/**
 * GStreamer catches SIGSEGV while it loads a plugin and quits the process on one. The JVM raises SIGSEGV on
 * purpose (null checks, safepoints), so a video's first play could close Notekea: the trap goes before it starts.
 */
internal object GStreamerSignals {
    private const val LIBRARY = "libgstreamer-1.0.so.0"
    private const val SET_TRAP = "gst_segtrap_set_enabled"
    private val isLeft = AtomicBoolean(false)

    /** Leaves SIGSEGV to the JVM on Linux, once, before the first player starts GStreamer; nothing without it. */
    fun leaveToJvm() {
        val isFirst = Platform.isLinux() && isLeft.compareAndSet(false, true)
        if (!isFirst) return

        runCatching {
            NativeLibrary
                .getInstance(LIBRARY)
                .getFunction(SET_TRAP)
                .invokeVoid(arrayOf<Any>(0))
        }
    }
}

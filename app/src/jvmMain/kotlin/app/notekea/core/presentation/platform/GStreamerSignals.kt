package app.notekea.core.presentation.platform

import com.sun.jna.NativeLibrary
import com.sun.jna.Platform
import java.util.concurrent.atomic.AtomicBoolean

/** GStreamer quits the process on SIGSEGV while loading plugins; the JVM raises SIGSEGV on purpose. */
internal object GStreamerSignals {
    private const val LIBRARY = "libgstreamer-1.0.so.0"
    private const val SET_TRAP = "gst_segtrap_set_enabled"
    private val isLeft = AtomicBoolean(false)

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

package app.notekea.core.presentation.platform

import com.sun.jna.Native
import com.sun.jna.NativeLibrary
import com.sun.jna.Pointer
import com.sun.jna.ptr.IntByReference
import java.awt.Window

internal object WindowsTitleBar {
    private const val DARK_MODE = 20
    private const val DARK_MODE_BEFORE_20H1 = 19
    private const val BOOL_SIZE = 4

    // SWP_NOSIZE, SWP_NOMOVE, SWP_NOZORDER and SWP_FRAMECHANGED: only redraws the frame.
    private const val REDRAW_FRAME = 0x0001 or 0x0002 or 0x0004 or 0x0020

    private val dwm by lazy { NativeLibrary.getInstance("dwmapi") }
    private val user32 by lazy { NativeLibrary.getInstance("user32") }

    fun follow(window: Window, isDark: Boolean) {
        runCatching {
            val handle = Pointer(Native.getWindowID(window))
            val value = IntByReference(if (isDark) 1 else 0)

            val isSet = set(handle, DARK_MODE, value) ||
                set(handle, DARK_MODE_BEFORE_20H1, value)

            if (isSet) {
                user32
                    .getFunction("SetWindowPos")
                    .invokeInt(arrayOf<Any?>(handle, null, 0, 0, 0, 0, REDRAW_FRAME))
            }
        }
    }

    private fun set(handle: Pointer, attribute: Int, value: IntByReference): Boolean = dwm
        .getFunction("DwmSetWindowAttribute")
        .invokeInt(arrayOf(handle, attribute, value, BOOL_SIZE)) == 0
}

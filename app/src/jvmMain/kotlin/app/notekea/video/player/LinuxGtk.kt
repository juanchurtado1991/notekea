package app.notekea.video.player

import com.sun.jna.NativeLibrary
import com.sun.jna.NativeLong
import com.sun.jna.Pointer

/**
 * The few GTK, GDK, X11 and WebKitGTK calls the YouTube player needs on Linux, through JNA on the libraries the
 * system's web view (webview-kmp) already loaded. Each GTK call runs on the thread of the web view's loop.
 */
internal object LinuxGtk {
    private const val X11_DISPLAY = "GdkX11Display"

    private val libc by lazy { NativeLibrary.getInstance("c") }
    private val gtk by lazy { NativeLibrary.getInstance("libgtk-3.so.0") }
    private val gdk by lazy { NativeLibrary.getInstance("libgdk-3.so.0") }
    private val gobject by lazy { NativeLibrary.getInstance("libgobject-2.0.so.0") }
    private val x11 by lazy { NativeLibrary.getInstance("libX11.so.6") }
    private val webkit by lazy { NativeLibrary.getInstance("libwebkit2gtk-4.1.so.0") }

    /** A GTK window with its X window ([xid]) and the X display it lives on. */
    class HeldWindow(
        val gtkWindow: Pointer,
        val xid: NativeLong,
        val display: Pointer
    )

    /**
     * GTK on X11 even in a Wayland session, as Notekea's own window is: only there can one hold the other. WebKit
     * draws in its own widget: with DMA-BUF NVIDIA left the page blank, and composited it drew in a window of its own.
     */
    fun prepare() {
        libc.int(name = "setenv", "GDK_BACKEND", "x11", 1)
        libc.int(name = "setenv", "WEBKIT_DISABLE_DMABUF_RENDERER", "1", 1)
        libc.int(name = "setenv", "WEBKIT_DISABLE_COMPOSITING_MODE", "1", 1)
    }

    /** Whether GTK draws on X11 here; false when it started on Wayland before Notekea could ask for X11. */
    fun isX11(): Boolean {
        val display = gdk.pointer(name = "gdk_display_get_default") ?: return false

        val type = gobject
            .getFunction("g_type_name_from_instance")
            .invokeString(arrayOf<Any>(display), false)

        return type == X11_DISPLAY
    }

    /** The X window of the GTK window [gtkWindow], made without its frame. */
    fun xWindowOf(gtkWindow: Pointer): HeldWindow? {
        gtk.unit(name = "gtk_window_set_decorated", gtkWindow, 0)
        gtk.unit(name = "gtk_widget_realize", gtkWindow)
        val gdkWindow = gtk.pointer(name = "gtk_widget_get_window", gtkWindow) ?: return null
        val display = gdk.pointer(name = "gdk_window_get_display", gdkWindow) ?: return null
        val xDisplay = gdk.pointer(name = "gdk_x11_display_get_xdisplay", display) ?: return null
        val xid = gdk.getFunction("gdk_x11_window_get_xid").invokeLong(arrayOf<Any>(gdkWindow))
        return HeldWindow(gtkWindow = gtkWindow, xid = NativeLong(xid), display = xDisplay)
    }

    /**
     * Makes [window] a child of the X window [parent], at its top left. The window manager let go of it first (ICCCM's
     * withdraw): it had taken the shown window as a top window of its own and kept it out of Notekea's.
     */
    fun reparent(window: HeldWindow, parent: NativeLong) {
        val screen = x11.int(name = "XDefaultScreen", window.display)
        x11.int(name = "XWithdrawWindow", window.display, window.xid, screen)
        x11.int(name = "XSync", window.display, 0)
        x11.int(name = "XReparentWindow", window.display, window.xid, parent, 0, 0)
        x11.int(name = "XMapWindow", window.display, window.xid)
        flush(window = window)
    }

    /** Moves and sizes [window] to [bounds], in pixels of its parent. */
    fun place(window: HeldWindow, bounds: PlayerBounds) {
        val (left, top, width, height) = bounds
        gtk.unit(name = "gtk_window_resize", window.gtkWindow, width, height)
        x11.int(name = "XMoveResizeWindow", window.display, window.xid, left, top, width, height)
        flush(window = window)
    }

    /** Shows [window] or takes it off the screen. */
    fun show(window: HeldWindow, isShown: Boolean) {
        x11.int(name = if (isShown) "XMapWindow" else "XUnmapWindow", window.display, window.xid)
        flush(window = window)
    }

    /** Loads [html] in the WebKitGTK view [webView] as if from [origin], as YouTube's player asks. */
    fun loadHtml(webView: Pointer, html: String, origin: String) {
        webkit.unit(name = "webkit_web_view_load_html", webView, html, origin)
    }

    private fun flush(window: HeldWindow) {
        x11.int(name = "XFlush", window.display)
    }

    private fun NativeLibrary.int(name: String, vararg args: Any): Int =
        getFunction(name).invokeInt(arrayOf(*args))

    private fun NativeLibrary.unit(name: String, vararg args: Any) =
        getFunction(name).invokeVoid(arrayOf(*args))

    private fun NativeLibrary.pointer(name: String, vararg args: Any): Pointer? =
        getFunction(name).invokePointer(arrayOf(*args))
}

package app.notekea.video.player

import cn.enaium.webview.NativeHandleKind
import cn.enaium.webview.Webview
import com.sun.jna.NativeLong
import com.sun.jna.Pointer

/**
 * The web view in Notekea's window on Linux: WebKitGTK's window, made on X11 as Notekea's own window is (XWayland
 * in a Wayland session), becomes a child X window of the view that draws Notekea's content.
 */
internal class LinuxEmbedding : WebViewEmbedding {
    private var held: LinuxGtk.HeldWindow? = null

    override fun prepare() = LinuxGtk.prepare()

    override fun embed(webview: Webview, parent: Long): Boolean {
        if (!LinuxGtk.isX11()) return false
        val window = LinuxGtk.xWindowOf(gtkWindow = Pointer(webview.getWindow())) ?: return false
        LinuxGtk.reparent(window = window, parent = NativeLong(parent))
        held = window
        return true
    }

    override fun place(bounds: PlayerBounds) {
        held?.let { LinuxGtk.place(window = it, bounds = bounds) }
    }

    override fun show(isShown: Boolean) {
        held?.let { LinuxGtk.show(window = it, isShown = isShown) }
    }

    override fun load(webview: Webview, id: String): Boolean {
        val page = YouTubePage.of(id = id) ?: return false
        val view = Pointer(webview.getNativeHandle(NativeHandleKind.BROWSER_CONTROLLER))
        LinuxGtk.loadHtml(webView = view, html = page, origin = YouTubePage.ORIGIN)
        return true
    }

    override fun release() {
        held = null
    }
}

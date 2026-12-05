package app.notekea.video.player

import cn.enaium.webview.Webview
import com.sun.jna.NativeLibrary
import com.sun.jna.Pointer

/**
 * The web view in Notekea's window on Windows: WebView2's window becomes a child window (`WS_CHILD`) of the view
 * that draws Notekea's content. WebView2 loads HTML only without an origin, which YouTube refuses (error 153), so the
 * player's page comes from a server of this process on the loopback address ([PlayerPageServer]).
 */
internal class WindowsEmbedding : WebViewEmbedding {
    private val user32 by lazy { NativeLibrary.getInstance("user32") }
    private var window: Pointer? = null
    private var server: PlayerPageServer? = null

    // WebView2 needs nothing set before it starts.
    override fun prepare() = Unit

    override fun embed(webview: Webview, parent: Long): Boolean {
        val child = Pointer(webview.getWindow())
        val style = user32.getFunction("GetWindowLongPtrW").invokeLong(arrayOf(child, GWL_STYLE))
        val asChild = (style and WINDOW_FRAME.inv()) or WS_CHILD
        user32.getFunction("SetWindowLongPtrW").invokeLong(arrayOf(child, GWL_STYLE, asChild))
        user32.getFunction("SetParent").invokePointer(arrayOf(child, Pointer(parent)))
        window = child
        return true
    }

    override fun place(bounds: PlayerBounds) {
        val child = window ?: return
        val (left, top, width, height) = bounds

        user32
            .getFunction("SetWindowPos")
            .invokeInt(arrayOf(child, null, left, top, width, height, PLACE_FLAGS))
    }

    override fun show(isShown: Boolean) {
        val child = window ?: return
        val command = if (isShown) SW_SHOW else SW_HIDE
        user32.getFunction("ShowWindow").invokeInt(arrayOf(child, command))
    }

    override fun load(webview: Webview, id: String): Boolean {
        val pages = PlayerPageServer.start()
        val page = YouTubePage.of(id = id, origin = pages.origin)

        if (page == null) {
            pages.close()
            return false
        }

        server = pages
        webview.navigate(pages.serve(page = page))

        return true
    }

    override fun release() {
        server?.close()
        server = null
    }

    private companion object {
        const val GWL_STYLE = -16
        const val WS_CHILD = 0x40000000L

        // A top window's frame: WS_CAPTION, WS_THICKFRAME, WS_SYSMENU, WS_MINIMIZEBOX, WS_MAXIMIZEBOX, WS_POPUP.
        val WINDOW_FRAME = listOf(
            0x00C00000L,
            0x00040000L,
            0x00080000L,
            0x00020000L,
            0x00010000L,
            0x80000000L
        ).reduce(Long::or)

        const val SW_HIDE = 0
        const val SW_SHOW = 5

        // SWP_NOZORDER, SWP_NOACTIVATE and SWP_FRAMECHANGED.
        const val PLACE_FLAGS = 0x0004 or 0x0010 or 0x0020
    }
}

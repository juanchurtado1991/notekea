package app.notekea.video.player

import cn.enaium.webview.Webview

/**
 * How the system's web view (webview-kmp) goes inside Notekea's window on Linux and Windows: made a child of the
 * native view that holds Notekea's content, then placed, shown and loaded. Every call but [prepare] runs on the web
 * view's own loop thread.
 */
internal interface WebViewEmbedding {
    /** Before the first web view of the process is made. */
    fun prepare()

    /** Makes [webview]'s window a child of [parent] (an X window or an HWND); false when this system cannot. */
    fun embed(webview: Webview, parent: Long): Boolean

    fun place(bounds: PlayerBounds)

    fun show(isShown: Boolean)

    /** Loads the YouTube player for the video [id]; false for an id YouTube never gives. */
    fun load(webview: Webview, id: String): Boolean

    /** Lets go of what [load] and [embed] took. */
    fun release()
}

package app.notekea.video.player

import cn.enaium.webview.Webview
import cn.enaium.webview.createWebview
import java.util.concurrent.Executors

/**
 * One YouTube video playing in Notekea's window on Linux and Windows: the system's web view made on the player's
 * thread, held there by its loop ([Webview.run]) until [close], and moved, hidden and shown through it. One plays at
 * a time, as one loop can run: the next waits for the one before to close. [onFailed] when it cannot be embedded.
 */
internal class EmbeddedYouTubeSession(
    private val id: String,
    private val embedding: WebViewEmbedding,
    private val parent: () -> Long?,
    private val onFailed: () -> Unit
) {
    @Volatile private var webview: Webview? = null

    @Volatile private var isClosed = false

    @Volatile private var bounds: PlayerBounds? = null

    @Volatile private var isHidden = false

    fun open() = worker.execute {
        if (isClosed) return@execute

        val holder = parent()?.takeIf { it != 0L } ?: return@execute onFailed()

        embedding.prepare()
        val made = createWebview(debug = false)

        val isShown = embedding.embed(webview = made, parent = holder) &&
            embedding.load(webview = made, id = id)

        if (!isShown) {
            made.close()
            embedding.release()
            onFailed()
            return@execute
        }

        bounds?.let { embedding.place(bounds = it) }
        embedding.show(isShown = !isHidden && bounds?.hasRoom == true)
        webview = made

        // A tab closed while its player was made: it never shows.
        if (!isClosed) made.run()

        webview = null
        made.close()
        embedding.release()
    }

    /** Puts the player at [shown] in the native view that holds Notekea's content. */
    fun place(shown: PlayerBounds) {
        bounds = shown

        webview?.dispatch {
            embedding.place(bounds = shown)
            embedding.show(isShown = !isHidden && shown.hasRoom)
        }
    }

    /** Hides the player while something of the window is over it, which it would otherwise cover. */
    fun hide(isHidden: Boolean) {
        this.isHidden = isHidden
        webview?.dispatch { embedding.show(isShown = !isHidden && bounds?.hasRoom == true) }
    }

    fun close() {
        isClosed = true
        val shown = webview ?: return
        shown.dispatch { shown.terminate() }
    }

    private companion object {
        // One thread for every player, as GTK and Win32 keep a window on the thread that made it.
        val worker = Executors.newSingleThreadExecutor { work ->
            Thread(work, "notekea-youtube").apply { isDaemon = true }
        }
    }
}

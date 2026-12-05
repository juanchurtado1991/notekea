package app.notekea.video.player

import cn.enaium.webview.WindowSizeHint
import cn.enaium.webview.createWebview

/**
 * The YouTube player in a window of its own, where it cannot be embedded in Notekea's (GTK started on Wayland):
 * Notekea started again as a process ([YouTubePlayerProcess]) that shows only the system's web view on the player's
 * page ([WebViewEmbedding.load]); its memory goes back to the system when it closes.
 */
object YouTubePlayerWindow {
    const val ID_VARIABLE = "NOTEKEA_YOUTUBE_ID"
    const val TITLE_VARIABLE = "NOTEKEA_YOUTUBE_TITLE"
    private const val WIDTH = 960
    private const val HEIGHT = 540

    /** Shows the player when this process was started for it, until it closes; false when it was not. */
    fun runIfAsked(): Boolean {
        val id = System.getenv(ID_VARIABLE) ?: return false
        val embedding = webViewEmbeddingOfThisSystem() ?: return true
        embedding.prepare()

        createWebview(debug = false).use { window ->
            window.setTitle(System.getenv(TITLE_VARIABLE).orEmpty())
            window.setSize(WIDTH, HEIGHT, WindowSizeHint.NONE)
            if (embedding.load(webview = window, id = id)) window.run()
        }

        embedding.release()

        return true
    }
}

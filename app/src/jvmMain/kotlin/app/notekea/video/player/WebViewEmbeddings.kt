package app.notekea.video.player

import com.sun.jna.Platform

/** This system's [WebViewEmbedding]; null on macOS, which has its own ([MacWebView]). */
internal fun webViewEmbeddingOfThisSystem(): WebViewEmbedding? = when {
    Platform.isLinux() -> LinuxEmbedding()
    Platform.isWindows() -> WindowsEmbedding()
    else -> null
}

package app.notekea.editor.presentation.model

/**
 * A video over the size limit being compressed before it is attached; [fraction] is null until the current step starts.
 */
data class VideoCompression(
    val name: String,
    val isDownloading: Boolean = false,
    val fraction: Float? = null
)

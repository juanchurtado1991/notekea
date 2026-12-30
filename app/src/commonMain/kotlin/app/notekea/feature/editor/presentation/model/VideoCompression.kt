package app.notekea.feature.editor.presentation.model

data class VideoCompression(
    val name: String,
    val isDownloading: Boolean = false,
    val fraction: Float? = null
)

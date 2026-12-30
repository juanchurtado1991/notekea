package app.notekea.feature.editor.presentation.model

/** It lives in the note's state alone: a note left takes it away, which answers no. */
data class VideoToolRequest(
    val bytes: Long,
    val videoCount: Int,
    val isAccepted: Boolean = false
)

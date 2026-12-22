package app.notekea.core.presentation.designsystem.components.attachments

/** The callbacks of [NotekeaVideoControls]; volume runs from 0 to 1. */
data class VideoControlActions(
    val onPlayToggle: () -> Unit,
    val onSeek: (fraction: Float) -> Unit,
    val onVolumeChange: (volume: Float) -> Unit,
    val onMuteToggle: () -> Unit,
    val onFullscreenToggle: () -> Unit
)

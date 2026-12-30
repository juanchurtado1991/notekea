package app.notekea.core.presentation.designsystem.components.attachments

data class VideoControlActions(
    val onPlayToggle: () -> Unit,
    val onSeek: (fraction: Float) -> Unit,
    val onVolumeChange: (volume: Float) -> Unit,
    val onMuteToggle: () -> Unit,
    val onFullscreenToggle: () -> Unit
)

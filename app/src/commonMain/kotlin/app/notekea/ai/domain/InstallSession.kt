package app.notekea.ai.domain

/** The one model being installed, and whether the person paused it. */
data class InstallSession(
    val size: ModelSize,
    val progress: InstallProgress,
    val isPaused: Boolean = false
)

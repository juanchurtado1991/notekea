package app.notekea.core.download.domain

/** The one [item] being installed, and whether the person paused it. */
data class InstallSession<T>(
    val item: T,
    val progress: InstallProgress,
    val isPaused: Boolean = false
)

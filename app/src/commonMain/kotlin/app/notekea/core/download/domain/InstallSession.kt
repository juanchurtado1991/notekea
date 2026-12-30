package app.notekea.core.download.domain

data class InstallSession<T>(
    val item: T,
    val progress: InstallProgress,
    val isPaused: Boolean = false
)

package app.notekea.core.download.domain

sealed interface InstallProgress {
    data class Downloading(
        val doneBytes: Long,
        val totalBytes: Long,
        val bytesPerSecond: Long? = null
    ) : InstallProgress {
        val fraction: Float
            get() = if (totalBytes <= 0) 0f else (doneBytes.toFloat() / totalBytes).coerceIn(0f, 1f)
    }

    data object Verifying : InstallProgress

    data object Installed : InstallProgress

    data class Failed(val error: DownloadError) : InstallProgress
}

package app.notekea.core.download.domain

sealed interface InstallProgress {
    /** Counts both files; [bytesPerSecond] is null until a second of the download has been measured. */
    data class Downloading(
        val doneBytes: Long,
        val totalBytes: Long,
        val bytesPerSecond: Long? = null
    ) : InstallProgress {
        /** The part downloaded, from 0 to 1; 0 while the total is not known. */
        val fraction: Float
            get() = if (totalBytes <= 0) 0f else (doneBytes.toFloat() / totalBytes).coerceIn(0f, 1f)
    }

    /** A file is downloaded and its SHA-256 is being checked. */
    data object Verifying : InstallProgress

    data object Installed : InstallProgress

    data class Failed(val error: DownloadError) : InstallProgress
}

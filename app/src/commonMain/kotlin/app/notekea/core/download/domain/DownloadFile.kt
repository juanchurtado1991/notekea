package app.notekea.core.download.domain

/** [url] must point at an exact commit so its bytes never change; sha256 is lowercase hex. */
data class DownloadFile(
    val fileName: String,
    val url: String,
    val sizeBytes: Long,
    val sha256: String
)

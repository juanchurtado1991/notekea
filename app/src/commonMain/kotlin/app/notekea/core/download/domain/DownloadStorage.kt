package app.notekea.core.download.domain

import app.notekea.core.domain.Outcome

/** A file gets its own name only after its SHA-256 matched, so isInstalled needs no recheck. */
interface DownloadStorage {
    val folder: String

    suspend fun isInstalled(file: DownloadFile): Boolean

    suspend fun partialBytes(file: DownloadFile): Long

    suspend fun freeBytes(): Outcome<Long, DownloadError>

    suspend fun verifyAndInstall(file: DownloadFile): Outcome<Unit, DownloadError>

    /** Fails when the disk keeps the file, as with one in use on Windows. */
    suspend fun delete(file: DownloadFile): Outcome<Unit, DownloadError>
}

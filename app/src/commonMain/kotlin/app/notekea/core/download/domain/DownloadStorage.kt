package app.notekea.core.download.domain

import app.notekea.core.domain.Outcome

/**
 * A folder of downloaded files. A file is only under its own name once its SHA-256 matched, so [isInstalled] needs no new check;
 * until then its bytes are kept apart ([partialBytes]), so a paused download resumes where it stopped.
 */
interface DownloadStorage {
    /** The folder, as shown to the person. */
    val folder: String

    suspend fun isInstalled(file: DownloadFile): Boolean

    /** The bytes of [file] downloaded so far, 0 when none. */
    suspend fun partialBytes(file: DownloadFile): Long

    /** The room left on the folder's disk, or [DownloadError.Storage] when the folder cannot be written. */
    suspend fun freeBytes(): Outcome<Long, DownloadError>

    /** Checks the downloaded bytes against [DownloadFile.sha256] and installs them, or deletes them when they differ. */
    suspend fun verifyAndInstall(file: DownloadFile): Outcome<Unit, DownloadError>

    /** Deletes [file], installed or partly downloaded; a failure when the disk keeps it, as one in use on Windows. */
    suspend fun delete(file: DownloadFile): Outcome<Unit, DownloadError>
}

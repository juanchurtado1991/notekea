package app.notekea.core.download.domain

import app.notekea.core.domain.Outcome
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/**
 * [DownloadStorage] in memory: [partial] holds the downloaded bytes of each file and [installed] the verified ones;
 * [corrupted] files fail their checksum, as a damaged download does, and are deleted; [locked] ones cannot be deleted;
 * [isBroken] makes reading the free space fail, as a folder that cannot be written does, once [diskWait] ends: the disk
 * does not hear a cancellation.
 */
class FakeDownloadStorage(var freeSpace: Long = Long.MAX_VALUE / 2) : DownloadStorage {
    val partial = mutableMapOf<String, Long>()
    val installed = mutableSetOf<String>()
    val corrupted = mutableSetOf<String>()
    val deleted = mutableListOf<String>()
    val locked = mutableSetOf<String>()
    var isBroken = false
    var diskWait: Job? = null

    override val folder: String = "/data/notekea/models"

    override suspend fun isInstalled(file: DownloadFile): Boolean = file.fileName in installed

    override suspend fun partialBytes(file: DownloadFile): Long = partial[file.fileName] ?: 0

    override suspend fun freeBytes(): Outcome<Long, DownloadError> {
        val hasFailed = isBroken
        withContext(NonCancellable) { diskWait?.join() }

        return if (hasFailed) Outcome.Failure(DownloadError.Storage) else Outcome.Success(freeSpace)
    }

    override suspend fun verifyAndInstall(file: DownloadFile): Outcome<Unit, DownloadError> {
        partial.remove(file.fileName)
        if (file.fileName in corrupted) return Outcome.Failure(DownloadError.ChecksumMismatch)
        installed += file.fileName
        return Outcome.Success(Unit)
    }

    override suspend fun delete(file: DownloadFile): Outcome<Unit, DownloadError> {
        if (file.fileName in locked) return Outcome.Failure(DownloadError.Storage)
        deleted += file.fileName
        installed -= file.fileName
        partial.remove(file.fileName)
        return Outcome.Success(Unit)
    }
}

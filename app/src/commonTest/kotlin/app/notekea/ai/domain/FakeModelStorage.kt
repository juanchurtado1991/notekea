package app.notekea.ai.domain

import app.notekea.core.domain.Outcome
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/**
 * [ModelStorage] in memory: [partial] holds the downloaded bytes of each file and [installed] the verified ones;
 * [corrupted] files fail their checksum, as a damaged download does, and are deleted; [locked] ones cannot be deleted;
 * [isBroken] makes reading the free space fail, as a folder that cannot be written does, once [diskWait] ends: the disk
 * does not hear a cancellation.
 */
class FakeModelStorage(var freeSpace: Long = Long.MAX_VALUE / 2) : ModelStorage {
    val partial = mutableMapOf<String, Long>()
    val installed = mutableSetOf<String>()
    val corrupted = mutableSetOf<String>()
    val deleted = mutableListOf<String>()
    val locked = mutableSetOf<String>()
    var isBroken = false
    var diskWait: Job? = null

    override val folder: String = "/data/notekea/models"

    override suspend fun isInstalled(file: ModelFile): Boolean = file.fileName in installed

    override suspend fun partialBytes(file: ModelFile): Long = partial[file.fileName] ?: 0

    override suspend fun freeBytes(): Outcome<Long, ModelError> {
        val hasFailed = isBroken
        withContext(NonCancellable) { diskWait?.join() }

        return if (hasFailed) Outcome.Failure(ModelError.Storage) else Outcome.Success(freeSpace)
    }

    override suspend fun verifyAndInstall(file: ModelFile): Outcome<Unit, ModelError> {
        partial.remove(file.fileName)
        if (file.fileName in corrupted) return Outcome.Failure(ModelError.ChecksumMismatch)
        installed += file.fileName
        return Outcome.Success(Unit)
    }

    override suspend fun delete(file: ModelFile): Outcome<Unit, ModelError> {
        if (file.fileName in locked) return Outcome.Failure(ModelError.Storage)
        deleted += file.fileName
        installed -= file.fileName
        partial.remove(file.fileName)
        return Outcome.Success(Unit)
    }
}

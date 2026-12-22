package app.notekea.ai.domain

import app.notekea.core.domain.Outcome
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import okio.IOException

/**
 * [ModelStorage] in memory: [partial] holds the downloaded bytes of each file and [installed] the verified ones;
 * [corrupted] files fail their checksum, as a damaged download does, and are deleted; [broken] makes reading the free
 * space throw, as a folder that cannot be written does, once [diskWait] ends: the disk does not hear a cancellation.
 */
class FakeModelStorage(var freeSpace: Long = Long.MAX_VALUE / 2) : ModelStorage {
    val partial = mutableMapOf<String, Long>()
    val installed = mutableSetOf<String>()
    val corrupted = mutableSetOf<String>()
    val deleted = mutableListOf<String>()
    var broken: IOException? = null
    var diskWait: Job? = null

    override val folder: String = "/data/notekea/models"

    override suspend fun isInstalled(file: ModelFile): Boolean = file.fileName in installed

    override suspend fun partialBytes(file: ModelFile): Long = partial[file.fileName] ?: 0

    override suspend fun freeBytes(): Long {
        val failure = broken
        withContext(NonCancellable) { diskWait?.join() }

        failure?.let {
            throw it
        }

        return freeSpace
    }

    override suspend fun verifyAndInstall(file: ModelFile): Outcome<Unit, ModelError> {
        partial.remove(file.fileName)
        if (file.fileName in corrupted) return Outcome.Failure(ModelError.ChecksumMismatch)
        installed += file.fileName
        return Outcome.Success(Unit)
    }

    override suspend fun delete(file: ModelFile) {
        deleted += file.fileName
        installed -= file.fileName
        partial.remove(file.fileName)
    }
}

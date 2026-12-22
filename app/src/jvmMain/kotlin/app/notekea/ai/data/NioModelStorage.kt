package app.notekea.ai.data

import app.notekea.ai.domain.ModelError
import app.notekea.ai.domain.ModelFile
import app.notekea.ai.domain.ModelStorage
import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.platform.data.Sha256
import co.touchlab.kermit.Logger
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** [ModelStorage] on the files of [modelFolder], with the SHA-256 of the JDK. */
class NioModelStorage(
    private val modelFolder: ModelFolder,
    private val dispatchers: AppDispatchers
) : ModelStorage {
    private val logger = Logger.withTag(LOG_TAG)

    override val folder: String get() = modelFolder.root.toString()

    // File.length is 0 for a file missing or unreadable, where Files.size throws.
    override suspend fun isInstalled(file: ModelFile): Boolean = withContext(dispatchers.io) {
        modelFolder.installed(file).toFile().length() == file.sizeBytes
    }

    override suspend fun partialBytes(file: ModelFile): Long = withContext(dispatchers.io) {
        modelFolder.partial(file).toFile().length()
    }

    override suspend fun freeBytes(): Outcome<Long, ModelError> = withContext(dispatchers.io) {
        try {
            Files.createDirectories(modelFolder.root)
            Outcome.Success(Files.getFileStore(modelFolder.root).usableSpace)
        } catch (exception: IOException) {
            logger.w(exception) { "The models folder cannot be written" }
            Outcome.Failure(ModelError.Storage)
        }
    }

    override suspend fun verifyAndInstall(file: ModelFile): Outcome<Unit, ModelError> = withContext(
        dispatchers.io
    ) {
        val partial = modelFolder.partial(file)

        try {
            if (sha256Of(file = file) != file.sha256) {
                logger.w { "Checksum mismatch for ${file.fileName}; deleted" }
                Files.deleteIfExists(partial)
                Outcome.Failure(ModelError.ChecksumMismatch)
            } else {
                Files.move(
                    partial,
                    modelFolder.installed(file),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE
                )

                Outcome.Success(Unit)
            }
        } catch (exception: IOException) {
            logger.w(exception) { "Could not install ${file.fileName}" }
            Outcome.Failure(ModelError.Storage)
        }
    }

    override suspend fun delete(file: ModelFile): Outcome<Unit, ModelError> = withContext(dispatchers.io) {
        try {
            Files.deleteIfExists(modelFolder.installed(file))
            Files.deleteIfExists(modelFolder.partial(file))
            Outcome.Success(Unit)
        } catch (exception: IOException) {
            logger.w(exception) { "Could not delete ${file.fileName}" }
            Outcome.Failure(ModelError.Storage)
        }
    }

    private suspend fun sha256Of(file: ModelFile): String {
        val digest = Sha256.digest()
        val buffer = ByteArray(BUFFER_BYTES)

        Files.newInputStream(modelFolder.partial(file)).use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                currentCoroutineContext().ensureActive()
                digest.update(buffer, 0, read)
            }
        }

        return Sha256.hexOf(digest.digest())
    }

    private companion object {
        const val BUFFER_BYTES = 1 shl 20
        const val LOG_TAG = "NioModelStorage"
    }
}
